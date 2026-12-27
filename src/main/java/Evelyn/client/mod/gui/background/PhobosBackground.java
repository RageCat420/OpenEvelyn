package Evelyn.client.mod.gui.background;

import Evelyn.client.api.utils.render.NativeGuiPostState;
import Evelyn.client.api.utils.render.NativeSurfaceProgram;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Matrix3x2f;

public final class PhobosBackground {
   private static final PhobosBackground INSTANCE = new PhobosBackground();
   private final NativeSurfaceProgram menu = new NativeSurfaceProgram("flower:shaders/core/phobos_menu", "flower_phobos_menu");
   private final NativeSurfaceProgram loading = new NativeSurfaceProgram("flower:shaders/core/phobos_loading", "flower_phobos_loading");
   private final NativeSurfaceProgram button = new NativeSurfaceProgram("flower:shaders/core/phobos_menu_button", "flower_phobos_menu_button");
   private float phobosOffset;
   private boolean failed;

   private PhobosBackground() {
   }

   public static PhobosBackground getInstance() {
      return INSTANCE;
   }

   public static void registerShaders() {
      getInstance();
   }

   public boolean isFailed() {
      return this.failed;
   }

   public void renderMenu(GuiGraphicsExtractor context) {
      this.submit(
         context,
         this.menu,
         0,
         0,
         context.guiWidth(),
         context.guiHeight(),
         1.0F,
         1.0F,
         1.0F,
         1.0F,
         0.0F
      );
   }

   public void renderLoading(GuiGraphicsExtractor context, float alpha) {
      float rounded = Math.round(Math.max(0.0F, Math.min(1.0F, alpha)) * 100.0F)
         / 100.0F;
      this.submit(
         context,
         this.loading,
         0,
         0,
         context.guiWidth(),
         context.guiHeight(),
         0.5F,
         0.5F,
         0.5F,
         rounded,
         0.0F
      );
   }

   public void renderButton(GuiGraphicsExtractor context, int x, int y, int width, int height, float alpha) {
      if (width > 0 && height > 0) {
         this.submit(
            context,
            this.button,
            x,
            y,
            width,
            height,
            1.0F,
            1.0F,
            1.0F,
            Math.max(0.0F, Math.min(1.0F, alpha)),
            10.0F
         );
      }
   }

   private void submit(
      GuiGraphicsExtractor context,
      NativeSurfaceProgram program,
      int x,
      int y,
      int width,
      int height,
      float red,
      float green,
      float blue,
      float alpha,
      float offset
   ) {
      Map<String, float[]> parameters = Map.of("time", new float[]{this.phobosOffset + offset}, "color", new float[]{red, green, blue, alpha});
      NativeGuiPostState.submit(x, y, width, height, new Matrix3x2f(context.pose()), () -> {
         try {
            return program.draw(parameters);
         } catch (RuntimeException e) {
            if (!this.failed) {
               this.failed = true;
               System.err.println("[FlowerClient] Failed to render Phobos shader");
               e.printStackTrace();
            }

            throw e;
         }
      }, false);
   }

   public void advanceTick() {
      this.phobosOffset = this.phobosOffset + 0.01F;
   }
}
