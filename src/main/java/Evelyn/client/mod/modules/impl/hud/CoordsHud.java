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
   private int a = 2;
   private int b = -1;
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

   private String a() {
      if (mc.player != null && mc.level != null) {
         boolean var1 = mc.level.dimension().equals(Level.NETHER);
         double var2 = mc.player.getX();
         double var4 = mc.player.getZ();
         if (this.b() && this.privacyMode.is(CoordsHud.PrivacyMode.Fake)) {
            var2 += this.offsetX.getValue();
            var4 += this.offsetZ.getValue();
         }

         int var6 = Mth.floor(var2);
         int var7 = mc.player.getBlockY();
         int var8 = Mth.floor(var4);
         float var9 = !var1 ? 0.125F : 8.0F;
         int var10 = (int)(var2 * var9);
         int var11 = (int)(var4 * var9);
         return "XYZ §f" + var6 + ", " + var7 + ", " + var8 + " §7[§f" + var10 + ", " + var11 + "§7]";
      } else {
         return "XYZ §f0, 0, 0";
      }
   }

   private boolean b() {
      if (this.fakeCoords.getValue() && mc.player != null && mc.level != null) {
         double var1 = Math.abs(mc.player.getX());
         double var3 = Math.abs(mc.player.getZ());
         double safeRadiusValue = this.safeRadius.getValue();
         return !(var1 < safeRadiusValue) && !(var3 < safeRadiusValue);
      } else {
         return false;
      }
   }

   private boolean c() {
      return this.b() && this.privacyMode.is(CoordsHud.PrivacyMode.Hidden);
   }

   @Override
   public void onRender2D(GuiGraphicsExtractor graphics, float var2) {
      if (!Evelyn.client.mod.modules.impl.client.StreamerMode.isActive() && !this.c()) {
         this.renderElement(graphics, var2);
      }
   }

   @Override
   public String getElementName() {
      return this.getChinese() != null ? this.getChinese() : this.getName();
   }

   @Override
   public int getElementX() {
      int var1 = Math.max(0, mc.getWindow().getGuiScaledWidth() - this.getElementWidth());
      return Mth.clamp(this.a, 0, var1);
   }

   @Override
   public void setElementX(int var1) {
      this.a = var1;
   }

   @Override
   public int getElementY() {
      int var1 = Math.max(0, mc.getWindow().getGuiScaledHeight() - this.getElementHeight());
      int var2 = this.b < 0 ? var1 : this.b;
      return Mth.clamp(var2, 0, var1);
   }

   @Override
   public void setElementY(int var1) {
      this.b = var1;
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
      return this.isOn() && !Evelyn.client.mod.modules.impl.client.StreamerMode.isActive() && !this.c();
   }

   @Override
   public void renderElement(GuiGraphicsExtractor graphics, float var2) {
      if (!Evelyn.client.mod.modules.impl.client.StreamerMode.isActive() && !this.c()) {
         TextUtil.drawString(graphics, this.a(), this.getElementX(), this.getElementY(), this.color.getValue().getRGB(), this.shadow.getValue());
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
