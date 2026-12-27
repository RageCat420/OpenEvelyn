package Evelyn.client.core.impl;

import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.api.utils.render.GuiBlurTarget;
import Evelyn.client.api.utils.render.GuiDrawing;
import Evelyn.client.api.utils.render.NativeGuiPostState;
import Evelyn.client.api.utils.render.NativePostEffect;
import com.mojang.blaze3d.pipeline.RenderTarget;
import java.util.Map;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;
import org.joml.Vector2f;

public class BlurManager implements Wrapper {
   public static final NativePostEffect BLUR = NativePostEffect.of("blurarea");

   public void applyBlur(float radius, float startX, float startY, float width, float height) {
      if (mc.getWindow() != null && !(radius <= 0.0F) && !(width <= 0.0F) && !(height <= 0.0F)) {
         Matrix3x2fStack pose = GuiDrawing.current().pose();
         Vector2f min = new Vector2f();
         Vector2f max = new Vector2f();
         pose.transformPosition(startX, startY, min);
         pose.transformPosition(startX + width, startY + height, max);
         int x0 = Math.max(0, (int)Math.floor(Math.min(min.x, max.x)));
         int y0 = Math.max(0, (int)Math.floor(Math.min(min.y, max.y)));
         int x1 = Math.min(mc.getWindow().getGuiScaledWidth(), (int)Math.ceil(Math.max(min.x, max.x)));
         int y1 = Math.min(mc.getWindow().getGuiScaledHeight(), (int)Math.ceil(Math.max(min.y, max.y)));
         if (x1 > x0 && y1 > y0) {
            float factor = mc.getWindow().getGuiScale() / 2.0F;
            Map<String, float[]> parameters = Map.of(
               "Radius",
               new float[]{radius},
               "BlurXY",
               new float[]{x0 * factor, mc.getWindow().getScreenHeight() / 2.0F - y1 * factor},
               "BlurCoord",
               new float[]{(x1 - x0) * factor, (y1 - y0) * factor},
               "DiagonalLine",
               new float[]{99999.0F, 99999.0F}
            );
            NativeGuiPostState.submit(x0, y0, x1 - x0, y1 - y0, new Matrix3x2f(), () -> this.render(parameters), false);
         }
      }
   }

   public void applyBlurTrapezoid(float radius, int width, int height, float lineTopX, float lineBottomX) {
      if (mc.getWindow() != null && !(radius <= 0.0F)) {
         float factor = mc.getWindow().getGuiScale() / 2.0F;
         Map<String, float[]> parameters = Map.of(
            "Radius",
            new float[]{radius},
            "BlurXY",
            new float[]{0.0F, 0.0F},
            "BlurCoord",
            new float[]{width * factor, height * factor},
            "DiagonalLine",
            new float[]{lineTopX * factor, lineBottomX * factor}
         );
         NativeGuiPostState.submit(0, 0, width, height, new Matrix3x2f(), () -> this.render(parameters), false);
      }
   }

   private RenderTarget render(Map<String, float[]> parameters) {
      return GuiBlurTarget.render(BLUR, parameters);
   }
}
