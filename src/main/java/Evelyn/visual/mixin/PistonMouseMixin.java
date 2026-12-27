package Evelyn.visual.mixin;

import Evelyn.client.mod.modules.impl.combat.piston.PistonLook;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Entity.class, remap = false)
abstract class PistonMouseMixin {
   @Inject(method = "turn", at = @At("HEAD"), cancellable = true, remap = false)
   private void evelyn$pistonMouse(double yawDelta, double pitchDelta, CallbackInfo callbackInfo) {
      if (PistonLook.mouseTurn((Entity)(Object)this, yawDelta, pitchDelta)) {
         callbackInfo.cancel();
      }
   }
}
