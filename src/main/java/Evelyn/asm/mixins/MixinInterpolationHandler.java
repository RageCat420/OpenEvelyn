package Evelyn.asm.mixins;

import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.LerpToEvent;
import Evelyn.client.mod.modules.impl.combat.crystal.prediction.RemotePredictionTracker;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InterpolationHandler.class)
public abstract class MixinInterpolationHandler {
   @Shadow
   @Final
   private Entity entity;
   @Unique
   private long flower$lastLerp;

   @Shadow
   public abstract Vec3 position();

   @Inject(method = "interpolateTo", at = @At("HEAD"))
   private void flower$capturePrediction(Vec3 target, float yaw, float pitch, CallbackInfo ci) {
      if (this.entity instanceof RemotePlayer remote) {
         RemotePredictionTracker.capture(remote, this.position(), target);
      }
   }

   @Inject(method = "cancel", at = @At("TAIL"))
   private void flower$resetPrediction(CallbackInfo ci) {
      if (this.entity instanceof RemotePlayer remote) {
         RemotePredictionTracker.reset(remote, this.entity.position());
      }
   }

   @Inject(method = "interpolateTo", at = @At("HEAD"))
   private void flower$serverPosition(Vec3 position, float yaw, float pitch, CallbackInfo info) {
      if (this.entity instanceof LivingEntity living) {
         FlowerClient.EVENT_BUS.post(LerpToEvent.get(living, position.x, position.y, position.z, yaw, pitch, this.flower$lastLerp));
         this.flower$lastLerp = System.currentTimeMillis();
      }
   }
}
