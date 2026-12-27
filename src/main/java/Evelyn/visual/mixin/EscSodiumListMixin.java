package Evelyn.visual.mixin;

import Evelyn.visual.ui.screen.EscPages;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.gui.widgets.PageListWidget", remap = false)
abstract class EscSodiumListMixin {
   @Inject(method = "renderBackgroundGradient", at = @At("HEAD"), cancellable = true, require = 1, remap = false)
   private static void evelyn$table(GuiGraphicsExtractor graphics, int var1, int var2, int var3, int var4, CallbackInfo callbackInfo) {
      if (EscPages.active()) {
         callbackInfo.cancel();
      }
   }
}
