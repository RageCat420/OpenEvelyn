package Evelyn.asm.mixins;

import Evelyn.client.api.utils.render.EnvironmentRendering;
import Evelyn.client.mod.modules.impl.render.Ambience;
import Evelyn.client.mod.modules.impl.render.NoRender;
import Evelyn.client.mod.modules.impl.render.Xray;
import java.awt.Color;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
public class MixinBackgroundRenderer {
   @Redirect(
      method = "computeFogColor",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;hasEffect(Lnet/minecraft/core/Holder;)Z")
   )
   private boolean nightVisionHook(LivingEntity entity, Holder<MobEffect> effect) {
      return effect == MobEffects.NIGHT_VISION && Ambience.INSTANCE != null && Ambience.INSTANCE.isOn() && Ambience.INSTANCE.fullBright.getValue()
         || entity.hasEffect(effect);
   }

   @Inject(method = "setupFog", at = @At("RETURN"))
   private void applyFog(
      Camera camera, int renderDistance, DeltaTracker deltaTracker, float darkenWorldAmount, ClientLevel level, CallbackInfoReturnable<FogData> cir
   ) {
      Ambience ambience = Ambience.INSTANCE;
      Integer color = null;
      Float start = null;
      Float end = null;
      if (ambience != null && ambience.isOn()) {
         Color selected = ambience.fog.booleanValue
            ? ambience.fog.getValue()
            : (ambience.shouldApplyInsanityFog() ? ambience.insanityFogColor.getValue() : null);
         if (selected != null) {
            color = selected.getRGB();
         }

         if (ambience.fogDistance.getValue()) {
            start = ambience.fogStart.getValueFloat();
            end = ambience.fogEnd.getValueFloat();
         } else if (ambience.shouldApplyInsanityFog()) {
            start = ambience.insanityFogStart.getValueFloat();
            end = Math.max(start + 1.0F, ambience.insanityFogEnd.getValueFloat());
         }
      }

      boolean disabled = NoRender.INSTANCE != null && NoRender.INSTANCE.isOn() && NoRender.INSTANCE.fog.getValue() || Xray.INSTANCE != null && Xray.INSTANCE.isOn();
      EnvironmentRendering.applyFog((FogData)cir.getReturnValue(), color, start, end, disabled, renderDistance * 16.0F);
   }
}
