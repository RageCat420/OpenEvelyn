package Evelyn.client.mod.modules.impl.render;

import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;

public class ModelModify extends Module {
   public static ModelModify INSTANCE;
   public final EnumSetting<ModelModify.Mode> mode = this.add(new EnumSetting<>("Mode", ModelModify.Mode.Sneak));

   public ModelModify() {
      super("ModelModify", "Modify player model pose", Module.Category.Render);
      this.setChinese("模型修改");
      INSTANCE = this;
   }

   public boolean isSneak() {
      return this.isOn() && this.mode.is(ModelModify.Mode.Sneak);
   }

   public boolean isSit() {
      return this.isOn() && this.mode.is(ModelModify.Mode.Sit);
   }

   public boolean isSwim() {
      return this.isOn() && this.mode.is(ModelModify.Mode.Swim);
   }

   public boolean isProne() {
      return this.isOn() && this.mode.is(ModelModify.Mode.Prone);
   }

   @Override
   public String flowerConfigClassId() {
      return "ModelModify";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      return this.mode == setting ? "mode" : super.flowerConfigSettingFieldId(setting);
   }

   public enum Mode {
      Sneak,
      Sit,
      Swim,
      Prone;
   }
}
