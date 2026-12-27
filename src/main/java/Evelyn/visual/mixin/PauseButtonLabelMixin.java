package Evelyn.visual.mixin;

import Evelyn.visual.ui.screen.PauseControls;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Button.Plain;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Plain.class)
abstract class PauseButtonLabelMixin {
   @Inject(
      method = "extractContents",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/components/Button$Plain;extractDefaultSprite(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
         shift = Shift.AFTER
      ),
      cancellable = true,
      require = 1
   )
   private void evelyn$pauseLabel(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo callbackInfo) {
      Button button = (Button)(Object)this;
      if (PauseControls.active(button)) {
         PauseControls.draw(graphics, button, mouseX, mouseY);
         callbackInfo.cancel();
      }
   }
}
