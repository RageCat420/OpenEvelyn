package Evelyn.visual.render;

import Evelyn.visual.Setsuna;
import Evelyn.visual.event.EventBus;
import Evelyn.visual.event.events.Render2DEvent;
import Evelyn.visual.module.MenuThemes;
import Evelyn.visual.ui.SkijaScreen;
import Evelyn.visual.ui.prism.PopWarmup;
import Evelyn.visual.ui.screen.EscPages;
import Evelyn.visual.ui.screen.LoadingScreenDrawer;
import Evelyn.visual.ui.screen.VanillaScreenTheme;
import com.mojang.blaze3d.opengl.GlTexture;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.Window;
import io.github.humbleui.skija.BackendRenderTarget;
import io.github.humbleui.skija.BackendTexture;
import io.github.humbleui.skija.Canvas;
import io.github.humbleui.skija.ColorAlphaType;
import io.github.humbleui.skija.ColorSpace;
import io.github.humbleui.skija.ColorType;
import io.github.humbleui.skija.DirectContext;
import io.github.humbleui.skija.FilterTileMode;
import io.github.humbleui.skija.GLTextureInfo;
import io.github.humbleui.skija.Image;
import io.github.humbleui.skija.ImageFilter;
import io.github.humbleui.skija.Paint;
import io.github.humbleui.skija.Path;
import io.github.humbleui.skija.SamplingMode;
import io.github.humbleui.skija.Surface;
import io.github.humbleui.skija.SurfaceOrigin;
import io.github.humbleui.types.RRect;
import io.github.humbleui.types.Rect;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import org.lwjgl.system.MemoryStack;

public final class SkijaRenderer {
   private static DirectContext context;
   private static BackendRenderTarget renderTarget;
   private static Surface surface;
   private static int targetWidth = -1;
   private static int targetHeight = -1;
   private static int targetFramebuffer = -1;
   private static int targetSamples = -1;
   private static int targetStencilBits = -1;
   private static int themedFramebuffer = -1;
   private static int themedColorTexture = -1;
   private static GlTexture themedColorTextureObject;
   private static Image frameBackdropSnapshot;
   private static boolean backdropRequested;
   private static boolean failed;
   private static boolean backdropBlurFailed;

   private SkijaRenderer() {
   }

   public static void render(SkijaScreen skijaScreen) {
      paint(skijaScreen::renderSkija);
   }

   public static void renderOverlay() {
      if (MenuThemes.useSetsunaHud()) {
         Window window = Minecraft.getInstance().getWindow();
         float var1 = window.getGuiScaledWidth();
         float var2 = window.getGuiScaledHeight();
         double var3 = window.getGuiScale();
         boolean var5 = backdropRequested;
         backdropRequested = false;
         paint(canvas -> {
            EventBus.INSTANCE.post(new Render2DEvent(canvas, var1, var2, var3));
            Minecraft var5x = Minecraft.getInstance();
            if (var5x.level != null && var5x.screen == null && PopWarmup.scheduled()) {
               PopWarmup.idle(canvas, Math.round(var1), Math.round(var2));
            }
         }, var5);
      }
   }

   public static void renderMainTarget(Consumer<Canvas> consumer) {
      if (!failed) {
         Minecraft client = Minecraft.getInstance();
         RenderTarget renderTarget2 = client.getMainRenderTarget();
         if (renderTarget2.getColorTexture() instanceof GlTexture glTexture) {
            int var6 = ensureThemedFramebuffer(glTexture);
            if (var6 > 0) {
               Window window = client.getWindow();
               paint(renderTarget2.width, renderTarget2.height, var6, window.getGuiScaledWidth(), window.getGuiScaledHeight(), consumer);
            }
         }
      }
   }

   public static void renderLoading(float var0) {
      if (!EscPages.reload()) {
         Window window = Minecraft.getInstance().getWindow();
         float var2 = window.getGuiScaledWidth();
         float var3 = window.getGuiScaledHeight();
         paint(var3x -> LoadingScreenDrawer.draw(var3x, var2, var3, var0));
      }
   }

