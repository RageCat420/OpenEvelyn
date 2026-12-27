package Evelyn.visual.ui.screen;

import Evelyn.visual.Setsuna;
import Evelyn.visual.ui.UiTheme;
import io.github.humbleui.skija.Canvas;
import io.github.humbleui.skija.Image;
import io.github.humbleui.skija.Paint;
import io.github.humbleui.skija.SamplingMode;
import io.github.humbleui.skija.Shader;
import io.github.humbleui.types.Rect;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Iterator;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import net.minecraft.client.Minecraft;

final class ScreenBackdrop {
   private static final Paint GRADIENT_PAINT = new Paint().setAntiAlias(true).setDither(true);
   private static final Paint LINE_PAINT = new Paint().setAntiAlias(true).setStrokeWidth(1.0F);
   private static final Paint IMAGE_PAINT = new Paint().setAntiAlias(true).setDither(true);
   private static final Image MAIN_MENU_BACKGROUND = loadImage("/assets/setsuna/textures/mainmenu/background.png");
   private static final long MAX_IMPORT_BYTES = 33554432L;
   private static final long MAX_IMPORT_PIXELS = 40000000L;
   private static Image customMainMenuBackground;
   private static boolean backgroundStateLoaded;
   private static boolean gridBackground;

   private ScreenBackdrop() {
   }

   static void draw(Canvas canvas, float var1, float var2, int var3) {
      draw(canvas, var1, var2, seconds(), var1 * 0.5F, var2 * 0.5F, var3);
   }

   static void drawMainMenu(Canvas canvas, float var1, float var2, int var3) {
      drawMainMenu(canvas, var1, var2, seconds(), var1 * 0.5F, var2 * 0.5F, var3);
   }

   static void drawMainMenu(Canvas canvas, float var1, float var2, float var3, float var4, float var5, int var6) {
      ensureBackgroundStateLoaded();
      if (gridBackground) {
         draw(canvas, var1, var2, var3, var4, var5, 18);
      } else {
         Image image = mainMenuBackground();
         if (image != null && !(var1 <= 0.0F) && !(var2 <= 0.0F)) {
            float var8 = image.getWidth();
            float var9 = image.getHeight();
            float var10 = var1 / var2;
            float var11 = var8 / var9;
            float var12 = var8;
            float var13 = var9;
            if (var10 > var11) {
               var13 = var8 / var10;
            } else {
               var12 = var9 * var10;
            }

            float var14 = (var8 - var12) * 0.5F;
            float var15 = (var9 - var13) * 0.5F;
            canvas.drawImageRect(
               image,
               Rect.makeXYWH(var14, var15, var12, var13),
               Rect.makeXYWH(0.0F, 0.0F, var1, var2),
               SamplingMode.MITCHELL,
               IMAGE_PAINT,
               true
            );
            if (var6 > 0) {
               canvas.drawColor(UiTheme.argb(Math.min(255, var6), 3, 4, 7));
            }

            drawEdgeShade(canvas, var1, var2);
         } else {
            draw(canvas, var1, var2, var6);
         }
      }
   }

   static boolean canResetMainMenuBackground() {
      ensureBackgroundStateLoaded();
      return !gridBackground;
   }

   static void importMainMenuBackground(Path path2) throws IOException {
      if (path2 != null && Files.isRegularFile(path2)) {
         long var1 = Files.size(path2);
         if (var1 > 0L && var1 <= 33554432L) {
            BufferedImage bufferedImage = decodeImport(path2);
            Path path = customBackgroundPath();
            Files.createDirectories(path.getParent());
            Path path3 = path.resolveSibling(path.getFileName() + ".tmp");

            try {
               if (!ImageIO.write(bufferedImage, "png", path3.toFile())) {
                  throw new IOException("The image could not be converted to PNG.");
               }

               Image image2 = loadImage(path3);
               if (image2 == null) {
                  throw new IOException("The converted image could not be loaded.");
               }

               try {
                  Files.deleteIfExists(gridBackgroundMarker());
                  moveReplacing(path3, path);
               } catch (IOException error) {
                  image2.close();
                  throw error;
               }

               replaceCustomBackground(image2);
               gridBackground = false;
               backgroundStateLoaded = true;
            } finally {
               Files.deleteIfExists(path3);
               bufferedImage.flush();
            }
         } else {
            throw new IOException("The image must be smaller than 32 MB.");
         }
      } else {
         throw new IOException("The selected image does not exist.");
      }
   }

   static void resetMainMenuBackground() throws IOException {
      Path path = gridBackgroundMarker();
      Files.createDirectories(path.getParent());
      Files.write(path, new byte[0]);
      Files.deleteIfExists(customBackgroundPath());
      replaceCustomBackground(null);
      gridBackground = true;
      backgroundStateLoaded = true;
   }

