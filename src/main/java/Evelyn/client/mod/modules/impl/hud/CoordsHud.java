package Evelyn.client.mod.modules.impl.hud;

import Evelyn.api.core.impl.FontManager;
import Evelyn.client.api.utils.render.TextUtil;
import Evelyn.client.mod.modules.HudElement;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.awt.Color;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

public class CoordsHud extends Module implements HudElement {
   public static CoordsHud INSTANCE;
   private int elementX = 2;
   private int elementY = -1;
   private final BooleanSetting shadow = this.add(new BooleanSetting("Shadow", true));
   private final ColorSetting color = this.add(new ColorSetting("Color", new Color(208, 0, 0)));
   private final BooleanSetting fakeCoords = this.add(new BooleanSetting("FakeCoords", false));
   private final EnumSetting<CoordsHud.PrivacyMode> privacyMode = this.add(new EnumSetting<>("Mode", CoordsHud.PrivacyMode.Fake, () -> this.fakeCoords.getValue()));
   private final SliderSetting offsetX = this.add(
      new SliderSetting(
         "OffsetX",
         0.0,
         -1e+07,
         1e+07,
         1.0,
         () -> this.fakeCoords.getValue() && this.privacyMode.is(CoordsHud.PrivacyMode.Fake)
      )
   );
   private final SliderSetting offsetZ = this.add(
      new SliderSetting(
         "OffsetZ",
         0.0,
         -1e+07,
         1e+07,
         1.0,
         () -> this.fakeCoords.getValue() && this.privacyMode.is(CoordsHud.PrivacyMode.Fake)
      )
   );
   private final SliderSetting safeRadius = this.add(
      new SliderSetting(
         "SafeRadius",
         1000.0,
         0.0,
         100000.0,
         1.0,
         () -> this.fakeCoords.getValue()
      )
   );

   public CoordsHud() {
      super("Coords", Module.Category.HUD);
      this.setChinese("坐标显示");
      INSTANCE = this;
   }

   private String buildCoordsText() {
      if (mc.player != null && mc.level != null) {
         boolean matches = mc.level.dimension().equals(Level.NETHER);
         double x = mc.player.getX();
         double z = mc.player.getZ();
         if (this.isFakeCoordsActive() && this.privacyMode.is(CoordsHud.PrivacyMode.Fake)) {
            x += this.offsetX.getValue();
            z += this.offsetZ.getValue();
         }

         int blockX = Mth.floor(x);
         int blockY = mc.player.getBlockY();
         int blockZ = Mth.floor(z);
         float coordScale = !matches ? 0.125F : 8.0F;
         int scaledX = (int)(x * coordScale);
         int scaledZ = (int)(z * coordScale);
         return "XYZ §f" + blockX + ", " + blockY + ", " + blockZ + " §7[§f" + scaledX + ", " + scaledZ + "§7]";
      } else {
         return "XYZ §f0, 0, 0";
      }
   }

   private boolean isFakeCoordsActive() {
      if (this.fakeCoords.getValue() && mc.player != null && mc.level != null) {
         double x = Math.abs(mc.player.getX());
         double z = Math.abs(mc.player.getZ());
         double safeRadiusValue = this.safeRadius.getValue();
         return !(x < safeRadiusValue) && !(z < safeRadiusValue);
      } else {
         return false;
      }
   }

   private boolean shouldHideCoords() {
      return this.isFakeCoordsActive() && this.privacyMode.is(CoordsHud.PrivacyMode.Hidden);
   }

   @Override
   public void onRender2D(GuiGraphicsExtractor graphics, float tickDelta) {
      if (!Evelyn.client.mod.modules.impl.client.StreamerMode.isActive() && !this.shouldHideCoords()) {
         this.renderElement(graphics, tickDelta);
      }
   }

   @Override
   public String getElementName() {
      return this.getChinese() != null ? this.getChinese() : this.getName();
   }

   @Override
   public int getElementX() {
      int maxX = Math.max(0, mc.getWindow().getGuiScaledWidth() - this.getElementWidth());
      return Mth.clamp(this.elementX, 0, maxX);
   }

   @Override
   public void setElementX(int x) {
      this.elementX = x;
   }

   @Override
   public int getElementY() {
      int maxY = Math.max(0, mc.getWindow().getGuiScaledHeight() - this.getElementHeight());
      int currentY = this.elementY < 0 ? maxY : this.elementY;
      return Mth.clamp(currentY, 0, maxY);
   }

   @Override
   public void setElementY(int y) {
      this.elementY = y;
   }

   @Override
   public int getElementWidth() {
      return (int)FontManager.getWidth(this.buildCoordsText()) + 4;
   }

   @Override
   public int getElementHeight() {
      return (int)FontManager.getFontHeight() + 2;
   }

   @Override
   public boolean isElementVisible() {
      return this.isOn() && !Evelyn.client.mod.modules.impl.client.StreamerMode.isActive() && !this.shouldHideCoords();
   }

   @Override
   public void renderElement(GuiGraphicsExtractor graphics, float tickDelta) {
      if (!Evelyn.client.mod.modules.impl.client.StreamerMode.isActive() && !this.shouldHideCoords()) {
         TextUtil.drawString(graphics, this.buildCoordsText(), this.getElementX(), this.getElementY(), this.color.getValue().getRGB(), this.shadow.getValue());
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "CoordsHud";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.shadow == setting) {
         return "shadow";
      } else if (this.color == setting) {
         return "color";
      } else if (this.fakeCoords == setting) {
         return "fakeCoords";
      } else if (this.privacyMode == setting) {
         return "privacyMode";
      } else if (this.offsetX == setting) {
         return "offsetX";
      } else if (this.offsetZ == setting) {
         return "offsetZ";
      } else {
         return this.safeRadius == setting ? "safeRadius" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum PrivacyMode {
      Fake,
      Hidden;
   }
}
