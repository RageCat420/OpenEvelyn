package Evelyn.client.api.utils.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.joml.Matrix3x2f;

public record NativeGuiPostState(
   int x0, int y0, int x1, int y1, Matrix3x2f pose, ScreenRectangle scissorArea, ScreenRectangle bounds, Supplier<RenderTarget> render, boolean preserveAlpha
) implements PictureInPictureRenderState {
   public float scale() {
      return 1.0F;
   }

   public static void submit(int x, int y, int width, int height, Matrix3x2f pose, Supplier<RenderTarget> render, boolean preserveAlpha) {
      GuiGraphicsExtractor context = GuiDrawing.current();
      ScreenRectangle scissor = context.scissorStack.peek();
      ScreenRectangle bounds = new ScreenRectangle(x, y, width, height).transformMaxBounds(pose);
      if (scissor != null) {
         bounds = bounds.intersection(scissor);
      }

      if (bounds != null && bounds.width() > 0 && bounds.height() > 0) {
         context.guiRenderState
            .addPicturesInPictureState(new NativeGuiPostState(x, y, x + width, y + height, new Matrix3x2f(pose), scissor, bounds, render, preserveAlpha));
      }
   }
}
