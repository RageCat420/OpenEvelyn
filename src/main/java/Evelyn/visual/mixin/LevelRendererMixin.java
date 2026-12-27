package Evelyn.visual.mixin;

import Evelyn.visual.event.EventBus;
import Evelyn.visual.event.events.Render3DEvent;
import Evelyn.visual.module.MenuThemes;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Matrix4fc;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public class LevelRendererMixin {
   @Inject(method = "renderLevel", at = @At("RETURN"))
   private void setsuna$onPostRenderLevel(
      GraphicsResourceAllocator graphicsResourceAllocator,
      DeltaTracker deltaTracker,
      boolean renderBlockOutline,
      CameraRenderState cameraRenderState,
      Matrix4fc matrix4fc,
      GpuBufferSlice gpuBufferSlice,
      Vector4f vector4f,
      boolean renderSky,
      ChunkSectionsToRender chunkSectionsToRender,
      CallbackInfo callbackInfo
   ) {
      if (MenuThemes.isSetsuna()) {
         PoseStack poseStack = new PoseStack();
         poseStack.mulPose(matrix4fc);
         EventBus.INSTANCE.post(new Render3DEvent(poseStack));
      }
   }
}
