package Evelyn.client.api.utils.math;

public final class TargetSwitchBuffer {
   private long invalidSince = -1L;

   public boolean shouldSwitch(boolean valid, long delayMs, long nowMs) {
      if (valid) {
         this.reset();
         return false;
      }

      if (this.invalidSince == -1L) {
         this.invalidSince = nowMs;
      }

      return nowMs - this.invalidSince >= Math.max(0L, delayMs);
   }

   public void reset() {
      this.invalidSince = -1L;
   }
}