   public static void renderVanillaScreenTheme() {
      if (!failed) {
         Minecraft client = Minecraft.getInstance();
         RenderTarget renderTarget2 = client.getMainRenderTarget();
         if (renderTarget2.getColorTexture() instanceof GlTexture glTexture) {
            int var7 = ensureThemedFramebuffer(glTexture);
            if (var7 > 0) {
               Window window = client.getWindow();
               float var5 = (float)client.mouseHandler.getScaledXPos(window);
               float var6 = (float)client.mouseHandler.getScaledYPos(window);
               paint(
                  renderTarget2.width,
                  renderTarget2.height,
                  var7,
                  window.getGuiScaledWidth(),
                  window.getGuiScaledHeight(),
                  canvas -> VanillaScreenTheme.drawSkijaBackdrop(canvas, window.getGuiScaledWidth(), window.getGuiScaledHeight(), var5, var6)
               );
            }
         }
      }
   }

   private static void paint(Consumer<Canvas> consumer) {
      paint(consumer, false);
   }

   private static void paint(Consumer<Canvas> consumer, boolean var1) {
      if (!failed) {
         SkijaRenderer.GlState glState = SkijaRenderer.GlState.capture();

         try {
            Minecraft client = Minecraft.getInstance();
            Window window = client.getWindow();
            int var5 = window.getWidth();
            int var6 = window.getHeight();
            if (var5 > 0 && var6 > 0) {
               paint(var5, var6, 0, window.getGuiScaledWidth(), window.getGuiScaledHeight(), consumer, var1);
               return;
            }
         } catch (Throwable error2) {
            failed = true;
            Setsuna.LOGGER.error("Skija renderer failed; disabling it for this session", error2);
            return;
         } finally {
            glState.restore();
         }
      }
   }

   private static void paint(int var0, int var1, int var2, float var3, float var4, Consumer<Canvas> consumer) {
      paint(var0, var1, var2, var3, var4, consumer, false);
   }

   private static void paint(int var0, int var1, int var2, float var3, float var4, Consumer<Canvas> consumer, boolean var6) {
      SkijaRenderer.GlState glState = SkijaRenderer.GlState.capture();
      Image image = null;

      try {
         GL30.glBindFramebuffer(36160, var2);
         canonicalizePixelStore();
         ensureSurface(var0, var1, var2, 0, 0);
         context.resetGLAll();
         if (var6) {
            image = surface.makeImageSnapshot();
            frameBackdropSnapshot = image;
         }

         Canvas canvas = surface.getCanvas();
         int var10 = canvas.save();

         try {
            canvas.scale(var0 / var3, var1 / var4);
            consumer.accept(canvas);
         } finally {
            canvas.restoreToCount(var10);
         }

         context.flushAndSubmit(surface);
         SkijaUi.releaseRetiredFontResources();
      } catch (Throwable error2) {
         failed = true;
         Setsuna.LOGGER.error("Skija renderer failed; disabling it for this session", error2);
      } finally {
         frameBackdropSnapshot = null;
         if (image != null) {
            image.close();
         }

         glState.restore();
      }
   }

   private static int ensureThemedFramebuffer(GlTexture glTexture) {
      if (themedFramebuffer != -1 && themedColorTextureObject == glTexture && themedColorTexture == glTexture.glId()) {
         return themedFramebuffer;
      }

      if (themedFramebuffer != -1) {
         if (targetFramebuffer == themedFramebuffer) {
            closeSurface();
         }

         GL30.glDeleteFramebuffers(themedFramebuffer);
      }

      themedFramebuffer = GL30.glGenFramebuffers();
      themedColorTexture = glTexture.glId();
      themedColorTextureObject = glTexture;
      int var1 = GL11.glGetInteger(36006);
      GL30.glBindFramebuffer(36160, themedFramebuffer);
      GL30.glFramebufferTexture2D(36160, 36064, 3553, glTexture.glId(), 0);
      int var2 = GL30.glCheckFramebufferStatus(36160);
      GL30.glBindFramebuffer(36160, var1);
      if (var2 != 36053) {
         GL30.glDeleteFramebuffers(themedFramebuffer);
         themedFramebuffer = -1;
         themedColorTexture = -1;
         themedColorTextureObject = null;
      }

      return themedFramebuffer;
   }

   public static boolean hasFailed() {
      return failed;
   }

   public static void drawBlurredBackdrop(Canvas canvas, RRect rRect, float var2, float var3, float var4, float var5, float var6) {
      drawBlurredBackdrop(canvas, rRect == null ? null : var1x -> var1x.clipRRect(rRect, true), var2, var3, var4, var5, var6);
   }

