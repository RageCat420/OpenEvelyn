package Evelyn.visual.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.PauseScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PauseScreen.class)
public abstract class PauseScreenBackdropMixin {
   @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true, require = 1)
   private void evelyn$clearPauseBackdrop(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo callbackInfo) {
      Minecraft client = Minecraft.getInstance();
      if (client != null && client.level != null) {
         if (((PauseScreen)(Object)this).showsPauseMenu()) {
            client.gui.extractDeferredSubtitles();
         }

         callbackInfo.cancel();
      }
   }
}
