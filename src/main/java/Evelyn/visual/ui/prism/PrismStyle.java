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
   private static final Paint FILL_PAINT = new Paint().setAntiAlias(true).setDither(true);
   private static final Paint ST = new Paint().setAntiAlias(true).setMode(PaintMode.STROKE).setStrokeWidth(1.0F);
   private static final int RING_SEGMENTS = 136;
   private static final float[][] MESH_X = new float[33][137];
   private static final float[][] MESH_Y = new float[33][137];
   private static final float[] AX = new float[137];
   private static final float[] AY = new float[137];
   private static Picture foil;
   private static long foilKey;
   private static final String[] HOME;
   private static final String[] HINT;

   private PrismStyle() {
   }

   public static int alpha(int color, float opacity) {
      return Math.clamp(Math.round(opacity * 255.0F), 0, 255) << 24 | color & 16777215;
   }

   public static float clip(float progress) {
      return Math.max(0.0F, Math.min(1.0F, progress));
   }

   public static int mix(int startColor, int endColor, float progress) {
      progress = clip(progress);
      return 0xFF000000
         | Math.round((startColor >> 16 & 0xFF) * (1.0F - progress) + (endColor >> 16 & 0xFF) * progress) << 16
         | Math.round((startColor >> 8 & 0xFF) * (1.0F - progress) + (endColor >> 8 & 0xFF) * progress) << 8
         | Math.round((startColor & 0xFF) * (1.0F - progress) + (endColor & 0xFF) * progress);
   }

   private static int spectral(float hue) {
      hue -= (float)Math.floor(hue);
      float scaledHue = hue * 4.0F;
      int segment = (int)scaledHue;
      float blend = scaledHue - segment;
      blend = blend * blend * (3.0F - 2.0F * blend);

      return switch (segment) {
         case 0 -> mix(-5469697, -6426396, blend);
         case 1 -> mix(-6426396, -593158, blend);
         case 2 -> mix(-593158, -1207867, blend);
         default -> mix(-1207867, -5469697, blend);
      };
   }

   private static void line(Canvas canvas, float x1, float y1, float x2, float y2, int color, float thickness) {
      ST.setColor(color).setStrokeWidth(thickness);
      canvas.drawLine(x1, y1, x2, y2, ST);
   }

   private static void grad(Canvas canvas, float x, float y, float width, float height, float radius, int startColor, int midColor, int endColor) {
      if (!(width <= 0.0F) && !(height <= 0.0F)) {
         try {
            Shader shader = Shader.makeLinearGradient(x, y, x + width, y + height, new int[]{startColor, midColor, endColor});

            try {
               FILL_PAINT.setColor(-1).setShader(shader);
               canvas.drawRRect(RRect.makeXYWH(x, y, width, height, radius), FILL_PAINT);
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
            FILL_PAINT.setShader(null);
         }
      }
   }

   private static void glow(Canvas canvas, float x, float y, float radius, int color, float alpha) {
      if (!(radius < 1.0F)) {
         try {
            Shader shader = Shader.makeRadialGradient(x, y, radius, new int[]{alpha(color, alpha), alpha(color, alpha * 0.35F), alpha(color, 0.0F)});

            try {
               FILL_PAINT.setColor(-1).setShader(shader);
               canvas.drawCircle(x, y, radius, FILL_PAINT);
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
            FILL_PAINT.setShader(null);
         }
      }
   }

   public static void glass(Canvas canvas, float x, float y, float width, float height, float radius, float hoverX, float hoverY, float alpha, boolean light) {
      if (!(width < 3.0F) && !(height < 3.0F) && !(alpha <= 0.0F)) {
         glassBase(canvas, x, y, width, height, radius, alpha, light);
         glassHighlight(canvas, x, y, width, height, radius, hoverX, hoverY, alpha);
      }
   }

   public static float phase() {
      return EvelynUiPolicy.TOUCH ? 1.3F : (float)(System.nanoTime() % 48000000000L) / 1.0E9F * 0.1308997F;
   }

   public static void backdrop(Canvas canvas, float width, float height, float pointerX, float pointerY, boolean useVeil, boolean light) {
      if (!(width < 2.0F) && !(height < 2.0F)) {
         float phase2 = phase();
         float ratioX = EvelynUiPolicy.TOUCH ? 0.52F : clip(pointerX / width);
         float ratioY = EvelynUiPolicy.TOUCH ? 0.44F : clip(pointerY / height);
         boolean hasImage = !useVeil && MenuBackgroundSettings.prismImage(canvas, width, height, pointerX, pointerY);
         if (!useVeil && !hasImage) {
            grad(canvas, 0.0F, 0.0F, width, height, 0.0F, -15724767, -15265497, -15723483);
            glow(canvas, width * 0.73F, height * 0.4F, Math.max(width * 0.39F, height * 0.65F), -5469697, 0.22F);
            glow(canvas, width * 0.91F, height * 0.78F, width * 0.38F, -12728637, 0.15F);
         }

         if (useVeil) {
            PrismLayers.veil(canvas, width, height, ratioX, ratioY, phase2, light);
         } else {
            threads(canvas, width, height, ratioX, ratioY, phase2, 0.83F);
         }
      }
   }

   static void threads(Canvas canvas, float width, float height, float ratioX, float ratioY, float phase, float opacity) {
      int lineCount = EvelynUiPolicy.TOUCH ? 10 : 23;

      for (int index = 0; index < lineCount; index++) {
         float progress = (float)index / (lineCount - 1);
         float offsetY = (ratioY - 0.5F) * 0.09F;
         float offsetX = (ratioX - 0.5F) * 0.065F;
         PathBuilder pathBuilder = new PathBuilder();

         try {
            pathBuilder.moveTo(-0.08F * width, height * (0.7F + 0.21F * progress));
            pathBuilder.cubicTo(
               width * (0.2F + offsetX),
               height * (0.86F - 0.2F * progress),
               width * 0.34F,
               height * (0.12F + 0.46F * progress + offsetY),
               width * 0.58F,
               height * (0.48F + 0.13F * progress + 0.035F * (float)Math.sin(phase + progress * 3.0F))
            );
            pathBuilder.cubicTo(
               width * 0.76F,
               height * (0.75F - 0.58F * progress + offsetY),
               width * (0.91F + offsetX),
               height * (0.34F - 0.19F * progress),
               width * 1.1F,
               height * (0.02F + 0.2F * progress)
            );
            Path path = pathBuilder.detach();

            try {
               ST.setColor(alpha(spectral(0.06F + 0.61F * progress), (0.12F + 0.39F * (1.0F - progress)) * opacity)).setStrokeWidth(0.42F + 0.24F * (1.0F - progress));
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

   private static void sculpture(Canvas canvas2, float centerX, float centerY, float size, float pointerX, float pointerY) {
      if (!(size < 10.0F)) {
         if (EvelynUiPolicy.TOUCH) {
            pointerX = 0.53F;
            pointerY = 0.44F;
         }

         int stepX = Math.round(clip(pointerX) * 24.0F);
         int stepY = Math.round(clip(pointerY) * 24.0F);
         long now = EvelynUiPolicy.TOUCH ? 0L : System.nanoTime() / 140000000L * 1024L + stepX * 32L + stepY;
         if (foil == null || now != foilKey) {
            PictureRecorder pictureRecorder = new PictureRecorder();

            try {
               Canvas canvas = pictureRecorder.beginRecording(Rect.makeXYWH(-156.0F, -156.0F, 312.0F, 312.0F));
               recordSculpture(canvas, 0.0F, 0.0F, 112.0F, stepX / 24.0F, stepY / 24.0F);
               Picture picture2 = pictureRecorder.finishRecordingAsPicture();
               Picture picture = foil;
               foil = picture2;
               foilKey = now;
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

         int save2 = canvas2.save();

         try {
            canvas2.translate(centerX, centerY);
            canvas2.scale(size / 112.0F, size / 112.0F);
            canvas2.drawPicture(foil);
         } finally {
            canvas2.restoreToCount(save2);
         }
      }
   }

   private static void recordSculpture(Canvas canvas, float centerX, float centerY, float radius, float pointerX, float pointerY) {
      if (!(radius < 10.0F)) {
         float phase2 = phase();
         float tilt = -0.3F + 0.14F * (float)Math.sin(phase2) + (pointerX - 0.5F) * 0.16F;
         float cosTilt = (float)Math.cos(tilt);
         float sinTilt = (float)Math.sin(tilt);
         int ringCount = EvelynUiPolicy.TOUCH ? 16 : 30;
         int segmentCount = EvelynUiPolicy.TOUCH ? 68 : 136;
         glow(canvas, centerX, centerY, radius * 1.12F, -6786076, 0.17F);

         for (int index = 0; index <= ringCount; index++) {
            float ringFraction = (float)index / ringCount;
            float ringOffset = 2.0F * ringFraction - 1.0F;

            for (int index6 = 0; index6 <= segmentCount; index6++) {
               int seamIndex = index6 * 136 / segmentCount;
               float angle = seamIndex * 6.283185F / 136.0F;
               float profile = 0.85F + 0.055F * (float)Math.cos(3.0F * angle + 0.38F * phase2);
               float ringRadius = profile + ringOffset * (0.22F + 0.045F * (float)Math.sin(3.0F * angle + phase2 * 0.47F));
               float depth = 0.24F * (float)Math.sin(2.0F * angle + 0.46F * phase2)
                  + ringOffset * 0.28F * (float)Math.cos(2.0F * angle + 0.7F * phase2)
                  + 0.065F * (1.0F - ringOffset * ringOffset);
               float localX = ringRadius * AX[seamIndex];
               float localY = ringRadius * AY[seamIndex] * (0.65F + 0.045F * (pointerY - 0.5F)) + depth;
               MESH_X[index][index6] = centerX + radius * (localX * cosTilt - localY * sinTilt);
               MESH_Y[index][index6] = centerY + radius * (localX * sinTilt + localY * cosTilt);
            }
         }

         for (int index4 = 0; index4 < ringCount; index4++) {
            float rowFraction = (index4 + 0.5F) / ringCount;

            for (int index3 = 0; index3 < 12; index3++) {
               int startIndex = index3 * segmentCount / 12;
               int endIndex = (index3 + 1) * segmentCount / 12;
               float sliceAngle = (index3 + 0.5F) / 12.0F * 6.283185F;
               float hue = 0.18F + 0.36F * rowFraction + 0.25F * (float)Math.sin(sliceAngle + 0.6 * phase2) + 0.08F * (float)Math.sin(2.0F * sliceAngle - 1.2 * rowFraction);
               float highlightFactor = (float)Math.pow(0.5 + 0.5 * Math.cos(15.0F * rowFraction + 3.0 * Math.sin(sliceAngle + 0.4 * phase2)), 4.0);
               int mix2 = mix(-14607554, spectral(hue), 0.48F + 0.43F * highlightFactor);
               if ((index4 + 1) % 6 == 0) {
                  mix2 = mix(mix2, -593158, 0.24F);
               }

               if (index4 == 0 || index4 == ringCount - 1) {
                  mix2 = mix(mix2, -593158, 0.42F);
               }

               PathBuilder pathBuilder2 = new PathBuilder();

               try {
                  pathBuilder2.moveTo(MESH_X[index4][startIndex], MESH_Y[index4][startIndex]);

                  for (int index2 = startIndex + 1; index2 <= endIndex; index2++) {
                     pathBuilder2.lineTo(MESH_X[index4][index2], MESH_Y[index4][index2]);
                  }

                  for (int index8 = endIndex; index8 >= startIndex; index8--) {
                     pathBuilder2.lineTo(MESH_X[index4 + 1][index8], MESH_Y[index4 + 1][index8]);
                  }

                  pathBuilder2.closePath();
                  Path path = pathBuilder2.detach();

                  try {
                     FILL_PAINT.setColor(mix2);
                     canvas.drawPath(path, FILL_PAINT);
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

         int stride = EvelynUiPolicy.TOUCH ? 3 : 2;

         for (int index7 = 0; index7 < segmentCount; index7 += stride) {
            float meridianAngle = index7 * 6.283185F / segmentCount;
            int alpha2 = alpha(spectral(0.3F + (float)Math.sin(meridianAngle) * 0.24F), 0.2F + 0.27F * (0.5F + 0.5F * (float)Math.cos(2.0F * meridianAngle + phase2)));
            PathBuilder pathBuilder = new PathBuilder();

            try {
               pathBuilder.moveTo(MESH_X[0][index7], MESH_Y[0][index7]);

               for (int index5 = 1; index5 <= ringCount; index5++) {
                  pathBuilder.lineTo(MESH_X[index5][index7], MESH_Y[index5][index7]);
               }

               Path path2 = pathBuilder.detach();

               try {
                  ST.setColor(alpha2).setStrokeWidth(0.48F);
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

   public static void emblem(Canvas canvas, float centerX, float centerY, float radius) {
      for (int index = 0; index < 3; index++) {
         int save2 = canvas.save();
         canvas.translate(centerX, centerY);
         canvas.rotate(-28 + 60 * index);
         ST.setColor(index == 1 ? -6426396 : (index == 0 ? -5469697 : -1207867)).setStrokeWidth(Math.max(0.65F, radius * 0.12F));
         canvas.drawOval(Rect.makeXYWH(-radius, -radius * 0.39F, 2.0F * radius, radius * 0.78F), ST);
         canvas.restoreToCount(save2);
      }
   }

   private static float homeUnit(float width, float height) {
      return Math.min(1.3F, Math.min(width < 300.0F ? width / 235.0F : width / 320.0F, height / 212.0F));
   }

   private static float hx(float width) {
      return Math.max(9.0F, width * 0.073F);
   }

   private static float hy(float width, float height) {
      return height * 0.57F;
   }

   private static float hw(float width, float height) {
      return (width < 300.0F ? 99 : 108) * homeUnit(width, height);
   }

   public static int homeHit(float width, float height, float mouseX, float mouseY) {
      float hx2 = hx(width);
      float hy2 = hy(width, height);
      float homeUnit2 = homeUnit(width, height);
      float hw2 = hw(width, height);
      float tileHeight = 24.0F * homeUnit2;
      float gap = 5.0F * homeUnit2;

      for (int index2 = 0; index2 < 4; index2++) {
         float tileX = hx2 + index2 % 2 * (hw2 + gap);
         float tileY = hy2 + index2 / 2 * (tileHeight + gap);
         if (mouseX >= tileX && mouseX < tileX + hw2 && mouseY >= tileY && mouseY < tileY + tileHeight) {
            return index2;
         }
      }

      float exitWidth = Math.min(66.0F * homeUnit2, width * 0.23F);
      float exitX = width - hx(width) - exitWidth;
      float exitY = height - 22.0F * homeUnit2;
      if (mouseY < exitY || mouseY >= exitY + 16.0F * homeUnit2) {
         return -1;
      }

      if (mouseX >= exitX && mouseX < exitX + exitWidth) {
         return 4;
      }

      for (int index = 5; index <= 6; index++) {
         float utilityX2 = utilityX(width, height, index);
         if (mouseX >= utilityX2 && mouseX < utilityX2 + utilityWidth(width, height)) {
            return index;
         }
      }

      return -1;
   }

   public static void home(Canvas canvas, float width, float height, float mouseX, float mouseY, int selectedIndex) {
      backdrop(canvas, width, height, mouseX, mouseY, false, false);
      float homeUnit2 = homeUnit(width, height);
      float hx2 = hx(width);
      float hy2 = hy(width, height);
      float hw2 = hw(width, height);
      float tileHeight = 24.0F * homeUnit2;
      float gap = 5.0F * homeUnit2;
      float sculptureSize = Math.min(width * 0.24F, height * 0.375F);
      sculpture(canvas, width * 0.748F, height * 0.408F, sculptureSize, clip(mouseX / width), clip(mouseY / height));
      emblem(canvas, hx2 + 6.0F * homeUnit2, 14.0F * homeUnit2, 6.0F * homeUnit2);
      SkijaUi.boldText(canvas, "Evelyn", hx2 + 17.0F * homeUnit2, 6.0F * homeUnit2, 16.0F * homeUnit2, -593158, 9.0F * homeUnit2);
      float subtitleY = hy2 - 61.0F * homeUnit2;
      SkijaUi.text(canvas, "客户端  /  26.1", hx2, subtitleY, 11.0F * homeUnit2, -3488804, 6.7F * homeUnit2);
      SkijaUi.boldText(canvas, "Prism", hx2 - 1.0F * homeUnit2, subtitleY + 11.0F * homeUnit2, 34.0F * homeUnit2, -593158, 34.0F * homeUnit2);
      SkijaUi.text(canvas, "棱光", hx2 + 0.4F, subtitleY + 44.0F * homeUnit2, 12.0F * homeUnit2, -6426396, 8.0F * homeUnit2);
      int homeHit2 = homeHit(width, height, mouseX, mouseY);

      for (int index = 0; index < 4; index++) {
         float tileX = hx2 + index % 2 * (hw2 + gap);
         float tileY = hy2 + index / 2 * (tileHeight + gap);
         glass(canvas, tileX, tileY, hw2, tileHeight, 4.0F * homeUnit2, homeHit2 == index ? mouseX : -1.0F, homeHit2 == index ? mouseY : -1.0F, 1.0F, false);
         if (index == selectedIndex || index == homeHit2) {
            SkijaUi.rounded(canvas, tileX + 2.0F * homeUnit2, tileY + 5.0F * homeUnit2, 1.5F * homeUnit2, tileHeight - 10.0F * homeUnit2, homeUnit2, -6426396);
         }

         SkijaUi.boldText(canvas, HOME[index], tileX + 7.0F * homeUnit2, tileY + 2.0F * homeUnit2, 12.0F * homeUnit2, -593158, 8.0F * homeUnit2);
         SkijaUi.text(canvas, HINT[index], tileX + 7.0F * homeUnit2, tileY + 13.0F * homeUnit2, 8.0F * homeUnit2, -3488804, 5.3F * homeUnit2);
         line(canvas, tileX + hw2 - 12.0F * homeUnit2, tileY + tileHeight / 2.0F, tileX + hw2 - 7.0F * homeUnit2, tileY + tileHeight / 2.0F, -6426396, 0.8F * homeUnit2);
         line(canvas, tileX + hw2 - 9.0F * homeUnit2, tileY + tileHeight / 2.0F - 2.0F * homeUnit2, tileX + hw2 - 7.0F * homeUnit2, tileY + tileHeight / 2.0F, -6426396, 0.8F * homeUnit2);
      }

      float exitWidth = Math.min(66.0F * homeUnit2, width * 0.23F);
      float exitX = width - hx(width) - exitWidth;
      float exitY = height - 22.0F * homeUnit2;
      glass(canvas, exitX, exitY, exitWidth, 16.0F * homeUnit2, 4.0F * homeUnit2, mouseX, mouseY, 0.9F, false);

      for (int index2 = 5; index2 <= 6; index2++) {
         float utilityX2 = utilityX(width, height, index2);
         float utilityWidth2 = utilityWidth(width, height);
         glass(canvas, utilityX2, exitY, utilityWidth2, 16.0F * homeUnit2, 4.0F * homeUnit2, mouseX, mouseY, 0.9F, false);
         SkijaUi.text(
            canvas, index2 == 5 ? "账号管理" : "音乐播放器", utilityX2 + 5.0F * homeUnit2, exitY, 16.0F * homeUnit2, index2 != selectedIndex && index2 != homeHit2 ? -3488804 : -6426396, 6.7F * homeUnit2
         );
      }

      SkijaUi.text(canvas, "退出游戏", exitX + 6.0F * homeUnit2, exitY, 16.0F * homeUnit2, selectedIndex == 4 ? -6426396 : -3488804, 6.7F * homeUnit2);
   }

   public static void tab(Canvas canvas, float x, float y, float width, float height, String text, boolean selected, float mouseX, float mouseY, boolean light) {
      boolean hovered = mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
      if (selected || hovered) {
         panelGlass(canvas, x, y, width, height, 4.0F, mouseX, mouseY, 1.0F, light);
      }

      if (selected) {
         SkijaUi.rounded(canvas, x + 5.0F, y + height - 2.0F, Math.max(1.0F, width - 10.0F), 1.2F, 0.6F, light ? -12175778 : -6426396);
      }

      float fontSize = width < 40.0F ? 6.4F : 7.1F;
      float textOffsetX = (width - SkijaUi.boldTextWidth(text, fontSize)) / 2.0F;
      SkijaUi.boldText(canvas, text, x + Math.max(1.0F, textOffsetX), y, height, light ? -14410696 : (selected ? -593158 : -3488804), fontSize);
   }

   public static void markRow(Canvas canvas, float x, float y, float width, float height, boolean selected, boolean hovered, float opacity, boolean light) {
      if (selected || hovered) {
         int indicatorColor = light ? -12175778 : -6426396;
         grad(
            canvas,
            x + 5.0F,
            y + 1.0F,
            width - 10.0F,
            height - 2.0F,
            4.0F,
            alpha(light ? -4412458 : -11517335, 0.88F * opacity),
            alpha(light ? -2634776 : -13423287, 0.82F * opacity),
            alpha(light ? -790278 : -14672587, 0.8F * opacity)
         );
         if (selected) {
            SkijaUi.rounded(canvas, x + 6.5F, y + 4.0F, 1.6F, height - 8.0F, 0.8F, alpha(indicatorColor, opacity));
         }
      }
   }

   public static void editorGrid(Canvas canvas, float width, float height, float mouseX, float mouseY) {
      SkijaUi.fill(canvas, 0.0F, 0.0F, width, height, 1142297383);

      for (int index = 1; index < 4; index++) {
         float lineX = index * width * 0.25F;
         line(canvas, lineX, 0.0F, lineX, height, 878531702, 0.6F);
      }

      line(canvas, 0.0F, height * 0.5F, width, height * 0.5F, 1251378351, 0.7F);
   }

   static {
      for (int index = 0; index <= 136; index++) {
         double angle = index * Math.PI * 2.0 / 136.0;
         AX[index] = (float)Math.cos(angle);
         AY[index] = (float)Math.sin(angle);
      }

      foilKey = Long.MIN_VALUE;
      HOME = new String[]{"单人游戏", "多人游戏", "游戏设置", "客户端设置"};
      HINT = new String[]{"本地世界", "服务器", "Minecraft", "模块与界面"};
   }

   static float utilityWidth(float width, float height) {
      return Math.min(62.0F * homeUnit(width, height), width * 0.22F);
   }

   static float utilityX(float width, float height, int index) {
      return hx(width) + (index - 5) * (utilityWidth(width, height) + 4.0F * homeUnit(width, height));
   }

   public static void panelGlass(Canvas canvas, float x, float y, float width, float height, float radius, float hoverX, float hoverY, float alpha, boolean light) {
      PrismLayers.glass(canvas, x, y, width, height, radius, hoverX, hoverY, alpha, light);
   }

   public static void releaseMenuLayers() {
      PrismLayers.close();
   }

   static void glassBase(Canvas canvas, float x, float y, float width, float height, float radius, float alpha, boolean light) {
      float clampedAlpha = clip(alpha);
      int baseColor = light ? -6718550 : -10794123;
      SkijaUi.rounded(canvas, x, y + 1.6F, width, height, radius, alpha(-16185327, clampedAlpha * 0.42F));
      grad(
         canvas,
         x,
         y,
         width,
         height,
         radius,
         alpha(mix(baseColor, -5469697, 0.45F), clampedAlpha),
         alpha(mix(baseColor, -6426396, 0.52F), clampedAlpha),
         alpha(mix(baseColor, -1207867, 0.34F), clampedAlpha)
      );
      grad(
         canvas,
         x + 0.8F,
         y + 0.8F,
         width - 1.6F,
         height - 1.6F,
         Math.max(0.0F, radius - 0.8F),
         alpha(light ? -922630 : -13621183, clampedAlpha),
         alpha(light ? -790278 : -15001299, clampedAlpha),
         alpha(light ? -1710350 : -14540746, clampedAlpha)
      );
   }

   static void glassHighlight(Canvas canvas, float x, float y, float width, float height, float radius, float hoverX, float hoverY, float alpha) {
      if (!(width < 3.0F) && !(height < 3.0F) && !(alpha <= 0.0F)) {
         float hoverRatioX = hoverX < 0.0F ? 0.34F : clip((hoverX - x) / width);
         float hoverRatioY = hoverY < 0.0F ? 0.5F : clip((hoverY - y) / height);
         boolean hovered = hoverX >= x - 12.0F && hoverX <= x + width + 12.0F && hoverY >= y - 12.0F && hoverY <= y + height + 12.0F;
         float clampedAlpha = clip(alpha);
         float glowHalfWidth = Math.max(3.0F, Math.min(width * 0.36F, 32.0F));
         float glowCenterX = x + radius + (width - 2.0F * radius) * hoverRatioX;
         float glowY = hoverRatioY <= 0.5F ? y + 0.4F : y + height - 0.8F;
         float glowLeft = Math.max(x + radius, glowCenterX - glowHalfWidth);
         float glowRight = Math.min(x + width - radius, glowCenterX + glowHalfWidth);
         if (glowRight > glowLeft + 1.0F) {
            grad(
               canvas,
               glowLeft,
               glowY,
               glowRight - glowLeft,
               hovered ? 1.2F : 0.75F,
               0.4F,
               alpha(-6426396, 0.0F),
               alpha(hovered ? -6426396 : -5469697, clampedAlpha * (hovered ? 0.94F : 0.55F)),
               alpha(-1207867, 0.0F)
            );
         }

         if (hovered) {
            float edgeX = hoverRatioX < 0.5F ? x + 0.4F : x + width - 0.7F;
            float edgeY = y + radius + (height - 2.0F * radius) * hoverRatioY;
            line(canvas, edgeX, Math.max(y + radius, edgeY - 6.0F), edgeX, Math.min(y + height - radius, edgeY + 6.0F), alpha(-6426396, clampedAlpha * 0.48F), 0.8F);
         }
      }
   }
}
