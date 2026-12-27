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

   private static void image(Canvas canvas, Image image2, float x, float y, float width, float height, float alpha) {
      blit.setAlphaf(Math.max(0.0F, Math.min(1.0F, alpha)));
      canvas.drawImageRect(
         image2, Rect.makeXYWH(0.0F, 0.0F, image2.getWidth(), image2.getHeight()), Rect.makeXYWH(x, y, width, height), SamplingMode.LINEAR, blit, true
      );
   }

   static void glass(Canvas canvas2, float x, float y, float width, float height, float radius, float hoverX, float hoverY, float alpha, boolean light) {
      if (!(width < 3.0F) && !(height < 3.0F) && !(alpha <= 0.0F)) {
         int density2 = density(canvas2);
         int panelWidth = Math.round(width);
         int panelHeight = Math.round(height);
         int panelRadius = Math.round(radius * 4.0F);
         if (panelWidth >= 3 && panelHeight >= 3 && panelWidth <= 900 && panelHeight <= 800) {
            PrismLayers.Panel panel = new PrismLayers.Panel(panelWidth, panelHeight, panelRadius, density2, light);
            Image image2 = panels.get(panel);
            if (image2 == null) {
               Surface surface = backing(canvas2, (panelWidth + 4) * density2, (panelHeight + 5) * density2);

               try {
                  Canvas canvas = surface.getCanvas();
                  canvas.clear(0);
                  canvas.scale(density2, density2);
                  PrismStyle.glassBase(canvas, 2.0F, 1.0F, panelWidth, panelHeight, panelRadius * 0.25F, 1.0F, light);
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

            image(canvas2, image2, x - 2.0F, y - 1.0F, width + 4.0F, height + 5.0F, alpha);
            PrismStyle.glassHighlight(canvas2, x, y, width, height, radius, hoverX, hoverY, alpha);
         } else {
            PrismStyle.glass(canvas2, x, y, width, height, radius, hoverX, hoverY, alpha, light);
         }
      }
   }

   static void veil(Canvas canvas2, float veilWidth, float veilHeight, float ratioX, float ratioY, float phase, boolean light) {
      int pixelWidth = Math.max(1, Math.round(veilWidth));
      int pixelHeight = Math.max(1, Math.round(veilHeight));
      int density2 = density(canvas2);
      if ((long)pixelWidth * pixelHeight * density2 * density2 > 3500000L) {
         density2 = 1;
      }

      if ((long)pixelWidth * pixelHeight > 3500000L) {
         SkijaUi.fill(canvas2, 0.0F, 0.0F, veilWidth, veilHeight, PrismStyle.alpha(light ? -1646347 : -15724767, light ? 0.82F : 0.83F));
         PrismStyle.threads(canvas2, veilWidth, veilHeight, ratioX, ratioY, phase, light ? 0.23F : 0.35F);
      } else {
         if (threads == null || pixelWidth != width || pixelHeight != height || density2 != threadScale || light != lightThreads) {
            Surface surface = backing(canvas2, (pixelWidth + 20) * density2, (pixelHeight + 20) * density2);

            try {
               Canvas canvas = surface.getCanvas();
               canvas.clear(PrismStyle.alpha(light ? -1646347 : -15724767, light ? 0.82F : 0.83F));
               canvas.scale(density2, density2);
               PrismStyle.threads(canvas, pixelWidth + 20, pixelHeight + 20, 0.5F, 0.5F, 1.3F, light ? 0.23F : 0.35F);
               Image image2 = surface.makeImageSnapshot();
               if (threads != null) {
                  threads.close();
               }

               threads = image2;
               width = pixelWidth;
               height = pixelHeight;
               threadScale = density2;
               lightThreads = light;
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

         float offsetX = -10.0F + (ratioX - 0.5F) * 7.0F + 2.0F * (float)Math.sin(phase);
         float offsetY = -10.0F + (ratioY - 0.5F) * 6.0F + 2.5F * (float)Math.sin(phase * 0.95F);
         int save2 = canvas2.save();

         try {
            canvas2.translate(offsetX, offsetY);
            if (density2 != 1) {
               canvas2.scale(1.0F / density2, 1.0F / density2);
            }

            canvas2.drawImage(threads, 0.0F, 0.0F);
         } finally {
            canvas2.restoreToCount(save2);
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

   private static Surface backing(Canvas canvas, int width, int height) {
      Surface parent = canvas.getSurface();

      try {
         if (parent != null && width <= 4096 && height <= 4096) {
            return parent.makeSurface(width, height);
         }

         return Surface.makeRasterN32Premul(width, height);
      } finally {
         if (parent != null) {
            parent.close();
         }
      }
   }

   private record Panel(int width, int height, int radius, int scale, boolean light) {
   }
}
