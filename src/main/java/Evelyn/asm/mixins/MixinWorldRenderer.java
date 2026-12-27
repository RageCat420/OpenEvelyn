package Evelyn.asm.mixins;

import Evelyn.client.FlowerClient;
import Evelyn.client.mod.modules.impl.player.Freecam;
import Evelyn.client.mod.modules.impl.render.Ambience;
import Evelyn.client.mod.modules.impl.render.skybox.Skybox;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.framegraph.FrameGraphBuilder;
import com.mojang.blaze3d.framegraph.FramePass;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(LevelRenderer.class)
public abstract class MixinWorldRenderer {
   @WrapOperation(method = "addSkyPass", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/framegraph/FramePass;executes(Ljava/lang/Runnable;)V"))
   private void queueSky(FramePass pass, Runnable vanilla, Operation<Void> original, FrameGraphBuilder frame, CameraRenderState camera, GpuBufferSlice fog) {
      Matrix4f view = new Matrix4f(camera.viewRotationMatrix);
      Matrix4f projection = new Matrix4f(camera.projectionMatrix);
      float partialTick = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
      Runnable draw = () -> {
         if (Skybox.INSTANCE != null && Skybox.INSTANCE.isOn()) {
            RenderSystem.setShaderFog(fog);
            Skybox.INSTANCE.renderSky(view, projection, partialTick);
         } else {
            vanilla.run();
         }
      };
      original.call(new Object[]{pass, (Runnable)() -> {
         if (FlowerClient.SHADER != null && Ambience.INSTANCE != null && Ambience.INSTANCE.shouldRenderSkyShader()) {
            FlowerClient.SHADER.applySky(draw);
         } else {
            draw.run();
         }
      }});
   }

   @ModifyArg(
      method = "update",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/LevelRenderer;cullTerrain(Lnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/culling/Frustum;Z)V"
      ),
      index = 2
   )
   private boolean freecamTerrain(boolean spectator) {
      return spectator || Freecam.INSTANCE != null && Freecam.INSTANCE.isOn();
   }
}