   static void draw(Canvas canvas, float var1, float var2, float var3, float var4, float var5, int var6) {
      if (!(var1 <= 0.0F) && !(var2 <= 0.0F)) {
         drawGradient(
            canvas,
            Rect.makeXYWH(0.0F, 0.0F, var1, var2),
            0.0F,
            0.0F,
            var1,
            var2,
            new int[]{-16382198, -15723494, -16184818},
            new float[]{0.0F, 0.58F, 1.0F}
         );
         float var7 = clamp(
            (var4 / var1 - 0.5F) * 10.0F,
            -5.0F,
            5.0F
         );
         float var8 = clamp(
            (var5 / var2 - 0.5F) * 8.0F,
            -4.0F,
            4.0F
         );
         drawPerspectivePlane(canvas, var1, var2, var3, var7, var8);
         drawGrid(canvas, var1, var2, var3, var7, var8);
         drawScan(canvas, var1, var2, var3);
         if (var6 > 0) {
            canvas.drawColor(UiTheme.argb(Math.min(255, var6), 4, 6, 9));
         }

         drawEdgeShade(canvas, var1, var2);
      }
   }

   private static void drawPerspectivePlane(Canvas canvas, float var1, float var2, float var3, float var4, float var5) {
      int var6 = UiTheme.accent();
      float var7 = 0.5F + 0.5F * (float)Math.sin(var3 * 0.55F);
      canvas.save();
      canvas.translate(var1 * 0.73F + var4, var2 * 0.46F + var5);
      canvas.rotate(-13.0F);
      float var8 = Math.max(120.0F, var1 * 0.22F);
      float var9 = var2 * 2.1F;
      drawGradient(
         canvas,
         Rect.makeXYWH(-var8 * 0.5F, -var9 * 0.5F, var8, var9),
         -var8 * 0.5F,
         0.0F,
         var8 * 0.5F,
         0.0F,
         new int[]{
            UiTheme.withAlpha(var6, 0),
            UiTheme.withAlpha(var6, 12 + Math.round(var7 * 9.0F)),
            UiTheme.withAlpha(-940963, 8),
            UiTheme.withAlpha(var6, 0)
         },
         new float[]{0.0F, 0.28F, 0.72F, 1.0F}
      );
      canvas.restore();
      ScreenBackdrop.TraceLine traceLine2 = traceLine(var1, var2, var4);
      LINE_PAINT.setColor(UiTheme.withAlpha(-940963, 38)).setStrokeWidth(1.0F);
      canvas.drawLine(traceLine2.startX(), traceLine2.startY(), traceLine2.endX(), traceLine2.endY(), LINE_PAINT);
   }

   static ScreenBackdrop.TraceLine traceLine(float var0, float var1, float var2) {
      float var3 = var0 * 0.82F + var2 * 0.7F;
      return new ScreenBackdrop.TraceLine(
         var3, var1 * 0.12F, var3 - var1 * 0.22F, var1 * 0.88F
      );
   }

   private static void drawGrid(Canvas canvas, float var1, float var2, float var3, float var4, float var5) {
      float var6 = Math.max(34.0F, Math.min(58.0F, var1 / 12.0F));
      float var7 = positiveModulo(var3 * 3.5F + var4, var6);
      float var8 = positiveModulo(var3 * 2.0F + var5, var6);
      LINE_PAINT.setColor(251658239).setStrokeWidth(1.0F);

      for (float var9 = -var6 + var7; var9 < var1 + var6; var9 += var6) {
         canvas.drawLine(var9, 0.0F, var9, var2, LINE_PAINT);
      }

      for (float var10 = -var6 + var8; var10 < var2 + var6; var10 += var6) {
         canvas.drawLine(0.0F, var10, var1, var10, LINE_PAINT);
      }

      LINE_PAINT.setColor(419430399).setStrokeWidth(1.0F);
      canvas.drawLine(var1 * 0.08F, 0.0F, var1 * 0.08F, var2, LINE_PAINT);
      canvas.drawLine(var1 * 0.92F, 0.0F, var1 * 0.92F, var2, LINE_PAINT);
   }

   private static void drawScan(Canvas canvas, float var1, float var2, float var3) {
      float var4 = var2 + 120.0F;
      float var5 = positiveModulo(var3 * 23.0F, var4) - 60.0F;
      int var6 = UiTheme.accent();
      drawGradient(
         canvas,
         Rect.makeXYWH(0.0F, var5 - 38.0F, var1, 76.0F),
         0.0F,
         var5 - 38.0F,
         0.0F,
         var5 + 38.0F,
         new int[]{UiTheme.withAlpha(var6, 0), UiTheme.withAlpha(var6, 11), UiTheme.withAlpha(var6, 0)},
         new float[]{0.0F, 0.5F, 1.0F}
      );
      LINE_PAINT.setColor(UiTheme.withAlpha(var6, 24)).setStrokeWidth(1.0F);
      canvas.drawLine(0.0F, var5, var1, var5, LINE_PAINT);
   }

   private static void drawEdgeShade(Canvas canvas, float var1, float var2) {
      float var3 = Math.min(150.0F, var1 * 0.24F);
      drawGradient(
         canvas,
         Rect.makeXYWH(0.0F, 0.0F, var3, var2),
         0.0F,
         0.0F,
         var3,
         0.0F,
         new int[]{-1946025210, 131846}
      );
      drawGradient(
         canvas,
         Rect.makeXYWH(var1 - var3, 0.0F, var3, var2),
         var1,
         0.0F,
         var1 - var3,
         0.0F,
         new int[]{1979843334, 131846}
      );
      float var4 = Math.min(100.0F, var2 * 0.25F);
      drawGradient(
         canvas,
         Rect.makeXYWH(0.0F, var2 - var4, var1, var4),
         0.0F,
         var2,
         0.0F,
         var2 - var4,
         new int[]{1979843334, 131846}
      );
   }

