package Evelyn.visual.ui.prism;

import Evelyn.visual.render.SkijaUi;
import Evelyn.visual.ui.EvelynUiPolicy;
import Evelyn.visual.ui.screen.MenuBackgroundSettings;
import io.github.humbleui.skija.Canvas;
import io.github.humbleui.skija.Paint;
import io.github.humbleui.skija.PaintMode;
import io.github.humbleui.skija.Path;
import io.github.humbleui.skija.PathBuilder;
import io.github.humbleui.skija.Picture;
import io.github.humbleui.skija.PictureRecorder;
import io.github.humbleui.skija.Shader;
import io.github.humbleui.types.RRect;
import io.github.humbleui.types.Rect;

public final class PrismStyle {
   public static final int INK = -15724767;
   public static final int PANEL = -14672587;
   public static final int INNER = -13949119;
   public static final int TRACK = -12041378;
   public static final int WHITE = -593158;
   public static final int MUTED = -3488804;
   public static final int FAINT = -5726787;
   public static final int ICE = -6426396;
   public static final int VIOLET = -5469697;
   public static final int ROSE = -1207867;
   public static final int LIGHT = -790278;
   public static final int LIGHT_TEXT = -14410696;
   public static final int DEEP = -12175778;
   private static final Paint P = new Paint().setAntiAlias(true).setDither(true);
   private static final Paint ST = new Paint().setAntiAlias(true).setMode(PaintMode.STROKE).setStrokeWidth(1.0F);
   private static final int N = 136;
   private static final float[][] X = new float[33][137];
   private static final float[][] Y = new float[33][137];
   private static final float[] AX = new float[137];
   private static final float[] AY = new float[137];
   private static Picture foil;
   private static long foilKey;
   private static final String[] HOME;
   private static final String[] HINT;

   private PrismStyle() {
   }

   public static int alpha(int var0, float var1) {
      return Math.clamp(Math.round(var1 * 255.0F), 0, 255) << 24 | var0 & 16777215;
   }

   public static float clip(float var0) {
      return Math.max(0.0F, Math.min(1.0F, var0));
   }

   public static int mix(int var0, int var1, float var2) {
      var2 = clip(var2);
      return 0xFF000000
         | Math.round((var0 >> 16 & 0xFF) * (1.0F - var2) + (var1 >> 16 & 0xFF) * var2) << 16
         | Math.round((var0 >> 8 & 0xFF) * (1.0F - var2) + (var1 >> 8 & 0xFF) * var2) << 8
         | Math.round((var0 & 0xFF) * (1.0F - var2) + (var1 & 0xFF) * var2);
   }

   private static int spectral(float var0) {
      var0 -= (float)Math.floor(var0);
      float var1 = var0 * 4.0F;
      int var2 = (int)var1;
      float var3 = var1 - var2;
      var3 = var3 * var3 * (3.0F - 2.0F * var3);

      return switch (var2) {
         case 0 -> mix(-5469697, -6426396, var3);
         case 1 -> mix(-6426396, -593158, var3);
         case 2 -> mix(-593158, -1207867, var3);
         default -> mix(-1207867, -5469697, var3);
      };
   }

   private static void line(Canvas canvas, float var1, float var2, float var3, float var4, int var5, float var6) {
      ST.setColor(var5).setStrokeWidth(var6);
      canvas.drawLine(var1, var2, var3, var4, ST);
   }

   private static void grad(Canvas canvas, float var1, float var2, float var3, float var4, float var5, int var6, int var7, int var8) {
      if (!(var3 <= 0.0F) && !(var4 <= 0.0F)) {
         try {
            Shader shader = Shader.makeLinearGradient(var1, var2, var1 + var3, var2 + var4, new int[]{var6, var7, var8});

            try {
               P.setColor(-1).setShader(shader);
               canvas.drawRRect(RRect.makeXYWH(var1, var2, var3, var4, var5), P);
            } catch (Throwable error) {
               if (shader != null) {
                  try {
                     shader.close();
                  } catch (Throwable error2) {
                     error.addSuppressed(error2);
                  }
               }

               throw error;
            }

            if (shader != null) {
               shader.close();
            }
         } finally {
            P.setShader(null);
         }
      }
   }

