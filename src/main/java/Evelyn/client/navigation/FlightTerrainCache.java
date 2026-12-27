package Evelyn.client.navigation;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.LongPredicate;

public final class FlightTerrainCache {
   private final int height;
   private final Map<Long, boolean[]> completed = new HashMap<>();
   private final Map<Long, FlightTerrainCache.Pending> pending = new HashMap<>();
   private final Map<Long, boolean[]> lastCommitted = new HashMap<>();
   private long nextToken;
   private long contentRevision;

   public FlightTerrainCache(int slotId) {
      if (slotId >= 2 && slotId <= 128) {
         this.height = slotId;
      } else {
         throw new IllegalArgumentException("Invalid flight snapshot height");
      }
   }

   public long stage(int chunkX, int chunkZ, boolean[] array) {
      if (array.length != 256 * this.height) {
         throw new IllegalArgumentException("Invalid flight snapshot length");
      }

      long key = LocalFlightWindow.chunkKey(chunkX, chunkZ);
      long token = ++this.nextToken;
      this.completed.remove(key);
      this.pending.put(key, new FlightTerrainCache.Pending(token, (boolean[])array.clone()));
      return token;
   }

   public boolean commit(int chunkX, int chunkZ, long expectedToken) {
      long key = LocalFlightWindow.chunkKey(chunkX, chunkZ);
      FlightTerrainCache.Pending pending2 = this.pending.get(key);
      if (pending2 != null && pending2.token == expectedToken) {
         this.pending.remove(key);
         this.completed.put(key, pending2.solid);
         boolean[] array = this.lastCommitted.put(key, pending2.solid);
         if (array == null || !Arrays.equals(array, pending2.solid)) {
            this.contentRevision++;
         }

         return true;
      } else {
         return false;
      }
   }

   public long contentRevision() {
      return this.contentRevision;
   }

   public void dirty(int chunkX, int chunkZ) {
      long key = LocalFlightWindow.chunkKey(chunkX, chunkZ);
      this.completed.remove(key);
      this.pending.remove(key);
   }

   public void unload(int chunkX, int chunkZ) {
      this.dirty(chunkX, chunkZ);
      this.lastCommitted.remove(LocalFlightWindow.chunkKey(chunkX, chunkZ));
   }

   public void clearAll() {
      this.completed.clear();
      this.pending.clear();
      this.lastCommitted.clear();
   }

   public boolean contains(int chunkX, int chunkZ) {
      return this.completed.containsKey(LocalFlightWindow.chunkKey(chunkX, chunkZ));
   }

   public boolean pending(int chunkX, int chunkZ) {
      return this.pending.containsKey(LocalFlightWindow.chunkKey(chunkX, chunkZ));
   }

   public Set<Long> completed() {
      return Set.copyOf(this.completed.keySet());
   }

   public Set<Long> completed(LocalFlightWindow.Window window) {
      HashSet set = new HashSet();

      for (long key : this.completed.keySet()) {
         if (window.containsChunk((int)(key >> 32), (int)key)) {
            set.add(key);
         }
      }

      return Set.copyOf(set);
   }

   public void discardOutside(LocalFlightWindow.Window window, LocalFlightWindow.Window window2) {
      this.completed.keySet().removeIf(completedKey -> outside(completedKey, window, window2));
      this.pending.keySet().removeIf(pendingKey -> outside(pendingKey, window, window2));
      this.lastCommitted.keySet().removeIf(lastCommittedKey -> outside(lastCommittedKey, window, window2));
   }

   private static boolean outside(long key, LocalFlightWindow.Window window2, LocalFlightWindow.Window window) {
      int chunkX = (int)(key >> 32);
      int chunkZ = (int)key;
      return !window2.containsChunk(chunkX, chunkZ) && (window == null || !window.containsChunk(chunkX, chunkZ));
   }

