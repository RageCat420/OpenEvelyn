package Evelyn.client.mod.modules.impl.hud;

import Evelyn.api.core.impl.FontManager;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.utils.render.TextUtil;
import Evelyn.client.mod.modules.HudElement;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.awt.Color;
import java.util.Random;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class FPSHud extends Module implements HudElement {
   public static FPSHud INSTANCE;
   private int elementX = 2;
   private int elementY = 50;
   private HudElement.AlignMode alignMode = HudElement.AlignMode.LEFT;
   private final BooleanSetting shadow = this.add(new BooleanSetting("Shadow", true));
   private final ColorSetting color = this.add(new ColorSetting("Color", new Color(208, 0, 0)));
   private final BooleanSetting enableFake = this.add(new BooleanSetting("FakeFPS", false));
   private final EnumSetting<FPSHud.FakeMode> fakeMode = this.add(new EnumSetting<>("FakeMode", FPSHud.FakeMode.Custom, () -> this.enableFake.getValue()));
   private final SliderSetting multiplier = this.add(
      new SliderSetting(
            "Multiplier",
            2.0,
            1.0,
            10.0,
            0.1,
            () -> this.enableFake.getValue() && this.fakeMode.is(FPSHud.FakeMode.Multiplier)
         )
         .setSuffix("x")
   );
   private final SliderSetting minFps = this.add(
      new SliderSetting(
         "Min",
         120.0,
         0.0,
         9999.0,
         1.0,
         () -> this.enableFake.getValue() && this.fakeMode.is(FPSHud.FakeMode.Custom)
      )
   );
   private final SliderSetting maxFps = this.add(
      new SliderSetting(
         "Max",
         240.0,
         0.0,
         9999.0,
         1.0,
         () -> this.enableFake.getValue() && this.fakeMode.is(FPSHud.FakeMode.Custom)
      )
   );
   private final SliderSetting updateDelay = this.add(
      new SliderSetting(
            "UpdateDelay",
            500.0,
            50.0,
            2000.0,
            50.0,
            () -> this.enableFake.getValue() && this.fakeMode.is(FPSHud.FakeMode.Custom)
         )
         .setSuffix("ms")
   );
   private int fakeFps = 0;
   private long lastFakeFpsUpdate = 0L;
   private final Random random = new Random();

   public FPSHud() {
      super("FPS", Module.Category.HUD);
      this.setChinese("FPS显示");
      INSTANCE = this;
   }

   private String getFpsText() {
      int fps = FlowerClient.FPS != null ? FlowerClient.FPS.getFps() : mc.getFps();
      if (!this.enableFake.getValue()) {
         return "FPS §f" + fps;
      }

      int displayFps = 0;
      if (this.fakeMode.getValue() == FPSHud.FakeMode.Multiplier) {
         displayFps = (int)(fps * this.multiplier.getValue());
      } else if (this.fakeMode.getValue() == FPSHud.FakeMode.Custom) {
         if (System.currentTimeMillis() - this.lastFakeFpsUpdate >= this.updateDelay.getValue()) {
            int min = (int)this.minFps.getValue();
            int max = (int)this.maxFps.getValue();
            if (min > max) {
               int temp = min;
               min = max;
               max = temp;
            }

            if (min == max) {
               this.fakeFps = min;
            } else {
               this.fakeFps = min + this.random.nextInt(max - min + 1);
            }

            this.lastFakeFpsUpdate = System.currentTimeMillis();
         }

         displayFps = this.fakeFps;
      }

      return "FPS §f" + displayFps;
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
      return this.alignMode == HudElement.AlignMode.RIGHT ? this.elementX - this.getElementWidth() : this.elementX;
   }

   @Override
   public void setElementX(int x) {
      if (this.alignMode == HudElement.AlignMode.RIGHT) {
         this.elementX = x + this.getElementWidth();
      } else {
         this.elementX = x;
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
      return (int)FontManager.getWidth(this.getFpsText()) + 4;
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
   public HudElement.AlignMode getAlignMode() {
      return this.alignMode;
   }

   @Override
   public void setAlignMode(HudElement.AlignMode mode) {
      if (mode != this.alignMode) {
         if (mode == HudElement.AlignMode.RIGHT && this.alignMode == HudElement.AlignMode.LEFT) {
            this.elementX = this.elementX + this.getElementWidth();
         } else if (mode == HudElement.AlignMode.LEFT && this.alignMode == HudElement.AlignMode.RIGHT) {
            this.elementX = this.elementX - this.getElementWidth();
         }

         this.alignMode = mode;
      }
   }

   @Override
   public int getRightAnchorX() {
      return this.alignMode == HudElement.AlignMode.RIGHT ? this.elementX : this.elementX + this.getElementWidth();
   }

   @Override
   public void setRightAnchorX(int rightX) {
      if (this.alignMode == HudElement.AlignMode.RIGHT) {
         this.elementX = rightX;
      } else {
         this.elementX = rightX - this.getElementWidth();
      }
   }

   @Override
   public void renderElement(GuiGraphicsExtractor context, float tickDelta) {
      int renderX = this.getElementX();
      TextUtil.drawString(context, this.getFpsText(), renderX, this.elementY, this.color.getValue().getRGB(), this.shadow.getValue());
   }

   @Override
   public String flowerConfigClassId() {
      return "FPSHud";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.shadow == setting) {
         return "shadow";
      } else if (this.color == setting) {
         return "color";
      } else if (this.enableFake == setting) {
         return "enableFake";
      } else if (this.fakeMode == setting) {
         return "fakeMode";
      } else if (this.multiplier == setting) {
         return "multiplier";
      } else if (this.minFps == setting) {
         return "minFps";
      } else if (this.maxFps == setting) {
         return "maxFps";
      } else {
         return this.updateDelay == setting ? "updateDelay" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum FakeMode {
      Multiplier,
      Custom;
   }
}