   public static void drawBlurredBackdrop(Canvas canvas, Path path, float var2, float var3, float var4, float var5, float var6) {
      drawBlurredBackdrop(canvas, path == null ? null : var1x -> var1x.clipPath(path, true), var2, var3, var4, var5, var6);
   }

   private static void drawBlurredBackdrop(Canvas canvas, Consumer<Canvas> consumer, float var2, float var3, float var4, float var5, float var6) {
      if (!backdropBlurFailed
         && canvas != null
         && consumer != null
         && !(var6 <= 0.01F)
         && !(var4 <= 1.0F)
         && !(var5 <= 1.0F)
         && targetWidth > 0
         && targetHeight > 0) {
         backdropRequested = true;
         if (frameBackdropSnapshot != null) {
            Window window = Minecraft.getInstance().getWindow();
            float var8 = window.getGuiScaledWidth();
            float var9 = window.getGuiScaledHeight();
            if (!(var8 <= 0.0F) && !(var9 <= 0.0F)) {
               float var10 = targetWidth / var8;
               float var11 = targetHeight / var9;
               float var12 = Math.max(2.0F, var6 * 2.5F);
               int var13 = Math.max(0, (int)Math.floor((var2 - var12) * var10));
               int var14 = Math.max(0, (int)Math.floor((var3 - var12) * var11));
               int var15 = Math.min(targetWidth, (int)Math.ceil((var2 + var4 + var12) * var10));
               int var16 = Math.min(targetHeight, (int)Math.ceil((var3 + var5 + var12) * var11));
               if (var15 > var13 && var16 > var14) {
                  try {
                     ImageFilter imageFilter = ImageFilter.makeBlur(var6, var6, FilterTileMode.CLAMP);

                     try {
                        Paint paint2 = new Paint().setAntiAlias(true).setImageFilter(imageFilter);

                        try {
                           Rect rect2 = Rect.makeLTRB(var13, var14, var15, var16);
                           Rect rect = Rect.makeLTRB(var13 / var10, var14 / var11, var15 / var10, var16 / var11);
                           int var21 = canvas.save();

                           try {
                              consumer.accept(canvas);
                              canvas.drawImageRect(frameBackdropSnapshot, rect2, rect, SamplingMode.LINEAR, paint2, true);
                           } finally {
                              canvas.restoreToCount(var21);
                           }
                        } catch (Throwable error2) {
                           if (paint2 != null) {
                              try {
                                 paint2.close();
                              } catch (Throwable error5) {
                                 error2.addSuppressed(error5);
                              }
                           }

                           throw error2;
                        }

                        if (paint2 != null) {
                           paint2.close();
                        }
                     } catch (Throwable error) {
                        if (imageFilter != null) {
                           try {
                              imageFilter.close();
                           } catch (Throwable error3) {
                              error.addSuppressed(error3);
                           }
                        }

                        throw error;
                     }

                     if (imageFilter != null) {
                        imageFilter.close();
                     }
                  } catch (Throwable error4) {
                     backdropBlurFailed = true;
                     Setsuna.LOGGER.warn("Framebuffer snapshot blur is unavailable; disabling HUD blur for this session", error4);
                  }
               }
            }
         }
      }
   }

   public static SkijaRenderer.BorrowedImage borrowTexture(Identifier id) {
      if (context != null && id != null) {
         BackendTexture backendTexture = null;

         try {
            AbstractTexture abstractTexture = Minecraft.getInstance().getTextureManager().getTexture(id);
            if (abstractTexture.getTexture() instanceof GlTexture glTexture && !glTexture.isClosed()) {
               int var9 = glTexture.getWidth(0);
               int var5 = glTexture.getHeight(0);
               if (var9 > 0 && var5 > 0) {
                  backendTexture = BackendTexture.makeGL(var9, var5, false, new GLTextureInfo(3553, glTexture.glId(), 32856));
                  Image image = Image.borrowTextureFrom(
                     context, backendTexture, SurfaceOrigin.TOP_LEFT, ColorType.RGBA_8888, ColorAlphaType.UNPREMUL, ColorSpace.getSRGB(), () -> {}
                  );
                  if (image == null) {
                     backendTexture.close();
                     return null;
                  } else {
                     return new SkijaRenderer.BorrowedImage(image, backendTexture);
                  }
               } else {
                  return null;
               }
            } else {
               return null;
            }
         } catch (Throwable error2) {
            if (backendTexture != null) {
               try {
                  backendTexture.close();
               } catch (Throwable error) {
               }
            }

            return null;
         }
      } else {
         return null;
      }
   }

