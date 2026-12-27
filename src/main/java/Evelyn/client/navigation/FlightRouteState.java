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

   public void reset(long newGeneration) {
      this.generation = newGeneration;
      this.sequence = 0L;
      this.cooldowns.clear();
      this.planningSeconds = 0.75;
      this.clearDetour();
   }

   public void exhaustedPartial(LocalFlightWindow.Point point, LocalFlightWindow.Point point2, long nowNanos) {
      this.cooldown(point, nowNanos);
      if (!this.detour && this.partialEndpoint != null && this.partialEndpoint.equals(point) && this.partialGoal != null && this.partialStart != null) {
         double deltaX = (double)this.partialGoal.x() - this.partialStart.x();
         double deltaZ = (double)this.partialGoal.z() - this.partialStart.z();
         double distance = Math.hypot(deltaX, deltaZ);
         if (!(distance < 4.0)) {
            this.obstacleX = deltaX / distance;
            this.obstacleZ = deltaZ / distance;
            this.detourX = -this.obstacleZ;
            this.detourZ = this.obstacleX;
            this.detour = true;
            this.detourAnchor = point2;
            this.detourProgress = 0.0;
            this.detourProgressNanos = this.detourObservedNanos = nowNanos;
            this.detourSides = 1;
            this.detourBlocked = false;
         }
      }
   }

   public boolean detouring() {
      return this.detour;
   }

   public Optional<LocalFlightWindow.Point> detourFrontier(LocalFlightWindow.Point point, int distance) {
      return this.detour && !this.detourBlocked
         ? Optional.of(new LocalFlightWindow.Point(point.x() + (int)Math.round(this.detourX * distance), point.y(), point.z() + (int)Math.round(this.detourZ * distance)))
         : Optional.empty();
   }

   public void clearDetour() {
      this.detour = this.detourBlocked = false;
      this.partialEndpoint = this.partialGoal = this.partialStart = this.detourAnchor = null;
   }

   public boolean observeDetour(LocalFlightWindow.Point point, long nowNanos, boolean blocked) {
      if (this.detour && !this.detourBlocked) {
         if (blocked) {
            this.detourProgressNanos = this.detourProgressNanos + Math.max(0L, nowNanos - this.detourObservedNanos);
         }

         this.detourObservedNanos = nowNanos;
         double progressAlong = ((double)point.x() - this.detourAnchor.x()) * this.detourX + ((double)point.z() - this.detourAnchor.z()) * this.detourZ;
         if (progressAlong > this.detourProgress + 2.0) {
            this.detourProgress = progressAlong;
            this.detourProgressNanos = nowNanos;
            return false;
         }

         if (!blocked && nowNanos - this.detourProgressNanos >= 4000000000L) {
            if (this.detourSides < 2) {
               this.detourX = -this.detourX;
               this.detourZ = -this.detourZ;
               this.detourSides++;
               this.detourAnchor = point;
               this.detourProgress = 0.0;
               this.detourProgressNanos = nowNanos;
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

   public boolean allowedExit(LocalFlightWindow.Point point2, LocalFlightWindow.Point point, long nowNanos) {
      if (!this.allowedGoal(point, nowNanos)) {
         return false;
      }

      if (!this.detour) {
         return true;
      }

      if (this.detourBlocked) {
         return false;
      }

      double deltaX = (double)point.x() - point2.x();
      double deltaZ = (double)point.z() - point2.z();
      return deltaX * this.detourX + deltaZ * this.detourZ >= 4.0
         && deltaX * this.obstacleX + deltaZ * this.obstacleZ <= 6.0;
   }

   public FlightRouteState.Request begin(
      long newGeneration, LocalFlightWindow.Window window, Set<Long> set, LocalFlightWindow.Goal goal, LocalFlightWindow.Point point, long nowNanos
   ) {
      if (this.generation != newGeneration) {
         this.reset(newGeneration);
      }

      return new FlightRouteState.Request(this.generation, ++this.sequence, window, set, goal, point, nowNanos);
   }

   public boolean allowedGoal(LocalFlightWindow.Point point, long nowNanos) {
      this.cooldowns.entrySet().removeIf(cooldownEntry -> cooldownEntry.getValue() <= nowNanos);

      for (Entry entry : this.cooldowns.entrySet()) {
         if (LocalFlightWindow.horizontal((LocalFlightWindow.Point)entry.getKey(), point) < 6.0
            && Math.abs(((LocalFlightWindow.Point)entry.getKey()).y() - point.y()) < 4) {
            return false;
         }
      }

      return true;
   }

   public void cooldown(LocalFlightWindow.Point point, long nowNanos) {
      this.cooldowns.remove(point);
      this.cooldowns.put(point, nowNanos + 4000000000L);

      while (this.cooldowns.size() > 64) {
         this.cooldowns.remove(this.cooldowns.keySet().iterator().next());
      }
   }

   public void reject(FlightRouteState.Request request, long nowNanos) {
      if (request != null && this.current(request, request.generation)) {
         this.observeDuration(request, nowNanos);
         this.cooldown(request.goal.point(), nowNanos);
      }
   }

   public double planningSeconds() {
      return this.planningSeconds;
   }

   public static double remainingDistance(LocalFlightWindow.Point point, List<LocalFlightWindow.Point> list) {
      if (list.isEmpty()) {
         return 0.0;
      }

      double totalDistance = LocalFlightWindow.distance(point, (LocalFlightWindow.Point)list.get(0));

      for (int index = 1; index < list.size(); index++) {
         totalDistance += LocalFlightWindow.distance((LocalFlightWindow.Point)list.get(index - 1), (LocalFlightWindow.Point)list.get(index));
      }

      return totalDistance;
   }

   public boolean shouldExtend(LocalFlightWindow.Point point, List<LocalFlightWindow.Point> list, double speed, long nowNanos) {
      double lookaheadSeconds = Math.max(
         1.25,
         Math.min(
            6.0,
            this.planningSeconds * 1.8 + 0.75
         )
      );
      return remainingDistance(point, list)
         <= Math.max(
            8.0,
            Math.max(0.1, speed) * 20.0 * lookaheadSeconds
         );
   }

   public Optional<FlightRouteState.Accepted> accept(
      FlightRouteState.Request request,
      long expectedGeneration,
      LocalFlightWindow.Point point6,
      LocalFlightWindow.Window window2,
      Set<Long> set,
      List<LocalFlightWindow.Point> list4,
      List<LocalFlightWindow.Point> list2,
      boolean complete,
      Predicate<LocalFlightWindow.Point> predicate,
      BiPredicate<LocalFlightWindow.Point, LocalFlightWindow.Point> biPredicate,
      long nowNanos
   ) {
      Objects.requireNonNull(predicate);
      Objects.requireNonNull(biPredicate);
      if (!this.current(request, expectedGeneration)) {
         return Optional.empty();
      }

      this.observeDuration(request, nowNanos);
      if (list2.isEmpty()) {
         this.cooldown(request.goal.point(), nowNanos);
         return Optional.empty();
      }

      for (LocalFlightWindow.Point point3 : list2) {
         if (!known(point3, request.window, request.chunks)) {
            this.cooldown(request.goal.point(), nowNanos);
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
                     return this.accepted(request, list6, complete && index2 + list7.size() == list2.size(), true, nowNanos);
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

      list.sort(Comparator.comparingDouble(pointIndex -> LocalFlightWindow.distance(point6, (LocalFlightWindow.Point)list2.get(pointIndex))));

      for (int candidateIndex : list) {
         LocalFlightWindow.Point point5 = (LocalFlightWindow.Point)list2.get(candidateIndex);
         if (known(point5, window2, set) && predicate.test(point5) && biPredicate.test(point6, point5)) {
            List list3 = validatedSuffix(list2, candidateIndex, window2, set, predicate, biPredicate);
            if (usable(point6, list3)) {
               return this.accepted(request, list3, complete && candidateIndex + list3.size() == list2.size(), false, nowNanos);
            }
         }
      }

      this.cooldown(request.goal.point(), nowNanos);
      return Optional.empty();
   }

   private static boolean usable(LocalFlightWindow.Point point, List<LocalFlightWindow.Point> list) {
      return !list.isEmpty()
         && (list.size() > 1 || LocalFlightWindow.distance(point, (LocalFlightWindow.Point)list.get(0)) > 0.75);
   }

   private Optional<FlightRouteState.Accepted> accepted(
      FlightRouteState.Request request, List<LocalFlightWindow.Point> list, boolean complete, boolean usedOverlap, long nowNanos
   ) {
      if (!complete) {
         if (!this.allowedGoal((LocalFlightWindow.Point)list.getLast(), nowNanos)) {
            this.cooldown(request.goal.point(), nowNanos);
            return Optional.empty();
         }

         this.cooldown(request.goal.point(), nowNanos);
         this.partialEndpoint = (LocalFlightWindow.Point)list.getLast();
         this.partialGoal = request.goal.point();
         this.partialStart = request.start;
      }

      return Optional.of(new FlightRouteState.Accepted(list, complete, complete && request.goal.reachesFinalGoal(), usedOverlap));
   }

   private static List<LocalFlightWindow.Point> validatedSuffix(
      List<LocalFlightWindow.Point> list,
      int startIndex,
      LocalFlightWindow.Window window,
      Set<Long> set,
      Predicate<LocalFlightWindow.Point> predicate,
      BiPredicate<LocalFlightWindow.Point, LocalFlightWindow.Point> biPredicate
   ) {
      ArrayList list2 = new ArrayList();
      LocalFlightWindow.Point point = null;

      for (int index = startIndex; index < list.size(); index++) {
         LocalFlightWindow.Point point2 = (LocalFlightWindow.Point)list.get(index);
         if (!known(point2, window, set) || !predicate.test(point2) || point != null && !biPredicate.test(point, point2)) {
            break;
         }

         list2.add(point2);
         point = point2;
      }

      return List.copyOf(list2);
   }

   private boolean current(FlightRouteState.Request request, long expectedGeneration) {
      return request != null && request.generation == this.generation && expectedGeneration == this.generation && request.sequence == this.sequence;
   }

   private void observeDuration(FlightRouteState.Request request, long nowNanos) {
      double elapsedSeconds = Math.max(
         0.001,
         Math.min(6.0, (nowNanos - request.startedNanos) / 1e+09)
      );
      this.planningSeconds = this.planningSeconds * 0.65 + elapsedSeconds * 0.35;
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
