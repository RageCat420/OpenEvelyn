package Evelyn.client.api.utils.player;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.network.HashedStack;
import net.minecraft.network.HashedPatchMap.HashGenerator;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;

public final class ContainerPackets {
   private ContainerPackets() {
   }

   public static ServerboundContainerClickPacket click(
      int container, int state, int slot, int button, ContainerInput input, ItemStack carried, Int2ObjectMap<ItemStack> changed, HashGenerator hasher
   ) {
      if (slot >= -32768 && slot <= 32767 && button >= -128 && button <= 127) {
         Int2ObjectMap<HashedStack> hashes = new Int2ObjectOpenHashMap(changed.size());
         changed.int2ObjectEntrySet().forEach(entry -> {
            if (entry.getIntKey() >= -32768 && entry.getIntKey() <= 32767) {
               hashes.put(entry.getIntKey(), HashedStack.create((ItemStack)entry.getValue(), hasher));
            } else {
               throw new IllegalArgumentException("Changed slot outside the native protocol range");
            }
         });
         return new ServerboundContainerClickPacket(container, state, (short)slot, (byte)button, input, hashes, HashedStack.create(carried, hasher));
      } else {
         throw new IllegalArgumentException("Container click index outside the native protocol range");
      }
   }
}
