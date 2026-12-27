package Evelyn.visual.module.modules;

import Evelyn.visual.Setsuna;
import Evelyn.visual.module.Category;
import Evelyn.visual.module.Module;
import Evelyn.visual.notification.NotificationManager;
import Evelyn.visual.notification.NotificationType;
import Evelyn.visual.render.SkijaUi;
import Evelyn.visual.setting.settings.ButtonSetting;
import Evelyn.visual.setting.settings.FontSetting;
import java.awt.Desktop;
import java.awt.EventQueue;
import java.awt.FileDialog;
import java.awt.Frame;
import java.awt.Desktop.Action;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

public final class FontModule extends Module {
   public static final FontModule INSTANCE = new FontModule();
   public final FontSetting font = this.add(new FontSetting("Font", "Client", SkijaUi::availableFontNames));
   public final ButtonSetting importFont = this.add(new ButtonSetting("Import Font", this::chooseFont));
   public final ButtonSetting reload = this.add(new ButtonSetting("Reload Fonts", this::reloadFonts));
   public final ButtonSetting openFolder = this.add(new ButtonSetting("Open Font Folder", this::openFontFolder));

   private FontModule() {
      super("Font", Category.CLIENT);
      this.setToggleable(false);
      this.font.onChange(SkijaUi::selectFont);
   }

   @Override
   protected void onTrigger() {
      this.chooseFont();
   }

   private void chooseFont() {
      if (isWindows()) {
         this.chooseWindowsFont();
      } else {
         EventQueue.invokeLater(() -> {
            try {
               FileDialog fileDialog = new FileDialog((Frame)null, "Import Setsuna font", 0);
               fileDialog.setFilenameFilter((file2, fileName) -> {
                  String lowerName = fileName.toLowerCase(Locale.ROOT);
                  return lowerName.endsWith(".ttf") || lowerName.endsWith(".otf") || lowerName.endsWith(".ttc");
               });
               fileDialog.setVisible(true);
               String text2 = fileDialog.getFile();
               String text = fileDialog.getDirectory();
               fileDialog.dispose();
               if (text2 != null && text != null) {
                  Path path = Path.of(text, text2);
                  this.mc.execute(() -> this.importFont(path));
               }
            } catch (RuntimeException error) {
               Setsuna.LOGGER.warn("Could not open the font file picker", error);
               this.mc.execute(() -> notifyResult(NotificationType.ERROR, "Could not open file picker"));
            }
         });
      }
   }

   private void chooseWindowsFont() {
      CompletableFuture.<Path>supplyAsync(
            () -> {
               String text = "$OutputEncoding=[Console]::OutputEncoding=[Text.Encoding]::UTF8;Add-Type -AssemblyName System.Windows.Forms;$dialog=New-Object System.Windows.Forms.OpenFileDialog;$dialog.Title='Import Setsuna font';$dialog.Filter='Font files (*.ttf;*.otf;*.ttc)|*.ttf;*.otf;*.ttc';if($dialog.ShowDialog() -eq [System.Windows.Forms.DialogResult]::OK){[Console]::Out.Write($dialog.FileName)}";

               try {
                  Process process = new ProcessBuilder("powershell.exe", "-NoProfile", "-STA", "-WindowStyle", "Hidden", "-Command", text)
                     .redirectErrorStream(true)
                     .start();
                  String text2 = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
                  int waitFor2 = process.waitFor();
                  if (waitFor2 != 0) {
                     throw new IOException("Font picker exited with code " + waitFor2);
                  } else {
                     return text2.isBlank() ? null : Path.of(text2);
                  }
               } catch (IOException error) {
                  throw new RuntimeException(error);
               } catch (InterruptedException error3) {
                  Thread.currentThread().interrupt();
                  throw new RuntimeException(error3);
               }
            }
         )
         .thenAccept(path -> {
            if (path != null) {
               this.mc.execute(() -> this.importFont(path));
            }
         })
         .exceptionally(error2 -> {
            Setsuna.LOGGER.warn("Could not open the Windows font file picker", error2);
            this.mc.execute(() -> notifyResult(NotificationType.ERROR, "Could not open file picker"));
            return null;
         });
   }

   private void importFont(Path path) {
      try {
         String text = SkijaUi.importFont(path);
         this.font.set(text);
         notifyResult(NotificationType.SUCCESS, "Imported " + text);
      } catch (IOException | RuntimeException error) {
         Setsuna.LOGGER.warn("Could not import font from {}", path, error);
         notifyResult(NotificationType.ERROR, "Invalid or unreadable font file");
      }
   }

   private void reloadFonts() {
      SkijaUi.reloadImportedFonts();
      this.font.reconcile();
      SkijaUi.selectFont(this.font.get());
      notifyResult(NotificationType.INFO, "Font list reloaded");
   }

   private void openFontFolder() {
      try {
         Path path = SkijaUi.fontDirectory();
         if (isWindows()) {
            new ProcessBuilder("explorer.exe", path.toString()).start();
            return;
         }

         if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Action.OPEN)) {
            throw new IOException("Desktop folder opening is unavailable");
         }

         Desktop.getDesktop().open(path.toFile());
      } catch (IOException | RuntimeException error) {
         Setsuna.LOGGER.warn("Could not open the font directory", error);
         notifyResult(NotificationType.ERROR, "Could not open font folder");
      }
   }

   private static void notifyResult(NotificationType notificationType, String text) {
      NotificationManager.INSTANCE.post(notificationType, "Font", text);
   }

   private static boolean isWindows() {
      return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
   }
}
