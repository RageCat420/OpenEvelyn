package Evelyn.client.api.events.impl;

import Evelyn.client.api.events.Event;
import net.minecraft.world.level.block.entity.BlockEntity;

public class RenderBlockEntityEvent extends Event {
   private static final RenderBlockEntityEvent INSTANCE = new RenderBlockEntityEvent();
   public BlockEntity blockEntity;

   public static RenderBlockEntityEvent get(BlockEntity blockEntity) {
      INSTANCE.setCancelled(false);
      INSTANCE.blockEntity = blockEntity;
      return INSTANCE;
   }
}
