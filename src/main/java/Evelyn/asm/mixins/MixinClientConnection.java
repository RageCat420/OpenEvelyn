package Evelyn.asm.mixins;

import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.core.impl.CommandManager;
import Evelyn.client.mod.modules.impl.client.ClientSetting;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.timeout.TimeoutException;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.SkipPacketException;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Connection.class)
public class MixinClientConnection {
   @Inject(at = @At("HEAD"), method = "genericsFtw", cancellable = true)
   private static <T extends PacketListener> void onHandlePacket(Packet<T> packet, PacketListener listener, CallbackInfo ci) {
      if (flower$shouldPostGameplayPacketEvents()) {
         PacketEvent.Receive event = new PacketEvent.Receive(packet);
         FlowerClient.EVENT_BUS.post(event);
         if (event.isCancelled()) {
            ci.cancel();
         }
      }
   }

   @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;)V", at = @At("HEAD"), cancellable = true)
   private void onSendPacketPre(Packet<?> packet, CallbackInfo info) {
      if (flower$shouldPostGameplayPacketEvents()) {
         PacketEvent.Send event = new PacketEvent.Send(packet);
         FlowerClient.EVENT_BUS.post(event);
         if (event.isCancelled()) {
            info.cancel();
         }
      }
   }

   @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;)V", at = @At("RETURN"))
   private void onSendPacketPost(Packet<?> packet, CallbackInfo info) {
      if (flower$shouldPostGameplayPacketEvents()) {
         PacketEvent.Sent event = new PacketEvent.Sent(packet);
         FlowerClient.EVENT_BUS.post(event);
      } else if (FlowerClient.MODULE == null) {
         Minecraft client = Minecraft.getInstance();
         var listener = client != null && client.player != null ? client.getConnection() : null;
         if (listener != null && client.isSameThread() && listener.getConnection() == (Object)this) {
            FlowerClient.EVENT_BUS.post(new PacketEvent.Sent(packet));
         }
      }
   }

   private static boolean flower$shouldPostGameplayPacketEvents() {
      if (FlowerClient.loaded && FlowerClient.MODULE != null) {
         Minecraft client = Minecraft.getInstance();
         return client != null && client.player != null && client.level != null;
      } else {
         return false;
      }
   }

   @Inject(method = "exceptionCaught", at = @At("HEAD"), cancellable = true)
   private void exceptionCaught(ChannelHandlerContext context, Throwable throwable, CallbackInfo ci) {
      if (!(throwable instanceof TimeoutException)
         && !(throwable instanceof SkipPacketException)
         && ClientSetting.INSTANCE != null
         && ClientSetting.INSTANCE.caughtException.getValue()) {
         if (ClientSetting.INSTANCE.log.getValue()) {
            CommandManager.sendMessage("§4Caught exception §7" + throwable.getMessage());
         }

         ci.cancel();
      }
   }
}
