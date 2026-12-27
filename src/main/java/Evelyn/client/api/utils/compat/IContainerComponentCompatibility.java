package Evelyn.client.api.utils.compat;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

public interface IContainerComponentCompatibility {
   default NonNullList<ItemStack> getStacks() {
      NonNullList<ItemStack> copies = NonNullList.create();
      copies.addAll(((ItemContainerContents)(Object)this).allItemsCopyStream().toList());
      return copies;
   }
}
