package Evelyn.client.mod.modules.impl.hud;

import Evelyn.api.core.impl.FontManager;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InventoryView;
import Evelyn.client.api.utils.render.ColorUtil;
import Evelyn.client.api.utils.render.TextUtil;
import Evelyn.client.mod.modules.HudElement;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import java.awt.Color;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

public class Armor extends Module implements HudElement {
   public static Armor INSTANCE;
   private int elementX = -1;
   private int elementY = -1;
   private HudElement.AlignMode alignMode = HudElement.AlignMode.LEFT;
   private static final int ARMOR_SLOT_SIZE = 16;
   private static final int ARMOR_SLOT_SPACING = 20;
   private static final int ARMOR_SLOT_COUNT = 4;
   public final BooleanSetting shadow = this.add(new BooleanSetting("Shadow", true));
   public final BooleanSetting durability = this.add(new BooleanSetting("Durability", true));
   private static final Color LOW_DURABILITY_COLOR = new Color(196, 0, 0);
   private static final Color HIGH_DURABILITY_COLOR = new Color(0, 227, 0);

   public Armor() {
      super("Armor", Module.Category.HUD);
      this.setChinese("装备显示");
      INSTANCE = this;
   }

   private void initDefaultPosition() {
      if (mc != null && mc.getWindow() != null) {
         this.elementX = mc.getWindow().getGuiScaledWidth() / 2 - this.getElementWidth() / 2;
         this.elementY = mc.getWindow().getGuiScaledHeight() - 55;
         this.alignMode = HudElement.AlignMode.LEFT;
      }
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
      if (this.elementX < 0) {
         this.initDefaultPosition();
      }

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
      if (this.elementY < 0) {
         this.initDefaultPosition();
      }

      return this.elementY;
   }

   @Override
   public void setElementY(int y) {
      this.elementY = y;
   }

   @Override
   public int getElementWidth() {
      return 80;
   }

   @Override
   public int getElementHeight() {
      return 16 + (this.durability.getValue() ? 6 : 0);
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
      if (mc.player != null) {
         int baseX = this.getElementX();
         int baseY = this.getElementY();
         int drawX = baseX;

         for (int i = 3; i >= 0; i--) {
            ItemStack stack = InventoryView.armor(mc.player.getInventory()).get(i);
            if (!stack.isEmpty()) {
               context.item(stack, drawX, baseY);
               context.itemDecorations(mc.font, stack, drawX, baseY);
               if (this.durability.getValue() && stack.isDamageableItem()) {
                  int damage = EntityUtil.getDamagePercent(stack);
                  Color color = ColorUtil.fadeColor(LOW_DURABILITY_COLOR, HIGH_DURABILITY_COLOR, damage / 100.0F);
                  if (FontManager.isCustom()) {
                     FontManager.getSmall()
                        .drawString(
                           context.pose(),
                           damage + "%",
                           drawX + 1,
                           baseY - FontManager.getSmall().getFontHeight() / 2.0F,
                           color.getRGB(),
                           this.shadow.getValue()
                        );
                  } else {
                     TextUtil.drawStringScale(
                        context,
                        damage + "%",
                        drawX + 2,
                        baseY - 2.25F,
                        color.getRGB(),
                        0.5F,
                        this.shadow.getValue()
                     );
                  }
               }
            }

            drawX += 20;
         }
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "ArmorHud";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.shadow == setting) {
         return "shadow";
      } else {
         return this.durability == setting ? "durability" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
