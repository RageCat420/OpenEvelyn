package Evelyn.asm.mixins;

import Evelyn.client.api.utils.render.OverlayDepth;
import Evelyn.client.api.utils.render.PresentationRenderType;
import Evelyn.client.api.utils.render.RenderTint;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.joml.Vector4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(RenderType.class)
public abstract class MixinRenderTypeOverlayDepth {
   @ModifyArg(
      method = "draw",
      at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderPass;setPipeline(Lcom/mojang/blaze3d/pipeline/RenderPipeline;)V"),
      index = 0
   )
   private RenderPipeline flower$equipmentDepth(RenderPipeline pipeline) {
      return OverlayDepth.apply(pipeline);
   }

   @ModifyArg(
      method = "draw",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/DynamicUniforms;writeTransform(Lorg/joml/Matrix4fc;Lorg/joml/Vector4fc;Lorg/joml/Vector3fc;Lorg/joml/Matrix4fc;)Lcom/mojang/blaze3d/buffers/GpuBufferSlice;"
      ),
      index = 1
   )
   private Vector4fc queuedColor(Vector4fc original) {
      return (Object)this instanceof PresentationRenderType presentation && presentation.color != -1 ? RenderTint.multiply(original, presentation.color) : original;
   }
}
