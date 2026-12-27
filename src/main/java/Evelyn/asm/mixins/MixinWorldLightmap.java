package Evelyn.asm.mixins;

import Evelyn.client.api.utils.render.WorldDrawing;
import Evelyn.client.api.utils.render.WorldLightmap;
import Evelyn.client.mod.modules.impl.render.Ambience;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderPass;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Lightmap.class)
public class MixinWorldLightmap {
   @Unique
   private GpuBufferSlice flowerWorldTint;

   @Inject(method = "render", at = @At("HEAD"))
   private void captureColor(LightmapRenderState state, CallbackInfo ci) {
      Ambience module = Ambience.INSTANCE;
      this.flowerWorldTint = state.needsUpdate && module != null && module.isOn() && module.worldColor.booleanValue
         ? WorldDrawing.float4Uniform("WorldTint", WorldLightmap.tint(module.worldColor.getValue().getRGB()))
         : null;
   }

   @ModifyArg(
      method = "render",
      at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderPass;setPipeline(Lcom/mojang/blaze3d/pipeline/RenderPipeline;)V"),
      index = 0
   )
   private RenderPipeline colorPipeline(RenderPipeline vanilla) {
      return this.flowerWorldTint == null ? vanilla : WorldLightmap.pipeline();
   }

   @Redirect(
      method = "render",
      at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderPass;setUniform(Ljava/lang/String;Lcom/mojang/blaze3d/buffers/GpuBuffer;)V")
   )
   private void bindTint(RenderPass pass, String name, GpuBuffer buffer) {
      pass.setUniform(name, buffer);
      if (this.flowerWorldTint != null) {
         pass.setUniform("WorldTint", this.flowerWorldTint);
      }
   }
}
