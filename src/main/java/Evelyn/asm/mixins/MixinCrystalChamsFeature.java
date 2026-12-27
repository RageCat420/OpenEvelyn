package Evelyn.asm.mixins;

import Evelyn.client.api.utils.render.CrystalChamsRendering;
import Evelyn.client.mod.modules.impl.render.CrystalChams;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.object.crystal.EndCrystalModel;
import net.minecraft.client.renderer.OutlineBufferSource;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.SubmitNodeStorage.ModelSubmit;
import net.minecraft.client.renderer.entity.state.EndCrystalRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelFeatureRenderer.class)
public abstract class MixinCrystalChamsFeature {
   @Shadow
   @Final
   private PoseStack poseStack;

   @Inject(method = "renderModel", at = @At("TAIL"))
   private <S> void flower$crystalLayers(
      ModelSubmit<S> modelSubmit, RenderType renderType, VertexConsumer vertexConsumer, OutlineBufferSource outlineBufferSource, BufferSource bufferSource, CallbackInfo callbackInfo
   ) {
      CrystalChams crystalChams = CrystalChams.INSTANCE;
      if (crystalChams != null && crystalChams.applies(modelSubmit.state()) && modelSubmit.model() instanceof EndCrystalModel endCrystalModel) {
         this.poseStack.pushPose();

         try {
            this.poseStack.last().set(modelSubmit.pose());
            this.poseStack
               .last()
               .pose()
               .mulLocal(Minecraft.getInstance().gameRenderer.getGameRenderState().levelRenderState.cameraRenderState.viewRotationMatrix);
            CrystalChamsRendering.draw(endCrystalModel, (EndCrystalRenderState)modelSubmit.state(), this.poseStack, crystalChams);
         } finally {
            this.poseStack.popPose();
         }
      }
   }
}
