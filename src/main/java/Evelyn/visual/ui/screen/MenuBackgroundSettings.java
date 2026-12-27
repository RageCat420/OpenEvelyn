package Evelyn.visual.ui.screen;

import Evelyn.visual.Setsuna;
import io.github.humbleui.skija.Canvas;
import java.io.IOException;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

public final class MenuBackgroundSettings {
   private MenuBackgroundSettings() {
   }

   public static boolean importImage() {
      Minecraft client = Minecraft.getInstance();
      String text = TinyFileDialogs.tinyfd_openFileDialog(
         "Import Setsuna background", client.gameDirectory.getAbsolutePath(), null, "PNG, JPG, BMP, or GIF image", false
      );
      if (text != null && !text.isBlank()) {
         try {
            ScreenBackdrop.importMainMenuBackground(Path.of(text));
            return true;
         } catch (IOException | RuntimeException error) {
            Setsuna.LOGGER.warn("Unable to import menu background {}", text, error);
            showError(error.getMessage());
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean reset() {
      try {
         ScreenBackdrop.resetMainMenuBackground();
         return true;
      } catch (IOException error) {
         Setsuna.LOGGER.warn("Unable to reset the custom menu background", error);
         showError(error.getMessage());
         return false;
      }
   }

   public static boolean canReset() {
      return ScreenBackdrop.canResetMainMenuBackground();
   }

   private static void showError(String text) {
      String text2 = text != null && !text.isBlank() ? text : "The selected image could not be imported.";
      TinyFileDialogs.tinyfd_messageBox("Setsuna background", text2, "ok", "error", 1);
   }

   public static boolean prismImage(Canvas canvas, float width, float height, float mouseX, float mouseY) {
      return ScreenBackdrop.prismImage(canvas, width, height, mouseX, mouseY);
   }
}
