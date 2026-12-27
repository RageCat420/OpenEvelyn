package Evelyn.api.utils.memory;

import Evelyn.client.api.utils.Wrapper;
import com.mojang.blaze3d.pipeline.RenderTarget;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class FramebufferLeakTracker implements Wrapper {
   public static final FramebufferLeakTracker INSTANCE = new FramebufferLeakTracker();
   private final ConcurrentHashMap<Integer, FramebufferLeakTracker.FramebufferRecord> activeFramebuffers = new ConcurrentHashMap<>();
   private final ConcurrentHashMap<String, FramebufferLeakTracker.CallSiteStats> callSiteStats = new ConcurrentHashMap<>();
   private final ConcurrentLinkedQueue<RenderTarget> pendingDeletion = new ConcurrentLinkedQueue<>();
   private final ConcurrentLinkedQueue<FramebufferLeakTracker.LeakReport> leakReports = new ConcurrentLinkedQueue<>();
   private volatile boolean enabled = true;
   private volatile boolean autoFix = true;
   private volatile boolean logEnabled = false;
   private volatile int maxAlivePerCallSite = 4;
   private volatile long staleTimeoutMs = 15000L;
   private volatile int maxTotalFramebuffers = 32;
   private volatile long scanIntervalMs = 5000L;
   private final AtomicLong totalCreated = new AtomicLong(0L);
   private final AtomicLong totalDeleted = new AtomicLong(0L);
   private final AtomicLong totalLeaksFixed = new AtomicLong(0L);
   private final AtomicLong totalMemoryFreed = new AtomicLong(0L);
   private long lastScanTime = 0L;

   public void onFramebufferCreated(RenderTarget fb) {
      this.onFramebufferCreated(fb, false);
   }

   public void onFramebufferCreated(RenderTarget fb, boolean ownerManaged) {
      if (this.enabled && fb != null) {
         int id = System.identityHashCode(fb);
         if (this.activeFramebuffers.containsKey(id)) {
            this.onFramebufferAccessed(fb);
         } else {
            String callSite = this.captureCallSite();
            long now = System.currentTimeMillis();
            FramebufferLeakTracker.FramebufferRecord record = new FramebufferLeakTracker.FramebufferRecord(new WeakReference<>(fb), id, callSite, now);
            record.ownerManaged = ownerManaged;
            this.activeFramebuffers.put(id, record);
            this.totalCreated.incrementAndGet();
            FramebufferLeakTracker.CallSiteStats stats = this.callSiteStats.computeIfAbsent(callSite, FramebufferLeakTracker.CallSiteStats::new);
            stats.totalCreated.incrementAndGet();
            stats.currentAlive.incrementAndGet();
            stats.lastCreateTime = now;
            if (this.logEnabled) {
               int alive = this.activeFramebuffers.size();
               log("CREATE [%d alive] @ %s", alive, callSite);
            }

            if (!ownerManaged) {
               this.checkCallSiteOverflow(callSite, fb);
            }
         }
      }
   }

   public void onFramebufferDeleted(RenderTarget fb) {
      if (this.enabled && fb != null) {
         int id = System.identityHashCode(fb);
         FramebufferLeakTracker.FramebufferRecord removed = this.activeFramebuffers.remove(id);
         if (removed != null) {
            this.totalDeleted.incrementAndGet();
            String callSite = removed.callSite;
            FramebufferLeakTracker.CallSiteStats stats = this.callSiteStats.get(callSite);
            if (stats != null) {
               stats.currentAlive.decrementAndGet();
               stats.totalDeleted.incrementAndGet();
            }

            if (this.logEnabled) {
               long aliveMs = System.currentTimeMillis() - removed.createTime;
               log("DELETE [%d alive] lived %dms @ %s", this.activeFramebuffers.size(), aliveMs, callSite);
            }
         }
      }
   }

   public void onFramebufferAccessed(RenderTarget fb) {
      if (this.enabled && fb != null) {
         int id = System.identityHashCode(fb);
         FramebufferLeakTracker.FramebufferRecord record = this.activeFramebuffers.get(id);
         if (record != null) {
            record.lastAccessTime = System.currentTimeMillis();
            record.accessCount++;
         }
      }
   }

   public void tick() {
      if (this.enabled) {
         this.processPendingDeletions();
         long now = System.currentTimeMillis();
         if (now - this.lastScanTime >= this.scanIntervalMs) {
            this.lastScanTime = now;
            this.scanForLeaks();
         }
      }
   }

   public void onRenderTick() {
      this.processPendingDeletions();
   }

   private void scanForLeaks() {
      long now = System.currentTimeMillis();
      RenderTarget mainFb = mc != null ? mc.getMainRenderTarget() : null;
      int staleCount = 0;
      int gcedCount = 0;
      int totalAlive = 0;
      long totalEstimatedMem = 0L;
      List<FramebufferLeakTracker.FramebufferRecord> toRelease = new ArrayList<>();
      Iterator<Entry<Integer, FramebufferLeakTracker.FramebufferRecord>> it = this.activeFramebuffers.entrySet().iterator();

      while (it.hasNext()) {
         Entry<Integer, FramebufferLeakTracker.FramebufferRecord> entry = it.next();
         FramebufferLeakTracker.FramebufferRecord record = entry.getValue();
         RenderTarget fb = record.ref.get();
         if (fb == null) {
            it.remove();
            gcedCount++;
            FramebufferLeakTracker.CallSiteStats stats = this.callSiteStats.get(record.callSite);
            if (stats != null) {
               stats.currentAlive.decrementAndGet();
               stats.gcLeaks.incrementAndGet();
            }

            this.leakReports
               .add(
                  new FramebufferLeakTracker.LeakReport(
                     record.callSite,
                     record.getWidth(),
                     record.getHeight(),
                     record.getEstimatedSize(),
                     "GC_WITHOUT_DELETE",
                     now - record.createTime,
                     record.accessCount
                  )
               );
            if (this.logEnabled) {
               log("⚠ GC LEAK: (~%dKB) created at %s — Object GC'd but delete() was never called!", record.getEstimatedSize() / 1024L, record.callSite);
            }
         } else if (fb == mainFb) {
            record.lastAccessTime = now;
            totalAlive++;
            totalEstimatedMem += record.getEstimatedSize();
         } else {
            totalAlive++;
            totalEstimatedMem += record.getEstimatedSize();
            long idleTime = now - record.lastAccessTime;
            if (idleTime > this.staleTimeoutMs) {
               staleCount++;
               if (this.autoFix && !record.ownerManaged) {
                  toRelease.add(record);
               } else {
                  this.leakReports
                     .add(
                        new FramebufferLeakTracker.LeakReport(
                           record.callSite, record.getWidth(), record.getHeight(), record.getEstimatedSize(), "STALE", idleTime, record.accessCount
                        )
                     );
               }
            }
         }
      }

      for (FramebufferLeakTracker.FramebufferRecord record : toRelease) {
         RenderTarget fb = record.ref.get();
         if (fb != null && fb != mainFb) {
            this.activeFramebuffers.remove(record.id);
            this.pendingDeletion.add(fb);
            this.totalLeaksFixed.incrementAndGet();
            this.totalMemoryFreed.addAndGet(record.getEstimatedSize());
            FramebufferLeakTracker.CallSiteStats stats = this.callSiteStats.get(record.callSite);
            if (stats != null) {
               stats.currentAlive.decrementAndGet();
               stats.autoFixed.incrementAndGet();
            }

            this.leakReports
               .add(
                  new FramebufferLeakTracker.LeakReport(
                     record.callSite,
                     record.getWidth(),
                     record.getHeight(),
                     record.getEstimatedSize(),
                     "AUTO_FIXED",
                     now - record.lastAccessTime,
                     record.accessCount
                  )
               );
            if (this.logEnabled) {
               log(
                  "🔧 AUTO-FIX: Released stale %dx%d (~%dKB) idle %ds @ %s",
                  record.getWidth(),
                  record.getHeight(),
                  record.getEstimatedSize() / 1024L,
                  (now - record.lastAccessTime) / 1000L,
                  record.callSite
               );
            }
         }
      }

      if (this.autoFix && totalAlive > this.maxTotalFramebuffers) {
         this.releaseExcessFramebuffers(mainFb, totalAlive - this.maxTotalFramebuffers);
      }
   }

   private void checkCallSiteOverflow(String callSite, RenderTarget newFb) {
      if (this.autoFix) {
         FramebufferLeakTracker.CallSiteStats stats = this.callSiteStats.get(callSite);
         if (stats != null) {
            int alive = stats.currentAlive.get();
            if (alive > this.maxAlivePerCallSite) {
               RenderTarget mainFb = mc != null ? mc.getMainRenderTarget() : null;
               List<FramebufferLeakTracker.FramebufferRecord> sameSite = new ArrayList<>();

               for (FramebufferLeakTracker.FramebufferRecord record : this.activeFramebuffers.values()) {
                  if (!record.ownerManaged && record.callSite.equals(callSite)) {
                     RenderTarget fb = record.ref.get();
                     if (fb != null && fb != mainFb && fb != newFb) {
                        sameSite.add(record);
                     }
                  }
               }

               sameSite.sort(Comparator.comparingLong(r -> r.createTime));
               int toRemove = alive - this.maxAlivePerCallSite;

               for (int i = 0; i < Math.min(toRemove, sameSite.size()); i++) {
                  FramebufferLeakTracker.FramebufferRecord old = sameSite.get(i);
                  RenderTarget fb = old.ref.get();
                  if (fb != null) {
                     this.activeFramebuffers.remove(old.id);
                     this.pendingDeletion.add(fb);
                     this.totalLeaksFixed.incrementAndGet();
                     this.totalMemoryFreed.addAndGet(old.getEstimatedSize());
                     stats.currentAlive.decrementAndGet();
                     stats.autoFixed.incrementAndGet();
                     if (this.logEnabled) {
                        log(
                           "🔧 OVERFLOW-FIX: %s has %d alive (max %d), releasing created %dms ago",
                           callSite,
                           alive,
                           this.maxAlivePerCallSite,
                           System.currentTimeMillis() - old.createTime
                        );
                     }
                  }
               }
            }
         }
      }
   }

   private void releaseExcessFramebuffers(RenderTarget mainFb, int count) {
      List<FramebufferLeakTracker.FramebufferRecord> candidates = new ArrayList<>();

      for (FramebufferLeakTracker.FramebufferRecord record : this.activeFramebuffers.values()) {
         RenderTarget fb = record.ref.get();
         if (fb != null && fb != mainFb && !record.ownerManaged) {
            candidates.add(record);
         }
      }

      candidates.sort(Comparator.comparingLong(r -> r.lastAccessTime));

      for (int i = 0; i < Math.min(count, candidates.size()); i++) {
         FramebufferLeakTracker.FramebufferRecord record = candidates.get(i);
         RenderTarget fb = record.ref.get();
         if (fb != null) {
            this.activeFramebuffers.remove(record.id);
            this.pendingDeletion.add(fb);
            this.totalLeaksFixed.incrementAndGet();
            this.totalMemoryFreed.addAndGet(record.getEstimatedSize());
            FramebufferLeakTracker.CallSiteStats stats = this.callSiteStats.get(record.callSite);
            if (stats != null) {
               stats.currentAlive.decrementAndGet();
               stats.autoFixed.incrementAndGet();
            }

            if (this.logEnabled) {
               log("🔧 GLOBAL-LIMIT: Releasing %dx%d @ %s", record.getWidth(), record.getHeight(), record.callSite);
            }
         }
      }
   }

   private void processPendingDeletions() {
      if (mc != null && mc.isSameThread()) {
         RenderTarget fb;
         while ((fb = this.pendingDeletion.poll()) != null) {
            try {
               fb.destroyBuffers();
            } catch (Exception e) {
               if (this.logEnabled) {
                  log("Error deleting framebuffer: %s", e.getMessage());
               }
            }
         }
      }
   }

   private String captureCallSite() {
      StackTraceElement[] stack = Thread.currentThread().getStackTrace();
      StringBuilder sb = new StringBuilder();
      int found = 0;

      for (int i = 2; i < stack.length && found < 3; i++) {
         String cls = stack[i].getClassName();
         String method = stack[i].getMethodName();
         if (!cls.contains("FramebufferLeakTracker")
            && !cls.contains("mixin")
            && !cls.contains("Mixin")
            && (!cls.contains("$") || !cls.contains("mixin"))
            && !cls.startsWith("java.")
            && !cls.startsWith("sun.")
            && (!cls.contains("Framebuffer") || !method.equals("<init>") && !method.equals("init"))) {
            if (found > 0) {
               sb.append(" <- ");
            }

            String simpleName = cls.substring(cls.lastIndexOf(46) + 1);
            sb.append(simpleName).append(".").append(method).append(":").append(stack[i].getLineNumber());
            found++;
         }
      }

      return found > 0 ? sb.toString() : "Unknown";
   }

   private static void log(String fmt, Object... args) {
      System.out.println("[MemoryFix] " + String.format(fmt, args));
   }

   private static class CallSiteStats {
      final String callSite;
      final AtomicInteger totalCreated = new AtomicInteger(0);
      final AtomicInteger totalDeleted = new AtomicInteger(0);
      final AtomicInteger currentAlive = new AtomicInteger(0);
      final AtomicInteger gcLeaks = new AtomicInteger(0);
      final AtomicInteger autoFixed = new AtomicInteger(0);
      volatile long lastCreateTime;

      CallSiteStats(String callSite) {
         this.callSite = callSite;
      }
   }

   private static class FramebufferRecord {
      final WeakReference<RenderTarget> ref;
      final int id;
      final String callSite;
      final long createTime;
      boolean ownerManaged;
      volatile long lastAccessTime;
      volatile int accessCount;

      FramebufferRecord(WeakReference<RenderTarget> ref, int id, String callSite, long createTime) {
         this.ref = ref;
         this.id = id;
         this.callSite = callSite;
         this.createTime = createTime;
         this.lastAccessTime = createTime;
         this.accessCount = 0;
      }

      public int getWidth() {
         RenderTarget fb = this.ref.get();
         return fb != null ? fb.width : 0;
      }

      public int getHeight() {
         RenderTarget fb = this.ref.get();
         return fb != null ? fb.height : 0;
      }

      public long getEstimatedSize() {
         return (long)this.getWidth() * this.getHeight() * 8L;
      }
   }

   public static class LeakReport {
      public final String callSite;
      public final int width;
      public final int height;
      public final long estimatedSize;
      public final String type;
      public final long idleTimeMs;
      public final int accessCount;
      public final long timestamp;

      LeakReport(String callSite, int width, int height, long estimatedSize, String type, long idleTimeMs, int accessCount) {
         this.callSite = callSite;
         this.width = width;
         this.height = height;
         this.estimatedSize = estimatedSize;
         this.type = type;
         this.idleTimeMs = idleTimeMs;
         this.accessCount = accessCount;
         this.timestamp = System.currentTimeMillis();
      }
   }
}
