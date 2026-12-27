package Evelyn.client.api.utils.math;

import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

public final class OwnedRotationAction {
   private OwnedRotationAction.Request pending;
   private long lastExecutionTick = Long.MIN_VALUE;

   public boolean submit(Supplier<OwnedRotationAction.Angles> angles, BooleanSupplier valid, Runnable action) {
      return this.submit(angles, valid, () -> true, action);
   }

   public boolean submit(Supplier<OwnedRotationAction.Angles> angles, BooleanSupplier valid, BooleanSupplier ready, Runnable action) {
      if (this.pending != null) {
         return false;
      }

      this.pending = new OwnedRotationAction.Request(
         Objects.requireNonNull(angles), Objects.requireNonNull(valid), Objects.requireNonNull(ready), Objects.requireNonNull(action)
      );
      return true;
   }

   public boolean hasPending() {
      if (this.pending != null && !this.pending.valid.getAsBoolean()) {
         this.pending = null;
      }

      return this.pending != null;
   }

   public boolean isReady() {
      return this.hasPending() && this.pending.ready.getAsBoolean();
   }

   public OwnedRotationAction.Angles getAngles() {
      if (!this.hasPending()) {
         return null;
      }

      OwnedRotationAction.Angles angle = this.pending.angles.get();
      if (angle != null && Float.isFinite(angle.yaw) && Float.isFinite(angle.pitch)) {
         return angle;
      }

      this.cancel();
      return null;
   }

   public OwnedRotationAction.Angles getMovementBaseline(float lastSentYaw, float lastSentPitch) {
      return this.isReady() && this.getAngles() != null && Float.isFinite(lastSentYaw) && Float.isFinite(lastSentPitch)
         ? new OwnedRotationAction.Angles(lastSentYaw, lastSentPitch)
         : null;
   }

   public boolean execute(long tick, float serverYaw, float serverPitch, boolean requireAlignment) {
      return this.execute(tick, serverYaw, serverPitch, requireAlignment, true);
   }

   public boolean execute(long tick, float serverYaw, float serverPitch, boolean requireAlignment, boolean prerequisiteReady) {
      if (this.lastExecutionTick != tick && this.hasPending()) {
         OwnedRotationAction.Angles angle = this.getAngles();
         if (angle != null && prerequisiteReady && this.pending.ready.getAsBoolean() && (!requireAlignment || aligned(angle, serverYaw, serverPitch))) {
            OwnedRotationAction.Request request = this.pending;
            this.pending = null;
            this.lastExecutionTick = tick;
            request.action.run();
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean aligned(OwnedRotationAction.Angles desired, float yaw, float pitch) {
      if (Float.isFinite(yaw) && Float.isFinite(pitch)) {
         float dy = (desired.yaw - yaw) % 360.0F;
         if (dy >= 180.0F) {
            dy -= 360.0F;
         }

         if (dy < -180.0F) {
            dy += 360.0F;
         }

         float dp = desired.pitch - pitch;
         return dy * dy + dp * dp <= 4.0F;
      } else {
         return false;
      }
   }

   public static float placementPriority(float baseline, float miningPriority) {
      if (!Float.isFinite(miningPriority)) {
         return baseline;
      }

      float candidate = Math.nextUp(Math.nextUp(miningPriority));
      return Float.isFinite(candidate) && candidate != 3.4028235e+38F ? Math.max(baseline, candidate) : baseline;
   }

   public void cancel() {
      this.pending = null;
   }

   public void reset() {
      this.cancel();
      this.lastExecutionTick = Long.MIN_VALUE;
   }

   public record Angles(float yaw, float pitch) {
   }

   private record Request(Supplier<OwnedRotationAction.Angles> angles, BooleanSupplier valid, BooleanSupplier ready, Runnable action) {
   }
}
