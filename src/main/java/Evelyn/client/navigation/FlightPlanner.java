package Evelyn.client.navigation;

public final class FlightPlanner {
   public static double wrap(double var0) {
      return Math.IEEEremainder(var0, 360.0);
   }

   public static double heading(FlightPlanner.V v) {
      return Math.toDegrees(Math.atan2(-v.x, v.z));
   }

   public static double feetY(int var0, double var1) {
      return var0
         + Math.min(
            0.9,
            Math.max(0.1, var1 + 0.01)
         );
   }

   public static FlightPlanner.V motion(double var0, double var2, double var4, boolean var6) {
      double var7 = Math.toRadians(var0);
      return new FlightPlanner.V(
         -Math.sin(var7) * var2 * (var6 ? 0.9800000190734863 : 1.0),
         var4 * (var6 ? 0.9900000095367432 : 1.0),
         Math.cos(var7) * var2 * (var6 ? 0.9900000095367432 : 1.0)
      );
   }

   public static FlightPlanner.V ncpStep(
      double var0, double var2, FlightPlanner.V v, boolean var5, boolean var6, double var7, double var9, double var11, boolean var13
   ) {
      return ncpStep(var0, var2, v, var5, var6, var7, var9, var11, var13, Double.POSITIVE_INFINITY);
   }

   public static FlightPlanner.V ncpStep(
      double var0, double var2, FlightPlanner.V v, boolean var5, boolean var6, double var7, double var9, double var11, boolean var13, double var14
   ) {
      double var16 = Math.toRadians(var0);
      double var18 = -Math.sin(var16);
      double var20 = Math.cos(var16);
      double var22 = Math.sqrt(var18 * var18 + var20 * var20);
      double var24 = v.x;
      double var26 = v.y < -0.05 ? 0.0 : v.y;
      double var28 = v.z;
      double var30 = Math.sqrt(var24 * var24 + var28 * var28);
      if (var6) {
         var26 = -var9;
      } else if (!var5) {
         var26 = -3e-11 * var11;
      }

      if (var5 && var30 > var7 / 10.0) {
         double var32 = var30 * 0.01325;
         var26 += var32 * 3.2;
         var24 -= var18 / var22 * var32;
         var28 -= var20 / var22 * var32;
      } else if (var5) {
         var24 = var18 * var2;
         var28 = var20 * var2;
      }

      var24 += (var18 / var22 * var30 - var24) * 0.1;
      var28 += (var20 / var22 * var30 - var28) * 0.1;
      if (!var5) {
         var24 = var18 * var2;
         var28 = var20 * var2;
      }

      if (var13) {
         var24 *= 0.9800000190734863;
         var26 *= 0.9900000095367432;
         var28 *= 0.9900000095367432;
      }

      double var36 = Math.sqrt(var24 * var24 + var28 * var28);
      if (var36 > var14) {
         var24 = var24 * var14 / var36;
         var28 = var28 * var14 / var36;
      }

      return new FlightPlanner.V(var24, var26, var28);
   }