   private static void drawGradient(Canvas canvas, Rect rect, float var2, float var3, float var4, float var5, int[] array) {
      drawGradient(canvas, rect, var2, var3, var4, var5, array, null);
   }

   private static void drawGradient(Canvas canvas, Rect rect, float var2, float var3, float var4, float var5, int[] array, float[] array2) {
      Shader shader = array2 == null ? Shader.makeLinearGradient(var2, var3, var4, var5, array) : Shader.makeLinearGradient(var2, var3, var4, var5, array, array2);

      try {
         GRADIENT_PAINT.setShader(shader);
         canvas.drawRect(rect, GRADIENT_PAINT);
         GRADIENT_PAINT.setShader(null);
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
   }

   private static float seconds() {
      return (float)(System.nanoTime() & 9007199254740991L) / 1e+09F;
   }

   private static Image loadImage(String text) {
      try (InputStream inputStream = ScreenBackdrop.class.getResourceAsStream(text)) {
         return inputStream == null ? null : Image.makeFromEncoded(inputStream.readAllBytes());
      } catch (Exception error) {
         return null;
      }
   }

   private static Image loadImage(Path path) {
      try {
         return Files.isRegularFile(path) ? Image.makeFromEncoded(Files.readAllBytes(path)) : null;
      } catch (Exception error) {
         Setsuna.LOGGER.warn("Unable to load custom menu background {}", path, error);
         return null;
      }
   }

   private static BufferedImage decodeImport(Path path) throws IOException {
      try (ImageInputStream imageInputStream = ImageIO.createImageInputStream(path.toFile())) {
         if (imageInputStream == null) {
            throw new IOException("The selected file is not a supported image.");
         }

         Iterator iterator = ImageIO.getImageReaders(imageInputStream);
         if (!iterator.hasNext()) {
            throw new IOException("Use a PNG, JPG, BMP, or GIF image.");
         }

         ImageReader imageReader = (ImageReader)iterator.next();

         try {
            imageReader.setInput(imageInputStream, true, true);
            int var4 = imageReader.getWidth(0);
            int var5 = imageReader.getHeight(0);
            long var6 = (long)var4 * var5;
            if (var4 <= 0 || var5 <= 0 || var6 > 40000000L) {
               throw new IOException("The image resolution is too large.");
            } else {
               BufferedImage bufferedImage = imageReader.read(0);
               if (bufferedImage == null) {
                  throw new IOException("The selected image could not be decoded.");
               } else {
                  return bufferedImage;
               }
            }
         } finally {
            imageReader.dispose();
         }
      }
   }

   private static Image mainMenuBackground() {
      ensureBackgroundStateLoaded();
      return customMainMenuBackground != null ? customMainMenuBackground : MAIN_MENU_BACKGROUND;
   }

   private static void ensureBackgroundStateLoaded() {
      if (!backgroundStateLoaded) {
         gridBackground = Files.isRegularFile(gridBackgroundMarker());
         customMainMenuBackground = gridBackground ? null : loadImage(customBackgroundPath());
         backgroundStateLoaded = true;
      }
   }

   private static void replaceCustomBackground(Image image) {
      Image image2 = customMainMenuBackground;
      customMainMenuBackground = image;
      if (image2 != null && image2 != image) {
         image2.close();
      }
   }

   private static Path customBackgroundPath() {
      return backgroundDirectory().resolve("menu-background.png");
   }

   private static Path gridBackgroundMarker() {
      return backgroundDirectory().resolve("use-grid-background");
   }

   private static Path backgroundDirectory() {
      return Minecraft.getInstance().gameDirectory.toPath().resolve("Evelyncfg/visual").resolve("ui");
   }

   private static void moveReplacing(Path path, Path path2) throws IOException {
      try {
         Files.move(path, path2, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
      } catch (AtomicMoveNotSupportedException error) {
         Files.move(path, path2, StandardCopyOption.REPLACE_EXISTING);
      }
   }

   private static float positiveModulo(float var0, float var1) {
      float var2 = var0 % var1;
      return var2 < 0.0F ? var2 + var1 : var2;
   }

   private static float clamp(float var0, float var1, float var2) {
      return Math.max(var1, Math.min(var2, var0));
   }

   public static boolean prismImage(Canvas canvas, float var1, float var2, float var3, float var4) {
      if (!(var1 <= 0.0F) && !(var2 <= 0.0F) && Minecraft.getInstance() != null && Minecraft.getInstance().gameDirectory != null) {
         ensureBackgroundStateLoaded();
         if (!gridBackground && customMainMenuBackground != null) {
            drawMainMenu(canvas, var1, var2, 0.0F, var3, var4, 90);
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   record TraceLine(float startX, float startY, float endX, float endY) {
   }
}
