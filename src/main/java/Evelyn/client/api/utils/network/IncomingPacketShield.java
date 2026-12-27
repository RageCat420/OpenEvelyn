package Evelyn.client.api.utils.network;

import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import it.unimi.dsi.fastutil.ints.IntListIterator;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.nbt.NbtAccounterException;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.GamePacketTypes;
import net.minecraft.network.protocol.game.GameProtocols;
import net.minecraft.world.entity.EntityType;

public final class IncomingPacketShield {
   private static final int MAX_TRACKED_ITEMS = 65536;
   private static final int ENTITY_DATA_ID;
   private static final int BLOCK_ENTITY_DATA_ID;
   private final Set<Integer> hiddenItems = new HashSet<>();

   public IncomingPacketShield.Kind kind(ByteBuf byteBuf) {
      long peekVarInt2 = peekVarInt(byteBuf, byteBuf.readerIndex());
      if (peekVarInt2 < 0L) {
         return IncomingPacketShield.Kind.OTHER;
      } else {
         int packetId = (int)peekVarInt2;
         if (packetId == ENTITY_DATA_ID) {
            return IncomingPacketShield.Kind.ENTITY_DATA;
         } else {
            return packetId == BLOCK_ENTITY_DATA_ID ? IncomingPacketShield.Kind.BLOCK_ENTITY_DATA : IncomingPacketShield.Kind.OTHER;
         }
      }
   }

   public boolean blockBeforeDecode(ByteBuf byteBuf, IncomingPacketShield.Kind kind2, IncomingPacketShield.Policy policy) {
      if (!policy.enabled()) {
         this.reset();
         return false;
      }

      if (kind2 == IncomingPacketShield.Kind.ENTITY_DATA && policy.droppedItems()) {
         long peekVarInt2 = peekVarInt(byteBuf, byteBuf.readerIndex());
         long entityId = peekVarInt2 < 0L ? -1L : peekVarInt(byteBuf, (int)(peekVarInt2 >>> 32));
         if (entityId >= 0L && this.hiddenItems.contains((int)entityId)) {
            return true;
         }
      }

      return selected(kind2, policy) && byteBuf.readableBytes() > Math.max(16384, policy.maxBytes());
   }

   public boolean recoverable(IncomingPacketShield.Kind kind2, IncomingPacketShield.Policy policy, Throwable error) {
      if (policy.enabled() && policy.malformedData() && selected(kind2, policy)) {
         boolean malformed = false;
         int depth = 0;

         while (error != null && depth < 32) {
            if (error instanceof Error) {
               return false;
            }

            if (error instanceof DecoderException
               || error instanceof IOException
               || error instanceof NbtAccounterException
               || error instanceof IllegalArgumentException
               || error instanceof IndexOutOfBoundsException) {
               malformed = true;
            }

            depth++;
            error = error.getCause();
         }

         return error == null && malformed;
      } else {
         return false;
      }
   }

   public boolean blockDecoded(Packet<?> packet, IncomingPacketShield.Policy policy) {
      if (!policy.enabled()) {
         this.reset();
         return false;
      }

      if (packet instanceof ClientboundLoginPacket || packet instanceof ClientboundRespawnPacket) {
         this.reset();
      }

      if (packet instanceof ClientboundRemoveEntitiesPacket clientboundRemoveEntitiesPacket) {
         IntListIterator intListIterator = clientboundRemoveEntitiesPacket.getEntityIds().iterator();

         while (intListIterator.hasNext()) {
            int entityId = intListIterator.next();
            this.hiddenItems.remove(entityId);
         }
      }

      if (packet instanceof ClientboundAddEntityPacket clientboundAddEntityPacket) {
         this.hiddenItems.remove(clientboundAddEntityPacket.getId());
         if (policy.droppedItems() && clientboundAddEntityPacket.getType() == EntityType.ITEM && this.hiddenItems.size() < 65536) {
            this.hiddenItems.add(clientboundAddEntityPacket.getId());
            return true;
         }
      }

      return false;
   }

   public void reset() {
      this.hiddenItems.clear();
   }

   private static boolean selected(IncomingPacketShield.Kind kind2, IncomingPacketShield.Policy policy) {
      return kind2 == IncomingPacketShield.Kind.ENTITY_DATA && policy.entityData()
         || kind2 == IncomingPacketShield.Kind.BLOCK_ENTITY_DATA && policy.blockEntityData();
   }

   private static long peekVarInt(ByteBuf byteBuf, int cursor) {
      int accumulator = 0;

      for (byte index = 0; index < 35 && cursor < byteBuf.writerIndex(); index += 7) {
         short currentByte = byteBuf.getUnsignedByte(cursor++);
         if (index == 28 && (currentByte & 240) != 0) {
            return -1L;
         }

         accumulator |= (currentByte & 127) << index;
         if ((currentByte & 128) == 0) {
            return (long)cursor << 32 | Integer.toUnsignedLong(accumulator);
         }
      }

      return -1L;
   }

   static {
      int[] array = new int[]{-1, -1};
      GameProtocols.CLIENTBOUND_TEMPLATE.details().listPackets((packetType, value) -> {
         if (packetType.equals(GamePacketTypes.CLIENTBOUND_SET_ENTITY_DATA)) {
            array[0] = value;
         }

         if (packetType.equals(GamePacketTypes.CLIENTBOUND_BLOCK_ENTITY_DATA)) {
            array[1] = value;
         }
      });
      ENTITY_DATA_ID = array[0];
      BLOCK_ENTITY_DATA_ID = array[1];
   }

   public enum Kind {
      OTHER,
      ENTITY_DATA,
      BLOCK_ENTITY_DATA;
   }

   public record Policy(boolean enabled, boolean entityData, boolean blockEntityData, boolean droppedItems, boolean malformedData, int maxBytes) {
      public static final IncomingPacketShield.Policy OFF = new IncomingPacketShield.Policy(false, false, false, false, false, 262144);
   }
}
