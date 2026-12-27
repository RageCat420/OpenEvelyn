package Evelyn.client.mod.modules.impl.hud;

import Evelyn.client.mod.modules.HudElement;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class ChatPosition extends Module implements HudElement {
   public static ChatPosition INSTANCE;
   public final SliderSetting x = this.add(
      new SliderSetting(
         "X",
         2.0,
         -500.0,
         2000.0,
         1.0
      )
   );
   public final SliderSetting y = this.add(
      new SliderSetting(
         "Y",
         2.0,
         -500.0,
         2000.0,
         1.0
      )
   );
   public final SliderSetting width = this.add(
      new SliderSetting(
         "Width",
         320.0,
         40.0,
         2000.0,
         1.0
      )
   );
   public final SliderSetting height = this.add(
      new SliderSetting(
         "Height",
         180.0,
         20.0,
         2000.0,
         1.0
      )
   );

   public ChatPosition() {
      super("ChatPosition", Module.Category.HUD);
      this.setChinese("聊天位置");
      INSTANCE = this;
   }

   public static boolean shouldEdit() {
      return INSTANCE != null && INSTANCE.isOn();
   }

   public static int getXPos() {
      return shouldEdit() ? INSTANCE.x.getValueInt() : 2;
   }

   public static int getYPos() {
      return shouldEdit() ? INSTANCE.y.getValueInt() : 2;
   }

   public static int getWidthValue() {
      return shouldEdit() ? INSTANCE.width.getValueInt() : 320;
   }

   public static int getHeightValue() {
      return shouldEdit() ? INSTANCE.height.getValueInt() : 180;
   }

   @Override
   public String getElementName() {
      return this.getChinese() != null ? this.getChinese() : this.getName();
   }

   @Override
   public int getElementX() {
      return this.x.getValueInt();
   }

   @Override
   public void setElementX(int x) {
      this.x.setValue(x);
   }

   @Override
   public int getElementY() {
      return this.y.getValueInt();
   }

   @Override
   public void setElementY(int y) {
      this.y.setValue(y);
   }

   @Override
   public int getElementWidth() {
      return this.width.getValueInt();
   }

   @Override
   public int getElementHeight() {
      return this.height.getValueInt();
   }

   @Override
   public boolean isElementVisible() {
      return this.isOn();
   }

   @Override
   public void renderElement(GuiGraphicsExtractor context, float tickDelta) {
      int x = this.getElementX();
      int y = this.getElementY();
      int w = this.getElementWidth();
      int h = this.getElementHeight();
      context.fill(x, y, x + w, y + h, 889192448);
      int lineX = x + 4;
      int lineY = y + h - 14;
      int lineHeight = 10;

      for (int i = 0; i < 6; i++) {
         int alpha = 80 - i * 10;
         if (alpha <= 0) {
            break;
         }

         int msgWidth = Math.max(40, w - 20 - i * 18);
         context.fill(lineX, lineY - i * lineHeight, lineX + msgWidth, lineY - i * lineHeight + 9, alpha << 24);
      }
   }

   @Override
   public void onRender2D(GuiGraphicsExtractor drawContext, float tickDelta) {
   }

   @Override
   public String flowerConfigClassId() {
      return "ChatPosition";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.x == setting) {
         return "x";
      } else if (this.y == setting) {
         return "y";
      } else if (this.width == setting) {
         return "width";
      } else {
         return this.height == setting ? "height" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
