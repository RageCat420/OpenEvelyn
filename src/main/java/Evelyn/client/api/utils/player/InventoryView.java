package Evelyn.client.api.utils.player;

import java.util.AbstractList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.Equippable;

public final class InventoryView {
   private InventoryView() {
   }

   public static List<ItemStack> armor(final Inventory inventory) {
      return new AbstractList<ItemStack>() {
         public ItemStack get(int index) {
            return inventory.getItem(36 + InventoryView.checkedArmorIndex(index));
         }

         public ItemStack set(int index, ItemStack stack) {
            int slot = 36 + InventoryView.checkedArmorIndex(index);
            ItemStack previous = inventory.getItem(slot);
            inventory.setItem(slot, stack);
            return previous;
         }

         @Override
         public int size() {
            return 4;
         }
      };
   }

   public static List<ItemStack> armor(LivingEntity entity) {
      return List.of(
         entity.getItemBySlot(EquipmentSlot.FEET),
         entity.getItemBySlot(EquipmentSlot.LEGS),
         entity.getItemBySlot(EquipmentSlot.CHEST),
         entity.getItemBySlot(EquipmentSlot.HEAD)
      );
   }

   private static int checkedArmorIndex(int index) {
      if (index >= 0 && index < 4) {
         return index;
      } else {
         throw new IndexOutOfBoundsException(index);
      }
   }

   public static boolean isFlyEnabled(ItemStack stack) {
      return LivingEntity.canGlideUsing(stack, EquipmentSlot.CHEST);
   }

   public static EquipmentSlot equipmentSlot(ItemStack stack) {
      Equippable component = (Equippable)stack.get(DataComponents.EQUIPPABLE);
      return component == null ? null : component.slot();
   }

   public static boolean isArmor(ItemStack stack) {
      EquipmentSlot slot = equipmentSlot(stack);
      return slot != EquipmentSlot.FEET && slot != EquipmentSlot.LEGS && slot != EquipmentSlot.CHEST && slot != EquipmentSlot.HEAD
         ? false
         : stack.is(ItemTags.ARMOR_ENCHANTABLE) || armorDefense(stack) > 0;
   }

   public static int armorDefense(ItemStack stack) {
      EquipmentSlot slot = equipmentSlot(stack);
      return slot == null
         ? 0
         : (int)((ItemAttributeModifiers)stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY))
            .compute(Attributes.ARMOR, 0.0, slot);
   }

   public static void pickMenuSlot(int slot) {
      Minecraft client = Minecraft.getInstance();
      if (client.player != null && client.gameMode != null && client.player.containerMenu == client.player.inventoryMenu) {
         if (slot >= 9 && slot <= 44) {
            client.gameMode
               .handleContainerInput(
                  client.player.containerMenu.containerId, slot, client.player.getInventory().getSelectedSlot(), ContainerInput.SWAP, client.player
               );
         } else {
            throw new IllegalArgumentException("Not a player inventory menu slot: " + slot);
         }
      }
   }
}
