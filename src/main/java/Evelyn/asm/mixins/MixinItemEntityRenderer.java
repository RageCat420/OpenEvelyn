package Evelyn.asm.mixins;

import Evelyn.client.mod.modules.impl.render.NoRender;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntityRenderer.class)
public abstract class MixinItemEntityRenderer extends EntityRenderer<ItemEntity, ItemEntityRenderState> {
   @Shadow
   @Final
   private RandomSource random;

   protected MixinItemEntityRenderer(Context context) {
      super(context);
   }

   @Inject(
      method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
      at = @At("HEAD"),
      cancellable = true
   )
   private void billboardItems(ItemEntityRenderState state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera, CallbackInfo ci) {
      NoRender module = NoRender.INSTANCE;
      if (module != null && module.isOn() && module.fastItem.getValue()) {
         if (!state.item.isEmpty()) {
            pose.pushPose();

            try {
               AABB bounds = state.item.getModelBoundingBox();
               float bob = Mth.sin(state.ageInTicks / 10.0F + state.bobOffset) * 0.1F + 0.1F;
               pose.translate(0.0F, bob - (float)bounds.minY + 0.0625F, 0.0F);
               pose.mulPose(camera.orientation);
               ItemEntityRenderer.submitMultipleFromCount(pose, nodes, state.lightCoords, state, this.random, bounds);
            } finally {
               pose.popPose();
            }

            super.submit(state, pose, nodes, camera);
         }

         ci.cancel();
      }
   }
}
