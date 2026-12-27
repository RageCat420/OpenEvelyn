package Evelyn.client.navigation;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

public final class LocalFlightWindow {
   public static final int MAX_RADIUS_CHUNKS = 3;
   public static final int EDGE_MARGIN = 4;
   public static final int MAX_CANDIDATES = 12;

   private LocalFlightWindow() {
   }

   public static long chunkKey(int var0, int var1) {
      return (long)var0 << 32 ^ var1 & 4294967295L;
   }

   public static LocalFlightWindow.Window around(int var0, int var1, int var2) {
      int var3 = Math.max(0, Math.min(3, var2));
      return new LocalFlightWindow.Window(var0 - var3, var1 - var3, var0 + var3, var1 + var3);
   }

   public static Optional<LocalFlightWindow.Goal> project(
      LocalFlightWindow.Point point, LocalFlightWindow.Point point2, LocalFlightWindow.Window window, Set<Long> set
   ) {
      if (set != null && !set.isEmpty()) {
         boolean var4 = window.contains(point2.x, point2.z) && point2.y >= 2 && point2.y <= 125;
         if (var4 && known(point2, window, set)) {
            return Optional.of(new LocalFlightWindow.Goal(point2, true));
         }

         double var5 = (double)point2.x - point.x;
         double var7 = (double)point2.y - point.y;
         double var9 = (double)point2.z - point.z;
         double var11 = 1.0;
         if (var5 > 0.0) {
            var11 = Math.min(var11, (window.maxX() - point.x) / var5);
         } else if (var5 < 0.0) {
            var11 = Math.min(var11, (window.minX() - point.x) / var5);
         }

         if (var9 > 0.0) {
            var11 = Math.min(var11, (window.maxZ() - point.z) / var9);
         } else if (var9 < 0.0) {
            var11 = Math.min(var11, (window.minZ() - point.z) / var9);
         }

         if (var11 < 0.0) {
            return Optional.empty();
         }

         var11 = Math.min(1.0, var11);
         int var13 = Math.max(1, (int)Math.ceil(Math.max(Math.abs(var5 * var11), Math.abs(var9 * var11))));

         for (int index = var13; index >= 0; index--) {
            double var15 = var11 * index / var13;
            LocalFlightWindow.Point point3 = new LocalFlightWindow.Point(
               clamp((int)Math.floor(point.x + var5 * var15), window.minX(), window.maxX()),
               clamp((int)Math.round(point.y + var7 * var15), 2, 125),
               clamp((int)Math.floor(point.z + var9 * var15), window.minZ(), window.maxZ())
            );
            if (known(point3, window, set)) {
               return Optional.of(new LocalFlightWindow.Goal(point3, false));
            }
         }

         return Optional.empty();
      } else {
         return Optional.empty();
      }
   }

   public static List<LocalFlightWindow.Goal> candidates(
      LocalFlightWindow.Point point3,
      LocalFlightWindow.Point point2,
      LocalFlightWindow.Window window,
      Set<Long> set2,
      Predicate<LocalFlightWindow.Point> predicate2,
      Predicate<LocalFlightWindow.Point> predicate
   ) {
      Objects.requireNonNull(predicate2);
      Objects.requireNonNull(predicate);
      if (set2 != null && !set2.isEmpty()) {
         LinkedHashSet set = new LinkedHashSet();
         set.add(point2);
         Optional optional = project(point3, point2, window, set2);
         if (optional.isPresent()) {
            set.add(((LocalFlightWindow.Goal)optional.get()).point());
         }

         double var8 = Math.atan2((double)point2.z - point3.z, (double)point2.x - point3.x);
         double var10 = Math.max(4, Math.max(Math.max(point3.x - window.minX(), window.maxX() - point3.x), Math.max(point3.z - window.minZ(), window.maxZ() - point3.z)));
         double[] array2 = new double[]{
            0.0,
            -15.0,
            15.0,
            -30.0,
            30.0,
            -60.0,
            60.0,
            -90.0,
            90.0,
            -135.0,
            135.0,
            180.0
         };
         double[] array3 = new double[]{
            1.0,
            0.8,
            0.6,
            0.4
         };
         int[] array = new int[]{0, -4, 4, -8, 8, -16, 16};

         for (double var18 : array3) {
            for (double var23 : array2) {
               double var25 = var8 + Math.toRadians(var23);
               int var27 = clamp((int)Math.round(point3.x + Math.cos(var25) * var10 * var18), window.minX(), window.maxX());
               int var28 = clamp((int)Math.round(point3.z + Math.sin(var25) * var10 * var18), window.minZ(), window.maxZ());
               double var29 = Math.min(
                  1.0,
                  Math.hypot((double)var27 - point3.x, (double)var28 - point3.z) / Math.max(1.0, horizontal(point3, point2))
               );
               int var31 = clamp((int)Math.round(point3.y + (point2.y - point3.y) * var29), 2, 125);
               set.add(new LocalFlightWindow.Point(var27, var31, var28));

               for (int var35 : array) {
                  set.add(new LocalFlightWindow.Point(var27, clamp(point3.y + var35, 2, 125), var28));
               }
            }
         }

         return rank(point3, point2, window, set2, set, predicate2, predicate);
      } else {
         return List.of();
      }
   }

