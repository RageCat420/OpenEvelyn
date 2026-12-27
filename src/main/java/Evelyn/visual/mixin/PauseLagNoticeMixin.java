package Evelyn.visual.mixin;

import Evelyn.client.api.utils.math.Timer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.server.IntegratedServer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "Evelyn.client.mod.modules.impl.misc.Tips", remap = false)
abstract class PauseLagNoticeMixin {
   @Shadow(remap = false)
   @Final
   private Timer timer;
   @Unique
   private boolean evelyn$wasLocallyPaused;

   @Inject(method = "onRender2D", at = @At("HEAD"), require = 1, remap = false)
   private void evelyn$pauseNetworkWarning(GuiGraphicsExtractor graphics, float partialTick, CallbackInfo callbackInfo) {
      Minecraft client = Minecraft.getInstance();
      IntegratedServer integratedServer = client == null ? null : client.getSingleplayerServer();
      boolean locallyPaused = integratedServer != null && client.level != null && !integratedServer.isPublished() && client.isPaused();
      if (locallyPaused || this.evelyn$wasLocallyPaused && integratedServer != null && !integratedServer.isPublished()) {
         this.timer.reset();
      }

      this.evelyn$wasLocallyPaused = locallyPaused;
   }
}
