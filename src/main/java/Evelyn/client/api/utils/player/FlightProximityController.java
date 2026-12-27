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

   public void updateFlight(boolean var1, long var2) {
      if (!var1) {
         this.reset();
      } else if (!this.flying) {
         this.reset();
         this.flying = true;
         this.takeoff = var2;
      }
   }

   public boolean shouldScan(long var1) {
      return this.flying && var1 - this.takeoff >= 5000000000L;
   }

   public double limit(double var1, double var3, double var5, boolean var7, long var8, double var10, double var12) {
      double var14 = this.timed
         ? Math.max(
            0.0,
            Math.min(0.25, (var8 - this.lastUpdate) / 1e+09)
         )
         : 0.05;
      this.timed = true;
      this.lastUpdate = var8;
      if (!this.shouldScan(var8)) {
         return var1;
      }

      double var16 = Math.max(0.01, var5);
      if (var7) {
         if (!this.braking) {
            this.cap = Math.min(var1, Math.max(var16, var3));
            this.brakeStart = this.cap;
         }

         this.braking = true;
         this.recovering = false;
         this.cap = Math.max(
            var16,
            this.cap - Math.max(0.0, this.brakeStart - var16) * var14 / Math.max(0.05, var10)
         );
      } else {
         if (!this.braking && !this.recovering) {
            return var1;
         }

         this.braking = false;
         this.recovering = true;
         this.cap = this.cap + Math.max(0.0, var1 - var16) * var14 / Math.max(0.1, var12);
         if (this.cap >= var1) {
            this.recovering = false;
         }
      }

      return Math.min(var1, this.cap);
   }

   public static double followVertical(double var0, double var2) {
      return followVertical(var0, var2, 0.05);
   }

   public static double followVertical(double var0, double var2, double var4) {
      double var6 = Math.abs(var0) - Math.max(0.0, var4);
      return var6 <= 0.0
         ? 0.0
         : Math.copySign(Math.min(var6, Math.max(0.0, var2)), var0);
   }
}