   private static void glow(Canvas canvas, float var1, float var2, float var3, int var4, float var5) {
      if (!(var3 < 1.0F)) {
         try {
            Shader shader = Shader.makeRadialGradient(var1, var2, var3, new int[]{alpha(var4, var5), alpha(var4, var5 * 0.35F), alpha(var4, 0.0F)});

            try {
               P.setColor(-1).setShader(shader);
               canvas.drawCircle(var1, var2, var3, P);
            } catch (Throwable error) {
               if (shader != null) {
                  try {
                     shader.close();
                  } catch (Throwable error2) {
                     error.addSuppressed(error2);
                  }
               }

               throw error;
            }

            if (shader != null) {
               shader.close();
            }
         } finally {
            P.setShader(null);
         }
      }
   }

   public static void glass(Canvas canvas, float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, boolean var9) {
      if (!(var3 < 3.0F) && !(var4 < 3.0F) && !(var8 <= 0.0F)) {
         glassBase(canvas, var1, var2, var3, var4, var5, var8, var9);
         glassHighlight(canvas, var1, var2, var3, var4, var5, var6, var7, var8);
      }
   }

   public static float phase() {
      return EvelynUiPolicy.TOUCH ? 1.3F : (float)(System.nanoTime() % 48000000000L) / 1.0E9F * 0.1308997F;
   }

   public static void backdrop(Canvas canvas, float var1, float var2, float var3, float var4, boolean var5, boolean var6) {
      if (!(var1 < 2.0F) && !(var2 < 2.0F)) {
         float var7 = phase();
         float var8 = EvelynUiPolicy.TOUCH ? 0.52F : clip(var3 / var1);
         float var9 = EvelynUiPolicy.TOUCH ? 0.44F : clip(var4 / var2);
         boolean var10 = !var5 && MenuBackgroundSettings.prismImage(canvas, var1, var2, var3, var4);
         if (!var5 && !var10) {
            grad(canvas, 0.0F, 0.0F, var1, var2, 0.0F, -15724767, -15265497, -15723483);
            glow(canvas, var1 * 0.73F, var2 * 0.4F, Math.max(var1 * 0.39F, var2 * 0.65F), -5469697, 0.22F);
            glow(canvas, var1 * 0.91F, var2 * 0.78F, var1 * 0.38F, -12728637, 0.15F);
         }

         if (var5) {
            PrismLayers.veil(canvas, var1, var2, var8, var9, var7, var6);
         } else {
            threads(canvas, var1, var2, var8, var9, var7, 0.83F);
         }
      }
   }

   static void threads(Canvas canvas, float var1, float var2, float var3, float var4, float var5, float var6) {
      int var7 = EvelynUiPolicy.TOUCH ? 10 : 23;

      for (int index = 0; index < var7; index++) {
         float var9 = (float)index / (var7 - 1);
         float var10 = (var4 - 0.5F) * 0.09F;
         float var11 = (var3 - 0.5F) * 0.065F;
         PathBuilder pathBuilder = new PathBuilder();

         try {
            pathBuilder.moveTo(-0.08F * var1, var2 * (0.7F + 0.21F * var9));
            pathBuilder.cubicTo(
               var1 * (0.2F + var11),
               var2 * (0.86F - 0.2F * var9),
               var1 * 0.34F,
               var2 * (0.12F + 0.46F * var9 + var10),
               var1 * 0.58F,
               var2 * (0.48F + 0.13F * var9 + 0.035F * (float)Math.sin(var5 + var9 * 3.0F))
            );
            pathBuilder.cubicTo(
               var1 * 0.76F,
               var2 * (0.75F - 0.58F * var9 + var10),
               var1 * (0.91F + var11),
               var2 * (0.34F - 0.19F * var9),
               var1 * 1.1F,
               var2 * (0.02F + 0.2F * var9)
            );
            Path path = pathBuilder.detach();

            try {
               ST.setColor(alpha(spectral(0.06F + 0.61F * var9), (0.12F + 0.39F * (1.0F - var9)) * var6)).setStrokeWidth(0.42F + 0.24F * (1.0F - var9));
               canvas.drawPath(path, ST);
            } catch (Throwable error) {
               if (path != null) {
                  try {
                     path.close();
                  } catch (Throwable error2) {
                     error.addSuppressed(error2);
                  }
               }

               throw error;
            }

            if (path != null) {
               path.close();
            }
         } catch (Throwable error4) {
            try {
               pathBuilder.close();
            } catch (Throwable error3) {
               error4.addSuppressed(error3);
            }

            throw error4;
         }

         pathBuilder.close();
      }
   }

