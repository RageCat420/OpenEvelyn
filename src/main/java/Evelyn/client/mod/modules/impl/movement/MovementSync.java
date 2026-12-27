package Evelyn.client.mod.modules.impl.movement;

import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;

public class MovementSync extends Module {
   public static MovementSync INSTANCE;

   public MovementSync() {
      super("MovementSync", Module.Category.Movement);
      this.setChinese("移动同步");
      INSTANCE = this;
   }

   @Override
   public String flowerConfigClassId() {
      return "MovementSync";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      return super.flowerConfigSettingFieldId(setting);
   }
}
