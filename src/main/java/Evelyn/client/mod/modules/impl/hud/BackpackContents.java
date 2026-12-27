package Evelyn.client.mod.modules.impl.hud;

import Evelyn.client.api.utils.render.Render2DUtil;
import Evelyn.client.core.impl.BlurManager;
import Evelyn.client.mod.modules.HudElement;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.awt.Color;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

public class BackpackContents extends Module implements HudElement {
   public static BackpackContents INSTANCE;
   private int elementX = 100;
   private int elementY = 100;
   private final SliderSetting slotSize = this.add(new SliderSetting("SlotSize", 16, 12, 24));
   private final SliderSetting spacing = this.add(new SliderSetting("Spacing", 2, 0, 6));
   private final BooleanSetting showBackground = this.add(new BooleanSetting("ShowBackground", true));
   private final SliderSetting blurStrength = this.add(new SliderSetting("BlurStrength", 50, 0, 100));
   private final BooleanSetting showBorder = this.add(new BooleanSetting("ShowBorder", true));
   private final ColorSetting backgroundColor = this.add(new ColorSetting("BackgroundColor", new Color(9, 15, 20, 150)));
   private final ColorSetting borderColor = this.add(new ColorSetting("BorderColor", new Color(88, 206, 218, 115)));
   private final ColorSetting gridColor = this.add(new ColorSetting("GridColor", new Color(180, 230, 235, 55)));
   private final SliderSetting radius = this.add(
      new SliderSetting(
         "Radius",
         5.0,
         0.0,
         10.0,
         0.5
      )
   );
   private final BooleanSetting showCount = this.add(new BooleanSetting("ShowCount", true));
   private final BooleanSetting showDurability = this.add(new BooleanSetting("ShowDurability", true));

   public BackpackContents() {
      super("BackpackContents", Module.Category.HUD);
      this.setChinese("背包物资显示");
      INSTANCE = this;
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
      return 9 * this.slotSize.getValueInt() + 8 * this.spacing.getValueInt() + 8;
   }

   @Override
   public int getElementHeight() {
      return 3 * this.slotSize.getValueInt() + 2 * this.spacing.getValueInt() + 8;
   }

   @Override
   public boolean isElementVisible() {
      return this.isOn();
   }

   @Override
   public void onRender2D(GuiGraphicsExtractor drawContext, float tickDelta) {
      this.renderElement(drawContext, tickDelta);
   }

   @Override
   public void renderElement(GuiGraphicsExtractor drawContext, float tickDelta) {
      if (mc.player != null) {
         int ss = this.slotSize.getValueInt();
         int sp = this.spacing.getValueInt();
         int tw = this.getElementWidth();
         int th = this.getElementHeight();
         int sx = this.elementX;
         int sy = this.elementY;
         if (this.showBackground.getValue()) {
            float percentage = this.blurStrength.getValueInt() / 100.0F;
            float actualRadius = percentage * 20.0F;
            if (actualRadius > 0.0F) {
               new BlurManager().applyBlur(actualRadius, sx, sy, tw, th);
            }

            Render2DUtil.drawRoundedRect(drawContext.pose(), sx, sy, tw, th, this.radius.getValueFloat(), this.backgroundColor.getValue());
         }

         if (this.showBorder.getValue()) {
            Render2DUtil.drawRoundedStroke(drawContext.pose(), sx, sy, tw, th, this.radius.getValueFloat(), this.borderColor.getValue(), 40);
         }

         for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
               int x = sx + 4 + col * (ss + sp);
               int y = sy + 4 + row * (ss + sp);
               Render2DUtil.drawRoundedStroke(drawContext.pose(), x, y, ss, ss, 2.0F, this.gridColor.getValue(), 20);
               ItemStack stack = mc.player.getInventory().getItem(row * 9 + col + 9);
               if (!stack.isEmpty()) {
                  int itemOffset = Math.max(0, (ss - 16) / 2);
                  drawContext.item(stack, x + itemOffset, y + itemOffset);
                  if (this.showCount.getValue() || this.showDurability.getValue()) {
                     ItemStack rs = stack.copy();
                     if (!this.showCount.getValue()) {
                        rs.setCount(1);
                     }

                     drawContext.itemDecorations(mc.font, rs, x + itemOffset, y + itemOffset);
                  }
               }
            }
         }
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "BackpackContents";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.slotSize == setting) {
         return "slotSize";
      } else if (this.spacing == setting) {
         return "spacing";
      } else if (this.showBackground == setting) {
         return "showBackground";
      } else if (this.blurStrength == setting) {
         return "blurStrength";
      } else if (this.showBorder == setting) {
         return "showBorder";
      } else if (this.backgroundColor == setting) {
         return "backgroundColor";
      } else if (this.borderColor == setting) {
         return "borderColor";
      } else if (this.gridColor == setting) {
         return "gridColor";
      } else if (this.radius == setting) {
         return "radius";
      } else if (this.showCount == setting) {
         return "showCount";
      } else {
         return this.showDurability == setting ? "showDurability" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
