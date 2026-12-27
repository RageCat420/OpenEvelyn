package Evelyn.client.mod.modules.impl.render;

import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.optimizations.FrameInterpolation;

public class FrameInterp extends Module {
   public static FrameInterp INSTANCE;

   public FrameInterp() {
      super("FrameInterp", Module.Category.Render);
      this.setChinese("插帧");
      INSTANCE = this;
   }

   @Override
   public void onToggle() {
      if (!this.isOn()) {
         FrameInterpolation.cleanup();
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "FrameInterp";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      return super.flowerConfigSettingFieldId(setting);
   }
}
