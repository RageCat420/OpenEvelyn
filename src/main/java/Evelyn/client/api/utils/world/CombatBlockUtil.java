package Evelyn.client.api.utils.world;

import Evelyn.client.api.utils.combat.CombatUtil;
import Evelyn.client.api.utils.player.InventoryUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;

public class CombatBlockUtil {
   public static CombatBlockUtil.Swap swap(int slot) {
      Minecraft mc = Minecraft.getInstance();
      int oldSlot = mc.player.getInventory().getSelectedSlot();
      InventoryUtil.switchToSlot(slot);
      return new CombatBlockUtil.Swap(oldSlot);
   }

   public static void restore(CombatBlockUtil.Swap swap) {
      if (swap != null) {
         InventoryUtil.switchToSlot(swap.slot());
      }
   }

   public static int findItem(Item item, boolean inventory) {
      return inventory ? InventoryUtil.findItemInventorySlot(item) : InventoryUtil.findItem(item);
   }

   public static boolean isValidTarget(Entity entity) {
      return CombatUtil.isValid(entity);
   }

   public record Swap(int slot) {
   }
}
