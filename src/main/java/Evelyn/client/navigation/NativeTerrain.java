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
      Thread workerThread = new Thread(action, "Flower-Nether-Path");
      workerThread.setDaemon(true);
      return workerThread;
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

   public NativeTerrain(int slotId) {
      if (!NetherPathfinder.isThisSystemSupported()) {
         throw new IllegalStateException("原生寻路库不支持当前系统");
      }

      if (slotId < 1) {
         throw new IllegalArgumentException("区块快照高度错误");
      }

      this.height = Math.min(128, slotId);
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

   public synchronized boolean configureBody(double bodyWidth, double bodyHeight, double bodyPadding) {
      if (Double.isFinite(bodyWidth)
         && Double.isFinite(bodyHeight)
         && Double.isFinite(bodyPadding)
         && !(bodyWidth <= 0.0)
         && !(bodyHeight <= 0.0)
         && !(bodyPadding < 0.0)
         && !(bodyWidth > 16.0)
         && !(bodyHeight > 16.0)
         && !(bodyPadding > 4.0)) {
         NativeTerrain.Body body3 = new NativeTerrain.Body(bodyWidth, bodyHeight, bodyPadding);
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

   public Future<?> put(int chunkX, int chunkZ, boolean[] array) {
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
            long packedKey = LocalFlightWindow.chunkKey(chunkX, chunkZ);
            NativeTerrain.Snapshot snapshot = this.snapshots.get(packedKey);
            NativeTerrain.Snapshot snapshot2 = snapshot != null && Arrays.equals(snapshot.solid, array2) ? snapshot : new NativeTerrain.Snapshot(array2, ++this.snapshotVersion);
            this.snapshots.put(packedKey, snapshot2);
            if (this.activeWindow == null || this.activeWindow.containsChunk(chunkX, chunkZ) && this.activeKnown.contains(packedKey)) {
               this.write(chunkX, chunkZ, snapshot2);
            }
         }
      });
   }

   public Future<NativeTerrain.Route> path(NativeTerrain.Cell cell2, NativeTerrain.Cell cell, boolean tightSpaces) {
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
         return this.find(cell2, cell, tightSpaces, null, Set.of(), body2);
      });
   }

   public Future<NativeTerrain.Route> path(NativeTerrain.Cell cell2, NativeTerrain.Cell cell, boolean tightSpaces, LocalFlightWindow.Window window, Set<Long> set) {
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
            HashSet<Long> knownChunks = new HashSet<>();

            for (long knownChunkKey : set2) {
               if (this.snapshots.containsKey(knownChunkKey) && window.containsChunk((int)(knownChunkKey >> 32), (int)knownChunkKey)) {
                  knownChunks.add(knownChunkKey);
               }
            }

            if (knownChunks.contains(LocalFlightWindow.chunkKey(cell2.x >> 4, cell2.z >> 4)) && knownChunks.contains(LocalFlightWindow.chunkKey(cell.x >> 4, cell.z >> 4))) {
               this.activeWindow = window;
               this.activeKnown = Set.copyOf(knownChunks);

               for (int index = window.minChunkZ() - 1; index <= window.maxChunkZ() + 1; index++) {
                  for (int index2 = window.minChunkX() - 1; index2 <= window.maxChunkX() + 1; index2++) {
                     long targetChunkKey = LocalFlightWindow.chunkKey(index2, index);
                     if (window.containsChunk(index2, index) && knownChunks.contains(targetChunkKey)) {
                        this.write(index2, index, this.snapshots.get(targetChunkKey));
                     } else {
                        this.writeSolid(index2, index);
                     }
                  }
               }

               return this.find(cell2, cell, tightSpaces, window, knownChunks, body2);
            } else {
               return new NativeTerrain.Route(List.of(), false);
            }
         } else {
            return new NativeTerrain.Route(List.of(), false);
         }
      });
   }

   private void write(int chunkX, int chunkZ, NativeTerrain.Snapshot snapshot) {
      long packedChunkKey = LocalFlightWindow.chunkKey(chunkX, chunkZ);
      NativeTerrain.Applied applied2 = this.applied.get(packedChunkKey);
      if (applied2 == null || applied2.allSolid || applied2.version != snapshot.version) {
         this.writeBlocks(chunkX, chunkZ, snapshot.solid);
         this.applied.put(packedChunkKey, new NativeTerrain.Applied(snapshot.version, false));
      }
   }

   private void writeSolid(int chunkX, int chunkZ) {
      long packedChunkKey = LocalFlightWindow.chunkKey(chunkX, chunkZ);
      NativeTerrain.Applied applied2 = this.applied.get(packedChunkKey);
      if (applied2 == null || !applied2.allSolid) {
         this.writeBlocks(chunkX, chunkZ, this.allSolid);
         this.applied.put(packedChunkKey, new NativeTerrain.Applied(0L, true));
      }
   }

   private void writeBlocks(int chunkX, int chunkZ, boolean[] array) {
      long chunkPtr = NetherPathfinder.allocateAndInsertChunk(this.context, chunkX, chunkZ);

      for (int index = 0; index < this.height; index++) {
         for (int index2 = 0; index2 < 16; index2++) {
            for (int index3 = 0; index3 < 16; index3++) {
               Octree.setBlock(chunkPtr, index3, index, index2, array[index << 8 | index2 << 4 | index3]);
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
      NativeTerrain.Cell cell3, NativeTerrain.Cell cell4, boolean tightSpaces, LocalFlightWindow.Window window, Set<Long> set, NativeTerrain.Body body2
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
         this.context, cell3.x, cell3.y, cell3.z, cell4.x, cell4.y, cell4.z, !tightSpaces, false, 1500, true, 8.0
      );
      if (pathSegment == null) {
         return new NativeTerrain.Route(List.of(), false);
      }

      ArrayList<NativeTerrain.Cell> list = new ArrayList<>();
      boolean withinWindow = true;

      for (long packedCell : pathSegment.packed) {
         int pointX = (int)(packedCell >> 38);
         int pointY = (int)(packedCell >> 26 & 4095L);
         int pointZ = (int)(packedCell << 38 >> 38);
         if (window != null
            && (!window.contains(pointX, pointZ) || pointY < 1 || pointY >= this.height || !set.contains(LocalFlightWindow.chunkKey(pointX >> 4, pointZ >> 4)))) {
            withinWindow = false;
            break;
         }

         list.add(new NativeTerrain.Cell(pointX, pointY, pointZ));
      }

      if (pathSegment.finished && withinWindow && !list.isEmpty() && !((NativeTerrain.Cell)list.get(list.size() - 1)).equals(cell4)) {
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

      return new NativeTerrain.Route(List.copyOf(list2), pathSegment.finished && withinWindow && !list2.isEmpty() && ((NativeTerrain.Cell)list2.getLast()).equals(cell4));
   }

   private static FlightPlanner.Box bodyAt(NativeTerrain.Cell cell, NativeTerrain.Body body2) {
      double halfExtent = body2.width / 2.0 + body2.padding;
      double centerX = cell.x + 0.5;
      double baseY = FlightPlanner.feetY(cell.y, body2.padding);
      double centerZ = cell.z + 0.5;
      return new FlightPlanner.Box(centerX - halfExtent, baseY - body2.padding, centerZ - halfExtent, centerX + halfExtent, baseY + body2.height + body2.padding, centerZ + halfExtent);
   }

   private boolean visible(NativeTerrain.Cell cell2, NativeTerrain.Cell cell, LocalFlightWindow.Window window, Set<Long> set, NativeTerrain.Body body2) {
      double dx = (double)cell.x - cell2.x;
      double dy = (double)cell.y - cell2.y;
      double dz = (double)cell.z - cell2.z;
      int distance = Math.max(1, (int)Math.ceil(Math.sqrt(dx * dx + dy * dy + dz * dz) * 2.0));
      FlightPlanner.Box box = bodyAt(cell2, body2);
      FlightPlanner.V v = new FlightPlanner.V(dx / distance, dy / distance, dz / distance);
      return FlightPlanner.safeSteps(box, v, distance, 0.0, stepBox -> this.clear(stepBox, window, set)) == distance;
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
               long packedChunkKey = LocalFlightWindow.chunkKey(index2 >> 4, index3 >> 4);
               if (window != null && (!window.contains(index2, index3) || !set.contains(packedChunkKey))) {
                  return false;
               }

               NativeTerrain.Snapshot snapshot = this.snapshots.get(packedChunkKey);
               if (snapshot == null) {
                  return false;
               }

               int columnIndex = (index3 & 15) << 4 | index2 & 15;

               for (int index = (int)Math.floor(box.y0() + 1e-09);
                  index < Math.ceil(box.y1() - 1e-09);
                  index++
               ) {
                  if (snapshot.solid[index << 8 | columnIndex]) {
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

   public void cull(int centerChunkX, int centerChunkZ) {
      if (!this.closed) {
         this.worker
            .execute(
               () -> {
                  if (!this.closed && this.context != 0L) {
                     NetherPathfinder.cullFarChunks(this.context, centerChunkX, centerChunkZ, 256);
                     this.snapshots.keySet().removeIf(long2 -> expiredSnapshot(long2, centerChunkX, centerChunkZ, this.activeWindow));
                     this.applied
                        .entrySet()
                        .removeIf(
                           entry -> expiredSnapshot(entry.getKey(), centerChunkX, centerChunkZ, this.activeWindow)
                              || NetherPathfinder.getChunk(this.context, (int)(entry.getKey() >> 32), (int)entry.getKey().longValue()) == 0L
                        );
                  }
               }
            );
      }
   }

   private static boolean expiredSnapshot(long packedChunkKey, int centerChunkX, int centerChunkZ, LocalFlightWindow.Window window) {
      int chunkX = (int)(packedChunkKey >> 32);
      int chunkZ = (int)packedChunkKey;
      if (window != null && chunkX >= window.minChunkX() - 1L && chunkX <= window.maxChunkX() + 1L && chunkZ >= window.minChunkZ() - 1L && chunkZ <= window.maxChunkZ() + 1L) {
         return false;
      }

      long blockOffsetX = ((long)chunkX - centerChunkX) * 16L;
      long blockOffsetZ = ((long)chunkZ - centerChunkZ) * 16L;
      return Math.abs(blockOffsetX) > 256L || Math.abs(blockOffsetZ) > 256L;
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
