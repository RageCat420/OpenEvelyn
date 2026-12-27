package Evelyn.asm.mixins;

import Evelyn.client.mod.modules.impl.render.Ambience;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.level.block.state.BlockBehaviour.BlockStateBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockStateBase.class)
public class MixinAbstractBlockState {
   @ModifyReturnValue(method = "getLightEmission", at = @At("RETURN"))
   private int getLuminanceHook(int original) {
      Ambience module = Ambience.INSTANCE;
      return module != null && module.isOn() && module.customLuminance.getValue() ? module.luminance.getValueInt() : original;
   }
}
