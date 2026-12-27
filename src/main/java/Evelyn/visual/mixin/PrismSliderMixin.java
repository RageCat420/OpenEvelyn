package Evelyn.visual.mixin;

import Evelyn.visual.ui.prism.PrismNative;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(AbstractSliderButton.class)
abstract class PrismSliderMixin {
   @Redirect(
      method = "extractWidgetRenderState",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V",
         ordinal = 0
      ),
      require = 1
   )
   private void prism$track(GuiGraphicsExtractor graphics, RenderPipeline renderPipeline, Identifier id, int x, int y, int width, int height, int color) {
      if (!PrismNative.widgets()) {
         graphics.blitSprite(renderPipeline, id, x, y, width, height, color);
      } else {
         AbstractSliderButton abstractSliderButton = (AbstractSliderButton)(Object)this;
         PrismNative.panel(graphics, x, y, width, height, color >>> 24, abstractSliderButton.isFocused());
      }
   }

   @Redirect(
      method = "extractWidgetRenderState",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V",
         ordinal = 1
      ),
      require = 1
   )
   private void prism$thumb(GuiGraphicsExtractor graphics, RenderPipeline renderPipeline, Identifier id, int x, int y, int width, int height, int color) {
      if (!PrismNative.widgets()) {
         graphics.blitSprite(renderPipeline, id, x, y, width, height, color);
      } else {
         AbstractSliderButton abstractSliderButton = (AbstractSliderButton)(Object)this;
         PrismNative.track(graphics, x, y, width, height, true, abstractSliderButton.active, color >>> 24);
      }
   }
}
