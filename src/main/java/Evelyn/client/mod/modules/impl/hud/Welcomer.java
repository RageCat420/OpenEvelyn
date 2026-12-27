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

public class Welcomer extends Module implements HudElement {
   public static Welcomer INSTANCE;
   private int a = -1;
   private int b = 2;
   private final BooleanSetting shadow = this.add(new BooleanSetting("Shadow", true));
   private final ColorSetting color = this.add(new ColorSetting("Color", new Color(208, 0, 0)));

   public Welcomer() {
      super("Welcomer", Module.Category.HUD);
      this.setChinese("欢迎语");
      INSTANCE = this;
   }

   private String a() {
      return mc.player == null ? "Welcome :')" : "Welcome, §f" + mc.player.getName().getString() + " §r:')";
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
      return this.a < 0 ? mc.getWindow().getGuiScaledWidth() / 2 - this.getElementWidth() / 2 : this.a;
   }

   @Override
   public void setElementX(int x) {
      this.a = x;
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
      TextUtil.drawString(context, this.a(), this.getElementX(), this.getElementY(), this.color.getValue().getRGB(), this.shadow.getValue());
   }

   @Override
   public String flowerConfigClassId() {
      return "WelcomerHud";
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
