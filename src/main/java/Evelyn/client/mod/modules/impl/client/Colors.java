package Evelyn.client.mod.modules.impl.client;

import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import java.awt.Color;

public class Colors extends Module {
   public static Colors INSTANCE;
   public final ColorSetting clientColor = this.add(new ColorSetting("Color", new Color(255, 0, 0)).allowClientColor(false));

   public Colors() {
      super("Colors", Module.Category.Client);
      this.setChinese("颜色");
      INSTANCE = this;
   }

   @Override
   public void enable() {
      this.state = true;
   }

   @Override
   public void disable() {
      this.state = true;
   }

   @Override
   public boolean isOn() {
      return true;
   }

   @Override
   public String flowerConfigClassId() {
      return "ColorsModule";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      return this.clientColor == setting ? "clientColor" : super.flowerConfigSettingFieldId(setting);
   }
}