   private static void sculpture(Canvas canvas2, float var1, float var2, float var3, float var4, float var5) {
      if (!(var3 < 10.0F)) {
         if (EvelynUiPolicy.TOUCH) {
            var4 = 0.53F;
            var5 = 0.44F;
         }

         int var6 = Math.round(clip(var4) * 24.0F);
         int var7 = Math.round(clip(var5) * 24.0F);
         long var8 = EvelynUiPolicy.TOUCH ? 0L : System.nanoTime() / 140000000L * 1024L + var6 * 32L + var7;
         if (foil == null || var8 != foilKey) {
            PictureRecorder pictureRecorder = new PictureRecorder();

            try {
               Canvas canvas = pictureRecorder.beginRecording(Rect.makeXYWH(-156.0F, -156.0F, 312.0F, 312.0F));
               recordSculpture(canvas, 0.0F, 0.0F, 112.0F, var6 / 24.0F, var7 / 24.0F);
               Picture picture2 = pictureRecorder.finishRecordingAsPicture();
               Picture picture = foil;
               foil = picture2;
               foilKey = var8;
               if (picture != null) {
                  picture.close();
               }
            } catch (Throwable error) {
               try {
                  pictureRecorder.close();
               } catch (Throwable error2) {
                  error.addSuppressed(error2);
               }

               throw error;
            }

            pictureRecorder.close();
         }

         int var21 = canvas2.save();

         try {
            canvas2.translate(var1, var2);
            canvas2.scale(var3 / 112.0F, var3 / 112.0F);
            canvas2.drawPicture(foil);
         } finally {
            canvas2.restoreToCount(var21);
         }
      }
   }