   public static List<LocalFlightWindow.Goal> candidatesFromReachable(
      LocalFlightWindow.Point point2,
      LocalFlightWindow.Point point,
      LocalFlightWindow.Window window,
      Set<Long> set,
      Collection<LocalFlightWindow.Point> items,
      Predicate<LocalFlightWindow.Point> predicate
   ) {
      Objects.requireNonNull(items);
      Objects.requireNonNull(predicate);
      return rank(point2, point, window, set, items, var0x -> true, predicate);
   }

   private static List<LocalFlightWindow.Goal> rank(
      LocalFlightWindow.Point point3,
      LocalFlightWindow.Point point2,
      LocalFlightWindow.Window window,
      Set<Long> set2,
      Collection<LocalFlightWindow.Point> items,
      Predicate<LocalFlightWindow.Point> predicate2,
      Predicate<LocalFlightWindow.Point> predicate
   ) {
      if (set2 != null && !set2.isEmpty()) {
         ArrayList<LocalFlightWindow.Point> list = new ArrayList<>();
         HashSet<LocalFlightWindow.Point> set = new HashSet<>();

         for (LocalFlightWindow.Point point5 : items) {
            if (point5.y >= 2
               && point5.y <= 125
               && known(point5, window, set2)
               && set.add(point5)
               && predicate.test(point5)
               && (point5.equals(point2) || !(horizontal(point3, point5) < 4.0) || Math.abs(point5.y - point3.y) >= 3)
               && predicate2.test(point5)) {
               list.add(point5);
            }
         }

         list.sort(
            Comparator.<LocalFlightWindow.Point>comparingDouble(
                  var2x -> var2x.equals(point2) ? Double.POSITIVE_INFINITY : score(point3, point2, var2x)
               )
               .reversed()
               .thenComparingInt(LocalFlightWindow.Point::x)
               .thenComparingInt(LocalFlightWindow.Point::y)
               .thenComparingInt(LocalFlightWindow.Point::z)
         );
         ArrayList<LocalFlightWindow.Goal> list2 = new ArrayList<>();

         for (LocalFlightWindow.Point point4 : list) {
            boolean var12 = false;

            for (LocalFlightWindow.Goal goal : list2) {
               if (horizontal(goal.point, point4) < 6.0 && Math.abs(goal.point.y - point4.y) < 4) {
                  var12 = true;
                  break;
               }
            }

            if (!var12) {
               list2.add(new LocalFlightWindow.Goal(point4, point4.equals(point2)));
               if (list2.size() == 12) {
                  break;
               }
            }
         }

         return List.copyOf(list2);
      } else {
         return List.of();
      }
   }

   private static double score(LocalFlightWindow.Point point, LocalFlightWindow.Point point2, LocalFlightWindow.Point point3) {
      double var3 = distance(point, point2);
      double var5 = distance(point3, point2);
      return (var3 - var5) * 4.0
         + horizontal(point, point3) * 0.35
         - Math.abs(point3.y - point.y) * 0.3;
   }

   public static double horizontal(LocalFlightWindow.Point point2, LocalFlightWindow.Point point) {
      return Math.hypot((double)point2.x - point.x, (double)point2.z - point.z);
   }

   public static double distance(LocalFlightWindow.Point point, LocalFlightWindow.Point point2) {
      return Math.hypot(horizontal(point, point2), (double)point.y - point2.y);
   }

   private static boolean known(LocalFlightWindow.Point point, LocalFlightWindow.Window window, Set<Long> set) {
      return window.contains(point.x, point.z) && set.contains(chunkKey(point.x >> 4, point.z >> 4));
   }

   private static int clamp(int var0, int var1, int var2) {
      return Math.max(var1, Math.min(var2, var0));
   }

   public record Goal(LocalFlightWindow.Point point, boolean reachesFinalGoal) {
   }

   public record Point(int x, int y, int z) {
   }

   public record Window(int minChunkX, int minChunkZ, int maxChunkX, int maxChunkZ) {
      public Window(int minChunkX, int minChunkZ, int maxChunkX, int maxChunkZ) {
         if (minChunkX <= maxChunkX && minChunkZ <= maxChunkZ && maxChunkX - minChunkX <= 6 && maxChunkZ - minChunkZ <= 6) {
            this.minChunkX = minChunkX;
            this.minChunkZ = minChunkZ;
            this.maxChunkX = maxChunkX;
            this.maxChunkZ = maxChunkZ;
         } else {
            throw new IllegalArgumentException("Local flight window is invalid or exceeds its terrain budget");
         }
      }

      public boolean containsChunk(int var1, int var2) {
         return var1 >= this.minChunkX && var1 <= this.maxChunkX && var2 >= this.minChunkZ && var2 <= this.maxChunkZ;
      }

      public boolean contains(int var1, int var2) {
         return this.containsChunk(var1 >> 4, var2 >> 4);
      }

      public int minX() {
         return this.minChunkX * 16 + 4;
      }

      public int maxX() {
         return (this.maxChunkX + 1) * 16 - 1 - 4;
      }

      public int minZ() {
         return this.minChunkZ * 16 + 4;
      }

      public int maxZ() {
         return (this.maxChunkZ + 1) * 16 - 1 - 4;
      }
   }
}
