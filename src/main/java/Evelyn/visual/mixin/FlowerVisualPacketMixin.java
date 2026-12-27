package Evelyn.visual.mixin;

import Evelyn.visual.event.EventBus;
import Evelyn.visual.event.events.PacketEvent;
import io.netty.channel.ChannelFutureListener;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Connection.class)
public abstract class FlowerVisualPacketMixin {
   @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V", at = @At("HEAD"))
   private void flowerPort$observe(Packet<?> packet, ChannelFutureListener channelFutureListener, boolean flush, CallbackInfo callbackInfo) {
      EventBus.INSTANCE.post(new PacketEvent.Send(packet));
   }
}
