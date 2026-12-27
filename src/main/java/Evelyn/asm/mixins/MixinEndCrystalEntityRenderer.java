package Evelyn.asm.mixins;

import Evelyn.client.mod.modules.impl.render.Chams;
import Evelyn.client.mod.modules.impl.render.CrystalChams;
import Evelyn.client.mod.modules.impl.render.ShaderModule;
import Evelyn.client.mod.modules.impl.render.CrystalModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EndCrystalRenderer;
import net.minecraft.client.renderer.entity.state.EndCrystalRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EndCrystalRenderer.class)
public abstract class MixinEndCrystalEntityRenderer {
   @Unique
   private EndCrystalRenderState flower$current;

   @Inject(
      method = "submit(Lnet/minecraft/client/renderer/entity/state/EndCrystalRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
      at = @At("HEAD"),
      cancellable = true
   )
   private void cancelVanilla(EndCrystalRenderState endCrystalRenderState, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState cameraRenderState, CallbackInfo callbackInfo) {
      this.flower$current = endCrystalRenderState;
      if (CrystalChams.INSTANCE == null || !CrystalChams.INSTANCE.applies(endCrystalRenderState)) {
         boolean capturing = ShaderModule.INSTANCE != null && ShaderModule.INSTANCE.isCapturing();
         if (!capturing && Chams.INSTANCE != null && Chams.INSTANCE.shouldCancelVanillaCrystal()) {
            callbackInfo.cancel();
         }
      }
   }

   @Redirect(
      method = "submit(Lnet/minecraft/client/renderer/entity/state/EndCrystalRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
      at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V")
   )
   private void crystalScale(PoseStack poseStack, float xScale, float yScale, float zScale) {
      if (CrystalChams.INSTANCE != null && CrystalChams.INSTANCE.applies(this.flower$current)) {
         float scale2 = CrystalChams.INSTANCE.scale.getValueFloat();
         poseStack.scale(xScale * scale2, yScale * scale2, zScale * scale2);
      } else {
         float totalScale = 1.0F;
         if (CrystalModel.INSTANCE != null && CrystalModel.INSTANCE.isOn()) {
            totalScale *= CrystalModel.INSTANCE.scale.getValueFloat();
         }

         if (Chams.INSTANCE != null && Chams.INSTANCE.isOn() && Chams.INSTANCE.crystal.getValue()) {
            totalScale *= Chams.INSTANCE.crystalScale.getValueFloat();
         }

         poseStack.scale(xScale * totalScale, yScale * totalScale, zScale * totalScale);
      }
   }

   @Redirect(
      method = "submit(Lnet/minecraft/client/renderer/entity/state/EndCrystalRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EndCrystalRenderer;getY(F)F")
   )
   private float beamHeight(float ticks) {
      if (CrystalChams.INSTANCE != null && CrystalChams.INSTANCE.applies(this.flower$current)) {
         return CrystalChams.INSTANCE.bobY(ticks);
      } else {
         return CrystalModel.INSTANCE != null && CrystalModel.INSTANCE.isOn() ? CrystalModel.INSTANCE.getYOffset(ticks) : EndCrystalRenderer.getY(ticks);
      }
   }

   @Redirect(
      method = "submit(Lnet/minecraft/client/renderer/entity/state/EndCrystalRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/resources/Identifier;IIILnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V"
      )
   )
   private <S> void flower$modelAlpha(
      SubmitNodeCollector submitNodeCollector, Model<S> model2, S state, PoseStack poseStack, Identifier id, int lightCoords, int overlayCoords, int outlineColor, CrumblingOverlay crumblingOverlay
   ) {
      CrystalChams crystalChams = CrystalChams.INSTANCE;
      if (crystalChams != null && crystalChams.applies(state)) {
         int modelAlpha2 = Math.clamp(crystalChams.modelAlpha.getValueInt(), 0, 255);
         RenderType renderType2 = modelAlpha2 < 255 ? RenderTypes.entityTranslucent(id) : model2.renderType(id);
         submitNodeCollector.submitModel(model2, state, poseStack, renderType2, lightCoords, overlayCoords, modelAlpha2 << 24 | 16777215, null, outlineColor, crumblingOverlay);
      } else {
         submitNodeCollector.submitModel(model2, state, poseStack, id, lightCoords, overlayCoords, outlineColor, crumblingOverlay);
      }
   }
}
