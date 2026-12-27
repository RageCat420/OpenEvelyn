package Evelyn.visual.mixin;

import Evelyn.visual.ui.screen.PauseControls;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PauseScreen.class)
abstract class PauseLayoutMixin extends Screen {
   protected PauseLayoutMixin(Component component) {
      super(component);
   }

   @Inject(method = "init", at = @At("TAIL"), require = 1)
   private void evelyn$pauseLayout(CallbackInfo callbackInfo) {
      PauseScreen pauseScreen = (PauseScreen)(Object)this;
      if (this.minecraft.level != null && pauseScreen.showsPauseMenu()) {
         Button button = PauseControls.attach(pauseScreen);
         if (button != null) {
            this.addRenderableWidget(button);
         }
      }
   }

   public void removed() {
      PauseControls.detach((PauseScreen)(Object)this);
      super.removed();
   }
}
