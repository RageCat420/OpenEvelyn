package Evelyn.client.optimizations;

import Evelyn.client.api.utils.render.NativePostProgram;
import com.mojang.blaze3d.pipeline.RenderTarget;
import java.io.IOException;
import java.util.Map;
import net.minecraft.resources.Identifier;

public final class MotionShaderProgram {
   private NativePostProgram program;

   public void init() {
      if (this.program == null) {
         try {
            this.program = new NativePostProgram(Identifier.fromNamespaceAndPath("flower", "shaders/motion"), "flower_frame_interpolation", false);
         } catch (IOException e) {
            throw new IllegalStateException("Cannot load frame interpolation", e);
         }
      }
   }

   public void render(RenderTarget current, RenderTarget previous, RenderTarget output) {
      this.init();
      this.program
         .draw(current, output, Map.of(), Map.of("CurrentSampler", current.getColorTextureView(), "PreviousSampler", previous.getColorTextureView()), Map.of());
   }

   public void endFrame() {
      if (this.program != null) {
         this.program.endFrame();
      }
   }

   public void destroy() {
      if (this.program != null) {
         this.program.close();
         this.program = null;
      }
   }
}
