package Evelyn.client.api.utils.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.Minecraft;

public final class RenderTargetScope implements AutoCloseable {
   private final GpuTextureView previousColor;
   private final GpuTextureView previousDepth;
   private boolean closed;

   public RenderTargetScope(RenderTarget target) {
      RenderSystem.assertOnRenderThread();
      this.previousColor = RenderSystem.outputColorTextureOverride;
      this.previousDepth = RenderSystem.outputDepthTextureOverride;
      RenderSystem.outputColorTextureOverride = target.getColorTextureView();
      RenderSystem.outputDepthTextureOverride = target.getDepthTextureView();
   }

   public static GpuTextureView color() {
      return RenderSystem.outputColorTextureOverride != null
         ? RenderSystem.outputColorTextureOverride
         : Minecraft.getInstance().getMainRenderTarget().getColorTextureView();
   }

   public static GpuTextureView depth() {
      return RenderSystem.outputColorTextureOverride != null
         ? RenderSystem.outputDepthTextureOverride
         : Minecraft.getInstance().getMainRenderTarget().getDepthTextureView();
   }

   @Override
   public void close() {
      if (!this.closed) {
         this.closed = true;
         RenderSystem.outputColorTextureOverride = this.previousColor;
         RenderSystem.outputDepthTextureOverride = this.previousDepth;
      }
   }
}
