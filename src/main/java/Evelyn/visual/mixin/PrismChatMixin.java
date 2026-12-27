package Evelyn.visual.mixin;

import Evelyn.visual.module.MenuThemes;
import Evelyn.visual.ui.prism.PrismNative;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ChatScreen.class)
abstract class PrismChatMixin {
   @Redirect(
      method = "extractRenderState",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"),
      require = 1,
      allow = 1
   )
   private void prism$input(GuiGraphicsExtractor graphics, int var2, int var3, int var4, int var5, int var6) {
      if (!MenuThemes.prismForScreen()) {
         graphics.fill(var2, var3, var4, var5, var6);
      } else {
         PrismNative.panel(graphics, var2, var3, var4 - var2, var5 - var3, var6 >>> 24, true);
      }
   }
}
