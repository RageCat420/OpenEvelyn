package Evelyn.visual.ui.hud;

import Evelyn.visual.module.MenuThemes;
import Evelyn.visual.render.SkijaRenderer;
import Evelyn.visual.render.SkijaUi;
import Evelyn.visual.setting.settings.IntSetting;
import Evelyn.visual.ui.UiTheme;
import Evelyn.visual.ui.prism.PrismStyle;
import Evelyn.visual.ui.prism.PrismSurfaces;
import io.github.humbleui.skija.Canvas;
import io.github.humbleui.skija.ClipMode;
import io.github.humbleui.skija.Paint;
import io.github.humbleui.skija.PaintMode;
import io.github.humbleui.skija.PaintStrokeCap;
import io.github.humbleui.skija.PaintStrokeJoin;
import io.github.humbleui.skija.Path;
import io.github.humbleui.skija.PathBuilder;
import io.github.humbleui.skija.PathDirection;
import io.github.humbleui.skija.PathMeasure;
import io.github.humbleui.skija.Shader;
import io.github.humbleui.types.RRect;
import io.github.humbleui.types.Rect;
import java.awt.Color;

final class HudRenderUtil {
   private static final Paint BORDER_PAINT = new Paint()
      .setAntiAlias(true)
      .setMode(PaintMode.STROKE)
      .setStrokeCap(PaintStrokeCap.ROUND)
      .setStrokeJoin(PaintStrokeJoin.ROUND);
   private static final Paint SURFACE_PAINT = new Paint().setAntiAlias(true);

   private HudRenderUtil() {
   }

   static void panel(Canvas canvas, float x, float y, float width, float height, int alpha) {
      int clamped = clamp(alpha, 0, 255);
      if (MenuThemes.isPrism()) {
         PrismStyle.glass(canvas, x, y, width, height, 4.0F, -1.0F, -1.0F, clamped / 255.0F, false);
      } else {
         coloredPanel(canvas, x, y, width, height, UiTheme.withAlpha(UiTheme.SURFACE, clamped));
      }
   }

   static void coloredPanel(Canvas canvas, float x, float y, float width, float height, int color) {
      if (!(width <= 1.0F) && !(height <= 1.0F)) {
         if (MenuThemes.isPrism()) {
            PrismSurfaces.hud(canvas, x, y, width, height, 4.0F, color);
         } else {
            int alpha = color >>> 24 & 0xFF;
            float radius = Math.min(4.0F, Math.min(width, height) * 0.5F);
            SkijaUi.rounded(canvas, x, y, width, height, radius, UiTheme.withAlpha(UiTheme.BORDER, Math.min(224, Math.max(104, alpha + 16))));
            SkijaUi.rounded(canvas, x + 1.0F, y + 1.0F, width - 2.0F, height - 2.0F, Math.max(1.0F, radius - 1.0F), color);
         }
      }
   }

   static void surface(Canvas canvas, float x, float y, float width, float height, int alpha) {
      surface(canvas, x, y, width, height, alpha, HudFusionManager.Edges.NONE);
   }

   static void surface(Canvas canvas, float x, float y, float width, float height, int alpha, HudFusionManager.Edges edges) {
      coloredSurface(canvas, x, y, width, height, UiTheme.withAlpha(UiTheme.SURFACE, clamp(alpha, 0, 255)), edges);
   }

   static void coloredSurface(Canvas canvas, float x, float y, float width, float height, int color) {
      coloredSurface(canvas, x, y, width, height, color, HudFusionManager.Edges.NONE);
   }

   static void coloredSurface(Canvas canvas, float x, float y, float width, float height, int color, HudFusionManager.Edges edges) {
      if (!(width <= 1.0F) && !(height <= 1.0F)) {
         float radius = Math.min(4.0F, Math.min(width, height) * 0.5F);
         coloredSurface(canvas, x, y, width, height, radius, color, edges);
      }
   }

