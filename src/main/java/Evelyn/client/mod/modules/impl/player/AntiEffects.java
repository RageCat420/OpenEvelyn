package Evelyn.client.mod.modules.impl.player;

import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;

public class AntiEffects extends Module {
   public static AntiEffects INSTANCE;
   public final BooleanSetting levitation = this.add(new BooleanSetting("Levitation", true));
   public final BooleanSetting slowFalling = this.add(new BooleanSetting("SlowFalling", true));

   public AntiEffects() {
      super("AntiEffects", Module.Category.Player);
      this.setChinese("反效果");
      INSTANCE = this;
   }

   @Override
   public String flowerConfigClassId() {
      return "AntiEffects";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.levitation == setting) {
         return "levitation";
      } else {
         return this.slowFalling == setting ? "slowFalling" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
