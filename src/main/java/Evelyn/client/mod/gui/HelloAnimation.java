package Evelyn.client.mod.gui;

import Evelyn.client.api.utils.render.GuiDrawing;
import Evelyn.client.api.utils.render.Render2DUtil;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.ByteBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.jetbrains.skija.Canvas;
import org.jetbrains.skija.FilterTileMode;
import org.jetbrains.skija.Image;
import org.jetbrains.skija.ImageFilter;
import org.jetbrains.skija.Matrix33;
import org.jetbrains.skija.Paint;
import org.jetbrains.skija.PaintMode;
import org.jetbrains.skija.PaintStrokeCap;
import org.jetbrains.skija.PaintStrokeJoin;
import org.jetbrains.skija.Path;
import org.jetbrains.skija.PathMeasure;
import org.jetbrains.skija.Shader;
import org.jetbrains.skija.Surface;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;
import org.joml.Matrix3x2fc;

public class HelloAnimation {
   private static final long PHASE_WAIT_END = 250L;
   private static final long PHASE_WRITE_END = 1900L;
   private static final long PHASE_HOLD_END = 2500L;
   private static final long PHASE_FADE_OUT_END = 3200L;
   public static final long TOTAL_DURATION = 3200L;
   private static final long RASTER_FRAME_NANOS = 33333333L;
   private static final int MAX_TEXTURE_WIDTH = 960;
   private static final float HELLO_SCALE_RATIO = 0.45F;
   private static final float PADDING = 30.0F;
   private static final String SVG_HELLO_COMPLETE = "M208,338c38-16.67,73.74-45.72,97.33-66,21.33-18.33,32.67-35.67,37.33-52.67C347.12,203.12,344,192,332,192c-11,0-21,10.33-24.94,27.68-4.52,19.89-22.06,107.82-29.39,149,15.67-72.33,36.33-81.33,53.67-81.33,22.33,0,24.67,18.67,19.42,39-5.43,21.07-7.42,44.32,17.91,44.32,18,0,35.53-8.17,52.67-20,14-9.67,23-24,23-40,0-13.42,-8-23.33-20.67-23.33s-24.33,12-24.33,33.33c0,27,16.33,48,44,48,25.67,0,47.67-19.67,62-44.67,13.61-23.74,30.67-64.67,33.33-92.67s-5.33-36-18.67-36-24.67,17.33-28.67,43.33S486,302,491.33,330s28,37.67,46,37.67,38.17-15.67,52-37c16.54-25.51,35.87-67.45,38.67-102,2-24.67-8.67-33.33-20-33.33-14.67,0-23.33,13.33-28,38-4.5,23.81,-8,64-2,94,4.64,23.21,25.33,40.33,44.67,40.33s32.67-19,36.67-42.33 M697.33,287.33C672,287.33,661.33,305,659,327c-2.81,26.54,10.33,41.67,29.67,41.67,22,0,34.54-20.78,36.67-40.67,2-18.67-7.39-39.13,-28-40.67 M714.8,295.12c12.11,12.26,43.53,9.55,56.53-5.79";
   private static final float SVG_MIN_X = 199.0F;
   private static final float SVG_MIN_Y = 183.0F;
   private static final float SVG_WIDTH = 582.0F;
   private static final float SVG_HEIGHT = 197.0F;
   private static final float CANVAS_W = 642.0F;
   private static final float CANVAS_H = 257.0F;
   private final Path helloPath;
   private final float totalLength;
   private final long startTimeNanos;
   private boolean finished = false;
   private Surface surface = null;
   private int surfaceW = 0;
   private int surfaceH = 0;
   private Identifier cachedTexId = null;
   private NativeImage cachedNativeImage = null;
   private DynamicTexture cachedTexture = null;
   private long lastRasterUpdateNanos = Long.MIN_VALUE;
   private float lastRasterProgress = -1.0F;

   public HelloAnimation() {
      this.startTimeNanos = System.nanoTime();
      this.helloPath = this.buildHelloPath();
      this.totalLength = this.measureTotalLength(this.helloPath);
   }

   public boolean isFinished() {
      return this.finished;
   }

   public void skip() {
      if (!this.finished) {
         this.finished = true;
         this.cleanup();
      }
   }

