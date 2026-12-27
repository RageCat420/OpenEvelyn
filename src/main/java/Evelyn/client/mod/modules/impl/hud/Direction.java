package Evelyn.client.mod.modules.impl.hud;

import Evelyn.api.core.impl.FontManager;
import Evelyn.client.api.utils.render.TextUtil;
import Evelyn.client.mod.modules.HudElement;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import java.awt.Color;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class Direction extends Module implements HudElement {
   public static Direction INSTANCE;
   private int elementX = 2;
   private int elementY = -1;
   private final BooleanSetting shadow = this.add(new BooleanSetting("Shadow", true));
   private final ColorSetting color = this.add(new ColorSetting("Color", new Color(208, 0, 0)));

   public Direction() {
      super("Direction", Module.Category.HUD);
      this.setChinese("方向显示");
      INSTANCE = this;
   }

   private String buildDirectionText() {
      if (mc.player == null) {
         return "North §7[§f-Z§7]";
      }

      float yaw = mc.player.getYRot();
      yaw = (yaw % 360.0F + 360.0F) % 360.0F;
      String f;
      String a;
      if (yaw >= 337.5 || yaw < 22.5) {
         f = "South";
         a = "+Z";
      } else if (yaw < 67.5) {
         f = "Southwest";
         a = "-X +Z";
      } else if (yaw < 112.5) {
         f = "West";
         a = "-X";
      } else if (yaw < 157.5) {
         f = "Northwest";
         a = "-X -Z";
      } else if (yaw < 202.5) {
         f = "North";
         a = "-Z";
      } else if (yaw < 247.5) {
         f = "Northeast";
         a = "+X -Z";
      } else if (yaw < 292.5) {
         f = "East";
         a = "+X";
      } else {
         f = "Southeast";
         a = "+X +Z";
      }

      return f + " §7[§f" + a + "§7]";
   }

   @Override
   public void onRender2D(GuiGraphicsExtractor drawContext, float tickDelta) {
      this.renderElement(drawContext, tickDelta);
   }

   @Override
   public String getElementName() {
      return this.getChinese() != null ? this.getChinese() : this.getName();
   }

   @Override
   public int getElementX() {
      return this.elementX;
   }

   @Override
   public void setElementX(int x) {
      this.elementX = x;
   }

   @Override
   public int getElementY() {
      return this.elementY < 0 ? mc.getWindow().getGuiScaledHeight() - (int)FontManager.getFontHeight() * 2 - 4 : this.elementY;
   }

   @Override
   public void setElementY(int y) {
      this.elementY = y;
   }

   @Override
   public int getElementWidth() {
      return (int)FontManager.getWidth(this.buildDirectionText()) + 4;
   }

   @Override
   public int getElementHeight() {
      return (int)FontManager.getFontHeight() + 2;
   }

   @Override
   public boolean isElementVisible() {
      return this.isOn();
   }

   @Override
   public void renderElement(GuiGraphicsExtractor context, float tickDelta) {
      TextUtil.drawString(context, this.buildDirectionText(), this.getElementX(), this.getElementY(), this.color.getValue().getRGB(), this.shadow.getValue());
   }

   @Override
   public String flowerConfigClassId() {
      return "DirectionHud";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.shadow == setting) {
         return "shadow";
      } else {
         return this.color == setting ? "color" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
