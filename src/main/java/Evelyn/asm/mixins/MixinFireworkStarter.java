package Evelyn.asm.mixins;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.particle.FireworkParticles.SparkParticle;
import net.minecraft.client.particle.FireworkParticles.Starter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Starter.class)
public abstract class MixinFireworkStarter {
   @Inject(
      method = "createParticle(DDDDDDLit/unimi/dsi/fastutil/ints/IntList;Lit/unimi/dsi/fastutil/ints/IntList;ZZ)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/FireworkParticles$SparkParticle;setTrail(Z)V"),
      cancellable = true
   )
   private void flower$skipRejectedSpark(CallbackInfo ci, @Local SparkParticle spark) {
      if (spark == null) {
         ci.cancel();
      }
   }
}