   static void coloredSurface(Canvas canvas, float x, float y, float width, float height, float radius, int color, HudFusionManager.Edges edges) {
      if (!(width <= 1.0F) && !(height <= 1.0F)) {
         SURFACE_PAINT.setColor(color);
         if (MenuThemes.isPrism()) {
            RRect rRect = fusionShape(x, y, width, height, radius, edges);
            int save2 = canvas.save();

            try {
               canvas.clipRRect(rRect, true);
               PrismSurfaces.hud(canvas, x, y, width, height, edges == HudFusionManager.Edges.NONE ? radius : 0.0F, color);
            } finally {
               canvas.restoreToCount(save2);
            }
         } else {
            canvas.drawRRect(fusionShape(x, y, width, height, radius, edges), SURFACE_PAINT);
         }
      }
   }

   static void coloredPath(Canvas canvas, Path path, int color) {
      if (path != null) {
         SURFACE_PAINT.setColor(color);
         if (MenuThemes.isPrism()) {
            Rect rect = path.getBounds();
            int save2 = canvas.save();

            try {
               canvas.clipPath(path, true);
               PrismSurfaces.hud(canvas, rect.getLeft(), rect.getTop(), rect.getWidth(), rect.getHeight(), 0.0F, color);
            } finally {
               canvas.restoreToCount(save2);
            }
         } else {
            canvas.drawPath(path, SURFACE_PAINT);
         }
      }
   }

   static void blur(Canvas canvas, float x, float y, float width, float height, float radius, float strength) {
      blur(canvas, x, y, width, height, radius, strength, HudFusionManager.Edges.NONE);
   }

   static void blur(Canvas canvas, float x, float y, float width, float height, float radius, float strength, HudFusionManager.Edges edges) {
      if (!(width <= 1.0F) && !(height <= 1.0F) && !(strength <= 0.01F)) {
         SkijaRenderer.drawBlurredBackdrop(canvas, fusionShape(x, y, width, height, radius, edges), x, y, width, height, strength);
      }
   }

   static void border(
      Canvas canvas,
      float x,
      float y,
      float width,
      float height,
      float radius,
      float lineWidth,
      float progress,
      HudRenderUtil.BorderMode borderMode,
      int color,
      int startColor,
      int endColor,
      int alpha
   ) {
      border(canvas, x, y, width, height, radius, lineWidth, progress, borderMode, color, startColor, endColor, alpha, HudFusionManager.Edges.NONE);
   }

   static void border(
      Canvas canvas,
      float x,
      float y,
      float width,
      float height,
      float radius,
      float lineWidth,
      float progress,
      HudRenderUtil.BorderMode borderMode,
      int color,
      int startColor,
      int endColor,
      int alpha,
      HudFusionManager.Edges edges
   ) {
      float clamped = clamp(progress, 0.0F, 1.0F);
      if (!(clamped <= 0.001F) && !(width <= lineWidth) && !(height <= lineWidth)) {
         float halfLine = lineWidth * 0.5F;
         float left = x + (edges.left() ? 0.0F : halfLine);
         float top = y + (edges.top() ? 0.0F : halfLine);
         float right = x + width - (edges.right() ? 0.0F : halfLine);
         float bottom = y + height - (edges.bottom() ? 0.0F : halfLine);
         RRect rRect = fusionShape(left, top, right - left, bottom - top, Math.max(0.0F, radius - halfLine), edges);

         try (PathBuilder builder = new PathBuilder()) {
            builder.addRRect(rRect, PathDirection.CLOCKWISE, 0);
            try (Path path = builder.detach()) {
               Path drawPath = path;
               if (clamped < 0.999F) {
                  try (PathMeasure measure = new PathMeasure(path, true); PathBuilder partialBuilder = new PathBuilder()) {
                     float length = measure.getLength();
                     if (!measure.getSegment(0.0F, length * clamped, partialBuilder, true)) {
                        return;
                     }
                     drawPath = partialBuilder.detach();
                  }
               }

               try {
                  int save = canvas.save();
                  clipAttachedEdges(canvas, x, y, width, height, lineWidth, edges);
                  try {
                     drawBorderPath(canvas, drawPath, x, y, width, height, lineWidth, borderMode, color, startColor, endColor, alpha);
                  } finally {
                     canvas.restoreToCount(save);
                  }
               } finally {
                  if (drawPath != path) {
                     drawPath.close();
                  }
               }
            }
         }
      }
   }

