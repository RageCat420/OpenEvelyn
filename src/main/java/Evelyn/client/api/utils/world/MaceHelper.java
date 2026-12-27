package Evelyn.client.api.utils.world;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class MaceHelper {
   public static boolean isSpear(ItemStack stack) {
      return stack != null && !stack.isEmpty() ? stack.is(Items.TRIDENT) || stack.is(Items.MACE) : false;
   }
}
