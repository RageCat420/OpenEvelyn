package Evelyn.visual.mixin;

import Evelyn.visual.ui.screen.EscPages;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AdvancementsScreen.class)
abstract class EscAdvancementsMixin {
   @WrapWithCondition(
      method = "extractWindow",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIII)V"
      ),
      require = 1
   )
   private boolean evelyn$surface(
      GuiGraphicsExtractor graphics, RenderPipeline renderPipeline, Identifier id, int var4, int var5, float var6, float var7, int var8, int var9, int var10, int var11
   ) {
      return !EscPages.active();
   }

   @WrapWithCondition(
      method = "extractInside",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"),
      require = 1
   )
   private boolean evelyn$shade(GuiGraphicsExtractor graphics, int var2, int var3, int var4, int var5, int var6) {
      return !EscPages.active();
   }
}
