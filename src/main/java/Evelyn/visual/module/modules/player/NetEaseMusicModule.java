package Evelyn.visual.module.modules.player;

import Evelyn.visual.module.Category;
import Evelyn.visual.module.Module;
import Evelyn.visual.setting.settings.ButtonSetting;
import Evelyn.visual.setting.settings.EnumSetting;
import Evelyn.visual.setting.settings.IntSetting;
import Evelyn.visual.ui.screen.MusicBackgroundSettings;
import Evelyn.visual.ui.screen.MusicScreen;

public final class NetEaseMusicModule extends Module {
   public static final NetEaseMusicModule INSTANCE = new NetEaseMusicModule();
   public final EnumSetting<NetEaseMusicModule.ColorPreset> colorPreset = this.add(new EnumSetting<>("Color Preset", NetEaseMusicModule.ColorPreset.Midnight));
   public final ButtonSetting importBackground = this.add(new ButtonSetting("Import Background", MusicBackgroundSettings::importImage));
   public final ButtonSetting resetBackground = this.add(
      new ButtonSetting("Reset Background", MusicBackgroundSettings::reset).visibleWhen(MusicBackgroundSettings::hasImage)
   );
   public final IntSetting backgroundOpacity = this.add(new IntSetting("Background Opacity", 58, 10, 100, 1).visibleWhen(MusicBackgroundSettings::hasImage));
   public final ButtonSetting open = this.add(new ButtonSetting("Open", this::openScreen));

   private NetEaseMusicModule() {
      super("Music", Category.CLIENT);
      this.setToggleable(false);
   }

   @Override
   public String id() {
      return "netease_music";
   }

   @Override
   protected void onTrigger() {
      this.openScreen();
   }

   private void openScreen() {
      this.mc.setScreen(new MusicScreen(this.mc.screen));
   }

   public enum ColorPreset {
      Midnight(-10101038, -37023, -16249586, -15920364, -16052207, -652730335),
      RoseMint(-36975, -9903935, -15594220, -15200231, -15725806, -651945948),
      VioletLime(-4687361, -3607190, -15791338, -15265761, -15988462, -652011219),
      AmberAzure(-608182, -10967297, -16052200, -15722203, -16249580, -652597707);

      private final int accent;
      private final int secondary;
      private final int background;
      private final int surface;
      private final int sidebar;
      private final int card;

      ColorPreset(int accent, int secondary, int background, int surface, int sidebar, int card) {
         this.accent = accent;
         this.secondary = secondary;
         this.background = background;
         this.surface = surface;
         this.sidebar = sidebar;
         this.card = card;
      }

      public int accent() {
         return this.accent;
      }

      public int secondary() {
         return this.secondary;
      }

      public int background() {
         return this.background;
      }

      public int surface() {
         return this.surface;
      }

      public int sidebar() {
         return this.sidebar;
      }

      public int card() {
         return this.card;
      }
   }
}