   public boolean waitingFor(FlightPlanner.Box box, LongPredicate longPredicate) {
      if (Double.isFinite(box.x0())
         && Double.isFinite(box.y0())
         && Double.isFinite(box.z0())
         && Double.isFinite(box.x1())
         && Double.isFinite(box.y1())
         && Double.isFinite(box.z1())
         && !(box.x0() >= box.x1())
         && !(box.y0() >= box.y1())
         && !(box.z0() >= box.z1())
         && !(box.y0() < 1.0)
         && !(box.y1() > this.height - 1)
         && !(box.x0() < -2.14748352e+09)
         && !(box.x1() > 2147483519.0)
         && !(box.z0() < -2.14748352e+09)
         && !(box.z1() > 2147483519.0)) {
         int minX = (int)Math.floor(box.x0() + 1e-09);
         int maxX = (int)Math.ceil(box.x1() - 1e-09);
         int minY = (int)Math.floor(box.y0() + 1e-09);
         int maxY = (int)Math.ceil(box.y1() - 1e-09);
         int minZ = (int)Math.floor(box.z0() + 1e-09);
         int maxZ = (int)Math.ceil(box.z1() - 1e-09);
         long sizeX = (long)maxX - minX;
         long sizeZ = (long)maxZ - minZ;
         if (sizeX >= 0L && sizeZ >= 0L && sizeX <= 128L && sizeZ <= 128L && sizeX * sizeZ * Math.max(1, maxY - minY) <= 131072L) {
            boolean hasWaiting = false;
            boolean hasMissing = false;

            for (int index2 = minX; index2 < maxX; index2++) {
               for (int index = minZ; index < maxZ; index++) {
                  long key = LocalFlightWindow.chunkKey(index2 >> 4, index >> 4);
                  boolean[] array = this.completed.get(key);
                  if (array == null) {
                     if (!this.pending.containsKey(key) && !longPredicate.test(key)) {
                        hasMissing = true;
                     } else {
                        hasWaiting = true;
                     }
                  } else {
                     int columnIndex = (index & 15) << 4 | index2 & 15;

                     for (int index3 = minY; index3 < maxY; index3++) {
                        if (array[index3 << 8 | columnIndex]) {
                           return false;
                        }
                     }
                  }
               }
            }

            return hasWaiting && !hasMissing;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public boolean pointFree(LocalFlightWindow.Point point, double width, double height, double margin) {
      if (Double.isFinite(width)
         && Double.isFinite(height)
         && Double.isFinite(margin)
         && !(width <= 0.0)
         && !(height <= 0.0)
         && !(margin < 0.0)) {
         double centerX = point.x() + 0.5;
         double footY = FlightPlanner.feetY(point.y(), margin);
         double centerZ = point.z() + 0.5;
         double halfWidth = width / 2.0;
         return this.clear(
            new FlightPlanner.Box(centerX - halfWidth - margin, footY - margin, centerZ - halfWidth - margin, centerX + halfWidth + margin, footY + height + margin, centerZ + halfWidth + margin)
         );
      } else {
         return false;
      }
   }

   public boolean clear(FlightPlanner.Box box) {
      if (Double.isFinite(box.x0())
         && Double.isFinite(box.y0())
         && Double.isFinite(box.z0())
         && Double.isFinite(box.x1())
         && Double.isFinite(box.y1())
         && Double.isFinite(box.z1())
         && !(box.x0() >= box.x1())
         && !(box.y0() >= box.y1())
         && !(box.z0() >= box.z1())
         && !(box.y0() < 1.0)
         && !(box.y1() > this.height - 1)
         && !(box.x0() < -2.14748352e+09)
         && !(box.x1() > 2147483519.0)
         && !(box.z0() < -2.14748352e+09)
         && !(box.z1() > 2147483519.0)) {
         int minX = (int)Math.floor(box.x0() + 1e-09);
         int maxX = (int)Math.ceil(box.x1() - 1e-09);
         int minY = (int)Math.floor(box.y0() + 1e-09);
         int maxY = (int)Math.ceil(box.y1() - 1e-09);
         int minZ = (int)Math.floor(box.z0() + 1e-09);
         int maxZ = (int)Math.ceil(box.z1() - 1e-09);
         long sizeX = (long)maxX - minX;
         long sizeZ = (long)maxZ - minZ;
         if (sizeX >= 0L && sizeZ >= 0L && sizeX <= 128L && sizeZ <= 128L && sizeX * sizeZ * Math.max(1, maxY - minY) <= 131072L) {
            for (int index3 = minX; index3 < maxX; index3++) {
               for (int index2 = minZ; index2 < maxZ; index2++) {
                  boolean[] array = this.completed.get(LocalFlightWindow.chunkKey(index3 >> 4, index2 >> 4));
                  if (array == null) {
                     return false;
                  }

                  int columnIndex = (index2 & 15) << 4 | index3 & 15;

                  for (int index = minY; index < maxY; index++) {
                     if (array[index << 8 | columnIndex]) {
                        return false;
                     }
                  }
               }
            }

            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private record Pending(long token, boolean[] solid) {
   }
}