   private Path buildHelloPath() {
      try {
         Path path = Path.makeFromSVGString(
            "M208,338c38-16.67,73.74-45.72,97.33-66,21.33-18.33,32.67-35.67,37.33-52.67C347.12,203.12,344,192,332,192c-11,0-21,10.33-24.94,27.68-4.52,19.89-22.06,107.82-29.39,149,15.67-72.33,36.33-81.33,53.67-81.33,22.33,0,24.67,18.67,19.42,39-5.43,21.07-7.42,44.32,17.91,44.32,18,0,35.53-8.17,52.67-20,14-9.67,23-24,23-40,0-13.42,-8-23.33-20.67-23.33s-24.33,12-24.33,33.33c0,27,16.33,48,44,48,25.67,0,47.67-19.67,62-44.67,13.61-23.74,30.67-64.67,33.33-92.67s-5.33-36-18.67-36-24.67,17.33-28.67,43.33S486,302,491.33,330s28,37.67,46,37.67,38.17-15.67,52-37c16.54-25.51,35.87-67.45,38.67-102,2-24.67-8.67-33.33-20-33.33-14.67,0-23.33,13.33-28,38-4.5,23.81,-8,64-2,94,4.64,23.21,25.33,40.33,44.67,40.33s32.67-19,36.67-42.33 M697.33,287.33C672,287.33,661.33,305,659,327c-2.81,26.54,10.33,41.67,29.67,41.67,22,0,34.54-20.78,36.67-40.67,2-18.67-7.39-39.13,-28-40.67 M714.8,295.12c12.11,12.26,43.53,9.55,56.53-5.79"
         );
         path.transform(Matrix33.makeTranslate(-199.0F, -183.0F));
         return path;
      } catch (Exception e) {
         e.printStackTrace();
         return new Path();
      }
   }

   public void render(Matrix3x2fc matrices, int screenW, int screenH) {
      long elapsed = (System.nanoTime() - this.startTimeNanos) / 1000000L;
      if (elapsed >= 3200L) {
         this.finished = true;
         this.cleanup();
      } else {
         float overlayAlpha;
         float writeProgress;
         float globalAlpha;
         if (elapsed < 250L) {
            overlayAlpha = (float)elapsed / 250.0F;
            writeProgress = 0.0F;
            globalAlpha = 1.0F;
         } else if (elapsed < 1900L) {
            float t = (float)(elapsed - 250L) / 1650.0F;
            overlayAlpha = 1.0F;
            writeProgress = this.easeInOutSine(t);
            globalAlpha = 1.0F;
         } else if (elapsed < 2500L) {
            overlayAlpha = 1.0F;
            writeProgress = 1.0F;
            globalAlpha = 1.0F;
         } else {
            float t = (float)(elapsed - 2500L) / 700.0F;
            float fade = this.easeInOutSine(t);
            overlayAlpha = 1.0F - fade;
            writeProgress = 1.0F;
            globalAlpha = 1.0F - fade;
         }

         int blackAlpha = (int)(overlayAlpha * globalAlpha * 160.0F);
         blackAlpha = Math.max(0, Math.min(255, blackAlpha));
         if (blackAlpha > 0) {
            this.fillScreen(matrices, screenW, screenH, blackAlpha);
         }

         if (writeProgress > 0.0F) {
            this.renderFrame(matrices, screenW, screenH, writeProgress, globalAlpha);
         }
      }
   }

   private void fillScreen(Matrix3x2fc matrices, int screenW, int screenH, int alpha) {
      Render2DUtil.rect(matrices, 0.0F, 0.0F, screenW, screenH, Math.clamp(alpha, 0, 255) << 24);
   }

