package Evelyn.client.navigation;

import dev.babbaj.pathfinder.NetherPathfinder;
import dev.babbaj.pathfinder.Octree;
import dev.babbaj.pathfinder.PathSegment;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public final class NativeTerrain implements AutoCloseable {
   private volatile NativeTerrain.Body body = new NativeTerrain.Body(
      0.6, 1.8, 0.0
   );
   private final ExecutorService worker = Executors.newSingleThreadExecutor(action -> {
      Thread var1x = new Thread(action, "Flower-Nether-Path");
      var1x.setDaemon(true);
      return var1x;
   });
   private final int height;
   private volatile boolean closed;
   private volatile Throwable initializationFailure;
   private long context;
   private long snapshotVersion;
   private final Map<Long, NativeTerrain.Snapshot> snapshots = new HashMap<>();
   private final Map<Long, NativeTerrain.Applied> applied = new HashMap<>();
   private final boolean[] allSolid;
   private LocalFlightWindow.Window activeWindow;
   private Set<Long> activeKnown = Set.of();

   public NativeTerrain(int var1) {
      if (!NetherPathfinder.isThisSystemSupported()) {
         throw new IllegalStateException("原生寻路库不支持当前系统");
      }

      if (var1 < 1) {
         throw new IllegalArgumentException("区块快照高度错误");
      }

      this.height = Math.min(128, var1);
      this.allSolid = new boolean[256 * this.height];
      Arrays.fill(this.allSolid, true);
      this.worker.execute(() -> {
         if (!this.closed) {
            try {
               this.newContext();
            } catch (Throwable error) {
               this.initializationFailure = error;
            }
         }
      });
   }

   public synchronized boolean configureBody(double var1, double var3, double var5) {
      if (Double.isFinite(var1)
         && Double.isFinite(var3)
         && Double.isFinite(var5)
         && !(var1 <= 0.0)
         && !(var3 <= 0.0)
         && !(var5 < 0.0)
         && !(var1 > 16.0)
         && !(var3 > 16.0)
         && !(var5 > 4.0)) {
         NativeTerrain.Body body3 = new NativeTerrain.Body(var1, var3, var5);
         NativeTerrain.Body body2 = this.body;
         if (Math.abs(body3.width - body2.width) <= 1e-06
            && Math.abs(body3.height - body2.height) <= 1e-06
            && Math.abs(body3.padding - body2.padding) <= 1e-06) {
            return false;
         }

         this.body = body3;
         return true;
      } else {
         throw new IllegalArgumentException("Invalid flight body clearance");
      }
   }

   public Future<?> put(int var1, int var2, boolean[] array) {
      if (this.closed) {
         throw new IllegalStateException("已关闭");
      }

      if (array.length != 256 * this.height) {
         throw new IllegalArgumentException("区块快照高度错误");
      }

      boolean[] array2 = (boolean[])array.clone();
      return this.worker.submit(() -> {
         if (!this.closed) {
            this.ensureContext();
            long var4x = LocalFlightWindow.chunkKey(var1, var2);
            NativeTerrain.Snapshot snapshot = this.snapshots.get(var4x);
            NativeTerrain.Snapshot snapshot2 = snapshot != null && Arrays.equals(snapshot.solid, array2) ? snapshot : new NativeTerrain.Snapshot(array2, ++this.snapshotVersion);
            this.snapshots.put(var4x, snapshot2);
            if (this.activeWindow == null || this.activeWindow.containsChunk(var1, var2) && this.activeKnown.contains(var4x)) {
               this.write(var1, var2, snapshot2);
            }
         }
      });
   }

   public Future<NativeTerrain.Route> path(NativeTerrain.Cell cell2, NativeTerrain.Cell cell, boolean var3) {
      if (this.closed) {
         throw new IllegalStateException("已关闭");
      }

      NativeTerrain.Body body2 = this.body;
      return this.worker.submit(() -> {
         if (this.closed) {
            return new NativeTerrain.Route(List.of(), false);
         }

         this.ensureContext();
         this.restoreUnbounded();
         return this.find(cell2, cell, var3, null, Set.of(), body2);
      });
   }

   public Future<NativeTerrain.Route> path(NativeTerrain.Cell cell2, NativeTerrain.Cell cell, boolean var3, LocalFlightWindow.Window window, Set<Long> set) {
      if (this.closed) {
         throw new IllegalStateException("已关闭");
      }

      Objects.requireNonNull(window);
      Set<Long> set2 = Set.copyOf(set);
      NativeTerrain.Body body2 = this.body;
      return this.worker.submit(() -> {
         if (this.closed) {
            return new NativeTerrain.Route(List.of(), false);
         }

         this.ensureContext();
         if (window.contains(cell2.x, cell2.z) && window.contains(cell.x, cell.z) && cell2.y >= 1 && cell2.y < this.height && cell.y >= 1 && cell.y < this.height) {
            HashSet<Long> var7x = new HashSet<>();

            for (long var9 : set2) {
               if (this.snapshots.containsKey(var9) && window.containsChunk((int)(var9 >> 32), (int)var9)) {
                  var7x.add(var9);
               }
            }

            if (var7x.contains(LocalFlightWindow.chunkKey(cell2.x >> 4, cell2.z >> 4)) && var7x.contains(LocalFlightWindow.chunkKey(cell.x >> 4, cell.z >> 4))) {
               this.activeWindow = window;
               this.activeKnown = Set.copyOf(var7x);

               for (int index = window.minChunkZ() - 1; index <= window.maxChunkZ() + 1; index++) {
                  for (int index2 = window.minChunkX() - 1; index2 <= window.maxChunkX() + 1; index2++) {
                     long var10 = LocalFlightWindow.chunkKey(index2, index);
                     if (window.containsChunk(index2, index) && var7x.contains(var10)) {
                        this.write(index2, index, this.snapshots.get(var10));
                     } else {
                        this.writeSolid(index2, index);
                     }
                  }
               }

               return this.find(cell2, cell, var3, window, var7x, body2);
            } else {
               return new NativeTerrain.Route(List.of(), false);
            }
         } else {
            return new NativeTerrain.Route(List.of(), false);
         }
      });
   }

   private void write(int var1, int var2, NativeTerrain.Snapshot snapshot) {
      long var4 = LocalFlightWindow.chunkKey(var1, var2);
      NativeTerrain.Applied applied2 = this.applied.get(var4);
      if (applied2 == null || applied2.allSolid || applied2.version != snapshot.version) {
         this.writeBlocks(var1, var2, snapshot.solid);
         this.applied.put(var4, new NativeTerrain.Applied(snapshot.version, false));
      }
   }

   private void writeSolid(int var1, int var2) {
      long var3 = LocalFlightWindow.chunkKey(var1, var2);
      NativeTerrain.Applied applied2 = this.applied.get(var3);
      if (applied2 == null || !applied2.allSolid) {
         this.writeBlocks(var1, var2, this.allSolid);
         this.applied.put(var3, new NativeTerrain.Applied(0L, true));
      }
   }

   private void writeBlocks(int var1, int var2, boolean[] array) {
      long var4 = NetherPathfinder.allocateAndInsertChunk(this.context, var1, var2);

      for (int index = 0; index < this.height; index++) {
         for (int index2 = 0; index2 < 16; index2++) {
            for (int index3 = 0; index3 < 16; index3++) {
               Octree.setBlock(var4, index3, index, index2, array[index << 8 | index2 << 4 | index3]);
            }
         }
      }
   }

   private void restoreUnbounded() {
      if (this.activeWindow != null) {
         NetherPathfinder.freeContext(this.context);
         this.context = 0L;
         this.newContext();
         this.applied.clear();
         this.activeWindow = null;
         this.activeKnown = Set.of();

         for (Entry entry : this.snapshots.entrySet()) {
            this.write((int)((Long)entry.getKey() >> 32), (int)((Long)entry.getKey()).longValue(), (NativeTerrain.Snapshot)entry.getValue());
         }
      }
   }

   private void newContext() {
      this.context = NetherPathfinder.newContext(0L, null, NetherPathfinder.DIMENSION_NETHER, this.height, false);
      if (this.context == 0L) {
         throw new IllegalStateException("原生地形上下文创建失败");
      }
   }

   private void ensureContext() {
      if (this.context == 0L) {
         throw new IllegalStateException("原生地形上下文未就绪", this.initializationFailure);
      }
   }

   private NativeTerrain.Route find(
      NativeTerrain.Cell cell3, NativeTerrain.Cell cell4, boolean var3, LocalFlightWindow.Window window, Set<Long> set, NativeTerrain.Body body2
   ) {
      if (!this.clear(bodyAt(cell3, body2), window, set)) {
         return new NativeTerrain.Route(List.of(), false);
      }

      if (window != null
         && cell3.y == cell4.y
         && Math.hypot((double)cell4.x - cell3.x, (double)cell4.z - cell3.z) <= 64.0
         && this.visible(cell3, cell4, window, set, body2)) {
         return new NativeTerrain.Route(cell3.equals(cell4) ? List.of(cell3) : List.of(cell3, cell4), true);
      }

      PathSegment pathSegment = NetherPathfinder.pathFind(
         this.context, cell3.x, cell3.y, cell3.z, cell4.x, cell4.y, cell4.z, !var3, false, 1500, true, 8.0
      );
      if (pathSegment == null) {
         return new NativeTerrain.Route(List.of(), false);
      }

      ArrayList<NativeTerrain.Cell> list = new ArrayList<>();
      boolean var9 = true;

      for (long var13 : pathSegment.packed) {
         int var15 = (int)(var13 >> 38);
         int var16 = (int)(var13 >> 26 & 4095L);
         int var17 = (int)(var13 << 38 >> 38);
         if (window != null
            && (!window.contains(var15, var17) || var16 < 1 || var16 >= this.height || !set.contains(LocalFlightWindow.chunkKey(var15 >> 4, var17 >> 4)))) {
            var9 = false;
            break;
         }

         list.add(new NativeTerrain.Cell(var15, var16, var17));
      }

      if (pathSegment.finished && var9 && !list.isEmpty() && !((NativeTerrain.Cell)list.get(list.size() - 1)).equals(cell4)) {
         list.add(cell4);
      }

      ArrayList list2 = new ArrayList();
      NativeTerrain.Cell cell = cell3;

      for (NativeTerrain.Cell cell2 : list) {
         if (!this.visible(cell, cell2, window, set, body2)) {
            return new NativeTerrain.Route(List.copyOf(list2), false);
         }

         list2.add(cell2);
         cell = cell2;
      }

      return new NativeTerrain.Route(List.copyOf(list2), pathSegment.finished && var9 && !list2.isEmpty() && ((NativeTerrain.Cell)list2.getLast()).equals(cell4));
   }

   private static FlightPlanner.Box bodyAt(NativeTerrain.Cell cell, NativeTerrain.Body body2) {
      double var2 = body2.width / 2.0 + body2.padding;
      double var4 = cell.x + 0.5;
      double var6 = FlightPlanner.feetY(cell.y, body2.padding);
      double var8 = cell.z + 0.5;
      return new FlightPlanner.Box(var4 - var2, var6 - body2.padding, var8 - var2, var4 + var2, var6 + body2.height + body2.padding, var8 + var2);
   }

   private boolean visible(NativeTerrain.Cell cell2, NativeTerrain.Cell cell, LocalFlightWindow.Window window, Set<Long> set, NativeTerrain.Body body2) {
      double var6 = (double)cell.x - cell2.x;
      double var8 = (double)cell.y - cell2.y;
      double var10 = (double)cell.z - cell2.z;
      int var12 = Math.max(1, (int)Math.ceil(Math.sqrt(var6 * var6 + var8 * var8 + var10 * var10) * 2.0));
      FlightPlanner.Box box = bodyAt(cell2, body2);
      FlightPlanner.V v = new FlightPlanner.V(var6 / var12, var8 / var12, var10 / var12);
      return FlightPlanner.safeSteps(box, v, var12, 0.0, var3x -> this.clear(var3x, window, set)) == var12;
   }

   private boolean clear(FlightPlanner.Box box, LocalFlightWindow.Window window, Set<Long> set) {
      if (!(box.y0() < 1.0) && !(box.y1() > this.height - 1)) {
         for (int index2 = (int)Math.floor(box.x0() + 1e-09);
            index2 < Math.ceil(box.x1() - 1e-09);
            index2++
         ) {
            for (int index3 = (int)Math.floor(box.z0() + 1e-09);
               index3 < Math.ceil(box.z1() - 1e-09);
               index3++
            ) {
               long var6 = LocalFlightWindow.chunkKey(index2 >> 4, index3 >> 4);
               if (window != null && (!window.contains(index2, index3) || !set.contains(var6))) {
                  return false;
               }

               NativeTerrain.Snapshot snapshot = this.snapshots.get(var6);
               if (snapshot == null) {
                  return false;
               }

               int var9 = (index3 & 15) << 4 | index2 & 15;

               for (int index = (int)Math.floor(box.y0() + 1e-09);
                  index < Math.ceil(box.y1() - 1e-09);
                  index++
               ) {
                  if (snapshot.solid[index << 8 | var9]) {
                     return false;
                  }
               }
            }
         }

         return true;
      } else {
         return false;
      }
   }

   public void cull(int var1, int var2) {
      if (!this.closed) {
         this.worker
            .execute(
               () -> {
                  if (!this.closed && this.context != 0L) {
                     NetherPathfinder.cullFarChunks(this.context, var1, var2, 256);
                     this.snapshots.keySet().removeIf(long2 -> expiredSnapshot(long2, var1, var2, this.activeWindow));
                     this.applied
                        .entrySet()
                        .removeIf(
                           entry -> expiredSnapshot(entry.getKey(), var1, var2, this.activeWindow)
                              || NetherPathfinder.getChunk(this.context, (int)(entry.getKey() >> 32), (int)entry.getKey().longValue()) == 0L
                        );
                  }
               }
            );
      }
   }

   private static boolean expiredSnapshot(long var0, int var2, int var3, LocalFlightWindow.Window window) {
      int var5 = (int)(var0 >> 32);
      int var6 = (int)var0;
      if (window != null && var5 >= window.minChunkX() - 1L && var5 <= window.maxChunkX() + 1L && var6 >= window.minChunkZ() - 1L && var6 <= window.maxChunkZ() + 1L) {
         return false;
      }

      long var7 = ((long)var5 - var2) * 16L;
      long var9 = ((long)var6 - var3) * 16L;
      return Math.abs(var7) > 256L || Math.abs(var9) > 256L;
   }

   @Override
   public void close() {
      if (!this.closed) {
         this.closed = true;
         this.worker.execute(() -> {
            if (this.context != 0L) {
               NetherPathfinder.freeContext(this.context);
               this.context = 0L;
            }

            this.snapshots.clear();
            this.applied.clear();
            this.activeKnown = Set.of();
         });
         this.worker.shutdown();
      }
   }

   private record Applied(long version, boolean allSolid) {
   }

   private record Body(double width, double height, double padding) {
   }

   public record Cell(int x, int y, int z) {
   }

   public record Route(List<NativeTerrain.Cell> points, boolean complete) {
   }

   private record Snapshot(boolean[] solid, long version) {
   }
}
