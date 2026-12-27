package Evelyn.asm.mixins;

import Evelyn.client.mod.modules.impl.render.CameraModule;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class MixinMotionBlur {
   @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;doEntityOutline()V", shift = Shift.AFTER))
   private void onRender(DeltaTracker tickCounter, boolean tick, CallbackInfo ci) {
      if (CameraModule.INSTANCE != null && CameraModule.INSTANCE.isMotionBlurOn()) {
         CameraModule.INSTANCE.renderMotionBlur(tickCounter.getGameTimeDeltaPartialTick(true));
      }
   }
}
