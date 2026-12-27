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
   private void prism$track(GuiGraphicsExtractor graphics, RenderPipeline renderPipeline, Identifier id, int var4, int var5, int var6, int var7, int var8) {
      if (!PrismNative.widgets()) {
         graphics.blitSprite(renderPipeline, id, var4, var5, var6, var7, var8);
      } else {
         AbstractSliderButton abstractSliderButton = (AbstractSliderButton)(Object)this;
         PrismNative.panel(graphics, var4, var5, var6, var7, var8 >>> 24, abstractSliderButton.isFocused());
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
   private void prism$thumb(GuiGraphicsExtractor graphics, RenderPipeline renderPipeline, Identifier id, int var4, int var5, int var6, int var7, int var8) {
      if (!PrismNative.widgets()) {
         graphics.blitSprite(renderPipeline, id, var4, var5, var6, var7, var8);
      } else {
         AbstractSliderButton abstractSliderButton = (AbstractSliderButton)(Object)this;
         PrismNative.track(graphics, var4, var5, var6, var7, true, abstractSliderButton.active, var8 >>> 24);
      }
   }
}
