package Evelyn.client.api.utils.render;

import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class DisplayItem {
   private final Item item;
   private ItemStack stack;
   private DataComponentMap prototype;
   private int count = 1;

   public DisplayItem(Item item) {
      this.item = item;
   }

   public void setCount(int count) {
      this.count = count;
   }

   public ItemStack get() {
      if (Minecraft.getInstance().level == null) {
         this.stack = null;
         this.prototype = null;
         return ItemStack.EMPTY;
      }

      DataComponentMap defaults = this.item.builtInRegistryHolder().components();
      if (this.stack == null || this.prototype != defaults) {
         this.stack = new ItemStack(this.item);
         this.prototype = defaults;
      }

      this.stack.setCount(this.count);
      return this.stack;
   }
}
