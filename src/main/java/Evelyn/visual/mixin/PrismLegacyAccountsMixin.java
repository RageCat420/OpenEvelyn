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
   private void prism$gradient(GuiGraphicsExtractor graphics, int var2, int var3, int var4, int var5, int var6, int var7) {
      if (!MenuThemes.prismForScreen()) {
         graphics.fillGradient(var2, var3, var4, var5, var6, var7);
      } else {
         if (var2 == 0 && var3 == 0 && var4 >= graphics.guiWidth() && var5 >= graphics.guiHeight()) {
            PrismNative.backdrop(graphics, graphics.guiWidth(), graphics.guiHeight());
         } else {
            graphics.fillGradient(var2, var3, var4, var5, PrismNative.materialColor(var6), PrismNative.materialColor(var7));
         }
      }
   }

   @Redirect(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"), require = 1)
   private void prism$panel(GuiGraphicsExtractor graphics, int var2, int var3, int var4, int var5, int var6) {
      if (!MenuThemes.prismForScreen()) {
         graphics.fill(var2, var3, var4, var5, var6);
      } else {
         if (var4 - var2 > 8 && var5 - var3 > 6) {
            PrismNative.panel(graphics, var2, var3, var4 - var2, var5 - var3, var6 >>> 24, false);
         } else {
            graphics.fill(var2, var3, var4, var5, PrismNative.materialColor(var6));
         }
      }
   }
}
