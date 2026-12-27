package Evelyn.visual.mixin;

import Evelyn.visual.ui.prism.PrismNative;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(EditBox.class)
abstract class PrismEditBoxMixin {
   @Redirect(
      method = "extractWidgetRenderState",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"
      ),
      require = 1,
      allow = 1
   )
   private void prism$field(GuiGraphicsExtractor graphics, RenderPipeline renderPipeline, Identifier id, int var4, int var5, int var6, int var7) {
      if (!PrismNative.widgets()) {
         graphics.blitSprite(renderPipeline, id, var4, var5, var6, var7);
      } else {
         EditBox editBox = (EditBox)(Object)this;
         PrismNative.panel(graphics, var4, var5, var6, var7, editBox.active ? 255 : 150, editBox.isFocused() || editBox.isHoveredOrFocused());
      }
   }
}
