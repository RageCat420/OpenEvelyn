package Evelyn.client.mod.modules.impl.render;

import Evelyn.client.api.utils.render.CrystalAnimation;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;

public class CrystalModel extends Module {
   public static CrystalModel INSTANCE;
   public final BooleanSetting bobbing = this.add(new BooleanSetting("Bobbing", true).setParent());
   public final SliderSetting bobSpeed = this.add(
      new SliderSetting(
            "BobSpeed",
            1.0,
            0.0,
            5.0,
            0.01,
            this.bobbing::isOpen
         )
         .setSuffix("x")
   );
   public final SliderSetting bobHeight = this.add(
      new SliderSetting(
            "BobHeight",
            1.0,
            0.0,
            3.0,
            0.01,
            this.bobbing::isOpen
         )
         .setSuffix("x")
   );
   public final SliderSetting yOffset = this.add(
      new SliderSetting(
            "YOffset",
            0.0,
            -2.0,
            2.0,
            0.01
         )
         .setSuffix("m")
   );
   public final SliderSetting rotationSpeed = this.add(
      new SliderSetting(
            "RotationSpeed",
            1.0,
            -5.0,
            5.0,
            0.01
         )
         .setSuffix("x")
   );
   public final SliderSetting rotationAngle = this.add(
      new SliderSetting(
            "RotationAngle",
            0.0,
            -180.0,
            180.0,
            1.0
         )
         .setSuffix("°")
   );
   public final SliderSetting scale = this.add(
      new SliderSetting(
            "Scale",
            1.0,
            0.1,
            5.0,
            0.01
         )
         .setSuffix("x")
   );

   public CrystalModel() {
      super("CrystalModel", Module.Category.Render);
      this.setChinese("水晶模型");
      INSTANCE = this;
   }

   public float getYOffset(EndCrystal crystal, float tickDelta) {
      return this.getYOffset(crystal.time + tickDelta);
   }

   public float getYOffset(float age) {
      return CrystalAnimation.yOffset(age, this.bobbing.getValue(), this.bobSpeed.getValueFloat(), this.bobHeight.getValueFloat(), this.yOffset.getValueFloat());
   }

   public float transformRotation(float vanillaDegrees) {
      return CrystalAnimation.rotation(vanillaDegrees, this.rotationSpeed.getValueFloat(), this.rotationAngle.getValueFloat());
   }

   @Override
   public String flowerConfigClassId() {
      return "CrystalModel";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.bobbing == setting) {
         return "bobbing";
      } else if (this.bobSpeed == setting) {
         return "bobSpeed";
      } else if (this.bobHeight == setting) {
         return "bobHeight";
      } else if (this.yOffset == setting) {
         return "yOffset";
      } else if (this.rotationSpeed == setting) {
         return "rotationSpeed";
      } else if (this.rotationAngle == setting) {
         return "rotationAngle";
      } else {
         return this.scale == setting ? "scale" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
