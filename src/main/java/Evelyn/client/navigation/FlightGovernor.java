package Evelyn.client.navigation;

public final class FlightGovernor {
   private double scale = 1.0;
   private int corrections;
   private long lastCorrection;

   public void reset() {
      this.scale = 1.0;
      this.corrections = 0;
      this.lastCorrection = 0L;
   }

   public double limit(double var1) {
      return var1 * this.scale;
   }

   public boolean correction(long var1) {
      if (this.lastCorrection == 0L || var1 - this.lastCorrection > 10000000000L) {
         this.corrections = 0;
      }

      this.lastCorrection = var1;
      this.corrections++;
      this.scale = Math.max(0.125, this.scale * 0.5);
      return this.corrections >= 3;
   }
}