   private static RRect fusionShape(float x, float y, float width, float height, float radius, HudFusionManager.Edges edges) {
      float maxRadius = Math.max(0.0F, Math.min(radius, Math.min(width, height) * 0.5F));
      float topLeft = !edges.left() && !edges.top() ? maxRadius : 0.0F;
      float topRight = !edges.right() && !edges.top() ? maxRadius : 0.0F;
      float bottomRight = !edges.right() && !edges.bottom() ? maxRadius : 0.0F;
      float bottomLeft = !edges.left() && !edges.bottom() ? maxRadius : 0.0F;
      return RRect.makeComplexXYWH(x, y, width, height, new float[]{topLeft, topLeft, topRight, topRight, bottomRight, bottomRight, bottomLeft, bottomLeft});
   }

   private static void clipAttachedEdges(Canvas canvas, float x, float y, float width, float height, float lineWidth, HudFusionManager.Edges edges) {
      float bleed = Math.max(0.5F, lineWidth * 0.58F);
      if (edges.left()) {
         canvas.clipRect(Rect.makeLTRB(x - bleed, y, x + bleed, y + height), ClipMode.DIFFERENCE, false);
      }

      if (edges.right()) {
         canvas.clipRect(Rect.makeLTRB(x + width - bleed, y, x + width + bleed, y + height), ClipMode.DIFFERENCE, false);
      }

      if (edges.top()) {
         canvas.clipRect(Rect.makeLTRB(x, y - bleed, x + width, y + bleed), ClipMode.DIFFERENCE, false);
      }

      if (edges.bottom()) {
         canvas.clipRect(Rect.makeLTRB(x, y + height - bleed, x + width, y + height + bleed), ClipMode.DIFFERENCE, false);
      }
   }

   private static void drawBorderPath(
      Canvas canvas,
      Path path,
      float x,
      float y,
      float width,
      float height,
      float lineWidth,
      HudRenderUtil.BorderMode borderMode,
      int color,
      int startColor,
      int endColor,
      int alpha
   ) {
      BORDER_PAINT.setStrokeWidth(lineWidth).setShader(null);
      if (borderMode == HudRenderUtil.BorderMode.Single) {
         BORDER_PAINT.setColor(withAlpha(color, alpha));
         canvas.drawPath(path, BORDER_PAINT);
      } else {
         int[] array = borderMode == HudRenderUtil.BorderMode.Gradient ? new int[]{withAlpha(startColor, alpha), withAlpha(endColor, alpha)} : rainbowColors(alpha);

         try {
            Shader shader = Shader.makeLinearGradient(x, y, x + width, y + height, array);

            try {
               BORDER_PAINT.setShader(shader).setColor(-1);
               canvas.drawPath(path, BORDER_PAINT);
            } catch (Throwable error2) {
               if (shader != null) {
                  try {
                     shader.close();
                  } catch (Throwable error) {
                     error2.addSuppressed(error);
                  }
               }

               throw error2;
            }

            if (shader != null) {
               shader.close();
            }
         } finally {
            BORDER_PAINT.setShader(null).setColor(-1);
         }
      }
   }

   static void borderPath(Canvas canvas, Path path, Rect rect, float lineWidth, HudRenderUtil.BorderMode borderMode, int color, int startColor, int endColor, int alpha) {
      if (path != null && rect != null && !(lineWidth <= 0.0F)) {
         drawBorderPath(canvas, path, rect.getLeft(), rect.getTop(), rect.getWidth(), rect.getHeight(), lineWidth, borderMode, color, startColor, endColor, alpha);
      }
   }

   private static int[] rainbowColors(int alpha) {
      float now = (float)(System.currentTimeMillis() % 4000L) / 4000.0F;
      int[] array = new int[5];

      for (int index = 0; index < array.length; index++) {
         int color = Color.HSBtoRGB(
            (now + index * 0.25F) % 1.0F,
            0.82F,
            1.0F
         );
         array[index] = withAlpha(color, alpha);
      }

      return array;
   }

