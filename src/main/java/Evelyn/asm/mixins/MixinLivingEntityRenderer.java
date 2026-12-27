package Evelyn.asm.mixins;

import Evelyn.client.api.utils.render.EntityRenderMetadata;
import Evelyn.client.api.utils.render.LivingAppearance;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public abstract class MixinLivingEntityRenderer {
   @Shadow
   public abstract Identifier getTextureLocation(LivingEntityRenderState livingEntityRenderState);

   @Inject(method = "setupRotations", at = @At("TAIL"))
   private void proneRotation(LivingEntityRenderState state, PoseStack matrices, float bodyRotation, float scale, CallbackInfo ci) {
      if (((EntityRenderMetadata)state).flowerProne()) {
         matrices.mulPose(Axis.XP.rotationDegrees(-90.0F));
         matrices.translate(0.0F, -0.3F, 0.0F);
      }
   }

   @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
   private void translucentNearbyPlayer(
      LivingEntityRenderState state, boolean visible, boolean transparent, boolean glowing, CallbackInfoReturnable<RenderType> cir
   ) {
      if (visible && ((EntityRenderMetadata)state).flowerOpacity() < 1.0F) {
         cir.setReturnValue(RenderTypes.entityTranslucent(this.getTextureLocation(state)));
      }
   }

   @Inject(method = "getModelTint", at = @At("RETURN"), cancellable = true)
   private void nearbyPlayerOpacity(LivingEntityRenderState state, CallbackInfoReturnable<Integer> cir) {
      float opacity = ((EntityRenderMetadata)state).flowerOpacity();
      if (opacity < 1.0F) {
         cir.setReturnValue(LivingAppearance.opacity((Integer)cir.getReturnValue(), opacity));
      }
   }
}
