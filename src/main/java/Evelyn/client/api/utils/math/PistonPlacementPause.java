package Evelyn.client.api.utils.math;

public final class PistonPlacementPause {
   private volatile boolean pending;
   private volatile boolean running;

   public void queue() {
      this.pending = true;
   }

   public void begin() {
      this.running = true;
      this.pending = false;
   }

   public void end() {
      this.running = false;
   }

   public void cancelPending() {
      this.pending = false;
   }

   public void reset() {
      this.pending = false;
      this.running = false;
   }

   public boolean shouldPause(boolean enabled, boolean requestValid) {
      if (!enabled) {
         this.cancelPending();
         return false;
      }

      if (this.pending && !requestValid) {
         this.cancelPending();
      }

      return this.pending || this.running;
   }
}
