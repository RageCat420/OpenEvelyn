package Evelyn.client.navigation;

import java.util.LinkedHashMap;
import java.util.Map;

public final class FlightActionState {
   private static final int MAX_RECOVERY_TICKS = 24;
   private static final int MAX_STALLED_TICKS = 48;
   private FlightActionState.Phase phase = FlightActionState.Phase.PAUSED;
   private int predictionTicks = 1;
   private int recoveryTicks;
   private int stalledTicks;
   private double bestDistance = Double.POSITIVE_INFINITY;
   private double bestHeightError = Double.POSITIVE_INFINITY;
   private double recoveryYaw = Double.NaN;
   private double leadYaw = Double.NaN;
   private boolean climbingLead;
   private FlightPlanner.V retreatOrigin;
   private FlightPlanner.V retreatGoal;
   private double retreatYaw = Double.NaN;
   private int retreatTicks;
   private int escapeTicks;
   private boolean escapeLead;
   private FlightPlanner.V target;
   private final Map<FlightActionState.Cell, Integer> visits = new LinkedHashMap<>();

   public FlightActionState.Phase phase() {
      return this.phase;
   }

   public int predictionTicks() {
      return this.predictionTicks;
   }

   public int recoveryTicks() {
      return this.recoveryTicks;
   }

   public int stalledTicks() {
      return this.stalledTicks;
   }

   public boolean jumping() {
      return this.phase == FlightActionState.Phase.CLIMB;
   }

   public void pause() {
      this.phase = FlightActionState.Phase.PAUSED;
      this.predictionTicks = 1;
      this.retreatOrigin = this.retreatGoal = null;
      this.retreatYaw = Double.NaN;
      this.retreatTicks = this.escapeTicks = 0;
      this.escapeLead = false;
   }

   public void reset() {
      this.pause();
      this.recoveryTicks = this.stalledTicks = 0;
      this.bestDistance = this.bestHeightError = Double.POSITIVE_INFINITY;
      this.recoveryYaw = this.leadYaw = Double.NaN;
      this.climbingLead = false;
      this.target = null;
      this.visits.clear();
   }

   void begin(FlightPlanner.V v, FlightPlanner.V v2) {
      if (this.target == null || this.target.sub(v2).length() > 2.0) {
         this.reset();
         this.target = v2;
         this.climbingLead = v2.sub(v).horizontal() < 0.8
            && v2.y() - v.y() > 0.2;
      }

      double count = v2.sub(v).length();
      double heightGain = v2.y() - v.y();
      if (!this.climbingLead
         && v2.sub(v).horizontal() < 0.8
         && heightGain > 0.2) {
         this.climbingLead = true;
         this.leadYaw = Double.NaN;
         this.bestHeightError = Double.POSITIVE_INFINITY;
      }

      boolean heightImproved = (this.climbingLead || this.escapeLead) && heightGain < this.bestHeightError - 0.015;
      if (!(count < this.bestDistance - 0.15) && !heightImproved) {
         this.stalledTicks++;
      } else {
         this.bestDistance = Math.min(this.bestDistance, count);
         this.bestHeightError = heightGain;
         this.stalledTicks = 0;
         this.recoveryTicks = 0;
      }

      if (heightGain <= 0.01) {
         this.climbingLead = false;
         this.leadYaw = Double.NaN;
         this.escapeLead = false;
         this.retreatYaw = Double.NaN;
         this.escapeTicks = 0;
      }

      FlightActionState.Cell cell2 = cell(v);
      this.visits.put(cell2, this.visits.getOrDefault(cell2, 0) + 1);
      if (this.visits.size() > 96) {
         this.visits.remove(this.visits.keySet().iterator().next());
      }
   }

   boolean exhausted(FlightPlanner.V v) {
      return this.retreatTicks >= 24
         || this.escapeTicks >= 48
         || this.recoveryTicks >= 24
         || this.stalledTicks >= 48
         || this.visits.getOrDefault(cell(v), 0) > 16;
   }

   double visitedPenalty(FlightPlanner.V v) {
      return this.visits.getOrDefault(cell(v), 0).intValue() * 0.16;
   }

   double recoveryTurn(double yaw) {
      return Double.isNaN(this.recoveryYaw) ? 0.0 : Math.abs(FlightPlanner.wrap(yaw - this.recoveryYaw));
   }

   boolean climbingLead() {
      return this.climbingLead;
   }

   double leadYaw(double fallbackYaw) {
      return Double.isNaN(this.leadYaw) ? fallbackYaw : this.leadYaw;
   }

   boolean retreating() {
      return this.retreatGoal != null;
   }

   boolean escapeLeading() {
      return this.escapeLead;
   }

   double escapeYaw() {
      return this.retreatYaw;
   }

   FlightPlanner.V retreatGoal() {
      return this.retreatGoal;
   }

   void startRetreat(FlightPlanner.V v, double yaw) {
      this.retreatOrigin = v;
      this.retreatYaw = yaw;
      double yawRadians = Math.toRadians(yaw);
      this.retreatGoal = v.add(
         new FlightPlanner.V(
            -Math.sin(yawRadians) * 3.0,
            0.0,
            Math.cos(yawRadians) * 3.0
         )
      );
      this.retreatTicks = this.escapeTicks = 0;
      this.escapeLead = false;
   }

   boolean finishRetreat(FlightPlanner.V v2) {
      if (this.retreatGoal == null) {
         return false;
      } else {
         FlightPlanner.V v = v2.sub(this.retreatOrigin);
         double yawRadians = Math.toRadians(this.retreatYaw);
         double retreatDistance = -Math.sin(yawRadians) * v.x() + Math.cos(yawRadians) * v.z();
         if (!(retreatDistance < 2.94)
            && !(v2.sub(this.retreatGoal).horizontal() > 0.06)) {
            this.retreatOrigin = this.retreatGoal = null;
            this.escapeLead = true;
            this.escapeTicks = 0;
            return true;
         } else {
            return false;
         }
      }
   }

   void accept(FlightActionState.Phase phase2, int predictedTicks, double yaw) {
      this.phase = phase2;
      this.predictionTicks = Math.max(1, predictedTicks);
      if (this.climbingLead && phase2 == FlightActionState.Phase.PRIME) {
         this.leadYaw = yaw;
      }

      if (phase2 == FlightActionState.Phase.RECOVER) {
         this.recoveryTicks++;
         this.recoveryYaw = yaw;
      }

      if (phase2 == FlightActionState.Phase.RETREAT) {
         this.retreatTicks++;
      }

      if (this.escapeLead) {
         this.escapeTicks++;
      }
   }

   private static FlightActionState.Cell cell(FlightPlanner.V v) {
      return new FlightActionState.Cell(
         (int)Math.floor(v.x() * 1.25),
         (int)Math.floor(v.y() * 1.25),
         (int)Math.floor(v.z() * 1.25)
      );
   }

   private record Cell(int x, int y, int z) {
   }

   public enum Phase {
      TRANSLATE,
      PRIME,
      CLIMB,
      RECOVER,
      RETREAT,
      PAUSED;
   }
}
