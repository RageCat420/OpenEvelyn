package Evelyn.visual.mixin;

import Evelyn.visual.ui.screen.EscPages;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(StatsScreen.class)
abstract class EscStatsMixin {
   @WrapWithCondition(
      method = "extractRenderState",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIII)V"
      ),
      require = 1
   )
   private boolean evelyn$surface(
      GuiGraphicsExtractor graphics, RenderPipeline renderPipeline, Identifier id, int x, int y, float u, float v, int width, int height, int textureWidth, int textureHeight
   ) {
      return !EscPages.active();
   }
}
