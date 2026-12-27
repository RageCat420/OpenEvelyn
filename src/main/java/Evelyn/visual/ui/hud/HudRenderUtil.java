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

   static void panel(Canvas canvas, float var1, float var2, float var3, float var4, int var5) {
      int var6 = clamp(var5, 0, 255);
      if (MenuThemes.isPrism()) {
         PrismStyle.glass(canvas, var1, var2, var3, var4, 4.0F, -1.0F, -1.0F, var6 / 255.0F, false);
      } else {
         coloredPanel(canvas, var1, var2, var3, var4, UiTheme.withAlpha(UiTheme.SURFACE, var6));
      }
   }

   static void coloredPanel(Canvas canvas, float var1, float var2, float var3, float var4, int var5) {
      if (!(var3 <= 1.0F) && !(var4 <= 1.0F)) {
         if (MenuThemes.isPrism()) {
            PrismSurfaces.hud(canvas, var1, var2, var3, var4, 4.0F, var5);
         } else {
            int var6 = var5 >>> 24 & 0xFF;
            float var7 = Math.min(4.0F, Math.min(var3, var4) * 0.5F);
            SkijaUi.rounded(canvas, var1, var2, var3, var4, var7, UiTheme.withAlpha(UiTheme.BORDER, Math.min(224, Math.max(104, var6 + 16))));
            SkijaUi.rounded(canvas, var1 + 1.0F, var2 + 1.0F, var3 - 2.0F, var4 - 2.0F, Math.max(1.0F, var7 - 1.0F), var5);
         }
      }
   }

   static void surface(Canvas canvas, float var1, float var2, float var3, float var4, int var5) {
      surface(canvas, var1, var2, var3, var4, var5, HudFusionManager.Edges.NONE);
   }

   static void surface(Canvas canvas, float var1, float var2, float var3, float var4, int var5, HudFusionManager.Edges edges) {
      coloredSurface(canvas, var1, var2, var3, var4, UiTheme.withAlpha(UiTheme.SURFACE, clamp(var5, 0, 255)), edges);
   }

   static void coloredSurface(Canvas canvas, float var1, float var2, float var3, float var4, int var5) {
      coloredSurface(canvas, var1, var2, var3, var4, var5, HudFusionManager.Edges.NONE);
   }

   static void coloredSurface(Canvas canvas, float var1, float var2, float var3, float var4, int var5, HudFusionManager.Edges edges) {
      if (!(var3 <= 1.0F) && !(var4 <= 1.0F)) {
         float var7 = Math.min(4.0F, Math.min(var3, var4) * 0.5F);
         coloredSurface(canvas, var1, var2, var3, var4, var7, var5, edges);
      }
   }

   static void coloredSurface(Canvas canvas, float var1, float var2, float var3, float var4, float var5, int var6, HudFusionManager.Edges edges) {
      if (!(var3 <= 1.0F) && !(var4 <= 1.0F)) {
         SURFACE_PAINT.setColor(var6);
         if (MenuThemes.isPrism()) {
            RRect rRect = fusionShape(var1, var2, var3, var4, var5, edges);
            int var9 = canvas.save();

            try {
               canvas.clipRRect(rRect, true);
               PrismSurfaces.hud(canvas, var1, var2, var3, var4, edges == HudFusionManager.Edges.NONE ? var5 : 0.0F, var6);
            } finally {
               canvas.restoreToCount(var9);
            }
         } else {
            canvas.drawRRect(fusionShape(var1, var2, var3, var4, var5, edges), SURFACE_PAINT);
         }
      }
   }

   static void coloredPath(Canvas canvas, Path path, int var2) {
      if (path != null) {
         SURFACE_PAINT.setColor(var2);
         if (MenuThemes.isPrism()) {
            Rect rect = path.getBounds();
            int var4 = canvas.save();

            try {
               canvas.clipPath(path, true);
               PrismSurfaces.hud(canvas, rect.getLeft(), rect.getTop(), rect.getWidth(), rect.getHeight(), 0.0F, var2);
            } finally {
               canvas.restoreToCount(var4);
            }
         } else {
            canvas.drawPath(path, SURFACE_PAINT);
         }
      }
   }

   static void blur(Canvas canvas, float var1, float var2, float var3, float var4, float var5, float var6) {
      blur(canvas, var1, var2, var3, var4, var5, var6, HudFusionManager.Edges.NONE);
   }

   static void blur(Canvas canvas, float var1, float var2, float var3, float var4, float var5, float var6, HudFusionManager.Edges edges) {
      if (!(var3 <= 1.0F) && !(var4 <= 1.0F) && !(var6 <= 0.01F)) {
         SkijaRenderer.drawBlurredBackdrop(canvas, fusionShape(var1, var2, var3, var4, var5, edges), var1, var2, var3, var4, var6);
      }
   }

   static void border(
      Canvas canvas,
      float var1,
      float var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      HudRenderUtil.BorderMode borderMode,
      int var9,
      int var10,
      int var11,
      int var12
   ) {
      border(canvas, var1, var2, var3, var4, var5, var6, var7, borderMode, var9, var10, var11, var12, HudFusionManager.Edges.NONE);
   }

   static void border(
      Canvas canvas,
      float var1,
      float var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      HudRenderUtil.BorderMode borderMode,
      int var9,
      int var10,
      int var11,
      int var12,
      HudFusionManager.Edges edges
   ) {
      float var14 = clamp(var7, 0.0F, 1.0F);
      if (!(var14 <= 0.001F) && !(var3 <= var6) && !(var4 <= var6)) {
         float var15 = var6 * 0.5F;
         float var16 = var1 + (edges.left() ? 0.0F : var15);
         float var17 = var2 + (edges.top() ? 0.0F : var15);
         float var18 = var1 + var3 - (edges.right() ? 0.0F : var15);
         float var19 = var2 + var4 - (edges.bottom() ? 0.0F : var15);
         RRect rRect = fusionShape(var16, var17, var18 - var16, var19 - var17, Math.max(0.0F, var5 - var15), edges);
         PathBuilder pathBuilder2 = new PathBuilder();

         label313: {
            try {
               label321: {
                  pathBuilder2.addRRect(rRect, PathDirection.CLOCKWISE, 0);
                  Path path = pathBuilder2.detach();

                  label322: {
                     try {
                        Path path2;
                        path2 = path;
                        label290:
                        if (var14 < 0.999F) {
                           PathMeasure pathMeasure = new PathMeasure(path, true);

                           label304: {
                              try {
                                 PathBuilder pathBuilder = new PathBuilder();

                                 label300: {
                                    try {
                                       float var26 = pathMeasure.getLength();
                                       if (pathMeasure.getSegment(0.0F, var26 * var14, pathBuilder, true)) {
                                          path2 = pathBuilder.detach();
                                          break label300;
                                       }
                                    } catch (Throwable error7) {
                                       try {
                                          pathBuilder.close();
                                       } catch (Throwable error6) {
                                          error7.addSuppressed(error6);
                                       }

                                       throw error7;
                                    }

                                    pathBuilder.close();
                                    break label304;
                                 }

                                 pathBuilder.close();
                              } catch (Throwable error3) {
                                 try {
                                    pathMeasure.close();
                                 } catch (Throwable error5) {
                                    error3.addSuppressed(error5);
                                 }

                                 throw error3;
                              }

                              pathMeasure.close();
                              break label290;
                           }

                           pathMeasure.close();
                           break label322;
                        }

                        try {
                           int var60 = canvas.save();
                           clipAttachedEdges(canvas, var1, var2, var3, var4, var6, edges);

                           try {
                              drawBorderPath(canvas, path2, var1, var2, var3, var4, var6, borderMode, var9, var10, var11, var12);
                           } finally {
                              canvas.restoreToCount(var60);
                           }
                        } finally {
                           if (path2 != path) {
                              path2.close();
                           }
                        }
                     } catch (Throwable error8) {
                        if (path != null) {
                           try {
                              path.close();
                           } catch (Throwable error2) {
                              error8.addSuppressed(error2);
                           }
                        }

                        throw error8;
                     }

                     if (path != null) {
                        path.close();
                     }
                     break label321;
                  }

                  if (path != null) {
                     path.close();
                  }
                  break label313;
               }
            } catch (Throwable error4) {
               try {
                  pathBuilder2.close();
               } catch (Throwable error) {
                  error4.addSuppressed(error);
               }

               throw error4;
            }

            pathBuilder2.close();
            return;
         }

         pathBuilder2.close();
      }
   }

   private static RRect fusionShape(float var0, float var1, float var2, float var3, float var4, HudFusionManager.Edges edges) {
      float var6 = Math.max(0.0F, Math.min(var4, Math.min(var2, var3) * 0.5F));
      float var7 = !edges.left() && !edges.top() ? var6 : 0.0F;
      float var8 = !edges.right() && !edges.top() ? var6 : 0.0F;
      float var9 = !edges.right() && !edges.bottom() ? var6 : 0.0F;
      float var10 = !edges.left() && !edges.bottom() ? var6 : 0.0F;
      return RRect.makeComplexXYWH(var0, var1, var2, var3, new float[]{var7, var7, var8, var8, var9, var9, var10, var10});
   }

   private static void clipAttachedEdges(Canvas canvas, float var1, float var2, float var3, float var4, float var5, HudFusionManager.Edges edges) {
      float var7 = Math.max(0.5F, var5 * 0.58F);
      if (edges.left()) {
         canvas.clipRect(Rect.makeLTRB(var1 - var7, var2, var1 + var7, var2 + var4), ClipMode.DIFFERENCE, false);
      }

      if (edges.right()) {
         canvas.clipRect(Rect.makeLTRB(var1 + var3 - var7, var2, var1 + var3 + var7, var2 + var4), ClipMode.DIFFERENCE, false);
      }

      if (edges.top()) {
         canvas.clipRect(Rect.makeLTRB(var1, var2 - var7, var1 + var3, var2 + var7), ClipMode.DIFFERENCE, false);
      }

      if (edges.bottom()) {
         canvas.clipRect(Rect.makeLTRB(var1, var2 + var4 - var7, var1 + var3, var2 + var4 + var7), ClipMode.DIFFERENCE, false);
      }
   }

   private static void drawBorderPath(
      Canvas canvas,
      Path path,
      float var2,
      float var3,
      float var4,
      float var5,
      float var6,
      HudRenderUtil.BorderMode borderMode,
      int var8,
      int var9,
      int var10,
      int var11
   ) {
      BORDER_PAINT.setStrokeWidth(var6).setShader(null);
      if (borderMode == HudRenderUtil.BorderMode.Single) {
         BORDER_PAINT.setColor(withAlpha(var8, var11));
         canvas.drawPath(path, BORDER_PAINT);
      } else {
         int[] array = borderMode == HudRenderUtil.BorderMode.Gradient ? new int[]{withAlpha(var9, var11), withAlpha(var10, var11)} : rainbowColors(var11);

         try {
            Shader shader = Shader.makeLinearGradient(var2, var3, var2 + var4, var3 + var5, array);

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

   static void borderPath(Canvas canvas, Path path, Rect rect, float var3, HudRenderUtil.BorderMode borderMode, int var5, int var6, int var7, int var8) {
      if (path != null && rect != null && !(var3 <= 0.0F)) {
         drawBorderPath(canvas, path, rect.getLeft(), rect.getTop(), rect.getWidth(), rect.getHeight(), var3, borderMode, var5, var6, var7, var8);
      }
   }

   private static int[] rainbowColors(int var0) {
      float var1 = (float)(System.currentTimeMillis() % 4000L) / 4000.0F;
      int[] array = new int[5];

      for (int index = 0; index < array.length; index++) {
         int var4 = Color.HSBtoRGB(
            (var1 + index * 0.25F) % 1.0F,
            0.82F,
            1.0F
         );
         array[index] = withAlpha(var4, var0);
      }

      return array;
   }

   private static int withAlpha(int var0, int var1) {
      return clamp(var1, 0, 255) << 24 | var0 & 16777215;
   }

   static void strip(Canvas canvas, float var1, float var2, float var3, float var4, int var5) {
      if (!(var3 <= 1.0F) && !(var4 <= 1.0F)) {
         int var6 = clamp(var5, 0, 255);
         SkijaUi.rounded(canvas, var1, var2, var3, var4, 3.0F, UiTheme.withAlpha(UiTheme.BORDER, Math.min(190, Math.max(88, var6))));
         SkijaUi.rounded(
            canvas,
            var1 + 0.75F,
            var2 + 0.75F,
            var3 - 1.5F,
            var4 - 1.5F,
            2.25F,
            UiTheme.withAlpha(UiTheme.SURFACE, Math.min(232, var6))
         );
      }
   }

   static void hairline(Canvas canvas, float var1, float var2, float var3, float var4, int var5) {
      if (!(var3 <= 0.0F) && !(var4 <= 0.0F)) {
         SkijaUi.fill(canvas, var1, var2, var3, var4, var5);
      }
   }

   static void progress(Canvas canvas, float var1, float var2, float var3, float var4, float var5, int var6) {
      if (!(var3 <= 0.0F) && !(var4 <= 0.0F)) {
         float var7 = Math.min(2.0F, var4 * 0.5F);
         SkijaUi.rounded(canvas, var1, var2, var3, var4, var7, UiTheme.withAlpha(UiTheme.BORDER, 180));
         float var8 = var3 * clamp(var5, 0.0F, 1.0F);
         if (var8 > 0.0F) {
            SkijaUi.rounded(canvas, var1, var2, var8, var4, Math.min(var7, var8 * 0.5F), var6);
         }
      }
   }

   static boolean overlaps(float var0, float var1, float var2, float var3) {
      return var0 < var2 + var3 && var0 + var1 > var2;
   }

   static float normalizedPosition(IntSetting intSetting, float var1, float var2) {
      float var3 = Math.max(0.0F, var1 - var2);
      return var3 * clamp(intSetting.get().intValue() / 1000.0F, 0.0F, 1.0F);
   }

   static void setNormalizedPosition(IntSetting intSetting, float var1, float var2, float var3) {
      float var4 = Math.max(0.0F, var2 - var3);
      int var5 = var4 <= 0.0F
         ? 0
         : Math.round(clamp(var1 / var4, 0.0F, 1.0F) * 1000.0F);
      intSetting.set(var5);
   }

   static String fit(String text2, float var1, float var2, boolean var3) {
      String text4 = text2 == null ? "" : text2;
      if (var1 <= 0.0F) {
         return "";
      }

      if (width(text4, var2, var3) <= var1) {
         return text4;
      }

      String text = "...";
      float var6 = width(text, var2, var3);
      if (var6 > var1) {
         return "";
      }

      int var7 = 0;
      int count = text4.length();

      while (var7 < count) {
         int var9 = var7 + count + 1 >>> 1;
         String text3 = text4.substring(0, var9) + text;
         if (width(text3, var2, var3) <= var1) {
            var7 = var9;
         } else {
            count = var9 - 1;
         }
      }

      return text4.substring(0, var7) + text;
   }

   static float width(String text, float var1, boolean var2) {
      return var2 ? SkijaUi.boldTextWidth(text, var1) : SkijaUi.textWidth(text, var1);
   }

   static String stableDigits(String text) {
      if (text != null && !text.isEmpty()) {
         StringBuilder builder = new StringBuilder(text.length());

         for (int index = 0; index < text.length(); index++) {
            char var3 = text.charAt(index);
            builder.append(var3 >= '0' && var3 <= '9' ? '8' : var3);
         }

         return builder.toString();
      } else {
         return "";
      }
   }

   static float clamp(float var0, float var1, float var2) {
      return var2 < var1 ? var1 : Math.max(var1, Math.min(var2, var0));
   }

   static int clamp(int var0, int var1, int var2) {
      return Math.max(var1, Math.min(var2, var0));
   }

   enum BorderMode {
      Single,
      Gradient,
      Rainbow;
   }
}