   private static void recordSculpture(Canvas canvas, float var1, float var2, float var3, float var4, float var5) {
      if (!(var3 < 10.0F)) {
         float var6 = phase();
         float var7 = -0.3F + 0.14F * (float)Math.sin(var6) + (var4 - 0.5F) * 0.16F;
         float var8 = (float)Math.cos(var7);
         float var9 = (float)Math.sin(var7);
         int var10 = EvelynUiPolicy.TOUCH ? 16 : 30;
         int var11 = EvelynUiPolicy.TOUCH ? 68 : 136;
         glow(canvas, var1, var2, var3 * 1.12F, -6786076, 0.17F);

         for (int index = 0; index <= var10; index++) {
            float var13 = (float)index / var10;
            float var14 = 2.0F * var13 - 1.0F;

            for (int index6 = 0; index6 <= var11; index6++) {
               int var16 = index6 * 136 / var11;
               float var17 = var16 * 6.283185F / 136.0F;
               float var18 = 0.85F + 0.055F * (float)Math.cos(3.0F * var17 + 0.38F * var6);
               float var19 = var18 + var14 * (0.22F + 0.045F * (float)Math.sin(3.0F * var17 + var6 * 0.47F));
               float var20 = 0.24F * (float)Math.sin(2.0F * var17 + 0.46F * var6)
                  + var14 * 0.28F * (float)Math.cos(2.0F * var17 + 0.7F * var6)
                  + 0.065F * (1.0F - var14 * var14);
               float var21 = var19 * AX[var16];
               float var22 = var19 * AY[var16] * (0.65F + 0.045F * (var5 - 0.5F)) + var20;
               X[index][index6] = var1 + var3 * (var21 * var8 - var22 * var9);
               Y[index][index6] = var2 + var3 * (var21 * var9 + var22 * var8);
            }
         }

         for (int index4 = 0; index4 < var10; index4++) {
            float var35 = (index4 + 0.5F) / var10;

            for (int index3 = 0; index3 < 12; index3++) {
               int var39 = index3 * var11 / 12;
               int var41 = (index3 + 1) * var11 / 12;
               float var43 = (index3 + 0.5F) / 12.0F * 6.283185F;
               float var46 = 0.18F + 0.36F * var35 + 0.25F * (float)Math.sin(var43 + 0.6 * var6) + 0.08F * (float)Math.sin(2.0F * var43 - 1.2 * var35);
               float var47 = (float)Math.pow(0.5 + 0.5 * Math.cos(15.0F * var35 + 3.0 * Math.sin(var43 + 0.4 * var6)), 4.0);
               int var48 = mix(-14607554, spectral(var46), 0.48F + 0.43F * var47);
               if ((index4 + 1) % 6 == 0) {
                  var48 = mix(var48, -593158, 0.24F);
               }

               if (index4 == 0 || index4 == var10 - 1) {
                  var48 = mix(var48, -593158, 0.42F);
               }

               PathBuilder pathBuilder2 = new PathBuilder();

               try {
                  pathBuilder2.moveTo(X[index4][var39], Y[index4][var39]);

                  for (int index2 = var39 + 1; index2 <= var41; index2++) {
                     pathBuilder2.lineTo(X[index4][index2], Y[index4][index2]);
                  }

                  for (int index8 = var41; index8 >= var39; index8--) {
                     pathBuilder2.lineTo(X[index4 + 1][index8], Y[index4 + 1][index8]);
                  }

                  pathBuilder2.closePath();
                  Path path = pathBuilder2.detach();

                  try {
                     P.setColor(var48);
                     canvas.drawPath(path, P);
                  } catch (Throwable error7) {
                     if (path != null) {
                        try {
                           path.close();
                        } catch (Throwable error) {
                           error7.addSuppressed(error);
                        }
                     }

                     throw error7;
                  }

                  if (path != null) {
                     path.close();
                  }
               } catch (Throwable error2) {
                  try {
                     pathBuilder2.close();
                  } catch (Throwable error8) {
                     error2.addSuppressed(error8);
                  }

                  throw error2;
               }

               pathBuilder2.close();
            }
         }

         int var34 = EvelynUiPolicy.TOUCH ? 3 : 2;

         for (int index7 = 0; index7 < var11; index7 += var34) {
            float var38 = index7 * 6.283185F / var11;
            int var40 = alpha(spectral(0.3F + (float)Math.sin(var38) * 0.24F), 0.2F + 0.27F * (0.5F + 0.5F * (float)Math.cos(2.0F * var38 + var6)));
            PathBuilder pathBuilder = new PathBuilder();

            try {
               pathBuilder.moveTo(X[0][index7], Y[0][index7]);

               for (int index5 = 1; index5 <= var10; index5++) {
                  pathBuilder.lineTo(X[index5][index7], Y[index5][index7]);
               }

               Path path2 = pathBuilder.detach();

               try {
                  ST.setColor(var40).setStrokeWidth(0.48F);
                  canvas.drawPath(path2, ST);
               } catch (Throwable error6) {
                  if (path2 != null) {
                     try {
                        path2.close();
                     } catch (Throwable error4) {
                        error6.addSuppressed(error4);
                     }
                  }

                  throw error6;
               }

               if (path2 != null) {
                  path2.close();
               }
            } catch (Throwable error3) {
               try {
                  pathBuilder.close();
               } catch (Throwable error5) {
                  error3.addSuppressed(error5);
               }

               throw error3;
            }

            pathBuilder.close();
         }
      }
   }

   public static void emblem(Canvas canvas, float var1, float var2, float var3) {
      for (int index = 0; index < 3; index++) {
         int var5 = canvas.save();
         canvas.translate(var1, var2);
         canvas.rotate(-28 + 60 * index);
         ST.setColor(index == 1 ? -6426396 : (index == 0 ? -5469697 : -1207867)).setStrokeWidth(Math.max(0.65F, var3 * 0.12F));
         canvas.drawOval(Rect.makeXYWH(-var3, -var3 * 0.39F, 2.0F * var3, var3 * 0.78F), ST);
         canvas.restoreToCount(var5);
      }
   }

