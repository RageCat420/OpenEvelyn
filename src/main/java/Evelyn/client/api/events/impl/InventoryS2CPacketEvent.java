package Evelyn.client.api.events.impl;

import Evelyn.client.api.events.Event;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;

public class InventoryS2CPacketEvent extends Event {
   private static final InventoryS2CPacketEvent INSTANCE = new InventoryS2CPacketEvent();
   public ClientboundContainerSetContentPacket packet;

   private InventoryS2CPacketEvent() {
   }

   public static InventoryS2CPacketEvent get(ClientboundContainerSetContentPacket hand) {
      INSTANCE.packet = hand;
      INSTANCE.setCancelled(false);
      return INSTANCE;
   }
}
