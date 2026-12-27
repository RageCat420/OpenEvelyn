package Evelyn.asm.mixins;

import Evelyn.client.api.utils.network.IncomingPacketShield;
import Evelyn.client.mod.modules.impl.exploit.PacketShield;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import java.util.List;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.PacketDecoder;
import net.minecraft.network.ProtocolInfo;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(PacketDecoder.class)
public abstract class MixinDecoderHandler {
   @Shadow
   @Final
   private ProtocolInfo<?> protocolInfo;
   @Unique
   private IncomingPacketShield flower$shield;

   @WrapMethod(method = "decode")
   private void wrapDecode(ChannelHandlerContext channelHandlerContext, ByteBuf byteBuf, List<Object> list, Operation<Void> operation) throws Exception {
      IncomingPacketShield.Policy policy2 = PacketShield.policy();
      boolean shieldActive = policy2.enabled() && this.protocolInfo.id() == ConnectionProtocol.PLAY && this.protocolInfo.flow() == PacketFlow.CLIENTBOUND;
      if (!shieldActive && this.flower$shield != null) {
         this.flower$shield.reset();
      }

      IncomingPacketShield.Kind kind2 = IncomingPacketShield.Kind.OTHER;
      if (shieldActive) {
         if (this.flower$shield == null) {
            this.flower$shield = new IncomingPacketShield();
         }

         kind2 = this.flower$shield.kind(byteBuf);
         if (this.flower$shield.blockBeforeDecode(byteBuf, kind2, policy2)) {
            byteBuf.skipBytes(byteBuf.readableBytes());
            PacketShield.recordBlocked();
            return;
         }
      }

      int count = list.size();

      try {
         operation.call(new Object[]{channelHandlerContext, byteBuf, list});
      } catch (Throwable error) {
         if (shieldActive && this.flower$shield.recoverable(kind2, policy2, error)) {
            list.subList(count, list.size()).clear();
            byteBuf.skipBytes(byteBuf.readableBytes());
            PacketShield.recordBlocked();
            return;
         }

         if (!policy2.enabled() && this.containsRegistryError(error)) {
            System.out.println("[Lyrae] Blocked bad packet decode.");
            return;
         }

         throw error;
      }

      if (shieldActive) {
         for (int index = count; index < list.size(); index++) {
            if (list.get(index) instanceof Packet packet2 && this.flower$shield.blockDecoded(packet2, policy2)) {
               list.remove(index--);
               PacketShield.recordBlocked();
            }
         }
      }
   }

   private boolean containsRegistryError(Throwable t) {
      while (t != null) {
         String msg = t.getMessage();
         if (msg != null && (msg.contains("minecraft:lunge") || msg.contains("Failed to get element") || msg.contains("Failed to decode packet"))) {
            return true;
         }

         t = t.getCause();
      }

      return false;
   }
}
