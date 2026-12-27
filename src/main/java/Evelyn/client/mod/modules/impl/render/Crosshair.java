package Evelyn.client.mod.modules.impl.render;

import Evelyn.client.api.utils.render.Render2DUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Matrix3x2fStack;

public class Crosshair extends Module {
   public static Crosshair INSTANCE;
   public final SliderSetting length = this.add(
      new SliderSetting(
         "Length",
         5.0,
         0.0,
         20.0,
         0.1
      )
   );
   public final SliderSetting thickness = this.add(
      new SliderSetting(
         "Thickness",
         2.0,
         0.0,
         20.0,
         0.1
      )
   );
   public final SliderSetting interval = this.add(
      new SliderSetting(
         "Interval",
         2.0,
         0.0,
         20.0,
         0.1
      )
   );
   private final ColorSetting color = this.add(new ColorSetting("Color"));

   public Crosshair() {
      super("Crosshair", Module.Category.Render);
      this.setChinese("准星");
      INSTANCE = this;
   }

   public void draw(GuiGraphicsExtractor context) {
      Matrix3x2fStack matrixStack = context.pose();
      float centerX = mc.getWindow().getGuiScaledWidth() / 2.0F;
      float centerY = mc.getWindow().getGuiScaledHeight() / 2.0F;
      Render2DUtil.drawRect(
         matrixStack,
         centerX - this.thickness.getValueFloat() / 2.0F,
         centerY - this.length.getValueFloat() - this.interval.getValueFloat(),
         this.thickness.getValueFloat(),
         this.length.getValueFloat(),
         this.color.getValue()
      );
      Render2DUtil.drawRect(
         matrixStack,
         centerX - this.thickness.getValueFloat() / 2.0F,
         centerY + this.interval.getValueFloat(),
         this.thickness.getValueFloat(),
         this.length.getValueFloat(),
         this.color.getValue()
      );
      Render2DUtil.drawRect(
         matrixStack,
         centerX + this.interval.getValueFloat(),
         centerY - this.thickness.getValueFloat() / 2.0F,
         this.length.getValueFloat(),
         this.thickness.getValueFloat(),
         this.color.getValue()
      );
      Render2DUtil.drawRect(
         matrixStack,
         centerX - this.interval.getValueFloat() - this.length.getValueFloat(),
         centerY - this.thickness.getValueFloat() / 2.0F,
         this.length.getValueFloat(),
         this.thickness.getValueFloat(),
         this.color.getValue()
      );
   }

   @Override
   public String flowerConfigClassId() {
      return "Crosshair";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.length == setting) {
         return "length";
      } else if (this.thickness == setting) {
         return "thickness";
      } else if (this.interval == setting) {
         return "interval";
      } else {
         return this.color == setting ? "color" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
