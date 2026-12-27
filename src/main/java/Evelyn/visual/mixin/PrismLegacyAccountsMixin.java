package Evelyn.visual.mixin;

import Evelyn.visual.module.MenuThemes;
import Evelyn.visual.ui.prism.PrismNative;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "Evelyn.client.mod.gui.accounts.MinecraftTokenAccountsScreen", remap = false)
abstract class PrismLegacyAccountsMixin {
   @Redirect(
      method = "extractBackground",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fillGradient(IIIIII)V"),
      require = 1
   )
   private void prism$gradient(GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2, int color1, int color2) {
      if (!MenuThemes.prismForScreen()) {
         graphics.fillGradient(x1, y1, x2, y2, color1, color2);
      } else {
         if (x1 == 0 && y1 == 0 && x2 >= graphics.guiWidth() && y2 >= graphics.guiHeight()) {
            PrismNative.backdrop(graphics, graphics.guiWidth(), graphics.guiHeight());
         } else {
            graphics.fillGradient(x1, y1, x2, y2, PrismNative.materialColor(color1), PrismNative.materialColor(color2));
         }
      }
   }

   @Redirect(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"), require = 1)
   private void prism$panel(GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2, int color) {
      if (!MenuThemes.prismForScreen()) {
         graphics.fill(x1, y1, x2, y2, color);
      } else {
         if (x2 - x1 > 8 && y2 - y1 > 6) {
            PrismNative.panel(graphics, x1, y1, x2 - x1, y2 - y1, color >>> 24, false);
         } else {
            graphics.fill(x1, y1, x2, y2, PrismNative.materialColor(color));
         }
      }
   }
}
