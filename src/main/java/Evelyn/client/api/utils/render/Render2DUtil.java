package Evelyn.client.api.utils.render;

import java.awt.Color;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Matrix3x2fc;

public final class Render2DUtil {
   private Render2DUtil() {
   }

   public static void rect(Matrix3x2fc p, float x0, float y0, float x1, float y1, int c) {
      rectFilled(p, x0, y0, x1, y1, c);
   }

   public static void rectFilled(Matrix3x2fc p, float x0, float y0, float x1, float y1, int c) {
      if (c >>> 24 > 2) {
         GuiDrawing.submit(p, new float[]{x0, y0, x1, y0, x1, y1, x0, y1}, c);
      }
   }

   public static void drawRect(Matrix3x2fc p, float x, float y, float w, float h, int c) {
      rectFilled(p, x, y, x + w, y + h, c);
   }

   public static void drawRect(Matrix3x2fc p, float x, float y, float w, float h, Color c) {
      drawRect(p, x, y, w, h, c.getRGB());
   }

   public static void drawRect(GuiGraphicsExtractor g, float x, float y, float w, float h, Color c) {
      drawRect(g.pose(), x, y, w, h, c);
   }

   public static void horizontalGradient(Matrix3x2fc p, float x0, float y0, float x1, float y1, Color c0, Color c1) {
      horizontalGradient(p, x0, y0, x1, y1, c0.getRGB(), c1.getRGB());
   }

   public static void horizontalGradient(Matrix3x2fc p, float x0, float y0, float x1, float y1, int c0, int c1) {
      fourCornerGradient(p, x0, y0, x1, y1, c0, c1, c1, c0);
   }

   public static void verticalGradient(Matrix3x2fc p, float x0, float y0, float x1, float y1, Color c0, Color c1) {
      verticalGradient(p, x0, y0, x1, y1, c0.getRGB(), c1.getRGB());
   }

   public static void verticalGradient(Matrix3x2fc p, float x0, float y0, float x1, float y1, int c0, int c1) {
      fourCornerGradient(p, x0, y0, x1, y1, c0, c0, c1, c1);
   }

   public static void fourCornerGradient(Matrix3x2fc p, float x0, float y0, float x1, float y1, int tl, int tr, int br, int bl) {
      GuiDrawing.submit(p, new float[]{x0, y0, x1, y0, x1, y1, x0, y1}, new int[]{tl, tr, br, bl});
   }

   public static void drawLine(Matrix3x2fc p, float x0, float y0, float x1, float y1, int c) {
      drawLine(p, x0, y0, x1, y1, c, 1.0F);
   }

   public static void drawLine(Matrix3x2fc p, float x0, float y0, float x1, float y1, int c, float width) {
      GuiDrawing.submit(p, GuiGeometry.line(x0, y0, x1, y1, width), c);
   }

   public static void drawRectWithOutline(Matrix3x2fc p, float x, float y, float w, float h, Color fill, Color line) {
      drawRect(p, x, y, w, h, fill);
      GuiDrawing.submit(p, GuiGeometry.stroke(new float[]{x, y, x + w, y, x + w, y + h, x, y + h}, 1.0F, true), line.getRGB());
   }

   public static void arrow(Matrix3x2fc p, float x, float y, Color c) {
      drawRectWithOutline(
         p,
         x - 1.0F,
         y - 1.0F,
         2.0F,
         2.0F,
         c,
         Color.BLACK
      );
   }

   public static void drawCircle(Matrix3x2fc p, float cx, float cy, float r, Color c, int segments) {
      if (!(r <= 0.0F)) {
         GuiDrawing.submit(p, GuiGeometry.fan(GuiGeometry.circle(cx, cy, r, segments), cx, cy), c.getRGB());
      }
   }

   public static void drawCircleStroke(Matrix3x2fc p, float cx, float cy, float r, Color c, int segments) {
      if (!(r <= 0.0F)) {
         GuiDrawing.submit(p, GuiGeometry.stroke(GuiGeometry.circle(cx, cy, r, segments), 1.0F, true), c.getRGB());
      }
   }

   public static void drawPill(Matrix3x2fc p, float x, float y, float w, float h, Color c) {
      drawRoundedRect(p, x, y, w, h, h / 2.0F, c);
   }

   public static void drawRoundedRect(Matrix3x2fc p, float x, float y, float w, float h, float r, Color c) {
      if (!(w <= 0.0F) && !(h <= 0.0F) && c.getAlpha() > 2) {
         if (r <= 0.0F) {
            drawRect(p, x, y, w, h, c);
         } else {
            r = Math.min(r, Math.min(w, h) / 2.0F);
            int segments = Math.clamp((int)Math.ceil(r * 1.5), 4, 32);
            GuiDrawing.submit(
               p,
               GuiGeometry.fan(
                  GuiGeometry.roundedRectangle(x, y, w, h, r, segments), x + w / 2.0F, y + h / 2.0F
               ),
               c.getRGB()
            );
         }
      }
   }

   public static void drawRoundedStroke(Matrix3x2fc p, float x, float y, float w, float h, float r, Color c, int segments) {
      GuiDrawing.submit(p, GuiGeometry.stroke(GuiGeometry.roundedRectangle(x, y, w, h, r, segments), 1.0F, true), c.getRGB());
   }

   public static void drawRainbowRoundedStroke(Matrix3x2fc p, float x, float y, float w, float h, float r, int segments, float speed, int alpha) {
      float[] vertices = GuiGeometry.stroke(GuiGeometry.roundedRectangle(x, y, w, h, r, segments), 1.0F, true);
      int[] colors = new int[vertices.length / 2];
      float phase = (float)(System.currentTimeMillis() % 100000L) / 1000.0F * speed;

      for (int i = 0; i < colors.length; i++) {
         colors[i] = Math.clamp(alpha, 0, 255) << 24
            | Color.HSBtoRGB((float)i / colors.length + phase, 1.0F, 1.0F) & 16777215;
      }

      GuiDrawing.submit(p, vertices, colors);
   }

   public static void drawGlow(Matrix3x2fc p, float x, float y, float w, float h, int c) {
      float cx = x + w / 2.0F;
      float cy = y + h / 2.0F;
      float[] perimeter = new float[]{x, cy, x, y, cx, y, x + w, y, x + w, cy, x + w, y + h, cx, y + h, x, y + h};
      float[] vertices = GuiGeometry.fan(perimeter, cx, cy);
      int[] colors = new int[vertices.length / 2];
      int edge = c & 16777215 | Math.min(20, c >>> 24) << 24;

      for (int i = 0; i < colors.length; i++) {
         colors[i] = i % 4 == 0 ? c : edge;
      }

      GuiDrawing.submit(p, vertices, colors);
   }

   public static void drawDropShadow(Matrix3x2fc p, float x, float y, float w, float h, float r) {
   }

   public static boolean isHovered(double mx, double my, double x, double y, double w, double h) {
      return mx >= x && mx <= x + w && my >= y && my <= y + h;
   }
}
