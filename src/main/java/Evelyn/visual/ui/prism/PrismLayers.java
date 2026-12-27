package Evelyn.visual.ui.prism;

import Evelyn.visual.render.SkijaUi;
import io.github.humbleui.skija.Canvas;
import io.github.humbleui.skija.Image;
import io.github.humbleui.skija.Paint;
import io.github.humbleui.skija.SamplingMode;
import io.github.humbleui.skija.Surface;
import io.github.humbleui.types.Rect;
import java.util.LinkedHashMap;

final class PrismLayers {
   private static final LinkedHashMap<PrismLayers.Panel, Image> panels = new LinkedHashMap<>(16, 0.75F, true);
   private static int pixels;
   private static Image threads;
   private static int width;
   private static int height;
   private static int threadScale;
   private static boolean lightThreads;
   private static final Paint blit = new Paint().setAntiAlias(true);

   private PrismLayers() {
   }

   private static int density(Canvas canvas) {
      float[] array = canvas.getLocalToDeviceAsMatrix33().getMat();
      return Math.max(1, Math.min(2, Math.round(Math.max(Math.abs(array[0]), Math.abs(array[4])))));
   }

   private static void image(Canvas canvas, Image image2, float var2, float var3, float var4, float var5, float var6) {
      blit.setAlphaf(Math.max(0.0F, Math.min(1.0F, var6)));
      canvas.drawImageRect(
         image2, Rect.makeXYWH(0.0F, 0.0F, image2.getWidth(), image2.getHeight()), Rect.makeXYWH(var2, var3, var4, var5), SamplingMode.LINEAR, blit, true
      );
   }

   static void glass(Canvas canvas2, float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, boolean var9) {
      if (!(var3 < 3.0F) && !(var4 < 3.0F) && !(var8 <= 0.0F)) {
         int var10 = density(canvas2);
         int var11 = Math.round(var3);
         int var12 = Math.round(var4);
         int var13 = Math.round(var5 * 4.0F);
         if (var11 >= 3 && var12 >= 3 && var11 <= 900 && var12 <= 800) {
            PrismLayers.Panel panel = new PrismLayers.Panel(var11, var12, var13, var10, var9);
            Image image2 = panels.get(panel);
            if (image2 == null) {
               Surface surface = backing(canvas2, (var11 + 4) * var10, (var12 + 5) * var10);

               try {
                  Canvas canvas = surface.getCanvas();
                  canvas.clear(0);
                  canvas.scale(var10, var10);
                  PrismStyle.glassBase(canvas, 2.0F, 1.0F, var11, var12, var13 * 0.25F, 1.0F, var9);
                  image2 = surface.makeImageSnapshot();
               } catch (Throwable error2) {
                  if (surface != null) {
                     try {
                        surface.close();
                     } catch (Throwable error) {
                        error2.addSuppressed(error);
                     }
                  }

                  throw error2;
               }

               if (surface != null) {
                  surface.close();
               }

               panels.put(panel, image2);
               pixels = pixels + image2.getWidth() * image2.getHeight();

               while (panels.size() > 12 || pixels > 2000000 && panels.size() > 1) {
                  Image image3 = panels.pollFirstEntry().getValue();
                  pixels = pixels - image3.getWidth() * image3.getHeight();
                  image3.close();
               }
            }

            image(canvas2, image2, var1 - 2.0F, var2 - 1.0F, var3 + 4.0F, var4 + 5.0F, var8);
            PrismStyle.glassHighlight(canvas2, var1, var2, var3, var4, var5, var6, var7, var8);
         } else {
            PrismStyle.glass(canvas2, var1, var2, var3, var4, var5, var6, var7, var8, var9);
         }
      }
   }

   static void veil(Canvas canvas2, float var1, float var2, float var3, float var4, float var5, boolean var6) {
      int var7 = Math.max(1, Math.round(var1));
      int var8 = Math.max(1, Math.round(var2));
      int var9 = density(canvas2);
      if ((long)var7 * var8 * var9 * var9 > 3500000L) {
         var9 = 1;
      }

      if ((long)var7 * var8 > 3500000L) {
         SkijaUi.fill(canvas2, 0.0F, 0.0F, var1, var2, PrismStyle.alpha(var6 ? -1646347 : -15724767, var6 ? 0.82F : 0.83F));
         PrismStyle.threads(canvas2, var1, var2, var3, var4, var5, var6 ? 0.23F : 0.35F);
      } else {
         if (threads == null || var7 != width || var8 != height || var9 != threadScale || var6 != lightThreads) {
            Surface surface = backing(canvas2, (var7 + 20) * var9, (var8 + 20) * var9);

            try {
               Canvas canvas = surface.getCanvas();
               canvas.clear(PrismStyle.alpha(var6 ? -1646347 : -15724767, var6 ? 0.82F : 0.83F));
               canvas.scale(var9, var9);
               PrismStyle.threads(canvas, var7 + 20, var8 + 20, 0.5F, 0.5F, 1.3F, var6 ? 0.23F : 0.35F);
               Image image2 = surface.makeImageSnapshot();
               if (threads != null) {
                  threads.close();
               }

               threads = image2;
               width = var7;
               height = var8;
               threadScale = var9;
               lightThreads = var6;
            } catch (Throwable error) {
               if (surface != null) {
                  try {
                     surface.close();
                  } catch (Throwable error2) {
                     error.addSuppressed(error2);
                  }
               }

               throw error;
            }

            if (surface != null) {
               surface.close();
            }
         }

         float var20 = -10.0F + (var3 - 0.5F) * 7.0F + 2.0F * (float)Math.sin(var5);
         float var21 = -10.0F + (var4 - 0.5F) * 6.0F + 2.5F * (float)Math.sin(var5 * 0.95F);
         int var22 = canvas2.save();

         try {
            canvas2.translate(var20, var21);
            if (var9 != 1) {
               canvas2.scale(1.0F / var9, 1.0F / var9);
            }

            canvas2.drawImage(threads, 0.0F, 0.0F);
         } finally {
            canvas2.restoreToCount(var22);
         }
      }
   }

   static void close() {
      for (Image image2 : panels.values()) {
         image2.close();
      }

      panels.clear();
      pixels = 0;
      if (threads != null) {
         threads.close();
         threads = null;
      }
   }

   private static Surface backing(Canvas canvas, int var1, int var2) {
      Surface surface2 = canvas.getSurface();

      Surface surface;
      label44: {
         try {
            if (surface2 != null && var1 <= 4096 && var2 <= 4096) {
               surface = surface2.makeSurface(var1, var2);
               break label44;
            }
         } catch (Throwable error) {
            if (surface2 != null) {
               try {
                  surface2.close();
               } catch (Throwable error2) {
                  error.addSuppressed(error2);
               }
            }

            throw error;
         }

         if (surface2 != null) {
            surface2.close();
         }

         return Surface.makeRasterN32Premul(var1, var2);
      }

      if (surface2 != null) {
         surface2.close();
      }

      return surface;
   }

   private record Panel(int w, int h, int radius, int scale, boolean light) {
   }
}
