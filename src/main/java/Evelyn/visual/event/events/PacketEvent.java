package Evelyn.visual.event.events;

import Evelyn.visual.event.CancellableEvent;
import net.minecraft.network.protocol.Packet;

public final class PacketEvent {
   private PacketEvent() {
   }

   public static final class Receive extends CancellableEvent {
      private Packet<?> packet;

      public Receive(Packet<?> packet2) {
         this.packet = packet2;
      }

      public Packet<?> getPacket() {
         return this.packet;
      }

      public void setPacket(Packet<?> packet2) {
         this.packet = packet2;
      }
   }

   public static final class Send extends CancellableEvent {
      private Packet<?> packet;

      public Send(Packet<?> packet2) {
         this.packet = packet2;
      }

      public Packet<?> getPacket() {
         return this.packet;
      }

      public void setPacket(Packet<?> packet2) {
         this.packet = packet2;
      }
   }
}
