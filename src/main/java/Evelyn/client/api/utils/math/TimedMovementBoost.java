package Evelyn.client.api.utils.math;

public final class TimedMovementBoost {
   private TimedMovementBoost() {
   }

   public static double factor(long nowMs, long startedAtMs, long endsAtMs, long rampUpMs, double peakMultiplier, boolean fade) {
      if (startedAtMs >= 0L && endsAtMs > startedAtMs && nowMs >= startedAtMs && nowMs < endsAtMs) {
         long duration = endsAtMs - startedAtMs;
         long rampDuration = Math.max(1L, Math.min(rampUpMs, duration));
         long elapsed = nowMs - startedAtMs;
         double peak = Math.max(1.0, peakMultiplier);
         if (elapsed < rampDuration) {
            double progress = (double)elapsed / rampDuration;
            return 1.0 + (peak - 1.0) * progress;
         } else if (fade && rampDuration < duration) {
            long decayDuration = duration - rampDuration;
            double remaining = (double)(endsAtMs - nowMs) / decayDuration;
            remaining = Math.max(0.0, Math.min(1.0, remaining));
            return 1.0 + (peak - 1.0) * remaining;
         } else {
            return peak;
         }
      } else {
         return 1.0;
      }
   }
}
