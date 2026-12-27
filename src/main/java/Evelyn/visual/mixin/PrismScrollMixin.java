package Evelyn.visual.mixin;

import Evelyn.visual.ui.prism.PrismNative;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(AbstractScrollArea.class)
abstract class PrismScrollMixin {
   @Redirect(
      method = "extractScrollbar",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V",
         ordinal = 0
      ),
      require = 1
   )
   private void prism$part0(GuiGraphicsExtractor graphics, RenderPipeline renderPipeline, Identifier id, int x, int y, int width, int height) {
      if (!PrismNative.widgets()) {
         graphics.blitSprite(renderPipeline, id, x, y, width, height);
      } else {
         PrismNative.track(graphics, x, y, width, height, false, false, 142);
      }
   }

   @Redirect(
      method = "extractScrollbar",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V",
         ordinal = 1
      ),
      require = 1
   )
   private void prism$part1(GuiGraphicsExtractor graphics, RenderPipeline renderPipeline, Identifier id, int x, int y, int width, int height) {
      if (!PrismNative.widgets()) {
         graphics.blitSprite(renderPipeline, id, x, y, width, height);
      } else {
         PrismNative.track(graphics, x, y, width, height, true, false, 142);
      }
   }

   @Redirect(
      method = "extractScrollbar",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V",
         ordinal = 2
      ),
      require = 1
   )
   private void prism$part2(GuiGraphicsExtractor graphics, RenderPipeline renderPipeline, Identifier id, int x, int y, int width, int height) {
      if (!PrismNative.widgets()) {
         graphics.blitSprite(renderPipeline, id, x, y, width, height);
      } else {
         PrismNative.track(graphics, x, y, width, height, false, true, 228);
      }
   }

   @Redirect(
      method = "extractScrollbar",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V",
         ordinal = 3
      ),
      require = 1
   )
   private void prism$part3(GuiGraphicsExtractor graphics, RenderPipeline renderPipeline, Identifier id, int x, int y, int width, int height) {
      if (!PrismNative.widgets()) {
         graphics.blitSprite(renderPipeline, id, x, y, width, height);
      } else {
         PrismNative.track(graphics, x, y, width, height, true, true, 228);
      }
   }
}
