package Evelyn.visual.mixin;

import Evelyn.visual.module.MenuThemes;
import Evelyn.visual.ui.prism.PopWarmup;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class PopWarmupMixin {
   @Inject(method = "renderFrame(Z)V", at = @At("HEAD"), require = 1)
   private void evelyn$startFonts(boolean renderLevel, CallbackInfo callbackInfo) {
      if (!PopWarmup.scheduled() && MenuThemes.isPrism()) {
         PopWarmup.schedule();
      }
   }
}
