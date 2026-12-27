package Evelyn.asm.mixins;

import Evelyn.client.mod.modules.impl.render.NoRender;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.ToastManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ToastManager.class)
public class MixinToastManager {
   @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
   private void hookDraw(GuiGraphicsExtractor context, CallbackInfo ci) {
      if (NoRender.INSTANCE != null && NoRender.INSTANCE.guiToast.getValue()) {
         ci.cancel();
      }
   }
}
