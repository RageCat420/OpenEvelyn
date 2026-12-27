package Evelyn.client.mod.modules.impl.movement;

final class ElytraFlightRamp {
   static final int LAUNCH_TICKS = 10;
   private int ticks;
   private double launchSpeed;

   void reset() {
      this.ticks = 0;
      this.launchSpeed = 0.0;
   }

   boolean started() {
      return this.ticks != 0;
   }

   void advance(double actualHorizontalSpeed, double requestedSpeed) {
      if (this.ticks == 0) {
         this.launchSpeed = Math.min(Math.max(0.0, actualHorizontalSpeed), Math.max(0.0, requestedSpeed));
      }

      if (this.ticks < 10) {
         this.ticks++;
      }
   }

   double progress() {
      return Math.max(
         0.0,
         Math.min(
            1.0,
            (this.ticks - 1.0) / 9.0
         )
      );
   }

   double horizontalLimit(double requestedSpeed) {
      double requested = Math.max(0.0, requestedSpeed);
      double baseline = Math.min(this.launchSpeed, requested);
      return baseline + (requested - baseline) * this.progress();
   }

   double climbLimit(double requestedClimb) {
      return Math.max(0.0, requestedClimb) * this.progress();
   }

   static double initialSpeed(double configuredInitialSpeed, double targetSpeed) {
      return Math.min(Math.max(0.0, configuredInitialSpeed), Math.max(0.0, targetSpeed));
   }

   static double accelerate(double current, double target, double perSecond, long elapsedMs) {
      return accelerateMillis(current, target, perSecond / 1000.0, elapsedMs);
   }

   static double accelerateMillis(double current, double target, double perMillisecond, double elapsedMs) {
      double elapsed = Math.max(0.0, Math.min(50.0, elapsedMs));
      return Math.min(
         Math.max(0.0, target),
         Math.max(0.0, current) + Math.max(0.0, perMillisecond) * elapsed
      );
   }
}