   public static void close() {
      if (context != null) {
         backdropRequested = false;
         frameBackdropSnapshot = null;
         closeSurface();
         if (themedFramebuffer != -1) {
            GL30.glDeleteFramebuffers(themedFramebuffer);
            themedFramebuffer = -1;
            themedColorTexture = -1;
            themedColorTextureObject = null;
         }

         PopWarmup.release();
         SkijaUi.close();
         context.close();
         context = null;
      }
   }

   private static void ensureSurface(int var0, int var1, int var2, int var3, int var4) {
      if (context == null) {
         context = DirectContext.makeGL();
      }

      if (surface == null || targetWidth != var0 || targetHeight != var1 || targetFramebuffer != var2 || targetSamples != var3 || targetStencilBits != var4) {
         closeSurface();
         renderTarget = BackendRenderTarget.makeGL(var0, var1, var3, var4, var2, 32856);
         surface = Surface.wrapBackendRenderTarget(context, renderTarget, SurfaceOrigin.BOTTOM_LEFT, ColorType.RGBA_8888, ColorSpace.getSRGB());
         targetWidth = var0;
         targetHeight = var1;
         targetFramebuffer = var2;
         targetSamples = var3;
         targetStencilBits = var4;
      }
   }

   private static void closeSurface() {
      if (surface != null) {
         surface.close();
         surface = null;
      }

      if (renderTarget != null) {
         renderTarget.close();
         renderTarget = null;
      }

      targetWidth = -1;
      targetHeight = -1;
      targetFramebuffer = -1;
      targetSamples = -1;
      targetStencilBits = -1;
   }

   private static void setEnabled(int var0, boolean var1) {
      if (var1) {
         GL11.glEnable(var0);
      } else {
         GL11.glDisable(var0);
      }
   }

   private static void canonicalizePixelStore() {
      GL15.glBindBuffer(35051, 0);
      GL15.glBindBuffer(35052, 0);
      GL11.glPixelStorei(3328, 0);
      GL11.glPixelStorei(3329, 0);
      GL11.glPixelStorei(3330, 0);
      GL11.glPixelStorei(3331, 0);
      GL11.glPixelStorei(3332, 0);
      GL11.glPixelStorei(32876, 0);
      GL11.glPixelStorei(32875, 0);
      GL11.glPixelStorei(3333, 1);
      GL11.glPixelStorei(3312, 0);
      GL11.glPixelStorei(3313, 0);
      GL11.glPixelStorei(3314, 0);
      GL11.glPixelStorei(3315, 0);
      GL11.glPixelStorei(3316, 0);
      GL11.glPixelStorei(32878, 0);
      GL11.glPixelStorei(32877, 0);
      GL11.glPixelStorei(3317, 1);
   }

   public static final class BorrowedImage implements AutoCloseable {
      private final Image image;
      private final BackendTexture backend;

      private BorrowedImage(Image image2, BackendTexture backendTexture) {
         this.image = image2;
         this.backend = backendTexture;
      }

      public Image image() {
         return this.image;
      }

      @Override
      public void close() {
         try {
            this.image.close();
         } finally {
            this.backend.close();
         }
      }
   }

