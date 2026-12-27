package Evelyn.asm.mixins;

import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.visual.module.OfflineModuleServices;
import net.minecraft.client.Minecraft;
import net.minecraft.network.PacketListener;
import net.minecraft.network.PacketProcessor;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PacketUtils.class)
public abstract class MixinPacketUtils {
   @Inject(
      method = "ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V",
      at = @At("RETURN")
   )
   private static void flower$mainReceive(Packet<?> packet, PacketListener listener, PacketProcessor processor, CallbackInfo ci) {
      Minecraft client = Minecraft.getInstance();
      if (client != null
         && client.isSameThread()
         && client.player != null
         && client.level != null
         && listener == client.getConnection()) {
         if (FlowerClient.loaded && FlowerClient.MODULE != null) {
            FlowerClient.EVENT_BUS.post(new PacketEvent.MainReceive(packet));
         } else if (FlowerClient.MODULE == null) {
            OfflineModuleServices.observeInbound(client, packet);
         }
      }
   }
}
