package Evelyn.visual.module.modules;

import Evelyn.visual.module.Category;
import Evelyn.visual.module.MenuThemes;
import Evelyn.visual.module.Module;
import Evelyn.visual.setting.settings.BooleanSetting;
import Evelyn.visual.setting.settings.ColorSetting;
import Evelyn.visual.setting.settings.EnumSetting;
import Evelyn.visual.setting.settings.IntSetting;
import Evelyn.visual.ui.clickgui.PopClickGuiScreen;
import Evelyn.visual.ui.clickgui.WindowClickGuiScreen;
import com.google.gson.JsonElement;
import java.awt.Color;
import net.minecraft.client.gui.screens.Screen;

public final class ClickGui extends Module {
   public static final ClickGui INSTANCE = new ClickGui();
   public final EnumSetting<MenuThemes.Theme> menuTheme = this.add(new EnumSetting<MenuThemes.Theme>("MenuTheme", MenuThemes.Theme.Setsuna) {
      public MenuThemes.Theme get() {
         return MenuThemes.get();
      }

      public void set(MenuThemes.Theme theme) {
         MenuThemes.set(theme);
      }

      @Override
      public void reset() {
      }

      @Override
      public JsonElement toJson() {
         return null;
      }

      @Override
      public void fromJson(JsonElement json) {
      }
   });
   public final EnumSetting<MenuThemes.Theme> mainMenuTheme = this.add(new EnumSetting<MenuThemes.Theme>("MainMenuTheme", MenuThemes.Theme.Setsuna) {
      public MenuThemes.Theme get() {
         return MenuThemes.getMainMenuTheme();
      }

      public void set(MenuThemes.Theme theme) {
         MenuThemes.setMainMenuTheme(theme);
      }

      @Override
      public void reset() {
      }

      @Override
      public JsonElement toJson() {
         return null;
      }

      @Override
      public void fromJson(JsonElement json) {
      }
   });
   public final EnumSetting<ClickGui.Mode> mode = this.add(new EnumSetting<>("Mode", ClickGui.Mode.Pop));
   public final BooleanSetting daylightMode = this.add(new BooleanSetting("Daylight Mode", false).visibleWhen(() -> this.mode.is(ClickGui.Mode.Pop)));
   public final IntSetting popBackgroundBlur = this.add(new IntSetting("Background Blur", 5, 0, 10, 1).visibleWhen(() -> this.mode.is(ClickGui.Mode.Pop)));
   public final ColorSetting accent = this.add(new ColorSetting("Accent", new Color(166, 86, 238), false));
   public final IntSetting guiScale = this.add(new IntSetting("GUI Scale", 100, 65, 125, 5));

   private ClickGui() {
      super("ClickGUI", Category.CLIENT);
      this.setToggleable(false);
      this.setDefaultKeyBind(344);
   }

   @Override
   protected void onTrigger() {
      this.mc.setScreen(this.createScreen(null));
   }

   public Screen createScreen(Screen screen) {
      if (MenuThemes.isPrism()) {
         return new PopClickGuiScreen(screen);
      }

      if (!MenuThemes.isSetsuna()) {
         return MenuThemes.flowerScreen();
      }

      return switch ((ClickGui.Mode)this.mode.get()) {
         case Drop -> new WindowClickGuiScreen(screen);
         case Pop -> new PopClickGuiScreen(screen);
      };
   }

   public enum Mode {
      Drop,
      Pop;
   }
}
