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
         boolean var6 = ShaderModule.INSTANCE != null && ShaderModule.INSTANCE.isCapturing();
         if (!var6 && Chams.INSTANCE != null && Chams.INSTANCE.shouldCancelVanillaCrystal()) {
            callbackInfo.cancel();
         }
      }
   }

   @Redirect(
      method = "submit(Lnet/minecraft/client/renderer/entity/state/EndCrystalRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
      at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V")
   )
   private void crystalScale(PoseStack poseStack, float var2, float var3, float var4) {
      if (CrystalChams.INSTANCE != null && CrystalChams.INSTANCE.applies(this.flower$current)) {
         float var6 = CrystalChams.INSTANCE.scale.getValueFloat();
         poseStack.scale(var2 * var6, var3 * var6, var4 * var6);
      } else {
         float var5 = 1.0F;
         if (CrystalModel.INSTANCE != null && CrystalModel.INSTANCE.isOn()) {
            var5 *= CrystalModel.INSTANCE.scale.getValueFloat();
         }

         if (Chams.INSTANCE != null && Chams.INSTANCE.isOn() && Chams.INSTANCE.crystal.getValue()) {
            var5 *= Chams.INSTANCE.crystalScale.getValueFloat();
         }

         poseStack.scale(var2 * var5, var3 * var5, var4 * var5);
      }
   }

   @Redirect(
      method = "submit(Lnet/minecraft/client/renderer/entity/state/EndCrystalRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EndCrystalRenderer;getY(F)F")
   )
   private float beamHeight(float var1) {
      if (CrystalChams.INSTANCE != null && CrystalChams.INSTANCE.applies(this.flower$current)) {
         return CrystalChams.INSTANCE.bobY(var1);
      } else {
         return CrystalModel.INSTANCE != null && CrystalModel.INSTANCE.isOn() ? CrystalModel.INSTANCE.getYOffset(var1) : EndCrystalRenderer.getY(var1);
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
      SubmitNodeCollector submitNodeCollector, Model<S> model2, S var3, PoseStack poseStack, Identifier id, int var6, int var7, int var8, CrumblingOverlay crumblingOverlay
   ) {
      CrystalChams crystalChams = CrystalChams.INSTANCE;
      if (crystalChams != null && crystalChams.applies(var3)) {
         int var11 = Math.clamp(crystalChams.modelAlpha.getValueInt(), 0, 255);
         RenderType renderType2 = var11 < 255 ? RenderTypes.entityTranslucent(id) : model2.renderType(id);
         submitNodeCollector.submitModel(model2, var3, poseStack, renderType2, var6, var7, var11 << 24 | 16777215, null, var8, crumblingOverlay);
      } else {
         submitNodeCollector.submitModel(model2, var3, poseStack, id, var6, var7, var8, crumblingOverlay);
      }
   }
}