   private static int withAlpha(int color, int alpha) {
      return clamp(alpha, 0, 255) << 24 | color & 16777215;
   }

   static void strip(Canvas canvas, float x, float y, float width, float height, int alpha) {
      if (!(width <= 1.0F) && !(height <= 1.0F)) {
         int clamped = clamp(alpha, 0, 255);
         SkijaUi.rounded(canvas, x, y, width, height, 3.0F, UiTheme.withAlpha(UiTheme.BORDER, Math.min(190, Math.max(88, clamped))));
         SkijaUi.rounded(
            canvas,
            x + 0.75F,
            y + 0.75F,
            width - 1.5F,
            height - 1.5F,
            2.25F,
            UiTheme.withAlpha(UiTheme.SURFACE, Math.min(232, clamped))
         );
      }
   }

   static void hairline(Canvas canvas, float x, float y, float width, float height, int color) {
      if (!(width <= 0.0F) && !(height <= 0.0F)) {
         SkijaUi.fill(canvas, x, y, width, height, color);
      }
   }

   static void progress(Canvas canvas, float x, float y, float width, float height, float progress, int color) {
      if (!(width <= 0.0F) && !(height <= 0.0F)) {
         float radius = Math.min(2.0F, height * 0.5F);
         SkijaUi.rounded(canvas, x, y, width, height, radius, UiTheme.withAlpha(UiTheme.BORDER, 180));
         float filledWidth = width * clamp(progress, 0.0F, 1.0F);
         if (filledWidth > 0.0F) {
            SkijaUi.rounded(canvas, x, y, filledWidth, height, Math.min(radius, filledWidth * 0.5F), color);
         }
      }
   }

   static boolean overlaps(float startA, float sizeA, float startB, float sizeB) {
      return startA < startB + sizeB && startA + sizeA > startB;
   }

   static float normalizedPosition(IntSetting intSetting, float position, float origin) {
      float distance = Math.max(0.0F, position - origin);
      return distance * clamp(intSetting.get().intValue() / 1000.0F, 0.0F, 1.0F);
   }

   static void setNormalizedPosition(IntSetting intSetting, float position, float maxPosition, float origin) {
      float range = Math.max(0.0F, maxPosition - origin);
      int normalized = range <= 0.0F
         ? 0
         : Math.round(clamp(position / range, 0.0F, 1.0F) * 1000.0F);
      intSetting.set(normalized);
   }

   static String fit(String text2, float maxWidth, float fontSize, boolean bold) {
      String text4 = text2 == null ? "" : text2;
      if (maxWidth <= 0.0F) {
         return "";
      }

      if (width(text4, fontSize, bold) <= maxWidth) {
         return text4;
      }

      String text = "...";
      float width2 = width(text, fontSize, bold);
      if (width2 > maxWidth) {
         return "";
      }

      int low = 0;
      int count = text4.length();

      while (low < count) {
         int mid = low + count + 1 >>> 1;
         String text3 = text4.substring(0, mid) + text;
         if (width(text3, fontSize, bold) <= maxWidth) {
            low = mid;
         } else {
            count = mid - 1;
         }
      }

      return text4.substring(0, low) + text;
   }

   static float width(String text, float fontSize, boolean bold) {
      return bold ? SkijaUi.boldTextWidth(text, fontSize) : SkijaUi.textWidth(text, fontSize);
   }

   static String stableDigits(String text) {
      if (text != null && !text.isEmpty()) {
         StringBuilder builder = new StringBuilder(text.length());

         for (int index = 0; index < text.length(); index++) {
            char character = text.charAt(index);
            builder.append(character >= '0' && character <= '9' ? '8' : character);
         }

         return builder.toString();
      } else {
         return "";
      }
   }

   static float clamp(float num, float min2, float max2) {
      return max2 < min2 ? min2 : Math.max(min2, Math.min(max2, num));
   }

   static int clamp(int num, int min, int max) {
      return Math.max(min, Math.min(max, num));
   }

   enum BorderMode {
      Single,
      Gradient,
      Rainbow;
   }
}
