package Evelyn.client.navigation;

public final class FlightPlanner {
   public static double wrap(double angle) {
      return Math.IEEEremainder(angle, 360.0);
   }

   public static double heading(FlightPlanner.V v) {
      return Math.toDegrees(Math.atan2(-v.x, v.z));
   }

   public static double feetY(int blockY, double safety) {
      return blockY
         + Math.min(
            0.9,
            Math.max(0.1, safety + 0.01)
         );
   }

   public static FlightPlanner.V motion(double yaw, double horizontalSpeed, double verticalSpeed, boolean drag) {
      double radians = Math.toRadians(yaw);
      return new FlightPlanner.V(
         -Math.sin(radians) * horizontalSpeed * (drag ? 0.9800000190734863 : 1.0),
         verticalSpeed * (drag ? 0.9900000095367432 : 1.0),
         Math.cos(radians) * horizontalSpeed * (drag ? 0.9900000095367432 : 1.0)
      );
   }

   public static FlightPlanner.V ncpStep(
      double yaw, double speed, FlightPlanner.V v, boolean jumping, boolean sneaking, double climb, double down, double fallSpeed, boolean drag
   ) {
      return ncpStep(yaw, speed, v, jumping, sneaking, climb, down, fallSpeed, drag, Double.POSITIVE_INFINITY);
   }

   public static FlightPlanner.V ncpStep(
      double yaw, double speed, FlightPlanner.V v, boolean jumping, boolean sneaking, double climb, double down, double fallSpeed, boolean drag, double maxSpeed
   ) {
      double yawRadians = Math.toRadians(yaw);
      double forwardX = -Math.sin(yawRadians);
      double forwardZ = Math.cos(yawRadians);
      double distance = Math.sqrt(forwardX * forwardX + forwardZ * forwardZ);
      double motionX = v.x;
      double motionY = v.y < -0.05 ? 0.0 : v.y;
      double motionZ = v.z;
      double distance2 = Math.sqrt(motionX * motionX + motionZ * motionZ);
      if (sneaking) {
         motionY = -down;
      } else if (!jumping) {
         motionY = -3e-11 * fallSpeed;
      }

      if (jumping && distance2 > climb / 10.0) {
         double dragAmount = distance2 * 0.01325;
         motionY += dragAmount * 3.2;
         motionX -= forwardX / distance * dragAmount;
         motionZ -= forwardZ / distance * dragAmount;
      } else if (jumping) {
         motionX = forwardX * speed;
         motionZ = forwardZ * speed;
      }

      motionX += (forwardX / distance * distance2 - motionX) * 0.1;
      motionZ += (forwardZ / distance * distance2 - motionZ) * 0.1;
      if (!jumping) {
         motionX = forwardX * speed;
         motionZ = forwardZ * speed;
      }

      if (drag) {
         motionX *= 0.9800000190734863;
         motionY *= 0.9900000095367432;
         motionZ *= 0.9900000095367432;
      }

      double distance3 = Math.sqrt(motionX * motionX + motionZ * motionZ);
      if (distance3 > maxSpeed) {
         motionX = motionX * maxSpeed / distance3;
         motionZ = motionZ * maxSpeed / distance3;
      }

      return new FlightPlanner.V(motionX, motionY, motionZ);
   }

   public static int safeSteps(FlightPlanner.Box box, FlightPlanner.V v, int steps, double padding, FlightPlanner.Space space) {
      if (finite(v) && Double.isFinite(padding) && !(padding < 0.0)) {
         for (int index = 0; index < steps; index++) {
            if (!space.clear(box.swept(v, padding))) {
               return index;
            }

            box = box.move(v);
         }

         return steps;
      } else {
         return 0;
      }
   }

