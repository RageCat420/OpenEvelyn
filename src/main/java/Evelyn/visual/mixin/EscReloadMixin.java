package Evelyn.visual.mixin;

import Evelyn.visual.ui.screen.EscPages;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LoadingOverlay.class)
abstract class EscReloadMixin {
   @WrapWithCondition(
      method = "extractRenderState",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"),
      require = 2
   )
   private boolean evelyn$wash(GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2, int color) {
      return !EscPages.reload();
   }

   @WrapWithCondition(
      method = "extractRenderState",
      at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/state/gui/GuiRenderState;clearColorOverride:I", opcode = 181),
      require = 1
   )
   private boolean evelyn$clear(GuiRenderState guiRenderState, int clearColor) {
      return !EscPages.reload();
   }

   @WrapWithCondition(
      method = "extractRenderState",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIIIII)V"
      ),
      require = 2
   )
   private boolean evelyn$logo(
      GuiGraphicsExtractor graphics,
      RenderPipeline renderPipeline,
      Identifier id,
      int x,
      int y,
      float u,
      float v,
      int width,
      int height,
      int regionWidth,
      int regionHeight,
      int textureWidth,
      int textureHeight,
      int color
   ) {
      return !EscPages.reload();
   }
}
