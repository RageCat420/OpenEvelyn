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
   private void prism$frame(GuiGraphicsExtractor graphics, int var2, int var3, float var4, CallbackInfo callbackInfo) {
      if (MenuThemes.prismForScreen()) {
         int var6 = this.leftPos;
         int var7 = this.topPos;
         int var8 = var6 + this.imageWidth;
         int var9 = var7 + this.imageHeight;
         graphics.fill(var6 - 2, var7 - 2, var8 + 2, var7 - 1, -5403697);
         graphics.fill(var6 - 2, var9 + 1, var8 + 2, var9 + 2, -7349547);
         graphics.fillGradient(var6 - 2, var7 - 1, var6 - 1, var9 + 1, -5403697, -7349547);
         graphics.fillGradient(var8 + 1, var7 - 1, var8 + 2, var9 + 1, -5403697, -7349547);
      }
   }
}