   private void renderFrame(Matrix3x2fc matrices, int screenW, int screenH, float writeProgress, float globalAlpha) {
      double scale = Minecraft.getInstance().getWindow().getGuiScale();
      int targetTexW = Math.max(64, Math.min(960, (int)(screenW * scale * 0.44999998807907104)));
      int targetTexH = (int)(targetTexW * 0.40031153F);

      try {
         boolean resized = this.surface == null || this.surfaceW != targetTexW || this.surfaceH != targetTexH;
         if (resized) {
            this.cleanup();
            this.surfaceW = targetTexW;
            this.surfaceH = targetTexH;
            this.surface = Surface.makeRasterN32Premul(this.surfaceW, this.surfaceH);
            this.cachedNativeImage = new NativeImage(this.surfaceW, this.surfaceH, false);
            this.cachedTexId = Identifier.fromNamespaceAndPath("flower", "hello_anim_frame");
            this.cachedTexture = new DynamicTexture(() -> "FlowerClient hello animation", this.cachedNativeImage);
            if (RenderSystem.isOnRenderThread()) {
               Minecraft.getInstance().getTextureManager().register(this.cachedTexId, this.cachedTexture);
            } else {
               DynamicTexture tex = this.cachedTexture;
               Minecraft.getInstance().execute(() -> Minecraft.getInstance().getTextureManager().register(this.cachedTexId, tex));
            }

            this.lastRasterProgress = -1.0F;
            this.lastRasterUpdateNanos = Long.MIN_VALUE;
         }

         long now = System.nanoTime();
         boolean finalFrame = writeProgress >= 0.999F && this.lastRasterProgress < 0.999F;
         boolean rasterDue = resized
            || this.lastRasterProgress < 0.0F
            || finalFrame
            || now - this.lastRasterUpdateNanos >= 33333333L && Math.abs(writeProgress - this.lastRasterProgress) >= 0.002F;
         if (rasterDue) {
            Canvas canvas = this.surface.getCanvas();
            canvas.clear(0);
            this.drawHello(canvas, targetTexW, targetTexH, writeProgress, 255);
            Image image = this.surface.makeImageSnapshot();

            try {
               ByteBuffer skijaBuffer = image.peekPixels();
               if (skijaBuffer != null) {
                  for (int y = 0; y < this.surfaceH; y++) {
                     for (int x = 0; x < this.surfaceW; x++) {
                        int offset = (y * this.surfaceW + x) * 4;
                        int b = skijaBuffer.get(offset) & 255;
                        int g = skijaBuffer.get(offset + 1) & 255;
                        int r = skijaBuffer.get(offset + 2) & 255;
                        int a = skijaBuffer.get(offset + 3) & 255;
                        if (a > 0 && a < 255) {
                           r = Math.min(255, r * 255 / a);
                           g = Math.min(255, g * 255 / a);
                           b = Math.min(255, b * 255 / a);
                        }

                        this.cachedNativeImage.setPixelABGR(x, y, a << 24 | b << 16 | g << 8 | r);
                     }
                  }
               }
            } catch (Throwable error) {
               if (image != null) {
                  try {
                     image.close();
                  } catch (Throwable error2) {
                     error.addSuppressed(error2);
                  }
               }

               throw error;
            }

            if (image != null) {
               image.close();
            }

            if (RenderSystem.isOnRenderThread()) {
               this.cachedTexture.upload();
            } else {
               Minecraft.getInstance().execute(this.cachedTexture::upload);
            }

            this.lastRasterProgress = writeProgress;
            this.lastRasterUpdateNanos = now;
         }
      } catch (Throwable e) {
         e.printStackTrace();
         return;
      }

      this.blitTextureCenter(matrices, screenW, screenH, globalAlpha);
   }

   private void drawHello(Canvas canvas, int texW, int texH, float progress, int masterAlpha) {
      float scaleF = texW / 642.0F;
      canvas.save();
      canvas.scale(scaleF, scaleF);
      canvas.translate(30.5F, 30.5F);
      float drawLen = this.totalLength * progress;
      int[] colors = new int[]{-43691, -86, -11141291, -11141121, -7829249, -34817};
      float[] pos = new float[]{
         0.0F,
         0.2F,
         0.4F,
         0.6F,
         0.8F,
         1.0F
      };
      Shader rainbowShader = Shader.makeLinearGradient(
         0.0F, 0.0F, 582.0F, 0.0F, colors, pos
      );

      try {
         Path segmentPath = new Path();

         try {
            PathMeasure pm = new PathMeasure(this.helloPath, false);

            try {
               float currentLength = 0.0F;

               do {
                  float contourLength = pm.getLength();
                  if (!(drawLen > currentLength + contourLength)) {
                     float lengthToDraw = drawLen - currentLength;
                     pm.getSegment(0.0F, lengthToDraw, segmentPath, true);
                     break;
                  }

                  pm.getSegment(0.0F, contourLength, segmentPath, true);
                  currentLength += contourLength;
               } while (pm.nextContour());

               Paint glowPaint = new Paint();

               try {
                  glowPaint.setMode(PaintMode.STROKE);
                  glowPaint.setStrokeCap(PaintStrokeCap.ROUND);
                  glowPaint.setStrokeJoin(PaintStrokeJoin.ROUND);
                  glowPaint.setAntiAlias(true);
                  glowPaint.setStrokeWidth(15.0F);
                  glowPaint.setShader(rainbowShader);
                  glowPaint.setAlpha((int)(masterAlpha * 0.7F));
                  ImageFilter blur = ImageFilter.makeBlur(12.0F, 12.0F, FilterTileMode.CLAMP);

                  try {
                     glowPaint.setImageFilter(blur);
                     canvas.drawPath(segmentPath, glowPaint);
                  } catch (Throwable error4) {
                     if (blur != null) {
                        try {
                           blur.close();
                        } catch (Throwable error5) {
                           error4.addSuppressed(error5);
                        }
                     }

                     throw error4;
                  }

                  if (blur != null) {
                     blur.close();
                  }
               } catch (Throwable error7) {
                  try {
                     glowPaint.close();
                  } catch (Throwable error3) {
                     error7.addSuppressed(error3);
                  }

                  throw error7;
               }

               glowPaint.close();
               glowPaint = new Paint();

               try {
                  glowPaint.setMode(PaintMode.STROKE);
                  glowPaint.setStrokeCap(PaintStrokeCap.ROUND);
                  glowPaint.setStrokeJoin(PaintStrokeJoin.ROUND);
                  glowPaint.setAntiAlias(true);
                  glowPaint.setStrokeWidth(10.0F);
                  glowPaint.setShader(rainbowShader);
                  glowPaint.setAlpha(masterAlpha);
                  canvas.drawPath(segmentPath, glowPaint);
               } catch (Throwable error8) {
                  try {
                     glowPaint.close();
                  } catch (Throwable error12) {
                     error8.addSuppressed(error12);
                  }

                  throw error8;
               }

               glowPaint.close();
            } catch (Throwable error11) {
               try {
                  pm.close();
               } catch (Throwable error2) {
                  error11.addSuppressed(error2);
               }

               throw error11;
            }

            pm.close();
         } catch (Throwable error) {
            try {
               segmentPath.close();
            } catch (Throwable error10) {
               error.addSuppressed(error10);
            }

            throw error;
         }

         segmentPath.close();
      } catch (Throwable error9) {
         if (rainbowShader != null) {
            try {
               rainbowShader.close();
            } catch (Throwable error6) {
               error9.addSuppressed(error6);
            }
         }

         throw error9;
      }

      if (rainbowShader != null) {
         rainbowShader.close();
      }

      canvas.restore();
   }

