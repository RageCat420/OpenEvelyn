package Evelyn.client.api.utils.render;

import Evelyn.api.core.impl.FontManager;
import Evelyn.api.gui.fonts.FontRenderer;
import Evelyn.client.api.utils.Wrapper;
import java.awt.Color;
import net.minecraft.client.Camera;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3x2fStack;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public class TextUtil implements Wrapper {
   public static final Matrix4f lastProjMat = new Matrix4f();
   public static final Matrix4f lastModMat = new Matrix4f();
   public static final Matrix4f lastWorldSpaceMatrix = new Matrix4f();

   public static float getWidth(String s) {
      return FontManager.getWidth(s);
   }

   public static float getHeight() {
      return FontManager.getFontHeight();
   }

   public static void drawString(GuiGraphicsExtractor drawContext, String text, double x, double y, int color) {
      drawString(drawContext, text, x, y, color, true);
   }

   public static void drawString(GuiGraphicsExtractor drawContext, String text, double x, double y, int color, boolean shadow) {
      if (FontManager.isCustom()) {
         FontRenderer font = FontManager.get();
         if (font != null) {
            if (shadow) {
               font.drawStringWithShadow(drawContext.pose(), text, x, y, color);
            } else {
               font.drawString(drawContext.pose(), text, x, y, color);
            }
         } else {
            drawContext.text(mc.font, text, (int)x, (int)y, color, shadow);
         }
      } else {
         drawContext.text(mc.font, text, (int)x, (int)y, color, shadow);
      }
   }

   public static void drawString(GuiGraphicsExtractor drawContext, String text, double x, double y, int color, boolean customFont, boolean shadow) {
      drawString(drawContext, text, x, y, color, shadow);
   }

   public static void drawStringWithScale(GuiGraphicsExtractor drawContext, String text, float x, float y, int color, float scale) {
      Matrix3x2fStack matrixStack = drawContext.pose();
      if (scale != 1.0F) {
         matrixStack.pushMatrix();
         matrixStack.scale(scale, scale);
         if (scale > 1.0F) {
            matrixStack.translate(-x / scale, -y / scale);
         } else {
            matrixStack.translate(x / scale / 2.0F, y / scale / 2.0F);
         }
      }

      drawString(drawContext, text, x, y, color);
      if (scale != 1.0F) {
         matrixStack.popMatrix();
      }
   }

   public static void drawStringScale(GuiGraphicsExtractor drawContext, String text, float x, float y, int color, float scale, boolean shadow) {
      Matrix3x2fStack matrixStack = drawContext.pose();
      if (scale != 1.0F) {
         matrixStack.pushMatrix();
         matrixStack.scale(scale, scale);
         if (scale > 1.0F) {
            matrixStack.translate(-x / scale, -y / scale);
         } else {
            matrixStack.translate(x / scale / 2.0F, y / scale / 2.0F);
         }
      }

      drawContext.text(mc.font, text, (int)x, (int)y, color, shadow);
      if (scale != 1.0F) {
         matrixStack.popMatrix();
      }
   }

   public static void drawStringScaleFixed(GuiGraphicsExtractor drawContext, String text, float x, float y, int color, float scale, boolean shadow) {
      Matrix3x2fStack matrixStack = drawContext.pose();
      matrixStack.pushMatrix();
      matrixStack.scale(scale, scale);
      float scaledX = x / scale;
      float scaledY = y / scale;
      if (FontManager.isCustom()) {
         FontRenderer font = FontManager.get();
         if (font != null) {
            font.drawString(matrixStack, text, scaledX, scaledY, color, shadow);
         } else {
            drawContext.text(mc.font, text, (int)scaledX, (int)scaledY, color, shadow);
         }
      } else {
         drawContext.text(mc.font, text, (int)scaledX, (int)scaledY, color, shadow);
      }

      matrixStack.popMatrix();
   }

   public static void drawCenteredString(GuiGraphicsExtractor drawContext, String text, double x, double y, int color, boolean shadow) {
      float width = FontManager.getWidth(text);
      drawString(drawContext, text, x - width / 2.0, y, color, shadow);
   }

   public static void drawStringPulse(
      GuiGraphicsExtractor drawContext, String text, double x, double y, Color startColor, Color endColor, double speed, int counter, boolean shadow
   ) {
      char[] stringToCharArray = text.toCharArray();
      int index = 0;
      boolean colorCode = false;
      String prefix = null;

      for (char c : stringToCharArray) {
         if (c == 167) {
            colorCode = true;
         } else if (colorCode) {
            if (c == 'r') {
               prefix = null;
            } else {
               prefix = "§" + c;
            }

            colorCode = false;
         } else {
            index++;
            if (prefix != null) {
               drawString(drawContext, prefix + c, x, y, startColor.getRGB(), shadow);
            } else {
               drawString(drawContext, String.valueOf(c), x, y, ColorUtil.pulseColor(startColor, endColor, index, counter, speed).getRGB(), shadow);
            }

            x += FontManager.getWidth(String.valueOf(c));
         }
      }
   }

   public static void drawStringPulse(
      GuiGraphicsExtractor drawContext,
      String text,
      double x,
      double y,
      Color startColor,
      Color endColor,
      double speed,
      int counter,
      boolean customFont,
      boolean shadow
   ) {
      drawStringPulse(drawContext, text, x, y, startColor, endColor, speed, counter, shadow);
   }

   public static void drawStringWithFont(GuiGraphicsExtractor drawContext, FontRenderer font, String text, double x, double y, int color, boolean shadow) {
      if (font == null) {
         drawString(drawContext, text, x, y, color, shadow);
      } else {
         if (shadow) {
            font.drawStringWithShadow(drawContext.pose(), text, x, y, color);
         } else {
            font.drawString(drawContext.pose(), text, x, y, color);
         }
      }
   }

   public static Vec3 worldSpaceToScreenSpace(Vec3 pos) {
      Camera camera = mc.gameRenderer.getMainCamera();
      if (!camera.isInitialized()) {
         return new Vec3(0.0, 0.0, -1.0);
      } else {
         double deltaX = pos.x - camera.position().x;
         double deltaY = pos.y - camera.position().y;
         double deltaZ = pos.z - camera.position().z;
         Vector4f clip = new Vector4f((float)deltaX, (float)deltaY, (float)deltaZ, 1.0F)
            .mul(camera.getViewRotationProjectionMatrix(new Matrix4f()));
         if (Float.isFinite(clip.x)
            && Float.isFinite(clip.y)
            && Float.isFinite(clip.z)
            && Float.isFinite(clip.w)
            && !(clip.w <= 1e-06F)) {
            double inverseW = 1.0 / clip.w;
            return new Vec3(
               (clip.x * inverseW + 1.0)
                  * 0.5
                  * mc.getWindow().getGuiScaledWidth(),
               (1.0 - clip.y * inverseW)
                  * 0.5
                  * mc.getWindow().getGuiScaledHeight(),
               (clip.z * inverseW + 1.0) * 0.5
            );
         } else {
            return new Vec3(0.0, 0.0, -1.0);
         }
      }
   }
}
