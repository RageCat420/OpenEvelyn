package Evelyn.client.mod.gui;

import Evelyn.client.api.utils.render.GuiDrawing;
import Evelyn.client.api.utils.render.GuiGeometry;
import java.util.Arrays;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

final class FlowerTitleAnimation {
   static final float DURATION = 4.95F;
   private static final Identifier WORDMARK = Identifier.fromNamespaceAndPath("flower", "textures/gui/title/evelyn-wordmark.png");
   private static final float WORDMARK_ASPECT = 0.15859449F;
   private static final float[][] BRANCHES = makeBranches();
   private static boolean played;
   private long started;
   private boolean finished;

   FlowerTitleAnimation() {
      this.finished = played;
   }

   float seconds() {
      if (this.finished) {
         return 4.95F;
      }

      if (this.started == 0L) {
         this.started = System.nanoTime();
      }

      float time = (float)(System.nanoTime() - this.started) / 1e+09F;
      if (time >= 4.95F) {
         this.skip();
      }

      return Math.min(time, 4.95F);
   }

   boolean isFinished() {
      return this.finished;
   }

   void skip() {
      this.finished = true;
      played = true;
   }

   static float fraction(float time, float start, float end) {
      return Math.clamp((time - start) / (end - start), 0.0F, 1.0F);
   }

   static float smooth(float progress) {
      return progress * progress * progress * (progress * (progress * 6.0F - 15.0F) + 10.0F);
   }

   void draw(GuiGraphicsExtractor g, float time, int width, int height, float unit, float offsetY) {
      float dock = smooth(fraction(time, 3.65F, 4.6F));
      float centerX = width / 2.0F;
      float centerY = height / 2.0F - 12.0F * unit;
      float headerY = offsetY + 188.0F * unit;
      float textY = centerY + (headerY - centerY) * dock;
      float textWidth = (330.0F - 55.0F * dock) * unit;
      float write = smooth(fraction(time, 1.5F, 3.1F));
      float visibleWidth = textWidth * write;
      float left = centerX - visibleWidth / 2.0F;
      int textColor = mix(-5638662, -921089, dock);
      if (write > 0.0F) {
         g.enableScissor(
            (int)Math.floor(left - 2.0F * unit),
            (int)Math.floor(textY - 45.0F * unit),
            (int)Math.ceil(left + visibleWidth + 2.0F * unit),
            (int)Math.ceil(textY + 45.0F * unit)
         );
         float textHeight = textWidth * 0.15859449F;
         texture(
            g,
            WORDMARK,
            left - unit,
            textY - textHeight / 2.0F - unit,
            textWidth + 2.0F * unit,
            textHeight + 2.0F * unit,
            0.0F,
            0.0F,
            1.0F,
            1.0F,
            alpha(-9507853, 0.17F * (1.0F - dock))
         );
         texture(
            g,
            WORDMARK,
            left,
            textY - textHeight / 2.0F,
            textWidth,
            textHeight,
            0.0F,
            0.0F,
            1.0F,
            1.0F,
            textColor
         );
         g.disableScissor();
      }

      if (time < 3.15F) {
         float dissolve = smooth(fraction(time, 2.75F, 3.15F));
         float radius = (39.0F - 22.0F * dissolve) * unit;
         float trace = smooth(fraction(time, 0.0F, 0.85F));
         float rotation = 0.75F * smooth(fraction(time, 0.5F, 1.55F))
            + 0.2F * write;
         snowflake(
            g, centerX + visibleWidth / 2.0F, centerY, radius, rotation, trace, 1.0F - dissolve, unit
         );
      }

      if (dock > 0.0F) {
         snowflake(
            g,
            centerX,
            offsetY + 112.0F * unit,
            43.0F * unit,
            0.08F,
            1.0F,
            dock,
            unit
         );
      }
   }

   private static float[][] makeBranches() {
      float[][] result = new float[30][6];
      int index = 0;

      for (int spoke = 0; spoke < 6; spoke++) {
         double angle = spoke * 3.141592653589793 / 3.0
            - 1.5707963267948966;
         float x = (float)Math.cos(angle);
         float y = (float)Math.sin(angle);
         result[index++] = new float[]{0.0F, 0.0F, x, y, 0.0F, 0.6F};

         for (int branch = 0; branch < 2; branch++) {
            float at = branch == 0 ? 0.43F : 0.72F;

            for (int side : new int[]{-1, 1}) {
               float endX = x * (at + 0.2F) - y * side * 0.19F;
               float endY = y * (at + 0.2F) + x * side * 0.19F;
               result[index++] = new float[]{
                  x * at,
                  y * at,
                  endX,
                  endY,
                  0.25F + branch * 0.22F,
                  0.78F + branch * 0.22F
               };
            }
         }
      }

      return result;
   }

   private static void snowflake(GuiGraphicsExtractor g, float x, float y, float radius, float rotation, float trace, float opacity, float unit) {
      if (!(radius <= 0.0F) && !(opacity <= 0.0F)) {
         g.pose().pushMatrix();

         try {
            g.pose().translate(x, y);
            g.pose().rotate(rotation);

            for (int pass = 0; pass < 3; pass++) {
               float stroke = (pass == 0 ? 5.0F : (pass == 1 ? 2.5F : 0.95F))
                  * unit;
               float strength = pass == 0
                  ? 0.07F
                  : (pass == 1 ? 0.18F : 0.95F);
               float[] mesh = new float[BRANCHES.length * 8];
               int count = 0;

               for (float[] branch : BRANCHES) {
                  float p = fraction(trace, branch[4], branch[5]);
                  if (!(p <= 0.0F)) {
                     float[] line = GuiGeometry.line(
                        branch[0] * radius,
                        branch[1] * radius,
                        (branch[0] + (branch[2] - branch[0]) * p) * radius,
                        (branch[1] + (branch[3] - branch[1]) * p) * radius,
                        stroke
                     );
                     System.arraycopy(line, 0, mesh, count, line.length);
                     count += line.length;
                  }
               }

               GuiDrawing.submit(g.pose(), Arrays.copyOf(mesh, count), alpha(-7080961, opacity * strength));
            }
         } finally {
            g.pose().popMatrix();
         }
      }
   }

   static void texture(GuiGraphicsExtractor g, Identifier id, float x, float y, float width, float height, float u0, float v0, float u1, float v1, int color) {
      if (!(width <= 0.0F) && !(height <= 0.0F) && color >>> 24 != 0) {
         GuiDrawing.texturedTriangles(
            g.pose(),
            id,
            new float[]{x, y, x + width, y, x + width, y + height, x, y, x + width, y + height, x, y + height},
            new float[]{u0, v0, u1, v0, u1, v1, u0, v0, u1, v1, u0, v1},
            color,
            GuiDrawing.TextureBlend.Normal
         );
      }
   }

   static int alpha(int color, float opacity) {
      return Math.round((color >>> 24) * Math.clamp(opacity, 0.0F, 1.0F)) << 24 | color & 16777215;
   }

   private static int mix(int from, int to, float progress) {
      int result = 0;

      for (int shift = 0; shift <= 24; shift += 8) {
         int a = from >>> shift & 0xFF;
         int b = to >>> shift & 0xFF;
         result |= Math.round(a + (b - a) * progress) << shift;
      }

      return result;
   }
}