   private void blitTextureCenter(Matrix3x2fc matrices, int screenW, int screenH, float alpha) {
      if (this.cachedTexId != null && this.surfaceW > 0 && this.surfaceH > 0) {
         float drawWidth = screenW * 0.45F;
         float drawHeight = drawWidth * 0.40031153F;
         GuiGraphicsExtractor context = GuiDrawing.current();
         Matrix3x2fStack pose = context.pose();
         Matrix3x2f captured = new Matrix3x2f(matrices);
         pose.pushMatrix();

         try {
            pose.set(captured);
            pose.translate((screenW - drawWidth) / 2.0F, (screenH - drawHeight) / 2.0F);
            pose.scale(drawWidth / this.surfaceW, drawHeight / this.surfaceH);
            context.blit(
               RenderPipelines.GUI_TEXTURED,
               this.cachedTexId,
               0,
               0,
               0.0F,
               0.0F,
               this.surfaceW,
               this.surfaceH,
               this.surfaceW,
               this.surfaceH,
               Math.round(Math.clamp(alpha, 0.0F, 1.0F) * 255.0F) << 24 | 16777215
            );
         } finally {
            pose.popMatrix();
         }
      }
   }

   private float measureTotalLength(Path path) {
      float total = 0.0F;

      try {
         PathMeasure pm = new PathMeasure(path, false);

         try {
            do {
               total += pm.getLength();
            } while (pm.nextContour());
         } catch (Throwable error2) {
            try {
               pm.close();
            } catch (Throwable error) {
               error2.addSuppressed(error);
            }

            throw error2;
         }

         pm.close();
      } catch (Exception e) {
         e.printStackTrace();
      }

      return total == 0.0F ? 1.0F : total;
   }

   private float easeInOutSine(float t) {
      t = Math.max(0.0F, Math.min(1.0F, t));
      return -((float)(Math.cos(3.141592653589793 * t) - 1.0))
         / 2.0F;
   }

   public void cleanup() {
      if (this.surface != null) {
         this.surface.close();
         this.surface = null;
      }

      DynamicTexture orphanTexture = this.cachedTexture;
      this.cachedTexture = null;
      this.cachedNativeImage = null;
      if (this.cachedTexId != null) {
         Identifier id = this.cachedTexId;
         this.cachedTexId = null;
         Runnable destroy = () -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.getTextureManager() != null) {
               mc.getTextureManager().release(id);
            }
         };
         if (RenderSystem.isOnRenderThread()) {
            destroy.run();
         } else {
            Minecraft.getInstance().execute(destroy::run);
         }
      } else if (orphanTexture != null) {
         orphanTexture.close();
      }

      this.lastRasterProgress = -1.0F;
      this.lastRasterUpdateNanos = Long.MIN_VALUE;
   }
}
