package Evelyn.client.api.utils.math;

public final class PlacementConfirmation {
   private long sentAt;
   private long timeout;

   public void submitted(long now, int latencyMs) {
      this.sentAt = now;
      this.timeout = Math.min(1500L, Math.max(250L, 2L * Math.max(0, latencyMs) + 100L));
   }

   public boolean failed(long now, boolean serverRejected) {
      return serverRejected || now - this.sentAt >= this.timeout;
   }
}
