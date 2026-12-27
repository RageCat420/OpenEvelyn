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

   public static long chunkKey(int chunkX, int chunkZ) {
      return (long)chunkX << 32 ^ chunkZ & 4294967295L;
   }

   public static LocalFlightWindow.Window around(int centerChunkX, int centerChunkZ, int radiusChunks) {
      int clampedRadius = Math.max(0, Math.min(3, radiusChunks));
      return new LocalFlightWindow.Window(centerChunkX - clampedRadius, centerChunkZ - clampedRadius, centerChunkX + clampedRadius, centerChunkZ + clampedRadius);
   }

   public static Optional<LocalFlightWindow.Goal> project(
      LocalFlightWindow.Point point, LocalFlightWindow.Point point2, LocalFlightWindow.Window window, Set<Long> set
   ) {
      if (set != null && !set.isEmpty()) {
         boolean contains2 = window.contains(point2.x, point2.z) && point2.y >= 2 && point2.y <= 125;
         if (contains2 && known(point2, window, set)) {
            return Optional.of(new LocalFlightWindow.Goal(point2, true));
         }

         double deltaX = (double)point2.x - point.x;
         double deltaY = (double)point2.y - point.y;
         double deltaZ = (double)point2.z - point.z;
         double segmentFraction = 1.0;
         if (deltaX > 0.0) {
            segmentFraction = Math.min(segmentFraction, (window.maxX() - point.x) / deltaX);
         } else if (deltaX < 0.0) {
            segmentFraction = Math.min(segmentFraction, (window.minX() - point.x) / deltaX);
         }

         if (deltaZ > 0.0) {
            segmentFraction = Math.min(segmentFraction, (window.maxZ() - point.z) / deltaZ);
         } else if (deltaZ < 0.0) {
            segmentFraction = Math.min(segmentFraction, (window.minZ() - point.z) / deltaZ);
         }

         if (segmentFraction < 0.0) {
            return Optional.empty();
         }

         segmentFraction = Math.min(1.0, segmentFraction);
         int steps = Math.max(1, (int)Math.ceil(Math.max(Math.abs(deltaX * segmentFraction), Math.abs(deltaZ * segmentFraction))));

         for (int index = steps; index >= 0; index--) {
            double stepFraction = segmentFraction * index / steps;
            LocalFlightWindow.Point point3 = new LocalFlightWindow.Point(
               clamp((int)Math.floor(point.x + deltaX * stepFraction), window.minX(), window.maxX()),
               clamp((int)Math.round(point.y + deltaY * stepFraction), 2, 125),
               clamp((int)Math.floor(point.z + deltaZ * stepFraction), window.minZ(), window.maxZ())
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

         double n2 = Math.atan2((double)point2.z - point3.z, (double)point2.x - point3.x);
         double width = Math.max(4, Math.max(Math.max(point3.x - window.minX(), window.maxX() - point3.x), Math.max(point3.z - window.minZ(), window.maxZ() - point3.z)));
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

         for (double rangeScale : array3) {
            for (double angleOffset : array2) {
               double angle = n2 + Math.toRadians(angleOffset);
               int clamped = clamp((int)Math.round(point3.x + Math.cos(angle) * width * rangeScale), window.minX(), window.maxX());
               int clamped2 = clamp((int)Math.round(point3.z + Math.sin(angle) * width * rangeScale), window.minZ(), window.maxZ());
               double distance2 = Math.min(
                  1.0,
                  Math.hypot((double)clamped - point3.x, (double)clamped2 - point3.z) / Math.max(1.0, horizontal(point3, point2))
               );
               int clamped3 = clamp((int)Math.round(point3.y + (point2.y - point3.y) * distance2), 2, 125);
               set.add(new LocalFlightWindow.Point(clamped, clamped3, clamped2));

               for (int yOffset : array) {
                  set.add(new LocalFlightWindow.Point(clamped, clamp(point3.y + yOffset, 2, 125), clamped2));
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
      return rank(point2, point, window, set, items, candidatePoint -> true, predicate);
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
                  candidatePoint -> candidatePoint.equals(point2) ? Double.POSITIVE_INFINITY : score(point3, point2, candidatePoint)
               )
               .reversed()
               .thenComparingInt(LocalFlightWindow.Point::x)
               .thenComparingInt(LocalFlightWindow.Point::y)
               .thenComparingInt(LocalFlightWindow.Point::z)
         );
         ArrayList<LocalFlightWindow.Goal> list2 = new ArrayList<>();

         for (LocalFlightWindow.Point point4 : list) {
            boolean covered = false;

            for (LocalFlightWindow.Goal goal : list2) {
               if (horizontal(goal.point, point4) < 6.0 && Math.abs(goal.point.y - point4.y) < 4) {
                  covered = true;
                  break;
               }
            }

            if (!covered) {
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
      double distance2 = distance(point, point2);
      double distance3 = distance(point3, point2);
      return (distance2 - distance3) * 4.0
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

   private static int clamp(int input, int minValue, int maxValue) {
      return Math.max(minValue, Math.min(maxValue, input));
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

      public boolean containsChunk(int chunkX, int chunkZ) {
         return chunkX >= this.minChunkX && chunkX <= this.maxChunkX && chunkZ >= this.minChunkZ && chunkZ <= this.maxChunkZ;
      }

      public boolean contains(int blockX, int blockZ) {
         return this.containsChunk(blockX >> 4, blockZ >> 4);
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
