package Evelyn.asm.mixins.iris;

import Evelyn.client.api.utils.render.IrisOpacityPrograms;
import Evelyn.client.api.utils.render.OverlayDepth;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.IrisPipelines", remap = false)
public abstract class IrisPipelinesMixin {
   @Inject(method = "getPipeline", at = @At("HEAD"), cancellable = true, remap = false, order = 900)
   private static void flower$translucentModels(@Coerce Object world, RenderPipeline pipeline, CallbackInfoReturnable<Object> cir) {
      if (OverlayDepth.translucentOverride(pipeline)) {
         Object selected = IrisOpacityPrograms.select(world);
         if (selected != null) {
            cir.setReturnValue(selected);
         }
      }
   }

   @ModifyVariable(method = "getPipeline", at = @At("HEAD"), argsOnly = true, remap = false)
   private static RenderPipeline flower$nativeShaderSource(RenderPipeline pipeline) {
      return OverlayDepth.originalPipeline(pipeline);
   }
}
