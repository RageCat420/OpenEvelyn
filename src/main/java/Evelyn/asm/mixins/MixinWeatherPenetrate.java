package Evelyn.asm.mixins;

import Evelyn.client.mod.modules.impl.render.Ambience;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(WeatherEffectRenderer.class)
public abstract class MixinWeatherPenetrate {
   @Redirect(
      method = "extractRenderState",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getHeight(Lnet/minecraft/world/level/levelgen/Heightmap$Types;II)I")
   )
   private int redirectGetTopY(Level world, Types heightmap, int x, int z) {
      return Ambience.INSTANCE != null && Ambience.INSTANCE.shouldPenetrate() ? -64 : world.getHeight(heightmap, x, z);
   }
}