   private record GlState(
      int program,
      int vertexArray,
      int arrayBuffer,
      int elementArrayBuffer,
      int pixelPackBuffer,
      int pixelUnpackBuffer,
      int drawFramebuffer,
      int readFramebuffer,
      int activeTexture,
      int[] texture2d,
      int[] samplers,
      int[] viewport,
      int[] scissorBox,
      boolean blend,
      boolean depthTest,
      boolean scissorTest,
      boolean stencilTest,
      boolean cullFace,
      boolean framebufferSrgb,
      int blendSrcRgb,
      int blendDstRgb,
      int blendSrcAlpha,
      int blendDstAlpha,
      int blendEquationRgb,
      int blendEquationAlpha,
      boolean depthMask,
      int depthFunc,
      int cullFaceMode,
      int frontFace,
      int stencilClearValue,
      SkijaRenderer.StencilFaceState frontStencil,
      SkijaRenderer.StencilFaceState backStencil,
      boolean[] colorMask,
      int[] packStore,
      int[] unpackStore
   ) {
      private static SkijaRenderer.GlState capture() {
         MemoryStack memoryStack = MemoryStack.stackPush();

         SkijaRenderer.GlState glState;
         try {
            IntBuffer intBuffer2 = memoryStack.mallocInt(4);
            IntBuffer intBuffer = memoryStack.mallocInt(4);
            ByteBuffer byteBuffer = memoryStack.malloc(4);
            GL11.glGetIntegerv(2978, intBuffer2);
            GL11.glGetIntegerv(3088, intBuffer);
            GL11.glGetBooleanv(3107, byteBuffer);
            int var4 = GL11.glGetInteger(34016);
            int[] array = new int[12];
            int[] array2 = new int[12];

            for (int index = 0; index < array.length; index++) {
               GL13.glActiveTexture(33984 + index);
               array[index] = GL11.glGetInteger(32873);
               array2[index] = GL11.glGetInteger(35097);
            }

            GL13.glActiveTexture(var4);
            glState = new SkijaRenderer.GlState(
               GL11.glGetInteger(35725),
               GL11.glGetInteger(34229),
               GL11.glGetInteger(34964),
               GL11.glGetInteger(34965),
               GL11.glGetInteger(35053),
               GL11.glGetInteger(35055),
               GL11.glGetInteger(36006),
               GL11.glGetInteger(36010),
               var4,
               array,
               array2,
               new int[]{intBuffer2.get(0), intBuffer2.get(1), intBuffer2.get(2), intBuffer2.get(3)},
               new int[]{intBuffer.get(0), intBuffer.get(1), intBuffer.get(2), intBuffer.get(3)},
               GL11.glIsEnabled(3042),
               GL11.glIsEnabled(2929),
               GL11.glIsEnabled(3089),
               GL11.glIsEnabled(2960),
               GL11.glIsEnabled(2884),
               GL11.glIsEnabled(36281),
               GL11.glGetInteger(32969),
               GL11.glGetInteger(32968),
               GL11.glGetInteger(32971),
               GL11.glGetInteger(32970),
               GL11.glGetInteger(32777),
               GL11.glGetInteger(34877),
               GL11.glGetBoolean(2930),
               GL11.glGetInteger(2932),
               GL11.glGetInteger(2885),
               GL11.glGetInteger(2886),
               GL11.glGetInteger(2961),
               captureStencilFace(false),
               captureStencilFace(true),
               new boolean[]{byteBuffer.get(0) != 0, byteBuffer.get(1) != 0, byteBuffer.get(2) != 0, byteBuffer.get(3) != 0},
               capturePackStore(),
               captureUnpackStore()
            );
         } catch (Throwable error) {
            if (memoryStack != null) {
               try {
                  memoryStack.close();
               } catch (Throwable error2) {
                  error.addSuppressed(error2);
               }
            }

            throw error;
         }

         if (memoryStack != null) {
            memoryStack.close();
         }

         return glState;
      }

      private static int[] capturePackStore() {
         return new int[]{
            GL11.glGetInteger(3328),
            GL11.glGetInteger(3329),
            GL11.glGetInteger(3330),
            GL11.glGetInteger(3331),
            GL11.glGetInteger(3332),
            GL11.glGetInteger(32876),
            GL11.glGetInteger(32875),
            GL11.glGetInteger(3333)
         };
      }

      private static int[] captureUnpackStore() {
         return new int[]{
            GL11.glGetInteger(3312),
            GL11.glGetInteger(3313),
            GL11.glGetInteger(3314),
            GL11.glGetInteger(3315),
            GL11.glGetInteger(3316),
            GL11.glGetInteger(32878),
            GL11.glGetInteger(32877),
            GL11.glGetInteger(3317)
         };
      }

      private static SkijaRenderer.StencilFaceState captureStencilFace(boolean var0) {
         return new SkijaRenderer.StencilFaceState(
            GL11.glGetInteger(var0 ? 34816 : 2962),
            GL11.glGetInteger(var0 ? 36003 : 2967),
            GL11.glGetInteger(var0 ? 36004 : 2963),
            GL11.glGetInteger(var0 ? 36005 : 2968),
            GL11.glGetInteger(var0 ? 34817 : 2964),
            GL11.glGetInteger(var0 ? 34818 : 2965),
            GL11.glGetInteger(var0 ? 34819 : 2966)
         );
      }

      private void restore() {
         GL30.glBindFramebuffer(36009, this.drawFramebuffer);
         GL30.glBindFramebuffer(36008, this.readFramebuffer);
         GL20.glUseProgram(this.program);
         GL30.glBindVertexArray(this.vertexArray);
         GL15.glBindBuffer(34962, this.arrayBuffer);
         GL15.glBindBuffer(34963, this.elementArrayBuffer);
         GL15.glBindBuffer(35051, this.pixelPackBuffer);
         GL15.glBindBuffer(35052, this.pixelUnpackBuffer);
         this.restorePixelStore();

         for (int index = 0; index < this.texture2d.length; index++) {
            GL13.glActiveTexture(33984 + index);
            GL11.glBindTexture(3553, this.texture2d[index]);
            GL33.glBindSampler(index, this.samplers[index]);
         }

         GL13.glActiveTexture(this.activeTexture);
         GL11.glViewport(this.viewport[0], this.viewport[1], this.viewport[2], this.viewport[3]);
         GL11.glScissor(this.scissorBox[0], this.scissorBox[1], this.scissorBox[2], this.scissorBox[3]);
         GL14.glBlendFuncSeparate(this.blendSrcRgb, this.blendDstRgb, this.blendSrcAlpha, this.blendDstAlpha);
         GL20.glBlendEquationSeparate(this.blendEquationRgb, this.blendEquationAlpha);
         GL11.glDepthMask(this.depthMask);
         GL11.glDepthFunc(this.depthFunc);
         GL11.glCullFace(this.cullFaceMode);
         GL11.glFrontFace(this.frontFace);
         GL11.glClearStencil(this.stencilClearValue);
         restoreStencilFace(1028, this.frontStencil);
         restoreStencilFace(1029, this.backStencil);
         GL11.glColorMask(this.colorMask[0], this.colorMask[1], this.colorMask[2], this.colorMask[3]);
         SkijaRenderer.setEnabled(3042, this.blend);
         SkijaRenderer.setEnabled(2929, this.depthTest);
         SkijaRenderer.setEnabled(3089, this.scissorTest);
         SkijaRenderer.setEnabled(2960, this.stencilTest);
         SkijaRenderer.setEnabled(2884, this.cullFace);
         SkijaRenderer.setEnabled(36281, this.framebufferSrgb);
      }

      private static void restoreStencilFace(int var0, SkijaRenderer.StencilFaceState stencilFaceState) {
         GL20.glStencilFuncSeparate(var0, stencilFaceState.function(), stencilFaceState.reference(), stencilFaceState.valueMask());
         GL20.glStencilMaskSeparate(var0, stencilFaceState.writeMask());
         GL20.glStencilOpSeparate(var0, stencilFaceState.stencilFail(), stencilFaceState.depthFail(), stencilFaceState.depthPass());
      }

      private void restorePixelStore() {
         GL11.glPixelStorei(3328, this.packStore[0]);
         GL11.glPixelStorei(3329, this.packStore[1]);
         GL11.glPixelStorei(3330, this.packStore[2]);
         GL11.glPixelStorei(3331, this.packStore[3]);
         GL11.glPixelStorei(3332, this.packStore[4]);
         GL11.glPixelStorei(32876, this.packStore[5]);
         GL11.glPixelStorei(32875, this.packStore[6]);
         GL11.glPixelStorei(3333, this.packStore[7]);
         GL11.glPixelStorei(3312, this.unpackStore[0]);
         GL11.glPixelStorei(3313, this.unpackStore[1]);
         GL11.glPixelStorei(3314, this.unpackStore[2]);
         GL11.glPixelStorei(3315, this.unpackStore[3]);
         GL11.glPixelStorei(3316, this.unpackStore[4]);
         GL11.glPixelStorei(32878, this.unpackStore[5]);
         GL11.glPixelStorei(32877, this.unpackStore[6]);
         GL11.glPixelStorei(3317, this.unpackStore[7]);
      }
   }

   private record StencilFaceState(int function, int reference, int valueMask, int writeMask, int stencilFail, int depthFail, int depthPass) {
   }
}
