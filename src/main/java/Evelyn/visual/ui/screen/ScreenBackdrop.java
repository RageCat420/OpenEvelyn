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

   static void draw(Canvas canvas, float width, float height, int y) {
      draw(canvas, width, height, seconds(), width * 0.5F, height * 0.5F, y);
   }

   static void drawMainMenu(Canvas canvas, float width, float height, int tint) {
      drawMainMenu(canvas, width, height, seconds(), width * 0.5F, height * 0.5F, tint);
   }

   static void drawMainMenu(Canvas canvas, float targetWidth, float targetHeight, float time, float mouseX, float mouseY, int tint) {
      ensureBackgroundStateLoaded();
      if (gridBackground) {
         draw(canvas, targetWidth, targetHeight, time, mouseX, mouseY, 18);
      } else {
         Image image = mainMenuBackground();
         if (image != null && !(targetWidth <= 0.0F) && !(targetHeight <= 0.0F)) {
            float width = image.getWidth();
            float height = image.getHeight();
            float targetAspect = targetWidth / targetHeight;
            float imageAspect = width / height;
            float drawWidth = width;
            float drawHeight = height;
            if (targetAspect > imageAspect) {
               drawHeight = width / targetAspect;
            } else {
               drawWidth = height * targetAspect;
            }

            float cropX = (width - drawWidth) * 0.5F;
            float cropY = (height - drawHeight) * 0.5F;
            canvas.drawImageRect(
               image,
               Rect.makeXYWH(cropX, cropY, drawWidth, drawHeight),
               Rect.makeXYWH(0.0F, 0.0F, targetWidth, targetHeight),
               SamplingMode.MITCHELL,
               IMAGE_PAINT,
               true
            );
            if (tint > 0) {
               canvas.drawColor(UiTheme.argb(Math.min(255, tint), 3, 4, 7));
            }

            drawEdgeShade(canvas, targetWidth, targetHeight);
         } else {
            draw(canvas, targetWidth, targetHeight, tint);
         }
      }
   }

   static boolean canResetMainMenuBackground() {
      ensureBackgroundStateLoaded();
      return !gridBackground;
   }

   static void importMainMenuBackground(Path path2) throws IOException {
      if (path2 != null && Files.isRegularFile(path2)) {
         long fileSize = Files.size(path2);
         if (fileSize > 0L && fileSize <= 33554432L) {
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

   static void draw(Canvas canvas, float width, float height, float time, float mouseX, float mouseY, int tint) {
      if (!(width <= 0.0F) && !(height <= 0.0F)) {
         drawGradient(
            canvas,
            Rect.makeXYWH(0.0F, 0.0F, width, height),
            0.0F,
            0.0F,
            width,
            height,
            new int[]{-16382198, -15723494, -16184818},
            new float[]{0.0F, 0.58F, 1.0F}
         );
         float clamped = clamp(
            (mouseX / width - 0.5F) * 10.0F,
            -5.0F,
            5.0F
         );
         float clamped2 = clamp(
            (mouseY / height - 0.5F) * 8.0F,
            -4.0F,
            4.0F
         );
         drawPerspectivePlane(canvas, width, height, time, clamped, clamped2);
         drawGrid(canvas, width, height, time, clamped, clamped2);
         drawScan(canvas, width, height, time);
         if (tint > 0) {
            canvas.drawColor(UiTheme.argb(Math.min(255, tint), 4, 6, 9));
         }

         drawEdgeShade(canvas, width, height);
      }
   }

   private static void drawPerspectivePlane(Canvas canvas, float width, float height, float time, float offsetX, float offsetY) {
      int accent2 = UiTheme.accent();
      float pulse = 0.5F + 0.5F * (float)Math.sin(time * 0.55F);
      canvas.save();
      canvas.translate(width * 0.73F + offsetX, height * 0.46F + offsetY);
      canvas.rotate(-13.0F);
      float planeWidth = Math.max(120.0F, width * 0.22F);
      float planeHeight = height * 2.1F;
      drawGradient(
         canvas,
         Rect.makeXYWH(-planeWidth * 0.5F, -planeHeight * 0.5F, planeWidth, planeHeight),
         -planeWidth * 0.5F,
         0.0F,
         planeWidth * 0.5F,
         0.0F,
         new int[]{
            UiTheme.withAlpha(accent2, 0),
            UiTheme.withAlpha(accent2, 12 + Math.round(pulse * 9.0F)),
            UiTheme.withAlpha(-940963, 8),
            UiTheme.withAlpha(accent2, 0)
         },
         new float[]{0.0F, 0.28F, 0.72F, 1.0F}
      );
      canvas.restore();
      ScreenBackdrop.TraceLine traceLine2 = traceLine(width, height, offsetX);
      LINE_PAINT.setColor(UiTheme.withAlpha(-940963, 38)).setStrokeWidth(1.0F);
      canvas.drawLine(traceLine2.startX(), traceLine2.startY(), traceLine2.endX(), traceLine2.endY(), LINE_PAINT);
   }

   static ScreenBackdrop.TraceLine traceLine(float width, float height, float offsetX) {
      float centerX = width * 0.82F + offsetX * 0.7F;
      return new ScreenBackdrop.TraceLine(
         centerX, height * 0.12F, centerX - height * 0.22F, height * 0.88F
      );
   }

   private static void drawGrid(Canvas canvas, float width, float height, float time, float offsetX, float offsetY) {
      float cellSize = Math.max(34.0F, Math.min(58.0F, width / 12.0F));
      float positiveModulo2 = positiveModulo(time * 3.5F + offsetX, cellSize);
      float positiveModulo3 = positiveModulo(time * 2.0F + offsetY, cellSize);
      LINE_PAINT.setColor(251658239).setStrokeWidth(1.0F);

      for (float progress = -cellSize + positiveModulo2; progress < width + cellSize; progress += cellSize) {
         canvas.drawLine(progress, 0.0F, progress, height, LINE_PAINT);
      }

      for (float progress2 = -cellSize + positiveModulo3; progress2 < height + cellSize; progress2 += cellSize) {
         canvas.drawLine(0.0F, progress2, width, progress2, LINE_PAINT);
      }

      LINE_PAINT.setColor(419430399).setStrokeWidth(1.0F);
      canvas.drawLine(width * 0.08F, 0.0F, width * 0.08F, height, LINE_PAINT);
      canvas.drawLine(width * 0.92F, 0.0F, width * 0.92F, height, LINE_PAINT);
   }

   private static void drawScan(Canvas canvas, float width, float height, float time) {
      float scanSpan = height + 120.0F;
      float positiveModulo2 = positiveModulo(time * 23.0F, scanSpan) - 60.0F;
      int accent2 = UiTheme.accent();
      drawGradient(
         canvas,
         Rect.makeXYWH(0.0F, positiveModulo2 - 38.0F, width, 76.0F),
         0.0F,
         positiveModulo2 - 38.0F,
         0.0F,
         positiveModulo2 + 38.0F,
         new int[]{UiTheme.withAlpha(accent2, 0), UiTheme.withAlpha(accent2, 11), UiTheme.withAlpha(accent2, 0)},
         new float[]{0.0F, 0.5F, 1.0F}
      );
      LINE_PAINT.setColor(UiTheme.withAlpha(accent2, 24)).setStrokeWidth(1.0F);
      canvas.drawLine(0.0F, positiveModulo2, width, positiveModulo2, LINE_PAINT);
   }

   private static void drawEdgeShade(Canvas canvas, float width, float height) {
      float sideWidth = Math.min(150.0F, width * 0.24F);
      drawGradient(
         canvas,
         Rect.makeXYWH(0.0F, 0.0F, sideWidth, height),
         0.0F,
         0.0F,
         sideWidth,
         0.0F,
         new int[]{-1946025210, 131846}
      );
      drawGradient(
         canvas,
         Rect.makeXYWH(width - sideWidth, 0.0F, sideWidth, height),
         width,
         0.0F,
         width - sideWidth,
         0.0F,
         new int[]{1979843334, 131846}
      );
      float bottomHeight = Math.min(100.0F, height * 0.25F);
      drawGradient(
         canvas,
         Rect.makeXYWH(0.0F, height - bottomHeight, width, bottomHeight),
         0.0F,
         height,
         0.0F,
         height - bottomHeight,
         new int[]{1979843334, 131846}
      );
   }

   private static void drawGradient(Canvas canvas, Rect rect, float startX, float startY, float endX, float endY, int[] array) {
      drawGradient(canvas, rect, startX, startY, endX, endY, array, null);
   }

   private static void drawGradient(Canvas canvas, Rect rect, float startX, float startY, float endX, float endY, int[] array, float[] array2) {
      Shader shader = array2 == null ? Shader.makeLinearGradient(startX, startY, endX, endY, array) : Shader.makeLinearGradient(startX, startY, endX, endY, array, array2);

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
            int imageWidth = imageReader.getWidth(0);
            int imageHeight = imageReader.getHeight(0);
            long pixelCount = (long)imageWidth * imageHeight;
            if (imageWidth <= 0 || imageHeight <= 0 || pixelCount > 40000000L) {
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

   private static float positiveModulo(float input, float modulus) {
      float remainder = input % modulus;
      return remainder < 0.0F ? remainder + modulus : remainder;
   }

   private static float clamp(float num, float min2, float max2) {
      return Math.max(min2, Math.min(max2, num));
   }

   public static boolean prismImage(Canvas canvas, float width, float height, float mouseX, float mouseY) {
      if (!(width <= 0.0F) && !(height <= 0.0F) && Minecraft.getInstance() != null && Minecraft.getInstance().gameDirectory != null) {
         ensureBackgroundStateLoaded();
         if (!gridBackground && customMainMenuBackground != null) {
            drawMainMenu(canvas, width, height, 0.0F, mouseX, mouseY, 90);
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
