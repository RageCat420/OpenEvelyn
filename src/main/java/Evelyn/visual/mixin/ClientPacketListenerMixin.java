package Evelyn.visual.mixin;

import Evelyn.visual.event.EventBus;
import Evelyn.visual.event.events.RespawnEvent;
import Evelyn.visual.module.modules.render.ESP;
import Evelyn.visual.module.modules.render.TeamViewer;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEventPacket;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {
   @Inject(method = "handleRespawn", at = @At("RETURN"))
   private void setsuna$afterRespawn(ClientboundRespawnPacket clientboundRespawnPacket, CallbackInfo callbackInfo) {
      TeamViewer.INSTANCE.clearTeam();
      EventBus.INSTANCE.post(new RespawnEvent());
   }

   @Inject(method = "handleOpenScreen", at = @At("RETURN"))
   private void setsuna$afterOpenScreen(ClientboundOpenScreenPacket clientboundOpenScreenPacket, CallbackInfo callbackInfo) {
      ESP.INSTANCE.confirmContainerOpened(clientboundOpenScreenPacket);
   }

   @Inject(method = "handleBlockEvent", at = @At("RETURN"))
   private void setsuna$afterBlockEvent(ClientboundBlockEventPacket clientboundBlockEventPacket, CallbackInfo callbackInfo) {
      ESP.INSTANCE.handleContainerBlockEvent(clientboundBlockEventPacket);
   }
}
