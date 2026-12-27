package Evelyn.visual.mixin;

import Evelyn.visual.ui.screen.EscPages;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.WinScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WinScreen.class)
abstract class EscCreditsMixin {
   @Inject(method = "extractVignette", at = @At("HEAD"), cancellable = true, require = 1)
   private void evelyn$vignette(GuiGraphicsExtractor graphics, CallbackInfo callbackInfo) {
      if (EscPages.active()) {
         callbackInfo.cancel();
      }
   }
}
