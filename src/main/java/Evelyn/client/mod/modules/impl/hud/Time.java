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
   private int a = 2;
   private int b = 98;
   private boolean c = false;
   private boolean d = false;
   private int e = 2;
   private final BooleanSetting shadow = this.add(new BooleanSetting("Shadow", true));
   private final ColorSetting color = this.add(new ColorSetting("Color", new Color(208, 0, 0)));

   public Time() {
      super("Time", Module.Category.HUD);
      this.setChinese("时间显示");
      INSTANCE = this;
   }

   private String a() {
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
      return this.c ? this.a - this.getElementWidth() : this.a;
   }

   @Override
   public void setElementX(int x) {
      if (mc != null && mc.getWindow() != null) {
         this.d = false;
         int screenWidth = mc.getWindow().getGuiScaledWidth();
         int hudCenterX = x + this.getElementWidth() / 2;
         if (hudCenterX > screenWidth / 2) {
            this.c = true;
            this.a = x + this.getElementWidth();
         } else {
            this.c = false;
            this.a = x;
         }
      } else {
         this.e = x;
         this.a = x;
         this.d = true;
      }
   }

   @Override
   public int getElementY() {
      return this.b;
   }

   @Override
   public void setElementY(int y) {
      this.b = y;
   }

   @Override
   public int getElementWidth() {
      return (int)FontManager.getWidth(this.a()) + 4;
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
      if (this.d) {
         this.setElementX(this.e);
      }

      TextUtil.drawString(context, this.a(), this.getElementX(), this.b, this.color.getValue().getRGB(), this.shadow.getValue());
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
