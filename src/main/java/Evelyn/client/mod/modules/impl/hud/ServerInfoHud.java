package Evelyn.client.mod.modules.impl.hud;

import Evelyn.api.core.impl.FontManager;
import Evelyn.client.api.utils.render.TextUtil;
import Evelyn.client.mod.modules.HudElement;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import java.awt.Color;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class ServerInfoHud extends Module implements HudElement {
   public static ServerInfoHud INSTANCE;
   private int elementX = 2;
   private int elementY = 110;
   private final EnumSetting<ServerInfoHud.Mode> mode = this.add(new EnumSetting<>("Mode", ServerInfoHud.Mode.IP));
   private final BooleanSetting shadow = this.add(new BooleanSetting("Shadow", true));
   private final ColorSetting color = this.add(new ColorSetting("Color", new Color(208, 0, 0)));

   public ServerInfoHud() {
      super("ServerInfo", Module.Category.HUD);
      this.setChinese("服务器信息");
      INSTANCE = this;
   }

   private String buildServerInfoText() {
      var connection = mc.getConnection();
      String brand = connection != null ? connection.serverBrand() : null;
      return this.mode.getValue() == ServerInfoHud.Mode.IP
         ? "Server §f" + (mc.isLocalServer() ? "SinglePlayer" : (mc.getCurrentServer() != null ? mc.getCurrentServer().ip : "Unknown"))
         : "Brand §f"
            + (mc.isLocalServer() ? "Vanilla" : (brand != null ? brand.replaceAll("\\(.*?\\)", "") : "Unknown"));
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
      return this.elementY;
   }

   @Override
   public void setElementY(int y) {
      this.elementY = y;
   }

   @Override
   public int getElementWidth() {
      return (int)FontManager.getWidth(this.buildServerInfoText()) + 4;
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
      TextUtil.drawString(context, this.buildServerInfoText(), this.elementX, this.elementY, this.color.getValue().getRGB(), this.shadow.getValue());
   }

   @Override
   public String flowerConfigClassId() {
      return "ServerInfoHud";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.mode == setting) {
         return "mode";
      } else if (this.shadow == setting) {
         return "shadow";
      } else {
         return this.color == setting ? "color" : super.flowerConfigSettingFieldId(setting);
      }
   }

   private enum Mode {
      IP,
      Brand;
   }
}
