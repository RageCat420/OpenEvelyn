package Evelyn.asm.mixins.iris;

import Evelyn.client.api.utils.render.WorldLightmap;
import Evelyn.client.mod.modules.impl.render.Chams;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.pathways.HandRenderer", remap = false)
public abstract class IrisHandRendererMixin {
   @ModifyReturnValue(method = "isHandTranslucent", at = @At("RETURN"), remap = false)
   private boolean flower$handOpacity(boolean original) {
      Chams chams = Chams.INSTANCE;
      int tint = chams != null && chams.isOn() && chams.hand.booleanValue ? chams.hand.getValue().getRGB() : -1;
      return original || WorldLightmap.modelTint(tint) >>> 24 < 255;
   }
}
