package Evelyn.client.mod.gui.background;

import Evelyn.client.mod.modules.impl.client.ClientSetting;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;

public final class MainMenuModePreference {
   private static final String CONFIG_KEY = "ClientSetting_MainMenuBg:";
   private static Boolean savedPhobosMode;

   private MainMenuModePreference() {
   }

   public static boolean isPhobosSelected() {
      if (ClientSetting.INSTANCE != null) {
         return ClientSetting.INSTANCE.mainMenuBg.getValue() == ClientSetting.MainMenuBg.PHOBOS;
      }

      if (savedPhobosMode == null) {
         savedPhobosMode = readSavedMode();
      }

      return savedPhobosMode;
   }

   private static boolean readSavedMode() {
      try {
         Minecraft client = Minecraft.getInstance();
         Path runDirectory = client != null && client.gameDirectory != null ? client.gameDirectory.toPath() : Path.of(System.getProperty("user.dir", "."));
         Path options = runDirectory.resolve("lyrae").resolve("options.txt");
         if (!Files.isRegularFile(options)) {
            return ClientSetting.DEFAULT_MAIN_MENU_BG == ClientSetting.MainMenuBg.PHOBOS;
         }

         for (String line : Files.readAllLines(options, StandardCharsets.UTF_8)) {
            if (line.startsWith("ClientSetting_MainMenuBg:")) {
               return "PHOBOS".equalsIgnoreCase(line.substring("ClientSetting_MainMenuBg:".length()).trim());
            }
         }
      } catch (Throwable throwable) {
         System.err.println("[FlowerClient] Could not read startup main-menu mode: " + throwable.getMessage());
      }

      return ClientSetting.DEFAULT_MAIN_MENU_BG == ClientSetting.MainMenuBg.PHOBOS;
   }
}