   public static int safeSteps(FlightPlanner.Box box, FlightPlanner.V v, int var2, double var3, FlightPlanner.Space space) {
      if (finite(v) && Double.isFinite(var3) && !(var3 < 0.0)) {
         for (int index = 0; index < var2; index++) {
            if (!space.clear(box.swept(v, var3))) {
               return index;
            }

            box = box.move(v);
         }

         return var2;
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
         double var8 = v7.horizontal();
         double var10 = var8 > 0.15 ? heading(v7) : limits.previousYaw;
         double var12 = Math.max(0.0, limits.climb) / 10.0;
         boolean var14 = v7.y > 0.01;
         double var15 = Math.min(1.8, Math.max(0.0, limits.requestedSpeed));
         if (var15 < 0.01) {
            return stop(limits, flightActionState);
         }

         if (flightActionState.climbingLead()) {
            var10 = flightActionState.leadYaw(limits.previousYaw);
         }

         if (flightActionState.escapeLeading()) {
            var10 = flightActionState.escapeYaw();
         }

         double var17 = var14 ? var12 + 0.05 : 0.12;
         double var19 = flightActionState.climbingLead()
            ? Math.min(var15, Math.max(var17, v7.y * 1.5))
            : Math.min(var15, Math.max(var17, var8 * 0.6));
         int var21 = Math.max(2, Math.min(20, limits.lookahead));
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

         for (double var29 : array) {
            double var31 = (float)(var10 + var29);
            boolean var33 = forwardSpeed(v3, var31) > var12 + 1e-06;
            boolean var34 = var14 && var33 && v3.horizontal() <= Math.min(var15, limits.maxSpeed) + 1e-07;

            for (double var38 : array2) {
               double var40 = var19 * var38;
               double var42 = Math.abs(wrap(var31 - limits.previousYaw));
               int var44 = predictionTicks(flightActionState.escapeLeading() ? Math.min(4, var21) : var21, var8, var40, var42);
               int var45 = var34 && var38 == 1.0
                  ? 2
                  : (v7.y < -0.01 ? 2 : 1);

               for (int index = 0; index < var45; index++) {
                  boolean var47 = var34 && index == 1;
                  boolean var48 = v7.y < -0.01 && index == 1;
                  double var49 = var48
                     ? Math.min(limits.descend, Math.max(0.01, -v7.y / 3.0))
                     : 0.0;
                  FlightPlanner.Prediction prediction = predict(box, v3, var31, var40, var49, var47, var48, limits, var44, space);
                  FlightPlanner.V v6 = prediction.first;
                  if (finite(v6)
                     && !(v6.horizontal() < 0.01)
                     && !(v6.horizontal() > var15 + 1e-07)
                     && (!var47 || !(v6.y <= 0.0) && !(v6.horizontal() <= var12 + 1e-06))
                     && (!var14 || var33 || !(v6.horizontal() <= var12 + 1e-06))) {
                     int var53 = prediction.safeTicks;
                     if (var53 >= var44) {
                        FlightPlanner.V v = v4.add(prediction.displacement);
                        double count = v7.length() - v5.sub(v).length();
                        if (flightActionState.climbingLead() || flightActionState.escapeLeading()) {
                           count = var47
                              ? Math.min(v7.y, prediction.displacement.y)
                              : (!var34 ? 0.02 * var44 : 0.0);
                        }

                        double var57 = flightActionState.visitedPenalty(v4.add(v6));
                        double var59 = count / var44
                           + v6.horizontal() * 0.06
                           - var42 * 0.0015
                           - var57
                           - Math.abs(v6.y) * 0.03;
                        FlightActionState.Phase phase2 = var47
                           ? FlightActionState.Phase.CLIMB
                           : (var14 ? FlightActionState.Phase.PRIME : FlightActionState.Phase.TRANSLATE);
                        FlightPlanner.Candidate candidate2 = new FlightPlanner.Candidate(
                           new FlightPlanner.Control(v6, var31, false, var53, var40, var49, var47, var48), phase2, var44, var59
                        );
                        if (count > 0.01) {
                           if (candidate3 == null || var59 > candidate3.score) {
                              candidate3 = candidate2;
                           }
                        } else if (!var47 && !var48) {
                           double var63 = v6.horizontal() * 0.12
                              + Math.max(-2.0, count / var44) * 0.1
                              - var57
                              - flightActionState.recoveryTurn(var31) * 0.002;
                           if (candidate == null || var63 > candidate.score) {
                              candidate = new FlightPlanner.Candidate(candidate2.control, FlightActionState.Phase.RECOVER, var44, var63);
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

         if (var14 && !flightActionState.escapeLeading() && !candidate3.control.jump && candidate3.phase == FlightActionState.Phase.RECOVER) {
            double var65 = var10 + 180.0;
            double var66 = Math.rint(var65 / 90.0) * 90.0;
            double var30 = Math.abs(wrap(var66 - var65)) <= 15.0 ? var66 : var65;

            for (double var69 : new double[]{
               var30,
               var65,
               var10 - 135.0,
               var10 + 135.0,
               var10 - 90.0,
               var10 + 90.0
            }) {
               double var70 = (float)var69;
               FlightPlanner.V v2 = motion(var70, 0.5, 0.0, false);
               if (safeSteps(box, v2, 6, limits.padding, space) == 6) {
                  flightActionState.startRetreat(v4, var70);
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
      double var6 = flightActionState.retreatGoal().sub(v3).horizontal();
      double var8 = Math.min(Math.min(1.8, Math.max(0.0, limits.requestedSpeed)), var6);
      if (var8 < 0.01) {
         return stop(limits, flightActionState);
      } else {
         FlightPlanner.V v2 = ncpStep(
            flightActionState.escapeYaw(), var8, v, false, false, limits.climb, 0.0, limits.fallSpeed, limits.drag, limits.maxSpeed
         );
         if (finite(v2) && !(v2.horizontal() < 0.01) && safeSteps(box, v2, 1, limits.padding, space) == 1) {
            flightActionState.accept(FlightActionState.Phase.RETREAT, 1, flightActionState.escapeYaw());
            return new FlightPlanner.Control(v2, flightActionState.escapeYaw(), false, 1, var8, 0.0, false, false);
         } else {
            return stop(limits, flightActionState);
         }
      }
   }

   private static FlightPlanner.Prediction predict(
      FlightPlanner.Box box,
      FlightPlanner.V v3,
      double var2,
      double var4,
      double var6,
      boolean var8,
      boolean var9,
      FlightPlanner.Limits limits,
      int var11,
      FlightPlanner.Space space
   ) {
      FlightPlanner.V v = null;
      FlightPlanner.V v2 = new FlightPlanner.V(0.0, 0.0, 0.0);

      for (int index = 0; index < var11; index++) {
         FlightPlanner.V v4 = ncpStep(var2, var4, v3, var8, var9, limits.climb, var6, limits.fallSpeed, limits.drag, limits.maxSpeed);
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

      return new FlightPlanner.Prediction(v, v2, var11);
   }

   public static int safeNcpSteps(
      FlightPlanner.Box box, FlightPlanner.V v, FlightPlanner.Control control, FlightPlanner.Limits limits, int var4, FlightPlanner.Space space
   ) {
      return predict(box, v, control.yaw, control.speed, control.down, control.jump, control.sneak, limits, var4, space).safeTicks;
   }

   public static boolean matchesMotion(FlightPlanner.V v, FlightPlanner.V v2) {
      if (finite(v) && finite(v2)) {
         double var2 = v.x - v2.x;
         double var4 = v.y - v2.y;
         double var6 = v.z - v2.z;
         return var2 * var2 + var4 * var4 + var6 * var6 <= 1e-12;
      } else {
         return false;
      }
   }

   public static double forwardSpeed(FlightPlanner.V v, double var1) {
      double var3 = Math.toRadians(var1);
      return -Math.sin(var3) * v.x + Math.cos(var3) * v.z;
   }

   private static int predictionTicks(int var0, double var1, double var3, double var5) {
      int var7 = (int)Math.ceil(Math.max(0.2, var1) / Math.max(0.01, var3));
      int var8 = var5 >= 60.0 ? 2 : (var5 >= 25.0 ? 4 : var0);
      return Math.max(2, Math.min(var0, Math.min(var7, var8)));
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

      public FlightPlanner.Box swept(FlightPlanner.V v, double var2) {
         return new FlightPlanner.Box(
            this.x0 + Math.min(0.0, v.x) - var2,
            this.y0 + Math.min(0.0, v.y) - var2,
            this.z0 + Math.min(0.0, v.z) - var2,
            this.x1 + Math.max(0.0, v.x) + var2,
            this.y1 + Math.max(0.0, v.y) + var2,
            this.z1 + Math.max(0.0, v.z) + var2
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
      public Limits(double var1, double var3, double var5, boolean var7, double var8, int var10, double var11, double var13, double var15) {
         this(var1, var3, var5, var7, var8, var10, var11, var13, var15, 0.0, Double.POSITIVE_INFINITY);
      }

      public Limits(double var1, double var3, double var5, boolean var7, double var8, int var10, double var11) {
         this(var1, var3, var5, var7, var8, var10, var11, 0.0, 0.0);
      }

      public Limits(double var1, double var3, double var5, boolean var7, double var8, int var10, double var11, double var13) {
         this(var1, var3, var5, var7, var8, var10, var11, var13, 0.0);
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
