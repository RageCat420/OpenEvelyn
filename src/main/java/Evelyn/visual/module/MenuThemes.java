package Evelyn.visual.module;

import Evelyn.client.FlowerClient;
import Evelyn.client.mod.gui.FlowerClientTitleScreen;
import Evelyn.client.mod.gui.PhobosLoadingScreen;
import Evelyn.client.mod.gui.repository.RepositoryGuiScreen;
import Evelyn.client.mod.modules.impl.client.ClickGui;
import Evelyn.client.mod.modules.impl.client.HudEditor;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.visual.Setsuna;
import Evelyn.visual.ui.clickgui.PopClickGuiScreen;
import Evelyn.visual.ui.clickgui.WindowClickGuiScreen;
import Evelyn.visual.ui.screen.MainMenuScreen;
import Evelyn.visual.ui.screen.TitleScreenMode;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;

public final class MenuThemes {
   private static EnumSetting<MenuThemes.Theme> setting;
   private static EnumSetting<MenuThemes.Theme> mainMenuSetting;
   private static MenuThemes.Theme preference = MenuThemes.Theme.Setsuna;
   private static MenuThemes.Theme mainMenuPreference = MenuThemes.Theme.Setsuna;
   private static boolean preferenceRead;
   private static boolean pending;
   private static boolean pendingMainMenu;
   private static boolean legacyOpen;
   private static boolean backgroundDrawn;

   private MenuThemes() {
   }

   public static void beginFrame() {
      backgroundDrawn = false;
   }

   public static boolean claimBackground() {
      if (backgroundDrawn) {
         return false;
      }

      backgroundDrawn = true;
      return true;
   }

   public static void attach(ClickGui clickGui) {
      if (setting == null) {
         ensurePreference();
         setting = (new EnumSetting<MenuThemes.Theme>("MenuTheme", preference) {
            @Override
            public void loadSetting(String text) {
            }

            @Override
            public void resetValue() {
            }

            public void setValue(MenuThemes.Theme theme) {
               if (theme != null && theme != this.getValue()) {
                  super.setValue(theme);
                  MenuThemes.changed();
               }
            }
         }).injectTask(MenuThemes::changed);
         mainMenuSetting = (new EnumSetting<MenuThemes.Theme>("MainMenuTheme", mainMenuPreference) {
            @Override
            public void loadSetting(String text) {
            }

            @Override
            public void resetValue() {
            }

            public void setValue(MenuThemes.Theme theme) {
               if (theme != null && theme != this.getValue()) {
                  super.setValue(theme);
                  MenuThemes.mainMenuChanged();
               }
            }
         }).injectTask(MenuThemes::mainMenuChanged);
         clickGui.getSettings().add(0, setting);
         clickGui.getSettings().add(1, mainMenuSetting);
      }
   }

   public static MenuThemes.Theme get() {
      ensurePreference();
      return setting == null ? preference : setting.getValue();
   }

   public static boolean isSetsuna() {
      Theme theme = get();
      return theme == Theme.Setsuna || (theme == Theme.Flower && (FlowerClient.MODULE == null || ClickGui.getInstance() == null));
   }

   public static MenuThemes.Theme getMainMenuTheme() {
      ensurePreference();
      return mainMenuSetting == null ? mainMenuPreference : mainMenuSetting.getValue();
   }

   public static boolean isMainMenuSetsuna() {
      return useSetsunaHud() && getMainMenuTheme() != MenuThemes.Theme.Flower;
   }

   public static boolean isScreenThemeSetsuna() {
      Minecraft client = Minecraft.getInstance();
      return client != null && client.level != null ? usesVisualMenu() : isMainMenuSetsuna();
   }

   public static boolean useSetsunaHud() {
      return true;
   }

   public static void set(MenuThemes.Theme theme) {
      if (theme != null && get() != theme) {
         if (setting != null) {
            setting.setValue(theme);
         } else {
            preference = theme;
            changed();
         }
      }
   }

   public static void setMainMenuTheme(MenuThemes.Theme theme) {
      if (theme != null && getMainMenuTheme() != theme) {
         if (mainMenuSetting != null) {
            mainMenuSetting.setValue(theme);
         } else {
            mainMenuPreference = theme;
            mainMenuChanged();
         }
      }
   }

   public static void restorePreference() {
      ensurePreference();
      if (setting != null) {
         setting.setValue(preference);
      }

      if (mainMenuSetting != null) {
         mainMenuSetting.setValue(mainMenuPreference);
      }
   }

   private static void changed() {
      preference = get();
      savePreference();
      pending = true;
   }

