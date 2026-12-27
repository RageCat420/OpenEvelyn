package Evelyn.visual.mixin;

import Evelyn.visual.ui.screen.EscPages;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.social.SocialInteractionsScreen;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SocialInteractionsScreen.class)
abstract class EscSocialMixin {
   @WrapWithCondition(
      method = "extractBackground",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V",
         ordinal = 0
      ),
      require = 1
   )
   private boolean evelyn$socialSheet(GuiGraphicsExtractor graphics, RenderPipeline renderPipeline, Identifier id, int var4, int var5, int var6, int var7) {
      return !EscPages.active();
   }
}
