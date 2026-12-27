package Evelyn.visual.event;

public abstract class CancellableEvent extends Event {
   private boolean cancelled;

   public void cancel() {
      this.cancelled = true;
   }

   public void setCancelled(boolean var1) {
      this.cancelled = var1;
   }

   public boolean isCancelled() {
      return this.cancelled;
   }
}
