package Evelyn.visual.mixin;

import Evelyn.visual.module.MenuThemes;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
abstract class PrismContainerMixin {
   @Shadow
   protected int leftPos;
   @Shadow
   protected int topPos;
   @Final
   @Shadow
   protected int imageWidth;
   @Final
   @Shadow
   protected int imageHeight;

   @Inject(method = "extractContents", at = @At("HEAD"))
   private void prism$frame(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo callbackInfo) {
      if (MenuThemes.prismForScreen()) {
         int leftPos2 = this.leftPos;
         int topPos2 = this.topPos;
         int right = leftPos2 + this.imageWidth;
         int bottom = topPos2 + this.imageHeight;
         graphics.fill(leftPos2 - 2, topPos2 - 2, right + 2, topPos2 - 1, -5403697);
         graphics.fill(leftPos2 - 2, bottom + 1, right + 2, bottom + 2, -7349547);
         graphics.fillGradient(leftPos2 - 2, topPos2 - 1, leftPos2 - 1, bottom + 1, -5403697, -7349547);
         graphics.fillGradient(right + 1, topPos2 - 1, right + 2, bottom + 1, -5403697, -7349547);
      }
   }
}
