package Evelyn.visual.mixin;

import Evelyn.visual.ui.screen.EscPages;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.social.SocialInteractionsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Screen.class, priority = 1750)
abstract class EscScreenPassMixin {
   @WrapWithCondition(
      method = "extractRenderStateWithTooltipAndSubtitles",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"),
      require = 1
   )
   private boolean evelyn$pageBackground(Screen screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
      if (EscPages.contains(screen) && !(screen instanceof SocialInteractionsScreen)) {
         if (!(screen instanceof PauseScreen pauseScreen && !pauseScreen.showsPauseMenu())) {
            Minecraft.getInstance().gui.extractDeferredSubtitles();
         }

         return false;
      } else {
         return true;
      }
   }

   @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true, require = 1)
   private void evelyn$baseBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo callbackInfo) {
      if (EscPages.active()) {
         Minecraft.getInstance().gui.extractDeferredSubtitles();
         callbackInfo.cancel();
      }
   }
}
