package Evelyn.client.api.utils.player;

public final class FlightProximityController {
   private static final long TAKEOFF_GRACE_NANOS = 5000000000L;
   private boolean flying;
   private boolean timed;
   private boolean braking;
   private boolean recovering;
   private long takeoff;
   private long lastUpdate;
   private double cap;
   private double brakeStart;

   public void reset() {
      this.flying = false;
      this.clearLimit();
   }

   public void clearLimit() {
      this.timed = this.braking = this.recovering = false;
      this.cap = this.brakeStart = 0.0;
   }

   public void updateFlight(boolean isFlying, long now) {
      if (!isFlying) {
         this.reset();
      } else if (!this.flying) {
         this.reset();
         this.flying = true;
         this.takeoff = now;
      }
   }

   public boolean shouldScan(long now) {
      return this.flying && now - this.takeoff >= 5000000000L;
   }

   public double limit(double targetLimit, double brakeLimit, double minLimit, boolean isBraking, long now, double brakeDuration, double recoverDuration) {
      double timed2 = this.timed
         ? Math.max(
            0.0,
            Math.min(0.25, (now - this.lastUpdate) / 1e+09)
         )
         : 0.05;
      this.timed = true;
      this.lastUpdate = now;
      if (!this.shouldScan(now)) {
         return targetLimit;
      }

      double floor = Math.max(0.01, minLimit);
      if (isBraking) {
         if (!this.braking) {
            this.cap = Math.min(targetLimit, Math.max(floor, brakeLimit));
            this.brakeStart = this.cap;
         }

         this.braking = true;
         this.recovering = false;
         this.cap = Math.max(
            floor,
            this.cap - Math.max(0.0, this.brakeStart - floor) * timed2 / Math.max(0.05, brakeDuration)
         );
      } else {
         if (!this.braking && !this.recovering) {
            return targetLimit;
         }

         this.braking = false;
         this.recovering = true;
         this.cap = this.cap + Math.max(0.0, targetLimit - floor) * timed2 / Math.max(0.1, recoverDuration);
         if (this.cap >= targetLimit) {
            this.recovering = false;
         }
      }

      return Math.min(targetLimit, this.cap);
   }

   public static double followVertical(double delta, double maxStep) {
      return followVertical(delta, maxStep, 0.05);
   }

   public static double followVertical(double delta, double maxStep, double deadzone) {
      double magnitude = Math.abs(delta) - Math.max(0.0, deadzone);
      return magnitude <= 0.0
         ? 0.0
         : Math.copySign(Math.min(magnitude, Math.max(0.0, maxStep)), delta);
   }
}
