package Evelyn.asm.mixins;

import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ServerConnectBeginEvent;
import Evelyn.client.proxy.ProxyManager;
import Evelyn.client.proxy.ZenithChoiceScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.TransferState;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ConnectScreen.class)
public abstract class MixinConnectScreen {
   @Inject(
      method = "startConnecting(Lnet/minecraft/client/gui/screens/Screen;Lnet/minecraft/client/Minecraft;Lnet/minecraft/client/multiplayer/resolver/ServerAddress;Lnet/minecraft/client/multiplayer/ServerData;ZLnet/minecraft/client/multiplayer/TransferState;)V",
      at = @At("HEAD"),
      cancellable = true
   )
   private static void zenithGate(
      Screen screen, Minecraft client, ServerAddress address, ServerData info, boolean quickPlay, TransferState cookieStorage, CallbackInfo ci
   ) {
      if (ProxyManager.isProxiedTarget(address.getHost(), address.getPort())) {
         if (ProxyManager.consumeDirectOnce()) {
            return;
         }

         client.setScreen(new ZenithChoiceScreen(screen, address, info));
         ci.cancel();
      }
   }

   @ModifyArg(
      method = "startConnecting(Lnet/minecraft/client/gui/screens/Screen;Lnet/minecraft/client/Minecraft;Lnet/minecraft/client/multiplayer/resolver/ServerAddress;Lnet/minecraft/client/multiplayer/ServerData;ZLnet/minecraft/client/multiplayer/TransferState;)V",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/screens/ConnectScreen;connect(Lnet/minecraft/client/Minecraft;Lnet/minecraft/client/multiplayer/resolver/ServerAddress;Lnet/minecraft/client/multiplayer/ServerData;Lnet/minecraft/client/multiplayer/TransferState;)V"
      ),
      index = 1
   )
   private static ServerAddress redirectToProxy(ServerAddress original) {
      String host = original.getHost();
      int port = original.getPort();
      String redirected = ProxyManager.redirectIfProxied(host, port);
      return redirected.equals(host + ":" + port) ? original : ServerAddress.parseString(redirected);
   }

   @Inject(
      method = "startConnecting(Lnet/minecraft/client/gui/screens/Screen;Lnet/minecraft/client/Minecraft;Lnet/minecraft/client/multiplayer/resolver/ServerAddress;Lnet/minecraft/client/multiplayer/ServerData;ZLnet/minecraft/client/multiplayer/TransferState;)V",
      at = @At("HEAD")
   )
   private static void tryConnectEvent(
      Screen screen, Minecraft client, ServerAddress address, ServerData info, boolean quickPlay, TransferState cookieStorage, CallbackInfo ci
   ) {
      FlowerClient.EVENT_BUS.post(ServerConnectBeginEvent.get(address, info));
   }

   @Inject(
      method = "connect(Lnet/minecraft/client/Minecraft;Lnet/minecraft/client/multiplayer/resolver/ServerAddress;Lnet/minecraft/client/multiplayer/ServerData;Lnet/minecraft/client/multiplayer/TransferState;)V",
      at = @At("HEAD")
   )
   private void tryConnectEvent(Minecraft client, ServerAddress address, ServerData info, TransferState cookieStorage, CallbackInfo ci) {
      FlowerClient.EVENT_BUS.post(ServerConnectBeginEvent.get(address, info));
   }
}
