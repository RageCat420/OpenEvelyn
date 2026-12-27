package Evelyn.asm.mixins;

import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ParticleEvent;
import java.util.Queue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ParticleEngine.class)
public class MixinParticleManager {
   @Shadow
   @Final
   private Queue<Particle> particlesToAdd;
   @Unique
   private static final int FLOWER_MAX_PENDING_PARTICLES = 4096;
   @Unique
   private int flower$allocationTick = Integer.MIN_VALUE;
   @Unique
   private int flower$particlesCreated;

   @Inject(method = "createParticle", at = @At("HEAD"), cancellable = true)
   private void flower$limitParticleCreation(
      ParticleOptions options, double x, double y, double z, double vx, double vy, double vz, CallbackInfoReturnable<Particle> ci
   ) {
      Minecraft client = Minecraft.getInstance();
      if (!client.isSameThread()) {
         ci.setReturnValue(null);
      } else {
         int tick = client.gui.getGuiTicks();
         if (this.flower$allocationTick != tick) {
            this.flower$allocationTick = tick;
            this.flower$particlesCreated = 0;
         }

         if (this.particlesToAdd.size() < 4096
            && this.flower$particlesCreated < 4096
            && Double.isFinite(x)
            && Double.isFinite(y)
            && Double.isFinite(z)
            && Double.isFinite(vx)
            && Double.isFinite(vy)
            && Double.isFinite(vz)) {
            this.flower$particlesCreated++;
         } else {
            ci.setReturnValue(null);
         }
      }
   }

   @Inject(method = "clearParticles", at = @At("HEAD"))
   private void flower$clearParticleBudget(CallbackInfo ci) {
      this.flower$allocationTick = Integer.MIN_VALUE;
      this.flower$particlesCreated = 0;
   }

   @Inject(at = @At("HEAD"), method = "add(Lnet/minecraft/client/particle/Particle;)V", cancellable = true)
   public void onAddParticle(Particle particle, CallbackInfo ci) {
      if (this.particlesToAdd.size() >= 4096) {
         ci.cancel();
      } else {
         ParticleEvent event = ParticleEvent.get(particle);
         FlowerClient.EVENT_BUS.post(event);
         if (event.isCancelled()) {
            ci.cancel();
         }
      }
   }
}
