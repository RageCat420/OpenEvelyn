package Evelyn.client.optimizations;

import Evelyn.client.api.utils.render.NativeCompositor;
import Evelyn.client.mod.modules.impl.render.FrameInterp;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import org.lwjgl.glfw.GLFW;

public final class FrameInterpolation {
   private static TextureTarget previous;
   private static TextureTarget intermediate;
   private static ClientLevel previousLevel;
   private static RenderTarget previousTarget;
   private static final MotionShaderProgram shader = new MotionShaderProgram();

   public static void interp() {
      Minecraft client = Minecraft.getInstance();
      if (FrameInterp.INSTANCE != null && FrameInterp.INSTANCE.isOn() && client.level != null && client.player != null && client.screen == null && client.getOverlay() == null) {
         RenderTarget renderTarget = client.getMainRenderTarget();
         if (renderTarget == null || renderTarget.width < 1 || renderTarget.height < 1) {
            cleanup();
         } else if (previous != null
            && intermediate != null
            && previousLevel == client.level
            && previousTarget == renderTarget
            && previous.width == renderTarget.width
            && previous.height == renderTarget.height) {
            shader.render(renderTarget, previous, intermediate);
            intermediate.blitToScreen();
            GLFW.glfwSwapBuffers(client.getWindow().handle());
            renderTarget.blitToScreen();
            NativeCompositor.copy(renderTarget, previous);
            shader.endFrame();
         } else {
            cleanup();
            previous = new TextureTarget("FlowerClient previous frame", renderTarget.width, renderTarget.height, false);
            intermediate = new TextureTarget("FlowerClient intermediate frame", renderTarget.width, renderTarget.height, false);
            NativeCompositor.copy(renderTarget, previous);
            previousLevel = client.level;
            previousTarget = renderTarget;
         }
      } else {
         cleanup();
      }
   }

   public static void cleanup() {
      previousLevel = null;
      previousTarget = null;
      if (previous != null) {
         previous.destroyBuffers();
         previous = null;
      }

      if (intermediate != null) {
         intermediate.destroyBuffers();
         intermediate = null;
      }

      shader.destroy();
   }
}
