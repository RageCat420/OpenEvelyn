package Evelyn.client.api.utils.math;

public final class EffectRefreshPolicy {
   private EffectRefreshPolicy() {
   }

   public static boolean expiresSoon(boolean enabled, boolean infinite, int remainingTicks, double advanceSeconds) {
      return enabled
         && !infinite
         && remainingTicks <= Math.ceil(Math.max(0.0, advanceSeconds) * 20.0);
   }
}
