package Evelyn.asm.mixins;

import Evelyn.client.mod.modules.impl.render.Ambience;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biome.Precipitation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Biome.class)
public abstract class MixinWeatherForcePrecipitation {
   @Inject(method = "hasPrecipitation", at = @At("HEAD"), cancellable = true)
   private void forceHasPrecipitation(CallbackInfoReturnable<Boolean> cir) {
      if (Ambience.INSTANCE != null) {
         if (Ambience.INSTANCE.isEnabled()) {
            if (Ambience.INSTANCE.customWeather.getValue()) {
               if (Ambience.INSTANCE.weatherType.getValue() != Ambience.WeatherType.CLEAR) {
                  cir.setReturnValue(true);
               }
            }
         }
      }
   }

   @Inject(method = "getPrecipitationAt", at = @At("HEAD"), cancellable = true)
   private void forcePrecipitationType(BlockPos pos, int seaLevel, CallbackInfoReturnable<Precipitation> cir) {
      if (Ambience.INSTANCE != null) {
         if (Ambience.INSTANCE.isEnabled()) {
            if (Ambience.INSTANCE.customWeather.getValue()) {
               Ambience.WeatherType type = Ambience.INSTANCE.getWeatherType();
               if (type == Ambience.WeatherType.CLEAR) {
                  cir.setReturnValue(Precipitation.NONE);
               } else if (type == Ambience.WeatherType.RAIN) {
                  cir.setReturnValue(Precipitation.RAIN);
               } else if (type == Ambience.WeatherType.SNOW) {
                  cir.setReturnValue(Precipitation.SNOW);
               } else if (type == Ambience.WeatherType.STORM) {
                  cir.setReturnValue(Precipitation.RAIN);
               }
            }
         }
      }
   }
}
