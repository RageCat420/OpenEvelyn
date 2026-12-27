package Evelyn.client.mod.gui;

import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.mod.modules.impl.misc.ShulkerViewer;
import java.awt.Color;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.client.gui.screens.inventory.BookViewScreen.BookAccess;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.ShulkerBoxBlock;

public class PeekScreen extends ShulkerBoxScreen {
   private final Identifier TEXTURE = Identifier.parse("textures/gui/container/shulker_box.png");
   private final ItemStack[] contents;
   private final ItemStack storageBlock;

   public PeekScreen(ItemStack storageBlock, ItemStack[] contents) {
      super(
         new ShulkerBoxMenu(0, Wrapper.mc.player.getInventory(), new SimpleContainer(contents)), Wrapper.mc.player.getInventory(), storageBlock.getHoverName()
      );
      this.contents = contents;
      this.storageBlock = storageBlock;
   }

   public static Color getShulkerColor(ItemStack shulkerItem) {
      if (shulkerItem.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof ShulkerBoxBlock shulkerBlock) {
         DyeColor dye = shulkerBlock.getColor();
         if (dye == null) {
            return Color.WHITE;
         }

         int color = dye.getTextureDiffuseColor();
         return new Color(color);
      } else {
         return Color.WHITE;
      }
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      double mouseX = event.x();
      double mouseY = event.y();
      int button = event.button();
      if (button == 2 && this.hoveredSlot != null && !this.hoveredSlot.getItem().isEmpty() && Wrapper.mc.player.containerMenu.getCarried().isEmpty()) {
         ItemStack itemStack = this.hoveredSlot.getItem();
         if (ShulkerViewer.hasItems(itemStack) || itemStack.getItem() == Items.ENDER_CHEST) {
            return ShulkerViewer.openContainer(this.hoveredSlot.getItem(), this.contents, false);
         }

         if (itemStack.get(DataComponents.WRITTEN_BOOK_CONTENT) != null || itemStack.get(DataComponents.WRITABLE_BOOK_CONTENT) != null) {
            this.onClose();
            Wrapper.mc.setScreen(new BookViewScreen(BookAccess.fromItem(itemStack)));
            return true;
         }
      }

      return false;
   }

   public boolean mouseReleased(MouseButtonEvent event) {
      double mouseX = event.x();
      double mouseY = event.y();
      int button = event.button();
      return false;
   }

   public boolean keyPressed(KeyEvent event) {
      int keyCode = event.key();
      int scanCode = event.scancode();
      int modifiers = event.modifiers();
      if (keyCode != 256 && !Wrapper.mc.options.keyInventory.matches(event)) {
         return false;
      }

      this.onClose();
      return true;
   }

   public boolean keyReleased(KeyEvent event) {
      int keyCode = event.key();
      int scanCode = event.scancode();
      int modifiers = event.modifiers();
      if (keyCode == 256) {
         this.onClose();
         return true;
      } else {
         return false;
      }
   }

   public void extractBackground(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
      Color color = getShulkerColor(this.storageBlock);
      int i = (this.width - this.imageWidth) / 2;
      int j = (this.height - this.imageHeight) / 2;
      context.blit(
         RenderPipelines.GUI_TEXTURED,
         this.TEXTURE,
         i,
         j,
         0.0F,
         0.0F,
         this.imageWidth,
         this.imageHeight,
         256,
         256,
         color.getRGB()
      );
   }
}
