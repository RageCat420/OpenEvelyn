package Evelyn.client.api.utils.render;

import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;

public final class LivingAppearance {
   private LivingAppearance() {
   }

   public static void rotations(
      LivingEntityRenderState state, float partialTick, float previousBody, float body, float previousHead, float head, float previousPitch, float pitch
   ) {
      state.bodyRot = Mth.rotLerp(partialTick, previousBody, body);
      state.yRot = Mth.wrapDegrees(Mth.rotLerp(partialTick, previousHead, head) - state.bodyRot);
      state.xRot = Mth.lerp(partialTick, previousPitch, pitch);
      if (state.isUpsideDown) {
         state.xRot = state.xRot * -1.0F;
         state.yRot = state.yRot * -1.0F;
      }
   }

   public static void pose(HumanoidRenderState state, boolean alreadySneaking, boolean sneak, boolean sit, boolean swim) {
      if (!alreadySneaking) {
         if (sneak) {
            state.isCrouching = true;
         }

         if (sit) {
            state.isPassenger = true;
         }

         if (swim) {
            state.swimAmount = 1.0F;
         }
      }
   }

   public static float collisionOpacity(double squaredDistance) {
      return Mth.clamp(
         (float)(squaredDistance / 3.0) + 0.2F,
         0.0F,
         1.0F
      );
   }

   public static int opacity(int color, float opacity) {
      return color & 16777215 | (int)((color >>> 24) * Mth.clamp(opacity, 0.0F, 1.0F)) << 24;
   }
}
