package Evelyn.client.mod.modules.impl.hud;

import Evelyn.client.api.utils.math.SmoothAnimationUtil;
import Evelyn.client.api.utils.render.Render2DUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.awt.Color;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.food.FoodData;
import org.joml.Matrix3x2fStack;

public class DFHungerBar extends Module {
   public static DFHungerBar INSTANCE;
   public final SliderSetting yOffset = this.add(
      new SliderSetting(
         "YOffset",
         -94.0,
         -300.0,
         300.0,
         1.0
      )
   );
   public final BooleanSetting leftSettings = this.add(new BooleanSetting("LeftBar", true).setParent());
   public final SliderSetting leftWidth = this.add(
      new SliderSetting(
         "LeftWidth",
         71.0,
         20.0,
         300.0,
         1.0,
         () -> this.leftSettings.isOpen()
      )
   );
   public final SliderSetting leftHeight = this.add(
      new SliderSetting(
         "LeftHeight",
         4.0,
         1.0,
         10.0,
         1.0,
         () -> this.leftSettings.isOpen()
      )
   );
   public final BooleanSetting rightSettings = this.add(new BooleanSetting("RightBar", true).setParent());
   public final SliderSetting rightWidth = this.add(
      new SliderSetting(
         "RightWidth",
         34.0,
         10.0,
         200.0,
         1.0,
         () -> this.rightSettings.isOpen()
      )
   );
   public final SliderSetting rightHeight = this.add(
      new SliderSetting(
         "RightHeight",
         4.0,
         1.0,
         10.0,
         1.0,
         () -> this.rightSettings.isOpen()
      )
   );
   public final BooleanSetting dividerSettings = this.add(new BooleanSetting("Divider", true).setParent());
   public final SliderSetting dividerWidth = this.add(
      new SliderSetting(
         "DividerWidth",
         1.0,
         1.0,
         6.0,
         1.0,
         () -> this.dividerSettings.isOpen()
      )
   );
   public final SliderSetting dividerGap = this.add(
      new SliderSetting(
         "DividerGap",
         0.0,
         0.0,
         6.0,
         1.0,
         () -> this.dividerSettings.isOpen()
      )
   );
   public final ColorSetting dividerColor = this.add(new ColorSetting("DividerColor", new Color(0, 0, 0, 100), () -> this.dividerSettings.isOpen()));
   public final ColorSetting barColor = this.add(new ColorSetting("BarColor", new Color(255, 255, 255, 255)));
   public final ColorSetting bgColor = this.add(new ColorSetting("Background", new Color(136, 136, 136, 136)));
   public final SliderSetting smoothFactor = this.add(
      new SliderSetting(
         "SmoothFactor",
         0.08,
         0.01,
         0.5,
         0.01
      )
   );
   public final BooleanSetting hideVanilla = this.add(new BooleanSetting("HideVanilla", false));
   private final SmoothAnimationUtil smoothAnimationUtil = new SmoothAnimationUtil(20.0, 0.08);
   private final SmoothAnimationUtil smoothAnimationUtil2 = new SmoothAnimationUtil(5.0, 0.08);

   public DFHungerBar() {
      super("DFHungerBar", Module.Category.HUD);
      this.setChinese("三角洲体力条");
      INSTANCE = this;
   }

   public static boolean shouldHideVanilla() {
      return INSTANCE != null && INSTANCE.isOn() && INSTANCE.hideVanilla.getValue();
   }

