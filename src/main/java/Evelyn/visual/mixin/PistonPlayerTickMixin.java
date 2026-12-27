package Evelyn.visual.mixin;

import Evelyn.client.mod.modules.impl.combat.piston.PistonLook;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = LocalPlayer.class, remap = false)
abstract class PistonPlayerTickMixin {
   @Inject(method = "getViewYRot", at = @At("HEAD"), cancellable = true, remap = false)
   private void evelyn$pistonYaw(float partialTick, CallbackInfoReturnable<Float> callbackInfoReturnable) {
      if (PistonLook.hasPlayerView((LocalPlayer)(Object)this)) {
         callbackInfoReturnable.setReturnValue(PistonLook.viewYaw());
      }
   }

   @Inject(method = "getViewXRot", at = @At("HEAD"), cancellable = true, remap = false)
   private void evelyn$pistonPitch(float partialTick, CallbackInfoReturnable<Float> callbackInfoReturnable) {
      if (PistonLook.hasPlayerView((LocalPlayer)(Object)this)) {
         callbackInfoReturnable.setReturnValue(PistonLook.viewPitch());
      }
   }

   @Inject(method = "tick", at = @At("RETURN"), remap = false)
   private void evelyn$pistonTick(CallbackInfo callbackInfo) {
      PistonLook.playerUpdated((LocalPlayer)(Object)this);
   }
}
