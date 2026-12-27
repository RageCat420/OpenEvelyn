package Evelyn.client.api.utils.math;

public final class LagPauseCounter {
   private Object world;
   private int corrections;
   private long pausedUntil;

   public synchronized void useWorld(Object currentWorld) {
      if (this.world != currentWorld) {
         this.reset();
         this.world = currentWorld;
      }
   }

   public synchronized boolean record(int threshold, long pauseMs, long nowMs) {
      if (this.isPaused(nowMs)) {
         return false;
      }

      if (++this.corrections < Math.max(1, threshold)) {
         return false;
      }

      this.corrections = 0;
      this.pausedUntil = nowMs + Math.max(0L, pauseMs);
      return true;
   }

   public synchronized boolean isPaused(long nowMs) {
      if (this.pausedUntil != 0L && nowMs >= this.pausedUntil) {
         this.pausedUntil = 0L;
      }

      return this.pausedUntil != 0L;
   }

   public synchronized void reset() {
      this.corrections = 0;
      this.pausedUntil = 0L;
      this.world = null;
   }
}
