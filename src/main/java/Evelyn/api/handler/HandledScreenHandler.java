package Evelyn.api.handler;

import Evelyn.client.FlowerClient;
import Evelyn.client.mod.modules.impl.combat.AutoRegear;
import Evelyn.client.mod.modules.impl.misc.ShulkerViewer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class HandledScreenHandler {
   private HandledScreenHandler() {
   }

   public static boolean onMouseClicked(Slot focusedSlot, ItemStack[] items, Minecraft mc) {
      ShulkerViewer viewer = ShulkerViewer.INSTANCE;
      if (viewer == null || !viewer.isOn() || focusedSlot == null || mc.player == null) {
         return false;
      }

      ItemStack stack = focusedSlot.getItem();
      return !stack.isEmpty() && mc.player.containerMenu.getCarried().isEmpty()
         && canPreview(stack) && ShulkerViewer.openContainer(stack, items, false);
   }

   public static boolean onRenderHead(Object screen) {
      if (!(screen instanceof ShulkerBoxScreen)) {
         return false;
      } else {
         return AutoRegear.INSTANCE != null && AutoRegear.INSTANCE.isOn()
            ? AutoRegear.INSTANCE.silentDisplay.getValue() && AutoRegear.INSTANCE.silentScreenActive
            : false;
      }
   }

   public static void onRenderReturn(GuiGraphicsExtractor context, int mouseX, int mouseY, Slot focusedSlot, Minecraft mc) {
      ShulkerViewer viewer = ShulkerViewer.INSTANCE;
      if (viewer == null || !viewer.isOn() || !viewer.toolTips.getValue() || focusedSlot == null || mc.player == null
         || !mc.player.inventoryMenu.getCarried().isEmpty()) {
         return;
      }

      ItemStack stack = focusedSlot.getItem();
      if (!stack.isEmpty() && canPreview(stack)) {
         ShulkerViewer.renderShulkerToolTip(context, mouseX, mouseY, stack);
      }
   }

   private static boolean canPreview(ItemStack stack) {
      if (stack.getItem() == Items.ENDER_CHEST) {
         var playerManager = FlowerClient.PLAYER;
         return playerManager != null && playerManager.known;
      }
      return ShulkerViewer.hasItems(stack);
   }
}
