package Evelyn.asm.mixins;

import Evelyn.client.mod.modules.impl.hud.CircularStatusHud;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class MixinInGameHudCrosshair {
   @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
   private void onRenderCrosshair(CallbackInfo ci) {
      if (CircularStatusHud.shouldHideVanillaCrosshair()) {
         ci.cancel();
      }
   }
}
