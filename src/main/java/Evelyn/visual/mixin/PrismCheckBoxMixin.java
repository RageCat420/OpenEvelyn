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
   private void prism$skin(GuiGraphicsExtractor graphics, RenderPipeline renderPipeline, Identifier id, int x, int y, int width, int height, int color) {
      if (!PrismNative.widgets()) {
         graphics.blitSprite(renderPipeline, id, x, y, width, height, color);
      } else {
         Checkbox checkbox = (Checkbox)(Object)this;
         PrismNative.panel(graphics, x, y, width, height, color >>> 24, checkbox.isHoveredOrFocused());
         if (checkbox.selected()) {
            int checkColor = color & 0xFF000000 | 10350820;
            int centerX = x + width / 2;
            int centerY = y + height * 2 / 3;

            for (int index2 = 0; index2 < Math.max(2, width / 4); index2++) {
               graphics.fill(centerX - index2 - 1, centerY - index2, centerX - index2 + 1, centerY - index2 + 2, checkColor);
            }

            for (int index = 0; index < Math.max(3, width / 3); index++) {
               graphics.fill(centerX + index - 1, centerY - index, centerX + index + 1, centerY - index + 2, checkColor);
            }
         }
      }
   }
}
