package Evelyn.visual.ui.hud;

import Evelyn.visual.event.Listen;
import Evelyn.visual.event.events.VanillaHudRenderEvent;
import Evelyn.visual.module.MenuThemes;
import Evelyn.visual.setting.settings.BooleanSetting;
import Evelyn.visual.setting.settings.DoubleSetting;
import Evelyn.visual.ui.prism.PrismNative;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

public final class InventoryHUD extends EpsilonHudModule {
   public static final InventoryHUD INSTANCE = new InventoryHUD();
   private static final int PANEL_COLOR = -771093747;
   private static final int SLOT_COLOR = 1075650597;
   private static final int SLOT_SIZE = 18;
   private static final int SLOT_GAP = 1;
   private static final int PADDING = 3;
   private static final int COLUMNS = 9;
   private static final int ROWS = 3;
   private static final int BASE_WIDTH = 176;
   private static final int BASE_HEIGHT = 62;
   public final DoubleSetting scale = this.add(
      new DoubleSetting(
         "Scale",
         1.0,
         0.7,
         1.8,
         0.05
      )
   );
   public final BooleanSetting showCount = this.add(new BooleanSetting("Show Count", true));

   private InventoryHUD() {
      super("Inventory HUD", 410, 810, 176.0F, 62.0F);
   }

   @Listen
   private void onVanillaHud(VanillaHudRenderEvent vanillaHudRenderEvent) {
      if (!this.noPlayer()) {
         float scaleValue = this.scale.get().floatValue();
         float panelWidth = 176.0F * scaleValue;
         float panelHeight = 62.0F * scaleValue;
         float panelX = Math.round(this.renderX(vanillaHudRenderEvent.width(), panelWidth));
         float panelY = Math.round(this.renderY(vanillaHudRenderEvent.height(), panelHeight));
         this.updateBounds(panelWidth, panelHeight);
         GuiGraphicsExtractor graphics2 = vanillaHudRenderEvent.graphics();
         graphics2.pose().pushMatrix();
         graphics2.pose().translate(panelX, panelY);
         graphics2.pose().scale(scaleValue, scaleValue);
         int panelColor = this.applyOpacity(-771093747);
         int slotColor = this.applyOpacity(1075650597);
         if (MenuThemes.isPrism()) {
            PrismNative.panel(graphics2, 0, 0, 176, 62, panelColor >>> 24, false);
         } else {
            graphics2.fill(0, 0, 176, 62, panelColor);
         }

         for (int index = 0; index < 3; index++) {
            for (int index2 = 0; index2 < 9; index2++) {
               int slotX = 3 + index2 * 19;
               int slotY = 3 + index * 19;
               if (MenuThemes.isPrism()) {
                  PrismNative.panel(graphics2, slotX, slotY, 18, 18, slotColor >>> 24, false);
               } else {
                  graphics2.fill(slotX, slotY, slotX + 18, slotY + 18, slotColor);
               }

               ItemStack stack = this.mc.player.getInventory().getItem(9 + index * 9 + index2);
               if (!stack.isEmpty()) {
                  int itemX = slotX + 1;
                  int itemY = slotY + 1;
                  graphics2.item(stack, itemX, itemY);
                  graphics2.itemDecorations(this.mc.font, stack, itemX, itemY, this.showCount.get() ? null : "");
               }
            }
         }

         graphics2.pose().popMatrix();
      }
   }

   @Override
   protected boolean usesSharedOpacityLayer() {
      return false;
   }

   @Override
   public int editorColor() {
      return -8211201;
   }
}
