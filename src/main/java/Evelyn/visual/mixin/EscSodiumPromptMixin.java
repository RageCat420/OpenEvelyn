package Evelyn.visual.mixin;

import Evelyn.visual.ui.screen.EscPages;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.gui.prompt.ScreenPrompt", remap = false)
abstract class EscSodiumPromptMixin {
   @WrapWithCondition(
      method = "extractRenderState",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"),
      require = 2
   )
   private boolean evelyn$prompt(GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2, int color) {
      return !EscPages.active();
   }
}
