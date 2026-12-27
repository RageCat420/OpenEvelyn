package Evelyn.client.api.utils.math;

public final class ActionRotationState {
   private boolean pending;
   private float yaw;
   private float pitch;

   public void capture(float yaw, float pitch) {
      if (!this.pending) {
         this.yaw = yaw;
         this.pitch = pitch;
         this.pending = true;
      }
   }

   public boolean isPending() {
      return this.pending;
   }

   public float getYaw() {
      return this.yaw;
   }

   public float getPitch() {
      return this.pitch;
   }

   public void reset() {
      this.pending = false;
   }
}
