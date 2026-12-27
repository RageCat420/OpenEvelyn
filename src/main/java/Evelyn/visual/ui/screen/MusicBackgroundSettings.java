package Evelyn.visual.ui.screen;

import Evelyn.visual.Setsuna;
import io.github.humbleui.skija.Image;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Iterator;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import net.minecraft.client.Minecraft;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

public final class MusicBackgroundSettings {
   private static final long MAX_BYTES = 33554432L;
   private static final long MAX_PIXELS = 40000000L;

   private MusicBackgroundSettings() {
   }

   public static void importImage() {
      Minecraft client = Minecraft.getInstance();
      String text = TinyFileDialogs.tinyfd_openFileDialog(
         "Import NetEase Music background", client.gameDirectory.getAbsolutePath(), null, "PNG, JPG, BMP, or GIF image", false
      );
      if (text != null && !text.isBlank()) {
         Path path2 = Path.of(text);
         Path path = backgroundPath();
         Path path3 = path.resolveSibling(path.getFileName() + ".tmp");
         BufferedImage bufferedImage = null;

         try {
            if (!Files.isRegularFile(path2)) {
               throw new IOException("The selected image does not exist.");
            }

            long fileSize = Files.size(path2);
            if (fileSize <= 0L || fileSize > 33554432L) {
               throw new IOException("The image must be smaller than 32 MB.");
            }

            bufferedImage = decode(path2);
            Files.createDirectories(path.getParent());
            if (!ImageIO.write(bufferedImage, "png", path3.toFile())) {
               throw new IOException("The image could not be converted to PNG.");
            }

            moveReplacing(path3, path);
         } catch (IOException | RuntimeException error2) {
            Setsuna.LOGGER.warn("Unable to import NetEase Music background {}", path2, error2);
            showError(error2.getMessage());
         } finally {
            if (bufferedImage != null) {
               bufferedImage.flush();
            }

            try {
               Files.deleteIfExists(path3);
            } catch (IOException error) {
            }
         }
      }
   }

   public static void reset() {
      try {
         Files.deleteIfExists(backgroundPath());
      } catch (IOException error) {
         Setsuna.LOGGER.warn("Unable to reset NetEase Music background", error);
         showError(error.getMessage());
      }
   }

   public static boolean hasImage() {
      return Files.isRegularFile(backgroundPath());
   }

   static Image loadImage() {
      Path path = backgroundPath();
      if (!Files.isRegularFile(path)) {
         return null;
      }

      try {
         return Image.makeFromEncoded(Files.readAllBytes(path));
      } catch (IOException | RuntimeException error) {
         Setsuna.LOGGER.warn("Unable to load NetEase Music background", error);
         return null;
      }
   }

   private static BufferedImage decode(Path path) throws IOException {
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
            int width = imageReader.getWidth(0);
            int height = imageReader.getHeight(0);
            if (width <= 0 || height <= 0 || (long)width * height > 40000000L) {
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

   private static Path backgroundPath() {
      return Minecraft.getInstance().gameDirectory.toPath().resolve("Evelyncfg/visual").resolve("backgrounds").resolve("netease-music.png");
   }

   private static void moveReplacing(Path path, Path path2) throws IOException {
      try {
         Files.move(path, path2, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
      } catch (AtomicMoveNotSupportedException error) {
         Files.move(path, path2, StandardCopyOption.REPLACE_EXISTING);
      }
   }

   private static void showError(String text) {
      TinyFileDialogs.tinyfd_messageBox(
         "NetEase Music background", text != null && !text.isBlank() ? text : "The selected image could not be imported.", "ok", "error", 1
      );
   }
}
