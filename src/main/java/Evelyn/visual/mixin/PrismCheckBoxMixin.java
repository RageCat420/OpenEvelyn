package Evelyn.visual.mixin;

import Evelyn.visual.ui.prism.PrismNative;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Checkbox.class)
abstract class PrismCheckBoxMixin {
   @Redirect(
      method = "extractContents",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V"
      ),
      require = 1,
      allow = 1
   )
   private void prism$skin(GuiGraphicsExtractor graphics, RenderPipeline renderPipeline, Identifier id, int var4, int var5, int var6, int var7, int var8) {
      if (!PrismNative.widgets()) {
         graphics.blitSprite(renderPipeline, id, var4, var5, var6, var7, var8);
      } else {
         Checkbox checkbox = (Checkbox)(Object)this;
         PrismNative.panel(graphics, var4, var5, var6, var7, var8 >>> 24, checkbox.isHoveredOrFocused());
         if (checkbox.selected()) {
            int var10 = var8 & 0xFF000000 | 10350820;
            int var11 = var4 + var6 / 2;
            int var12 = var5 + var7 * 2 / 3;

            for (int index2 = 0; index2 < Math.max(2, var6 / 4); index2++) {
               graphics.fill(var11 - index2 - 1, var12 - index2, var11 - index2 + 1, var12 - index2 + 2, var10);
            }

            for (int index = 0; index < Math.max(3, var6 / 3); index++) {
               graphics.fill(var11 + index - 1, var12 - index, var11 + index + 1, var12 - index + 2, var10);
            }
         }
      }
   }
}