   private static float homeUnit(float var0, float var1) {
      return Math.min(1.3F, Math.min(var0 < 300.0F ? var0 / 235.0F : var0 / 320.0F, var1 / 212.0F));
   }

   private static float hx(float var0) {
      return Math.max(9.0F, var0 * 0.073F);
   }

   private static float hy(float var0, float var1) {
      return var1 * 0.57F;
   }

   private static float hw(float var0, float var1) {
      return (var0 < 300.0F ? 99 : 108) * homeUnit(var0, var1);
   }

   public static int homeHit(float var0, float var1, float var2, float var3) {
      float var4 = hx(var0);
      float var5 = hy(var0, var1);
      float var6 = homeUnit(var0, var1);
      float var7 = hw(var0, var1);
      float var8 = 24.0F * var6;
      float var9 = 5.0F * var6;

      for (int index2 = 0; index2 < 4; index2++) {
         float var11 = var4 + index2 % 2 * (var7 + var9);
         float var12 = var5 + index2 / 2 * (var8 + var9);
         if (var2 >= var11 && var2 < var11 + var7 && var3 >= var12 && var3 < var12 + var8) {
            return index2;
         }
      }

      float var15 = Math.min(66.0F * var6, var0 * 0.23F);
      float var16 = var0 - hx(var0) - var15;
      float var17 = var1 - 22.0F * var6;
      if (var3 < var17 || var3 >= var17 + 16.0F * var6) {
         return -1;
      }

      if (var2 >= var16 && var2 < var16 + var15) {
         return 4;
      }

      for (int index = 5; index <= 6; index++) {
         float var14 = utilityX(var0, var1, index);
         if (var2 >= var14 && var2 < var14 + utilityWidth(var0, var1)) {
            return index;
         }
      }

      return -1;
   }

   public static void home(Canvas canvas, float var1, float var2, float var3, float var4, int var5) {
      backdrop(canvas, var1, var2, var3, var4, false, false);
      float var6 = homeUnit(var1, var2);
      float var7 = hx(var1);
      float var8 = hy(var1, var2);
      float var9 = hw(var1, var2);
      float var10 = 24.0F * var6;
      float var11 = 5.0F * var6;
      float var12 = Math.min(var1 * 0.24F, var2 * 0.375F);
      sculpture(canvas, var1 * 0.748F, var2 * 0.408F, var12, clip(var3 / var1), clip(var4 / var2));
      emblem(canvas, var7 + 6.0F * var6, 14.0F * var6, 6.0F * var6);
      SkijaUi.boldText(canvas, "Evelyn", var7 + 17.0F * var6, 6.0F * var6, 16.0F * var6, -593158, 9.0F * var6);
      float var13 = var8 - 61.0F * var6;
      SkijaUi.text(canvas, "客户端  /  26.1", var7, var13, 11.0F * var6, -3488804, 6.7F * var6);
      SkijaUi.boldText(canvas, "Prism", var7 - 1.0F * var6, var13 + 11.0F * var6, 34.0F * var6, -593158, 34.0F * var6);
      SkijaUi.text(canvas, "棱光", var7 + 0.4F, var13 + 44.0F * var6, 12.0F * var6, -6426396, 8.0F * var6);
      int var14 = homeHit(var1, var2, var3, var4);

      for (int index = 0; index < 4; index++) {
         float var16 = var7 + index % 2 * (var9 + var11);
         float var17 = var8 + index / 2 * (var10 + var11);
         glass(canvas, var16, var17, var9, var10, 4.0F * var6, var14 == index ? var3 : -1.0F, var14 == index ? var4 : -1.0F, 1.0F, false);
         if (index == var5 || index == var14) {
            SkijaUi.rounded(canvas, var16 + 2.0F * var6, var17 + 5.0F * var6, 1.5F * var6, var10 - 10.0F * var6, var6, -6426396);
         }

         SkijaUi.boldText(canvas, HOME[index], var16 + 7.0F * var6, var17 + 2.0F * var6, 12.0F * var6, -593158, 8.0F * var6);
         SkijaUi.text(canvas, HINT[index], var16 + 7.0F * var6, var17 + 13.0F * var6, 8.0F * var6, -3488804, 5.3F * var6);
         line(canvas, var16 + var9 - 12.0F * var6, var17 + var10 / 2.0F, var16 + var9 - 7.0F * var6, var17 + var10 / 2.0F, -6426396, 0.8F * var6);
         line(canvas, var16 + var9 - 9.0F * var6, var17 + var10 / 2.0F - 2.0F * var6, var16 + var9 - 7.0F * var6, var17 + var10 / 2.0F, -6426396, 0.8F * var6);
      }

      float var21 = Math.min(66.0F * var6, var1 * 0.23F);
      float var22 = var1 - hx(var1) - var21;
      float var23 = var2 - 22.0F * var6;
      glass(canvas, var22, var23, var21, 16.0F * var6, 4.0F * var6, var3, var4, 0.9F, false);

      for (int index2 = 5; index2 <= 6; index2++) {
         float var19 = utilityX(var1, var2, index2);
         float var20 = utilityWidth(var1, var2);
         glass(canvas, var19, var23, var20, 16.0F * var6, 4.0F * var6, var3, var4, 0.9F, false);
         SkijaUi.text(
            canvas, index2 == 5 ? "账号管理" : "音乐播放器", var19 + 5.0F * var6, var23, 16.0F * var6, index2 != var5 && index2 != var14 ? -3488804 : -6426396, 6.7F * var6
         );
      }

      SkijaUi.text(canvas, "退出游戏", var22 + 6.0F * var6, var23, 16.0F * var6, var5 == 4 ? -6426396 : -3488804, 6.7F * var6);
   }

