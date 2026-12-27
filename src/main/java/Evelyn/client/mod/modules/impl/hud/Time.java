package Evelyn.client.mod.modules.impl.hud;

import Evelyn.api.core.impl.FontManager;
import Evelyn.client.api.utils.render.TextUtil;
import Evelyn.client.mod.modules.HudElement;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import java.awt.Color;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class Time extends Module implements HudElement {
   public static Time INSTANCE;
   private int elementX = 2;
   private int elementY = 98;
   private boolean rightAligned = false;
   private boolean pendingXApply = false;
   private int pendingX = 2;
   private final BooleanSetting shadow = this.add(new BooleanSetting("Shadow", true));
   private final ColorSetting color = this.add(new ColorSetting("Color", new Color(208, 0, 0)));

   public Time() {
      super("Time", Module.Category.HUD);
      this.setChinese("时间显示");
      INSTANCE = this;
   }

   private String buildTimeText() {
      return "Time §f" + new SimpleDateFormat("h:mm a", Locale.ENGLISH).format(new Date());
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
      return this.rightAligned ? this.elementX - this.getElementWidth() : this.elementX;
   }

   @Override
   public void setElementX(int x) {
      if (mc != null && mc.getWindow() != null) {
         this.pendingXApply = false;
         int screenWidth = mc.getWindow().getGuiScaledWidth();
         int hudCenterX = x + this.getElementWidth() / 2;
         if (hudCenterX > screenWidth / 2) {
            this.rightAligned = true;
            this.elementX = x + this.getElementWidth();
         } else {
            this.rightAligned = false;
            this.elementX = x;
         }
      } else {
         this.pendingX = x;
         this.elementX = x;
         this.pendingXApply = true;
      }
   }

   @Override
   public int getElementY() {
      return this.elementY;
   }

   @Override
   public void setElementY(int y) {
      this.elementY = y;
   }

   @Override
   public int getElementWidth() {
      return (int)FontManager.getWidth(this.buildTimeText()) + 4;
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
      if (this.pendingXApply) {
         this.setElementX(this.pendingX);
      }

      TextUtil.drawString(context, this.buildTimeText(), this.getElementX(), this.elementY, this.color.getValue().getRGB(), this.shadow.getValue());
   }

   @Override
   public String flowerConfigClassId() {
      return "TimeHud";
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
