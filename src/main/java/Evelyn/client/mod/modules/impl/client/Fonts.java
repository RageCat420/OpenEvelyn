package Evelyn.client.mod.modules.impl.client;

import Evelyn.api.core.impl.FontManager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;

public class Fonts extends Module {
   public static Fonts INSTANCE;
   public final EnumSetting<Fonts.FontMode> mode = this.add(new EnumSetting<>("Mode", Fonts.FontMode.MINECRAFT, () -> false));
   public final SliderSetting size = this.add(
      new SliderSetting(
         "Size",
         8.0,
         1.0,
         15.0,
         1.0
      )
   );
   public final SliderSetting shift = this.add(
      new SliderSetting(
         "Shift",
         0.0,
         -10.0,
         10.0,
         1.0
      )
   );
   public final SliderSetting translate = this.add(
      new SliderSetting(
         "Translate",
         0.0,
         -10.0,
         10.0,
         1.0
      )
   );
   public final EnumSetting<Fonts.Style> style = this.add(new EnumSetting<>("Style", Fonts.Style.PLAIN, () -> false));

   public Fonts() {
      super("Fonts", Module.Category.Client);
      this.setChinese("字体");
      INSTANCE = this;
   }

   @Override
   public void enable() {
      super.enable();
      this.refresh();
   }

   public void refresh() {
      FontManager.refresh();
   }

   public void onSettingChanged() {
      if (this.isOn()) {
         FontManager.refresh();
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "Fonts";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.mode == setting) {
         return "mode";
      } else if (this.size == setting) {
         return "size";
      } else if (this.shift == setting) {
         return "shift";
      } else if (this.translate == setting) {
         return "translate";
      } else {
         return this.style == setting ? "style" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum FontMode {
      DEFAULT(true),
      MISANS(true),
      BOREL(true),
      HOPRC(true),
      HYW(true),
      SYSTEM(true),
      MINECRAFT(false),
      CUSTOM_OTF(true),
      LEXENDDECA(true),
      JURA(true),
      OXANIUM(true),
      ORBITRON(true);

      private final boolean custom;

      FontMode(boolean custom) {
         this.custom = custom;
      }

      public boolean isCustom() {
         return false;
      }
   }

   public enum Style {
      PLAIN(0),
      BOLD(1),
      ITALIC(2);

      private final int awtStyle;

      Style(int awtStyle) {
         this.awtStyle = awtStyle;
      }

      public int get() {
         return this.awtStyle;
      }
   }
}