   public static void tab(Canvas canvas, float var1, float var2, float var3, float var4, String text, boolean var6, float var7, float var8, boolean var9) {
      boolean var10 = var7 >= var1 && var7 < var1 + var3 && var8 >= var2 && var8 < var2 + var4;
      if (var6 || var10) {
         panelGlass(canvas, var1, var2, var3, var4, 4.0F, var7, var8, 1.0F, var9);
      }

      if (var6) {
         SkijaUi.rounded(canvas, var1 + 5.0F, var2 + var4 - 2.0F, Math.max(1.0F, var3 - 10.0F), 1.2F, 0.6F, var9 ? -12175778 : -6426396);
      }

      float var11 = var3 < 40.0F ? 6.4F : 7.1F;
      float var12 = (var3 - SkijaUi.boldTextWidth(text, var11)) / 2.0F;
      SkijaUi.boldText(canvas, text, var1 + Math.max(1.0F, var12), var2, var4, var9 ? -14410696 : (var6 ? -593158 : -3488804), var11);
   }

   public static void markRow(Canvas canvas, float var1, float var2, float var3, float var4, boolean var5, boolean var6, float var7, boolean var8) {
      if (var5 || var6) {
         int var9 = var8 ? -12175778 : -6426396;
         grad(
            canvas,
            var1 + 5.0F,
            var2 + 1.0F,
            var3 - 10.0F,
            var4 - 2.0F,
            4.0F,
            alpha(var8 ? -4412458 : -11517335, 0.88F * var7),
            alpha(var8 ? -2634776 : -13423287, 0.82F * var7),
            alpha(var8 ? -790278 : -14672587, 0.8F * var7)
         );
         if (var5) {
            SkijaUi.rounded(canvas, var1 + 6.5F, var2 + 4.0F, 1.6F, var4 - 8.0F, 0.8F, alpha(var9, var7));
         }
      }
   }

   public static void editorGrid(Canvas canvas, float var1, float var2, float var3, float var4) {
      SkijaUi.fill(canvas, 0.0F, 0.0F, var1, var2, 1142297383);

      for (int index = 1; index < 4; index++) {
         float var6 = index * var1 * 0.25F;
         line(canvas, var6, 0.0F, var6, var2, 878531702, 0.6F);
      }

      line(canvas, 0.0F, var2 * 0.5F, var1, var2 * 0.5F, 1251378351, 0.7F);
   }