   public static FlightPlanner.Control choose(
      FlightPlanner.V v3, FlightPlanner.Box box, FlightPlanner.V v2, FlightPlanner.Limits limits, FlightPlanner.Space space
   ) {
      FlightPlanner.V v = motion(limits.previousYaw, limits.horizontalSpeed, limits.verticalSpeed, false);
      return choose(v3, box, v2, limits, space, v, new FlightActionState());
   }

   public static FlightPlanner.Control choose(
      FlightPlanner.V v4,
      FlightPlanner.Box box,
      FlightPlanner.V v5,
      FlightPlanner.Limits limits,
      FlightPlanner.Space space,
      FlightPlanner.V v3,
      FlightActionState flightActionState
   ) {
      if (finite(v4)
         && finite(v5)
         && finite(v3)
         && Double.isFinite(limits.requestedSpeed)
         && Double.isFinite(limits.climb)
         && Double.isFinite(limits.descend)
         && Double.isFinite(limits.padding)
         && Double.isFinite(limits.previousYaw)
         && Double.isFinite(limits.fallSpeed)
         && !Double.isNaN(limits.maxSpeed)
         && !(limits.climb < 0.0)
         && !(limits.descend < 0.0)
         && !(limits.padding < 0.0)
         && !(limits.maxSpeed < 0.0)) {
         flightActionState.begin(v4, v5);
         if (flightActionState.exhausted(v4)) {
            return stop(limits, flightActionState);
         }

         if (flightActionState.retreating() && !flightActionState.finishRetreat(v4)) {
            return retreat(v4, box, limits, space, v3, flightActionState);
         }

         FlightPlanner.V v7 = v5.sub(v4);
         double horizontal2 = v7.horizontal();
         double baseYaw = horizontal2 > 0.15 ? heading(v7) : limits.previousYaw;
         double minForwardSpeed = Math.max(0.0, limits.climb) / 10.0;
         boolean ascending = v7.y > 0.01;
         double speedLimit = Math.min(1.8, Math.max(0.0, limits.requestedSpeed));
         if (speedLimit < 0.01) {
            return stop(limits, flightActionState);
         }

         if (flightActionState.climbingLead()) {
            baseYaw = flightActionState.leadYaw(limits.previousYaw);
         }

         if (flightActionState.escapeLeading()) {
            baseYaw = flightActionState.escapeYaw();
         }

         double speedFloor = ascending ? minForwardSpeed + 0.05 : 0.12;
         double targetSpeed = flightActionState.climbingLead()
            ? Math.min(speedLimit, Math.max(speedFloor, v7.y * 1.5))
            : Math.min(speedLimit, Math.max(speedFloor, horizontal2 * 0.6));
         int lookaheadTicks = Math.max(2, Math.min(20, limits.lookahead));
         double[] array2 = new double[]{
            1.0,
            0.65,
            0.4,
            0.2,
            0.1
         };
         double[] array = flightActionState.escapeLeading()
            ? new double[]{0.0}
            : new double[]{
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
         FlightPlanner.Candidate candidate3 = null;
         FlightPlanner.Candidate candidate = null;

         for (double yawOffset : array) {
            double candidateYaw = (float)(baseYaw + yawOffset);
            boolean fastEnough = forwardSpeed(v3, candidateYaw) > minForwardSpeed + 1e-06;
            boolean canClimb = ascending && fastEnough && v3.horizontal() <= Math.min(speedLimit, limits.maxSpeed) + 1e-07;

            for (double speedScale : array2) {
               double candidateSpeed = targetSpeed * speedScale;
               double yawDelta = Math.abs(wrap(candidateYaw - limits.previousYaw));
               int predictionTicks2 = predictionTicks(flightActionState.escapeLeading() ? Math.min(4, lookaheadTicks) : lookaheadTicks, horizontal2, candidateSpeed, yawDelta);
               int steps = canClimb && speedScale == 1.0
                  ? 2
                  : (v7.y < -0.01 ? 2 : 1);

               for (int index = 0; index < steps; index++) {
                  boolean jumping = canClimb && index == 1;
                  boolean sneaking = v7.y < -0.01 && index == 1;
                  double descentPerTick = sneaking
                     ? Math.min(limits.descend, Math.max(0.01, -v7.y / 3.0))
                     : 0.0;
                  FlightPlanner.Prediction prediction = predict(box, v3, candidateYaw, candidateSpeed, descentPerTick, jumping, sneaking, limits, predictionTicks2, space);
                  FlightPlanner.V v6 = prediction.first;
                  if (finite(v6)
                     && !(v6.horizontal() < 0.01)
                     && !(v6.horizontal() > speedLimit + 1e-07)
                     && (!jumping || !(v6.y <= 0.0) && !(v6.horizontal() <= minForwardSpeed + 1e-06))
                     && (!ascending || fastEnough || !(v6.horizontal() <= minForwardSpeed + 1e-06))) {
                     int safeTicks2 = prediction.safeTicks;
                     if (safeTicks2 >= predictionTicks2) {
                        FlightPlanner.V v = v4.add(prediction.displacement);
                        double count = v7.length() - v5.sub(v).length();
                        if (flightActionState.climbingLead() || flightActionState.escapeLeading()) {
                           count = jumping
                              ? Math.min(v7.y, prediction.displacement.y)
                              : (!canClimb ? 0.02 * predictionTicks2 : 0.0);
                        }

                        double visitPenalty = flightActionState.visitedPenalty(v4.add(v6));
                        double mainScore = count / predictionTicks2
                           + v6.horizontal() * 0.06
                           - yawDelta * 0.0015
                           - visitPenalty
                           - Math.abs(v6.y) * 0.03;
                        FlightActionState.Phase phase2 = jumping
                           ? FlightActionState.Phase.CLIMB
                           : (ascending ? FlightActionState.Phase.PRIME : FlightActionState.Phase.TRANSLATE);
                        FlightPlanner.Candidate candidate2 = new FlightPlanner.Candidate(
                           new FlightPlanner.Control(v6, candidateYaw, false, safeTicks2, candidateSpeed, descentPerTick, jumping, sneaking), phase2, predictionTicks2, mainScore
                        );
                        if (count > 0.01) {
                           if (candidate3 == null || mainScore > candidate3.score) {
                              candidate3 = candidate2;
                           }
                        } else if (!jumping && !sneaking) {
                           double recoveryScore = v6.horizontal() * 0.12
                              + Math.max(-2.0, count / predictionTicks2) * 0.1
                              - visitPenalty
                              - flightActionState.recoveryTurn(candidateYaw) * 0.002;
                           if (candidate == null || recoveryScore > candidate.score) {
                              candidate = new FlightPlanner.Candidate(candidate2.control, FlightActionState.Phase.RECOVER, predictionTicks2, recoveryScore);
                           }
                        }
                     }
                  }
               }
            }
         }

         if (candidate3 == null) {
            candidate3 = candidate;
         }

         if (candidate3 == null) {
            return stop(limits, flightActionState);
         }

         if (ascending && !flightActionState.escapeLeading() && !candidate3.control.jump && candidate3.phase == FlightActionState.Phase.RECOVER) {
            double oppositeYaw = baseYaw + 180.0;
            double roundedYaw = Math.rint(oppositeYaw / 90.0) * 90.0;
            double retreatYaw = Math.abs(wrap(roundedYaw - oppositeYaw)) <= 15.0 ? roundedYaw : oppositeYaw;

            for (double escapeOptionYaw : new double[]{
               retreatYaw,
               oppositeYaw,
               baseYaw - 135.0,
               baseYaw + 135.0,
               baseYaw - 90.0,
               baseYaw + 90.0
            }) {
               double testYaw = (float)escapeOptionYaw;
               FlightPlanner.V v2 = motion(testYaw, 0.5, 0.0, false);
               if (safeSteps(box, v2, 6, limits.padding, space) == 6) {
                  flightActionState.startRetreat(v4, testYaw);
                  return retreat(v4, box, limits, space, v3, flightActionState);
               }
            }

            return stop(limits, flightActionState);
         } else {
            flightActionState.accept(candidate3.phase, candidate3.ticks, candidate3.control.yaw);
            return candidate3.control;
         }
      } else {
         return stop(limits, flightActionState);
      }
   }

   private static FlightPlanner.Control retreat(
      FlightPlanner.V v3, FlightPlanner.Box box, FlightPlanner.Limits limits, FlightPlanner.Space space, FlightPlanner.V v, FlightActionState flightActionState
   ) {
      double horizontal2 = flightActionState.retreatGoal().sub(v3).horizontal();
      double speed = Math.min(Math.min(1.8, Math.max(0.0, limits.requestedSpeed)), horizontal2);
      if (speed < 0.01) {
         return stop(limits, flightActionState);
      } else {
         FlightPlanner.V v2 = ncpStep(
            flightActionState.escapeYaw(), speed, v, false, false, limits.climb, 0.0, limits.fallSpeed, limits.drag, limits.maxSpeed
         );
         if (finite(v2) && !(v2.horizontal() < 0.01) && safeSteps(box, v2, 1, limits.padding, space) == 1) {
            flightActionState.accept(FlightActionState.Phase.RETREAT, 1, flightActionState.escapeYaw());
            return new FlightPlanner.Control(v2, flightActionState.escapeYaw(), false, 1, speed, 0.0, false, false);
         } else {
            return stop(limits, flightActionState);
         }
      }
   }

   private static FlightPlanner.Prediction predict(
      FlightPlanner.Box box,
      FlightPlanner.V v3,
      double yaw,
      double speed,
      double down,
      boolean jump,
      boolean sneak,
      FlightPlanner.Limits limits,
      int ticks,
      FlightPlanner.Space space
   ) {
      FlightPlanner.V v = null;
      FlightPlanner.V v2 = new FlightPlanner.V(0.0, 0.0, 0.0);

      for (int index = 0; index < ticks; index++) {
         FlightPlanner.V v4 = ncpStep(yaw, speed, v3, jump, sneak, limits.climb, down, limits.fallSpeed, limits.drag, limits.maxSpeed);
         if (v == null) {
            v = v4;
         }

         if (!finite(v4) || !space.clear(box.swept(v4, limits.padding))) {
            return new FlightPlanner.Prediction(v, v2, index);
         }

         box = box.move(v4);
         v2 = v2.add(v4);
         v3 = v4;
      }

      return new FlightPlanner.Prediction(v, v2, ticks);
   }

   public static int safeNcpSteps(
      FlightPlanner.Box box, FlightPlanner.V v, FlightPlanner.Control control, FlightPlanner.Limits limits, int ticks, FlightPlanner.Space space
   ) {
      return predict(box, v, control.yaw, control.speed, control.down, control.jump, control.sneak, limits, ticks, space).safeTicks;
   }

   public static boolean matchesMotion(FlightPlanner.V v, FlightPlanner.V v2) {
      if (finite(v) && finite(v2)) {
         double dx = v.x - v2.x;
         double dy = v.y - v2.y;
         double dz = v.z - v2.z;
         return dx * dx + dy * dy + dz * dz <= 1e-12;
      } else {
         return false;
      }
   }

   public static double forwardSpeed(FlightPlanner.V v, double yaw) {
      double yawRadians = Math.toRadians(yaw);
      return -Math.sin(yawRadians) * v.x + Math.cos(yawRadians) * v.z;
   }

   private static int predictionTicks(int maxTicks, double horizontalSpeed, double speed, double yawError) {
      int speedTicks = (int)Math.ceil(Math.max(0.2, horizontalSpeed) / Math.max(0.01, speed));
      int turnTicks = yawError >= 60.0 ? 2 : (yawError >= 25.0 ? 4 : maxTicks);
      return Math.max(2, Math.min(maxTicks, Math.min(speedTicks, turnTicks)));
   }

   private static boolean finite(FlightPlanner.V v) {
      return Double.isFinite(v.x) && Double.isFinite(v.y) && Double.isFinite(v.z);
   }

   private static FlightPlanner.Control stop(FlightPlanner.Limits limits, FlightActionState flightActionState) {
      flightActionState.pause();
      return new FlightPlanner.Control(
         new FlightPlanner.V(0.0, 0.0, 0.0),
         limits.previousYaw,
         true,
         0,
         0.0,
         0.0,
         false,
         false
      );
   }

   public record Box(double x0, double y0, double z0, double x1, double y1, double z1) {
      public FlightPlanner.Box move(FlightPlanner.V v) {
         return new FlightPlanner.Box(this.x0 + v.x, this.y0 + v.y, this.z0 + v.z, this.x1 + v.x, this.y1 + v.y, this.z1 + v.z);
      }

      public FlightPlanner.Box swept(FlightPlanner.V v, double padding) {
         return new FlightPlanner.Box(
            this.x0 + Math.min(0.0, v.x) - padding,
            this.y0 + Math.min(0.0, v.y) - padding,
            this.z0 + Math.min(0.0, v.z) - padding,
            this.x1 + Math.max(0.0, v.x) + padding,
            this.y1 + Math.max(0.0, v.y) + padding,
            this.z1 + Math.max(0.0, v.z) + padding
         );
      }
   }

   private record Candidate(FlightPlanner.Control control, FlightActionState.Phase phase, int ticks, double score) {
   }

   public record Control(FlightPlanner.V motion, double yaw, boolean stopped, int safeTicks, double speed, double down, boolean jump, boolean sneak) {
   }

   public record Limits(
      double requestedSpeed,
      double climb,
      double descend,
      boolean drag,
      double padding,
      int lookahead,
      double previousYaw,
      double verticalSpeed,
      double horizontalSpeed,
      double fallSpeed,
      double maxSpeed
   ) {
      public Limits(
         double requestedSpeed,
         double climb,
         double descend,
         boolean drag,
         double padding,
         int lookahead,
         double previousYaw,
         double verticalSpeed,
         double horizontalSpeed
      ) {
         this(requestedSpeed, climb, descend, drag, padding, lookahead, previousYaw, verticalSpeed, horizontalSpeed, 0.0, Double.POSITIVE_INFINITY);
      }

      public Limits(double requestedSpeed, double climb, double descend, boolean drag, double padding, int lookahead, double previousYaw) {
         this(requestedSpeed, climb, descend, drag, padding, lookahead, previousYaw, 0.0, 0.0);
      }

      public Limits(
         double requestedSpeed,
         double climb,
         double descend,
         boolean drag,
         double padding,
         int lookahead,
         double previousYaw,
         double verticalSpeed
      ) {
         this(requestedSpeed, climb, descend, drag, padding, lookahead, previousYaw, verticalSpeed, 0.0);
      }
   }

   private record Prediction(FlightPlanner.V first, FlightPlanner.V displacement, int safeTicks) {
   }

   public interface Space {
      boolean clear(FlightPlanner.Box box);
   }

   public record V(double x, double y, double z) {
      public FlightPlanner.V add(FlightPlanner.V v) {
         return new FlightPlanner.V(this.x + v.x, this.y + v.y, this.z + v.z);
      }

      public FlightPlanner.V sub(FlightPlanner.V v) {
         return new FlightPlanner.V(this.x - v.x, this.y - v.y, this.z - v.z);
      }

      public double horizontal() {
         return Math.hypot(this.x, this.z);
      }

      public double length() {
         return Math.sqrt(this.x * this.x + this.y * this.y + this.z * this.z);
      }
   }
}
