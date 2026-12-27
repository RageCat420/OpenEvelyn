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
   private void prism$part0(GuiGraphicsExtractor graphics, RenderPipeline renderPipeline, Identifier id, int var4, int var5, int var6, int var7) {
      if (!PrismNative.widgets()) {
         graphics.blitSprite(renderPipeline, id, var4, var5, var6, var7);
      } else {
         PrismNative.track(graphics, var4, var5, var6, var7, false, false, 142);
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
   private void prism$part1(GuiGraphicsExtractor graphics, RenderPipeline renderPipeline, Identifier id, int var4, int var5, int var6, int var7) {
      if (!PrismNative.widgets()) {
         graphics.blitSprite(renderPipeline, id, var4, var5, var6, var7);
      } else {
         PrismNative.track(graphics, var4, var5, var6, var7, true, false, 142);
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
   private void prism$part2(GuiGraphicsExtractor graphics, RenderPipeline renderPipeline, Identifier id, int var4, int var5, int var6, int var7) {
      if (!PrismNative.widgets()) {
         graphics.blitSprite(renderPipeline, id, var4, var5, var6, var7);
      } else {
         PrismNative.track(graphics, var4, var5, var6, var7, false, true, 228);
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
   private void prism$part3(GuiGraphicsExtractor graphics, RenderPipeline renderPipeline, Identifier id, int var4, int var5, int var6, int var7) {
      if (!PrismNative.widgets()) {
         graphics.blitSprite(renderPipeline, id, var4, var5, var6, var7);
      } else {
         PrismNative.track(graphics, var4, var5, var6, var7, true, true, 228);
      }
   }
}