   static {
      for (int index = 0; index <= 136; index++) {
         double var1 = index * Math.PI * 2.0 / 136.0;
         AX[index] = (float)Math.cos(var1);
         AY[index] = (float)Math.sin(var1);
      }

      foilKey = Long.MIN_VALUE;
      HOME = new String[]{"单人游戏", "多人游戏", "游戏设置", "客户端设置"};
      HINT = new String[]{"本地世界", "服务器", "Minecraft", "模块与界面"};
   }

   static float utilityWidth(float var0, float var1) {
      return Math.min(62.0F * homeUnit(var0, var1), var0 * 0.22F);
   }

   static float utilityX(float var0, float var1, int var2) {
      return hx(var0) + (var2 - 5) * (utilityWidth(var0, var1) + 4.0F * homeUnit(var0, var1));
   }

   public static void panelGlass(Canvas canvas, float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, boolean var9) {
      PrismLayers.glass(canvas, var1, var2, var3, var4, var5, var6, var7, var8, var9);
   }

   public static void releaseMenuLayers() {
      PrismLayers.close();
   }

   static void glassBase(Canvas canvas, float var1, float var2, float var3, float var4, float var5, float var6, boolean var7) {
      float var8 = clip(var6);
      int var9 = var7 ? -6718550 : -10794123;
      SkijaUi.rounded(canvas, var1, var2 + 1.6F, var3, var4, var5, alpha(-16185327, var8 * 0.42F));
      grad(
         canvas,
         var1,
         var2,
         var3,
         var4,
         var5,
         alpha(mix(var9, -5469697, 0.45F), var8),
         alpha(mix(var9, -6426396, 0.52F), var8),
         alpha(mix(var9, -1207867, 0.34F), var8)
      );
      grad(
         canvas,
         var1 + 0.8F,
         var2 + 0.8F,
         var3 - 1.6F,
         var4 - 1.6F,
         Math.max(0.0F, var5 - 0.8F),
         alpha(var7 ? -922630 : -13621183, var8),
         alpha(var7 ? -790278 : -15001299, var8),
         alpha(var7 ? -1710350 : -14540746, var8)
      );
   }

   static void glassHighlight(Canvas canvas, float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8) {
      if (!(var3 < 3.0F) && !(var4 < 3.0F) && !(var8 <= 0.0F)) {
         float var9 = var6 < 0.0F ? 0.34F : clip((var6 - var1) / var3);
         float var10 = var7 < 0.0F ? 0.5F : clip((var7 - var2) / var4);
         boolean var11 = var6 >= var1 - 12.0F && var6 <= var1 + var3 + 12.0F && var7 >= var2 - 12.0F && var7 <= var2 + var4 + 12.0F;
         float var12 = clip(var8);
         float var13 = Math.max(3.0F, Math.min(var3 * 0.36F, 32.0F));
         float var14 = var1 + var5 + (var3 - 2.0F * var5) * var9;
         float var15 = var10 <= 0.5F ? var2 + 0.4F : var2 + var4 - 0.8F;
         float var16 = Math.max(var1 + var5, var14 - var13);
         float var17 = Math.min(var1 + var3 - var5, var14 + var13);
         if (var17 > var16 + 1.0F) {
            grad(
               canvas,
               var16,
               var15,
               var17 - var16,
               var11 ? 1.2F : 0.75F,
               0.4F,
               alpha(-6426396, 0.0F),
               alpha(var11 ? -6426396 : -5469697, var12 * (var11 ? 0.94F : 0.55F)),
               alpha(-1207867, 0.0F)
            );
         }

         if (var11) {
            float var18 = var9 < 0.5F ? var1 + 0.4F : var1 + var3 - 0.7F;
            float var19 = var2 + var5 + (var4 - 2.0F * var5) * var10;
            line(canvas, var18, Math.max(var2 + var5, var19 - 6.0F), var18, Math.min(var2 + var4 - var5, var19 + 6.0F), alpha(-6426396, var12 * 0.48F), 0.8F);
         }
      }
   }
}
