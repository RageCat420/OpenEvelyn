package Evelyn.asm.mixins;

import Evelyn.client.mod.modules.impl.render.Ambience;
import Evelyn.client.mod.modules.impl.render.skybox.Skybox;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeProbe;
import net.minecraft.world.attribute.EnvironmentAttributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnvironmentAttributeProbe.class)
public class MixinEnvironmentAttributeProbe {
   @Inject(method = "getValue", at = @At("RETURN"), cancellable = true)
   private <Value> void overrideColor(EnvironmentAttribute<Value> attribute, float partialTicks, CallbackInfoReturnable<Value> cir) {
      Ambience module = Ambience.INSTANCE;
      if (module != null && module.isOn()) {
         Integer color = null;
         if ((attribute == EnvironmentAttributes.FOG_COLOR || attribute == EnvironmentAttributes.SUNRISE_SUNSET_COLOR) && module.dimensionColor.booleanValue) {
            color = module.dimensionColor.getValue().getRGB();
         } else if (attribute != EnvironmentAttributes.SKY_COLOR || !module.sky.booleanValue || Skybox.INSTANCE != null && Skybox.INSTANCE.isOn()) {
            if (attribute == EnvironmentAttributes.CLOUD_COLOR && module.cloud.booleanValue) {
               color = module.cloud.getValue().getRGB();
            }
         } else {
            color = module.sky.getValue().getRGB();
         }

         if (color != null) {
            cir.setReturnValue((Value)(Object)color);
         }
      }
   }
}
