package Evelyn.asm.mixins;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SingleQuadParticle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(SingleQuadParticle.class)
public abstract class MixinParticle extends Particle {
   protected MixinParticle(ClientLevel level, double x, double y, double z) {
      super(level, x, y, z);
   }

   @Shadow
   public abstract void setColor(float red, float green, float blue);

   @Shadow
   protected abstract void setAlpha(float alpha);
}