   private static void mainMenuChanged() {
      mainMenuPreference = getMainMenuTheme();
      savePreference();
      TitleScreenMode.useSetsuna();
      pendingMainMenu = true;
   }

   public static void tick() {
      Minecraft client = Minecraft.getInstance();
      if (client != null) {
         if (pendingMainMenu) {
            pendingMainMenu = false;
            Screen screen3 = client.screen;
            if (screen3 instanceof TitleScreen || screen3 instanceof FlowerClientTitleScreen || screen3 instanceof PhobosLoadingScreen || screen3 instanceof MainMenuScreen
               )
             {
               client.setScreen(new TitleScreen());
            }
         }

         if (pending) {
            pending = false;
            Screen screen2 = client.screen;
            HudEditor hudEditor = HudEditor.INSTANCE;
            if (hudEditor != null && hudEditor.isOn() && hudEditor.isEditorScreen(screen2)) {
               client.setScreen(hudEditor.createThemeScreen());
            } else if (screen2 instanceof RepositoryGuiScreen || screen2 instanceof PopClickGuiScreen || screen2 instanceof WindowClickGuiScreen) {
               client.setScreen(Evelyn.visual.module.modules.ClickGui.INSTANCE.createScreen(null));
            }
         }

         boolean instance = !usesVisualMenu() && client.screen instanceof RepositoryGuiScreen;
         if (legacyOpen && !instance) {
            FlowerPortRuntime.save();
         }

         legacyOpen = instance;
      }
   }

   public static Screen flowerScreen() {
      ClickGui clickGui = ClickGui.getInstance();
      if (clickGui == null) {
         throw new IllegalStateException("Flower menu is not initialized");
      }

      clickGui.prepareRepositoryScreen();
      return RepositoryGuiScreen.getInstance();
   }

   public static EnumSetting<MenuThemes.Theme> flowerSetting() {
      return setting;
   }

   public static EnumSetting<MenuThemes.Theme> flowerMainMenuSetting() {
      return mainMenuSetting;
   }

   private static Path file() {
      return Minecraft.getInstance().gameDirectory.toPath().resolve("Evelyncfg/visual/menu-theme.properties");
   }

   private static void ensurePreference() {
      if (!preferenceRead && Minecraft.getInstance() != null) {
         readPreference();
         preferenceRead = true;
      }
   }

   private static void readPreference() {
      Path path = file();
      if (Files.isRegularFile(path)) {
         try (BufferedReader bufferedReader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            Properties properties = new Properties();
            properties.load(bufferedReader);
            preference = parseTheme(properties.getProperty("theme"), MenuThemes.Theme.Setsuna);
            mainMenuPreference = parseTheme(properties.getProperty("mainMenuTheme"), preference);
         } catch (IOException | IllegalArgumentException error) {
            Setsuna.LOGGER.warn("Could not read menu themes; using Setsuna", error);
         }
      }
   }

   private static MenuThemes.Theme parseTheme(String text, MenuThemes.Theme theme2) {
      if (text == null) {
         return theme2;
      }

      try {
         return MenuThemes.Theme.valueOf(text.trim());
      } catch (IllegalArgumentException error) {
         Setsuna.LOGGER.warn("Unknown menu theme {}; using {}", text, theme2);
         return theme2;
      }
   }

   private static void savePreference() {
      Path path = file();
      Path path2 = null;

      try {
         Files.createDirectories(path.getParent());
         path2 = Files.createTempFile(path.getParent(), ".menu-theme-", ".tmp");
         Files.writeString(path2, "theme=" + preference.name() + "\nmainMenuTheme=" + mainMenuPreference.name() + "\n", StandardCharsets.UTF_8);

         try {
            Files.move(path2, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
         } catch (AtomicMoveNotSupportedException error3) {
            Files.move(path2, path, StandardCopyOption.REPLACE_EXISTING);
         }
      } catch (IOException error2) {
         Setsuna.LOGGER.warn("Could not save menu theme", error2);
      } finally {
         if (path2 != null) {
            try {
               Files.deleteIfExists(path2);
            } catch (IOException error) {
            }
         }
      }
   }

   public static boolean isPrism() {
      return get() == MenuThemes.Theme.Prism && useSetsunaHud();
   }

   public static boolean isPrismHome() {
      return getMainMenuTheme() == MenuThemes.Theme.Prism && useSetsunaHud();
   }

   public static boolean usesVisualMenu() {
      return isSetsuna() || isPrism();
   }

   public static boolean prismForScreen() {
      Minecraft client = Minecraft.getInstance();
      return client != null && client.level != null ? isPrism() : isPrismHome();
   }

   public enum Theme {
      Flower,
      Setsuna,
      Prism;
   }
}
