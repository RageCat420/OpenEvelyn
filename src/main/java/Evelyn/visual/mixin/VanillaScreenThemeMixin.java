package Evelyn.visual.mixin;

import Evelyn.visual.render.SkijaRenderer;
import Evelyn.visual.ui.screen.VanillaButtonOverlay;
import Evelyn.visual.ui.screen.VanillaScreenTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class VanillaScreenThemeMixin {
   @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"))
   private void setsuna$beginThemedFrame(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo callbackInfo) {
      if (VanillaScreenTheme.applies((Screen)(Object)this)) {
         VanillaButtonOverlay.beginFrame();
         VanillaScreenTheme.beginFrame((Screen)(Object)this);
      }
   }

   @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("TAIL"))
   private void setsuna$finishThemedFrame(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo callbackInfo) {
      if (VanillaScreenTheme.applies((Screen)(Object)this)) {
         VanillaButtonOverlay.endFrame();
         VanillaScreenTheme.drawTransition(graphics);
      }
   }

   @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
   private void setsuna$drawThemedBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo callbackInfo) {
      if (VanillaScreenTheme.applies((Screen)(Object)this)) {
         if (SkijaRenderer.hasFailed()) {
            VanillaScreenTheme.drawFallback(graphics);
         }

         callbackInfo.cancel();
      }
   }
}
