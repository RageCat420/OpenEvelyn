package Evelyn.asm.mixins;

import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.MarsagliaPolarGaussian;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(LegacyRandomSource.class)
public class MixinLegacyRandomThreadCheck {
   @Shadow
   @Final
   private AtomicLong seed;
   @Shadow
   @Final
   private MarsagliaPolarGaussian gaussianSource;

   @Overwrite(remap = false)
   public void setSeed(long seed) {
      this.seed.set((seed ^ 25214903917L) & 281474976710655L);
      this.gaussianSource.reset();
   }

   @Overwrite(remap = false)
   public int next(int bits) {
      long oldSeed;
      long nextSeed;
      do {
         oldSeed = this.seed.get();
         nextSeed = oldSeed * 25214903917L + 11L & 281474976710655L;
      } while (!this.seed.compareAndSet(oldSeed, nextSeed));

      return (int)(nextSeed >> 48 - bits);
   }
}
