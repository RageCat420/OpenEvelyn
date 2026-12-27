package Evelyn.visual.event;

public abstract class CancellableEvent extends Event {
   private boolean cancelled;

   public void cancel() {
      this.cancelled = true;
   }

   public void setCancelled(boolean cancel2) {
      this.cancelled = cancel2;
   }

   public boolean isCancelled() {
      return this.cancelled;
   }
}
