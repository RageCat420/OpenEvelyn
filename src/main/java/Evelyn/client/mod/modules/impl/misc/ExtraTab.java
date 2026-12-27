package Evelyn.client.mod.modules.impl.misc;

import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;

public class ExtraTab extends Module {
   public static ExtraTab INSTANCE;
   public final SliderSetting size = this.add(
      new SliderSetting(
         "Size",
         200.0,
         80.0,
         1000.0,
         1.0
      )
   );
   public final SliderSetting columns = this.add(
      new SliderSetting(
         "Columns",
         20.0,
         1.0,
         100.0,
         1.0
      )
   );

   public ExtraTab() {
      super("ExtraTab", Module.Category.Misc);
      this.setChinese("列表无上限");
      INSTANCE = this;
   }

   @Override
   public String flowerConfigClassId() {
      return "ExtraTab";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.size == setting) {
         return "size";
      } else {
         return this.columns == setting ? "columns" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
