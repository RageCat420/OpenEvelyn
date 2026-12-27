package Evelyn.visual.mixin;

import Evelyn.visual.ui.prism.PrismNative;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(AbstractButton.class)
abstract class PrismButtonFaceMixin {
   @Redirect(
      method = "extractDefaultSprite",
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
         AbstractButton abstractButton = (AbstractButton)(Object)this;
         PrismNative.panel(graphics, var4, var5, var6, var7, abstractButton.active ? var8 >>> 24 : (var8 >>> 24) * 2 / 3, abstractButton.isHoveredOrFocused());
      }
   }
}
