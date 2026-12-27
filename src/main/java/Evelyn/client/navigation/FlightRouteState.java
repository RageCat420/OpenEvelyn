package Evelyn.client.navigation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.Map.Entry;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

public final class FlightRouteState {
   private static final int MAX_COOLDOWNS = 64;
   private static final long COOLDOWN_NANOS = 4000000000L;
   private final LinkedHashMap<LocalFlightWindow.Point, Long> cooldowns = new LinkedHashMap<>();
   private long generation;
   private long sequence;
   private double planningSeconds = 0.75;
   private LocalFlightWindow.Point partialEndpoint;
   private LocalFlightWindow.Point partialGoal;
   private LocalFlightWindow.Point partialStart;
   private LocalFlightWindow.Point detourAnchor;
   private double obstacleX;
   private double obstacleZ;
   private double detourX;
   private double detourZ;
   private double detourProgress;
   private long detourProgressNanos;
   private long detourObservedNanos;
   private int detourSides;
   private boolean detour;
   private boolean detourBlocked;

   public void reset(long var1) {
      this.generation = var1;
      this.sequence = 0L;
      this.cooldowns.clear();
      this.planningSeconds = 0.75;
      this.clearDetour();
   }

   public void exhaustedPartial(LocalFlightWindow.Point point, LocalFlightWindow.Point point2, long var3) {
      this.cooldown(point, var3);
      if (!this.detour && this.partialEndpoint != null && this.partialEndpoint.equals(point) && this.partialGoal != null && this.partialStart != null) {
         double var5 = (double)this.partialGoal.x() - this.partialStart.x();
         double var7 = (double)this.partialGoal.z() - this.partialStart.z();
         double var9 = Math.hypot(var5, var7);
         if (!(var9 < 4.0)) {
            this.obstacleX = var5 / var9;
            this.obstacleZ = var7 / var9;
            this.detourX = -this.obstacleZ;
            this.detourZ = this.obstacleX;
            this.detour = true;
            this.detourAnchor = point2;
            this.detourProgress = 0.0;
            this.detourProgressNanos = this.detourObservedNanos = var3;
            this.detourSides = 1;
            this.detourBlocked = false;
         }
      }
   }

   public boolean detouring() {
      return this.detour;
   }

   public Optional<LocalFlightWindow.Point> detourFrontier(LocalFlightWindow.Point point, int var2) {
      return this.detour && !this.detourBlocked
         ? Optional.of(new LocalFlightWindow.Point(point.x() + (int)Math.round(this.detourX * var2), point.y(), point.z() + (int)Math.round(this.detourZ * var2)))
         : Optional.empty();
   }

   public void clearDetour() {
      this.detour = this.detourBlocked = false;
      this.partialEndpoint = this.partialGoal = this.partialStart = this.detourAnchor = null;
   }

