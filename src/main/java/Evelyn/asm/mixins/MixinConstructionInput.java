package Evelyn.asm.mixins;

import Evelyn.client.features.construction.ConstructionRuntime;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class MixinConstructionInput {
   @Inject(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/ClientInput;tick()V"), require = 1)
   private void evelyn$constructionBeforeInput(CallbackInfo callbackInfo) {
      ConstructionRuntime.beforeInput();
   }

   @Inject(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/ClientInput;tick()V", shift = Shift.AFTER), require = 1)
   private void evelyn$constructionInput(CallbackInfo callbackInfo) {
      ConstructionRuntime.applyInput();
   }
}
