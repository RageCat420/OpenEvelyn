package Evelyn.client.api.utils.player;

import java.util.Arrays;
import java.util.List;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class ContainerContents {
   private ContainerContents() {
   }

   public static boolean hasItems(ItemStack stack) {
      ItemContainerContents container = (ItemContainerContents)stack.get(DataComponents.CONTAINER);
      if (container != null && container.nonEmptyItemCopyStream().findAny().isPresent()) {
         return true;
      }

      TypedEntityData<BlockEntityType<?>> blockData = (TypedEntityData<BlockEntityType<?>>)stack.get(DataComponents.BLOCK_ENTITY_DATA);
      return blockData != null && !blockData.copyTagWithoutId().getListOrEmpty("Items").isEmpty();
   }

   public static ItemStack[] read(ItemStack stack, int slots, Provider registry) {
      ItemStack[] result = new ItemStack[slots];
      Arrays.fill(result, ItemStack.EMPTY);
      ItemContainerContents container = (ItemContainerContents)stack.get(DataComponents.CONTAINER);
      if (container != null && container.nonEmptyItemCopyStream().findAny().isPresent()) {
         List<ItemStack> copies = container.allItemsCopyStream().toList();

         for (int slot = 0; slot < Math.min(slots, copies.size()); slot++) {
            result[slot] = copies.get(slot);
         }
      } else {
         TypedEntityData<BlockEntityType<?>> blockData = (TypedEntityData<BlockEntityType<?>>)stack.get(DataComponents.BLOCK_ENTITY_DATA);
         if (blockData != null) {
            ListTag items = blockData.copyTagWithoutId().getListOrEmpty("Items");
            RegistryOps<Tag> ops = registry.createSerializationContext(NbtOps.INSTANCE);

            for (int index = 0; index < items.size(); index++) {
               CompoundTag tag = items.getCompoundOrEmpty(index);
               int slot = Byte.toUnsignedInt(tag.getByteOr("Slot", (byte)-1));
               if (slot < slots) {
                  result[slot] = ItemStack.CODEC.parse(ops, tag).result().orElse(ItemStack.EMPTY);
               }
            }
         }
      }

      return result;
   }
}