   public boolean observeDetour(LocalFlightWindow.Point point, long var2, boolean var4) {
      if (this.detour && !this.detourBlocked) {
         if (var4) {
            this.detourProgressNanos = this.detourProgressNanos + Math.max(0L, var2 - this.detourObservedNanos);
         }

         this.detourObservedNanos = var2;
         double var5 = ((double)point.x() - this.detourAnchor.x()) * this.detourX + ((double)point.z() - this.detourAnchor.z()) * this.detourZ;
         if (var5 > this.detourProgress + 2.0) {
            this.detourProgress = var5;
            this.detourProgressNanos = var2;
            return false;
         }

         if (!var4 && var2 - this.detourProgressNanos >= 4000000000L) {
            if (this.detourSides < 2) {
               this.detourX = -this.detourX;
               this.detourZ = -this.detourZ;
               this.detourSides++;
               this.detourAnchor = point;
               this.detourProgress = 0.0;
               this.detourProgressNanos = var2;
            } else {
               this.detourBlocked = true;
            }

            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public void terrainChanged() {
      if (this.detourBlocked) {
         this.clearDetour();
      }
   }

   public boolean allowedExit(LocalFlightWindow.Point point2, LocalFlightWindow.Point point, long var3) {
      if (!this.allowedGoal(point, var3)) {
         return false;
      }

      if (!this.detour) {
         return true;
      }

      if (this.detourBlocked) {
         return false;
      }

      double var5 = (double)point.x() - point2.x();
      double var7 = (double)point.z() - point2.z();
      return var5 * this.detourX + var7 * this.detourZ >= 4.0
         && var5 * this.obstacleX + var7 * this.obstacleZ <= 6.0;
   }

   public FlightRouteState.Request begin(
      long var1, LocalFlightWindow.Window window, Set<Long> set, LocalFlightWindow.Goal goal, LocalFlightWindow.Point point, long var7
   ) {
      if (this.generation != var1) {
         this.reset(var1);
      }

      return new FlightRouteState.Request(this.generation, ++this.sequence, window, set, goal, point, var7);
   }

   public boolean allowedGoal(LocalFlightWindow.Point point, long var2) {
      this.cooldowns.entrySet().removeIf(var2x -> var2x.getValue() <= var2);

      for (Entry entry : this.cooldowns.entrySet()) {
         if (LocalFlightWindow.horizontal((LocalFlightWindow.Point)entry.getKey(), point) < 6.0
            && Math.abs(((LocalFlightWindow.Point)entry.getKey()).y() - point.y()) < 4) {
            return false;
         }
      }

      return true;
   }

   public void cooldown(LocalFlightWindow.Point point, long var2) {
      this.cooldowns.remove(point);
      this.cooldowns.put(point, var2 + 4000000000L);

      while (this.cooldowns.size() > 64) {
         this.cooldowns.remove(this.cooldowns.keySet().iterator().next());
      }
   }

   public void reject(FlightRouteState.Request request, long var2) {
      if (request != null && this.current(request, request.generation)) {
         this.observeDuration(request, var2);
         this.cooldown(request.goal.point(), var2);
      }
   }

   public double planningSeconds() {
      return this.planningSeconds;
   }

   public static double remainingDistance(LocalFlightWindow.Point point, List<LocalFlightWindow.Point> list) {
      if (list.isEmpty()) {
         return 0.0;
      }

      double var2 = LocalFlightWindow.distance(point, (LocalFlightWindow.Point)list.get(0));

      for (int index = 1; index < list.size(); index++) {
         var2 += LocalFlightWindow.distance((LocalFlightWindow.Point)list.get(index - 1), (LocalFlightWindow.Point)list.get(index));
      }

      return var2;
   }

   public boolean shouldExtend(LocalFlightWindow.Point point, List<LocalFlightWindow.Point> list, double var3, long var5) {
      double var7 = Math.max(
         1.25,
         Math.min(
            6.0,
            this.planningSeconds * 1.8 + 0.75
         )
      );
      return remainingDistance(point, list)
         <= Math.max(
            8.0,
            Math.max(0.1, var3) * 20.0 * var7
         );
   }

   public Optional<FlightRouteState.Accepted> accept(
      FlightRouteState.Request request,
      long var2,
      LocalFlightWindow.Point point6,
      LocalFlightWindow.Window window2,
      Set<Long> set,
      List<LocalFlightWindow.Point> list4,
      List<LocalFlightWindow.Point> list2,
      boolean var9,
      Predicate<LocalFlightWindow.Point> predicate,
      BiPredicate<LocalFlightWindow.Point, LocalFlightWindow.Point> biPredicate,
      long var12
   ) {
      Objects.requireNonNull(predicate);
      Objects.requireNonNull(biPredicate);
      if (!this.current(request, var2)) {
         return Optional.empty();
      }

      this.observeDuration(request, var12);
      if (list2.isEmpty()) {
         this.cooldown(request.goal.point(), var12);
         return Optional.empty();
      }

      for (LocalFlightWindow.Point point3 : list2) {
         if (!known(point3, request.window, request.chunks)) {
            this.cooldown(request.goal.point(), var12);
            return Optional.empty();
         }
      }

      ArrayList list5 = new ArrayList();
      LocalFlightWindow.Point point2 = point6;
      int count = Math.min(64, list4.size());

      for (int index = 0; index < count; index++) {
         LocalFlightWindow.Point point4 = (LocalFlightWindow.Point)list4.get(index);
         if (!known(point4, window2, set) || !predicate.test(point4) || !biPredicate.test(point2, point4)) {
            break;
         }

         list5.add(point4);
         point2 = point4;

         for (int index2 = 0; index2 < list2.size(); index2++) {
            if (point4.equals(list2.get(index2))) {
               List list7 = validatedSuffix(list2, index2, window2, set, predicate, biPredicate);
               if (!list7.isEmpty()) {
                  ArrayList list6 = new ArrayList(list5);
                  list6.addAll(list7.subList(1, list7.size()));
                  if (usable(point6, list6)) {
                     return this.accepted(request, list6, var9 && index2 + list7.size() == list2.size(), true, var12);
                  }
               }
            }
         }
      }

      ArrayList<Integer> list = new ArrayList<>();

      for (int index3 = 0; index3 < list2.size(); index3++) {
         if (LocalFlightWindow.distance(point6, (LocalFlightWindow.Point)list2.get(index3)) <= 24.0) {
            list.add(index3);
         }
      }

      list.sort(Comparator.comparingDouble(var2x -> LocalFlightWindow.distance(point6, (LocalFlightWindow.Point)list2.get(var2x))));

      for (int var27 : list) {
         LocalFlightWindow.Point point5 = (LocalFlightWindow.Point)list2.get(var27);
         if (known(point5, window2, set) && predicate.test(point5) && biPredicate.test(point6, point5)) {
            List list3 = validatedSuffix(list2, var27, window2, set, predicate, biPredicate);
            if (usable(point6, list3)) {
               return this.accepted(request, list3, var9 && var27 + list3.size() == list2.size(), false, var12);
            }
         }
      }

      this.cooldown(request.goal.point(), var12);
      return Optional.empty();
   }

   private static boolean usable(LocalFlightWindow.Point point, List<LocalFlightWindow.Point> list) {
      return !list.isEmpty()
         && (list.size() > 1 || LocalFlightWindow.distance(point, (LocalFlightWindow.Point)list.get(0)) > 0.75);
   }

   private Optional<FlightRouteState.Accepted> accepted(
      FlightRouteState.Request request, List<LocalFlightWindow.Point> list, boolean var3, boolean var4, long var5
   ) {
      if (!var3) {
         if (!this.allowedGoal((LocalFlightWindow.Point)list.getLast(), var5)) {
            this.cooldown(request.goal.point(), var5);
            return Optional.empty();
         }

         this.cooldown(request.goal.point(), var5);
         this.partialEndpoint = (LocalFlightWindow.Point)list.getLast();
         this.partialGoal = request.goal.point();
         this.partialStart = request.start;
      }

      return Optional.of(new FlightRouteState.Accepted(list, var3, var3 && request.goal.reachesFinalGoal(), var4));
   }

   private static List<LocalFlightWindow.Point> validatedSuffix(
      List<LocalFlightWindow.Point> list,
      int var1,
      LocalFlightWindow.Window window,
      Set<Long> set,
      Predicate<LocalFlightWindow.Point> predicate,
      BiPredicate<LocalFlightWindow.Point, LocalFlightWindow.Point> biPredicate
   ) {
      ArrayList list2 = new ArrayList();
      LocalFlightWindow.Point point = null;

      for (int index = var1; index < list.size(); index++) {
         LocalFlightWindow.Point point2 = (LocalFlightWindow.Point)list.get(index);
         if (!known(point2, window, set) || !predicate.test(point2) || point != null && !biPredicate.test(point, point2)) {
            break;
         }

         list2.add(point2);
         point = point2;
      }

      return List.copyOf(list2);
   }

   private boolean current(FlightRouteState.Request request, long var2) {
      return request != null && request.generation == this.generation && var2 == this.generation && request.sequence == this.sequence;
   }

   private void observeDuration(FlightRouteState.Request request, long var2) {
      double var4 = Math.max(
         0.001,
         Math.min(6.0, (var2 - request.startedNanos) / 1e+09)
      );
      this.planningSeconds = this.planningSeconds * 0.65 + var4 * 0.35;
   }

   private static boolean known(LocalFlightWindow.Point point, LocalFlightWindow.Window window, Set<Long> set) {
      return point.y() >= 1 && point.y() < 128 && window.contains(point.x(), point.z()) && set.contains(LocalFlightWindow.chunkKey(point.x() >> 4, point.z() >> 4));
   }

   public record Accepted(List<LocalFlightWindow.Point> points, boolean complete, boolean reachesFinalGoal, boolean usedOverlap) {
      public Accepted(List<LocalFlightWindow.Point> points, boolean complete, boolean reachesFinalGoal, boolean usedOverlap) {
         points = List.copyOf(points);
         this.points = points;
         this.complete = complete;
         this.reachesFinalGoal = reachesFinalGoal;
         this.usedOverlap = usedOverlap;
      }
   }

   public record Request(
      long generation,
      long sequence,
      LocalFlightWindow.Window window,
      Set<Long> chunks,
      LocalFlightWindow.Goal goal,
      LocalFlightWindow.Point start,
      long startedNanos
   ) {
      public Request(
         long generation,
         long sequence,
         LocalFlightWindow.Window window,
         Set<Long> chunks,
         LocalFlightWindow.Goal goal,
         LocalFlightWindow.Point start,
         long startedNanos
      ) {
         chunks = Set.copyOf(chunks);
         this.generation = generation;
         this.sequence = sequence;
         this.window = window;
         this.chunks = chunks;
         this.goal = goal;
         this.start = start;
         this.startedNanos = startedNanos;
      }
   }
}
