package Evelyn.asm.mixins;

import Evelyn.client.mod.modules.impl.render.NoRender;
import net.minecraft.client.renderer.fog.environment.MobEffectFogEnvironment;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MobEffectFogEnvironment.class)
public abstract class MixinMobEffectFogEnvironment {
   @Shadow
   public abstract Holder<MobEffect> getMobEffect();

   @Inject(method = "isApplicable", at = @At("HEAD"), cancellable = true)
   private void removeEffectFog(FogType type, Entity entity, CallbackInfoReturnable<Boolean> cir) {
      NoRender module = NoRender.INSTANCE;
      if (module != null && module.isOn() && (module.blindness.getValue() || module.darkness.getValue() && this.getMobEffect() == MobEffects.DARKNESS)) {
         cir.setReturnValue(false);
      }
   }
}