   @Override
   public void onRender2D(GuiGraphicsExtractor drawContext, float tickDelta) {
      if (mc.player != null && mc.level != null) {
         FoodData hunger = mc.player.getFoodData();
         int foodLevel = hunger.getFoodLevel();
         float saturationLevel = hunger.getSaturationLevel();
         float displaySaturation;
         if (foodLevel >= 20) {
            displaySaturation = saturationLevel;
         } else {
            displaySaturation = 0.0F;
         }

         this.smoothAnimationUtil.setTarget(foodLevel);
         this.smoothAnimationUtil2.setTarget(displaySaturation);
         double sf = this.smoothFactor.getValue();
         double smoothFoodVal = this.computeSmoothedValue(this.smoothAnimationUtil, sf);
         double smoothSatVal = this.computeSmoothedValue(this.smoothAnimationUtil2, sf);
         float foodRatio = (float)Math.max(
            0.0, Math.min(smoothFoodVal / 20.0, 1.0)
         );
         float satRatio = (float)Math.max(
            0.0, Math.min(smoothSatVal / 20.0, 1.0)
         );
         float lw = this.leftWidth.getValueFloat();
         float lh = this.leftHeight.getValueFloat();
         float rw = this.rightWidth.getValueFloat();
         float rh = this.rightHeight.getValueFloat();
         float dw = this.dividerSettings.getValue() ? this.dividerWidth.getValueFloat() : 0.0F;
         float dg = this.dividerSettings.getValue() ? this.dividerGap.getValueFloat() : 0.0F;
         float totalWidth = lw + dg + dw + dg + rw;
         float screenW = mc.getWindow().getGuiScaledWidth();
         float screenH = mc.getWindow().getGuiScaledHeight();
         float startX = (screenW - totalWidth) / 2.0F;
         float baseY = screenH + this.yOffset.getValueInt();
         Matrix3x2fStack matrices = drawContext.pose();
         Color bar = this.barColor.getValue();
         Color bg = this.bgColor.getValue();
         float leftX = startX;
         float leftY = baseY - lh / 2.0F;
         Render2DUtil.drawRect(matrices, leftX, leftY, lw, lh, bg);
         if (foodRatio > 0.0F) {
            Render2DUtil.drawRect(matrices, leftX, leftY, lw * foodRatio, lh, bar);
         }

         if (this.dividerSettings.getValue()) {
            float divX = leftX + lw + dg;
            float divH = Math.max(lh, rh) + 2.0F;
            float divY = baseY - divH / 2.0F;
            Render2DUtil.drawRect(matrices, divX, divY, dw, divH, this.dividerColor.getValue());
         }

         float rightX = leftX + lw + dg + dw + dg;
         float rightY = baseY - rh / 2.0F;
         Render2DUtil.drawRect(matrices, rightX, rightY, rw, rh, bg);
         if (satRatio > 0.0F) {
            Render2DUtil.drawRect(matrices, rightX, rightY, rw * satRatio, rh, bar);
         }
      }
   }

   private double computeSmoothedValue(SmoothAnimationUtil anim, double factor) {
      double current = anim.get();
      double target = anim.getTarget();
      double diff = target - current;
      if (Math.abs(diff) < 0.01) {
         anim.set(target);
         return target;
      } else {
         double newVal = current + diff * factor;
         this.setCurrentValue(anim, newVal);
         return newVal;
      }
   }

   private void setCurrentValue(SmoothAnimationUtil anim, double newCurrent) {
      double savedTarget = anim.getTarget();
      anim.set(newCurrent);
      anim.setTarget(savedTarget);
   }

   @Override
   public String flowerConfigClassId() {
      return "DFHungerBar";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.yOffset == setting) {
         return "yOffset";
      } else if (this.leftSettings == setting) {
         return "leftSettings";
      } else if (this.leftWidth == setting) {
         return "leftWidth";
      } else if (this.leftHeight == setting) {
         return "leftHeight";
      } else if (this.rightSettings == setting) {
         return "rightSettings";
      } else if (this.rightWidth == setting) {
         return "rightWidth";
      } else if (this.rightHeight == setting) {
         return "rightHeight";
      } else if (this.dividerSettings == setting) {
         return "dividerSettings";
      } else if (this.dividerWidth == setting) {
         return "dividerWidth";
      } else if (this.dividerGap == setting) {
         return "dividerGap";
      } else if (this.dividerColor == setting) {
         return "dividerColor";
      } else if (this.barColor == setting) {
         return "barColor";
      } else if (this.bgColor == setting) {
         return "bgColor";
      } else if (this.smoothFactor == setting) {
         return "smoothFactor";
      } else {
         return this.hideVanilla == setting ? "hideVanilla" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
