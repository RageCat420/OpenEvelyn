package Evelyn.visual.mixin;

import Evelyn.visual.ui.screen.EscPages;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractSelectionList.class)
abstract class EscListPassMixin {
   @WrapWithCondition(
      method = "extractWidgetRenderState",
      at = {
            @At(
               value = "INVOKE",
               target = "Lnet/minecraft/client/gui/components/AbstractSelectionList;extractListBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"
            ),
            @At(
               value = "INVOKE",
               target = "Lnet/minecraft/client/gui/components/AbstractSelectionList;extractListSeparators(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"
            )
      },
      require = 2
   )
   private boolean evelyn$listSurface(AbstractSelectionList<?> abstractSelectionList, GuiGraphicsExtractor graphics) {
      return !EscPages.active();
   }
}
