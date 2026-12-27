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

   public FlightTerrainCache(int var1) {
      if (var1 >= 2 && var1 <= 128) {
         this.height = var1;
      } else {
         throw new IllegalArgumentException("Invalid flight snapshot height");
      }
   }

   public long stage(int var1, int var2, boolean[] array) {
      if (array.length != 256 * this.height) {
         throw new IllegalArgumentException("Invalid flight snapshot length");
      }

      long var4 = LocalFlightWindow.chunkKey(var1, var2);
      long var6 = ++this.nextToken;
      this.completed.remove(var4);
      this.pending.put(var4, new FlightTerrainCache.Pending(var6, (boolean[])array.clone()));
      return var6;
   }

   public boolean commit(int var1, int var2, long var3) {
      long var5 = LocalFlightWindow.chunkKey(var1, var2);
      FlightTerrainCache.Pending pending2 = this.pending.get(var5);
      if (pending2 != null && pending2.token == var3) {
         this.pending.remove(var5);
         this.completed.put(var5, pending2.solid);
         boolean[] array = this.lastCommitted.put(var5, pending2.solid);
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

   public void dirty(int var1, int var2) {
      long var3 = LocalFlightWindow.chunkKey(var1, var2);
      this.completed.remove(var3);
      this.pending.remove(var3);
   }

   public void unload(int var1, int var2) {
      this.dirty(var1, var2);
      this.lastCommitted.remove(LocalFlightWindow.chunkKey(var1, var2));
   }

   public void clearAll() {
      this.completed.clear();
      this.pending.clear();
      this.lastCommitted.clear();
   }

   public boolean contains(int var1, int var2) {
      return this.completed.containsKey(LocalFlightWindow.chunkKey(var1, var2));
   }

   public boolean pending(int var1, int var2) {
      return this.pending.containsKey(LocalFlightWindow.chunkKey(var1, var2));
   }

   public Set<Long> completed() {
      return Set.copyOf(this.completed.keySet());
   }

   public Set<Long> completed(LocalFlightWindow.Window window) {
      HashSet set = new HashSet();

      for (long var4 : this.completed.keySet()) {
         if (window.containsChunk((int)(var4 >> 32), (int)var4)) {
            set.add(var4);
         }
      }

      return Set.copyOf(set);
   }

   public void discardOutside(LocalFlightWindow.Window window, LocalFlightWindow.Window window2) {
      this.completed.keySet().removeIf(var2x -> outside(var2x, window, window2));
      this.pending.keySet().removeIf(var2x -> outside(var2x, window, window2));
      this.lastCommitted.keySet().removeIf(var2x -> outside(var2x, window, window2));
   }

   private static boolean outside(long var0, LocalFlightWindow.Window window2, LocalFlightWindow.Window window) {
      int var4 = (int)(var0 >> 32);
      int var5 = (int)var0;
      return !window2.containsChunk(var4, var5) && (window == null || !window.containsChunk(var4, var5));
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
         int var3 = (int)Math.floor(box.x0() + 1e-09);
         int var4 = (int)Math.ceil(box.x1() - 1e-09);
         int var5 = (int)Math.floor(box.y0() + 1e-09);
         int var6 = (int)Math.ceil(box.y1() - 1e-09);
         int var7 = (int)Math.floor(box.z0() + 1e-09);
         int var8 = (int)Math.ceil(box.z1() - 1e-09);
         long var9 = (long)var4 - var3;
         long var11 = (long)var8 - var7;
         if (var9 >= 0L && var11 >= 0L && var9 <= 128L && var11 <= 128L && var9 * var11 * Math.max(1, var6 - var5) <= 131072L) {
            boolean var13 = false;
            boolean var14 = false;

            for (int index2 = var3; index2 < var4; index2++) {
               for (int index = var7; index < var8; index++) {
                  long var17 = LocalFlightWindow.chunkKey(index2 >> 4, index >> 4);
                  boolean[] array = this.completed.get(var17);
                  if (array == null) {
                     if (!this.pending.containsKey(var17) && !longPredicate.test(var17)) {
                        var14 = true;
                     } else {
                        var13 = true;
                     }
                  } else {
                     int var20 = (index & 15) << 4 | index2 & 15;

                     for (int index3 = var5; index3 < var6; index3++) {
                        if (array[index3 << 8 | var20]) {
                           return false;
                        }
                     }
                  }
               }
            }

            return var13 && !var14;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public boolean pointFree(LocalFlightWindow.Point point, double var2, double var4, double var6) {
      if (Double.isFinite(var2)
         && Double.isFinite(var4)
         && Double.isFinite(var6)
         && !(var2 <= 0.0)
         && !(var4 <= 0.0)
         && !(var6 < 0.0)) {
         double var8 = point.x() + 0.5;
         double var10 = FlightPlanner.feetY(point.y(), var6);
         double var12 = point.z() + 0.5;
         double var14 = var2 / 2.0;
         return this.clear(
            new FlightPlanner.Box(var8 - var14 - var6, var10 - var6, var12 - var14 - var6, var8 + var14 + var6, var10 + var4 + var6, var12 + var14 + var6)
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
         int var2 = (int)Math.floor(box.x0() + 1e-09);
         int var3 = (int)Math.ceil(box.x1() - 1e-09);
         int var4 = (int)Math.floor(box.y0() + 1e-09);
         int var5 = (int)Math.ceil(box.y1() - 1e-09);
         int var6 = (int)Math.floor(box.z0() + 1e-09);
         int var7 = (int)Math.ceil(box.z1() - 1e-09);
         long var8 = (long)var3 - var2;
         long var10 = (long)var7 - var6;
         if (var8 >= 0L && var10 >= 0L && var8 <= 128L && var10 <= 128L && var8 * var10 * Math.max(1, var5 - var4) <= 131072L) {
            for (int index3 = var2; index3 < var3; index3++) {
               for (int index2 = var6; index2 < var7; index2++) {
                  boolean[] array = this.completed.get(LocalFlightWindow.chunkKey(index3 >> 4, index2 >> 4));
                  if (array == null) {
                     return false;
                  }

                  int var15 = (index2 & 15) << 4 | index3 & 15;

                  for (int index = var4; index < var5; index++) {
                     if (array[index << 8 | var15]) {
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
