package Evelyn.asm.mixins;

import Evelyn.client.api.utils.render.EnvironmentRendering;
import Evelyn.client.mod.modules.impl.render.Ambience;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.ClientClockManager;
import net.minecraft.core.Holder;
import net.minecraft.world.clock.WorldClock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClientClockManager.class)
public class MixinClientClockManager {
   @ModifyReturnValue(method = "getTotalTicks", at = @At("RETURN"))
   private long displayCustomTime(long original, Holder<WorldClock> clock) {
      Ambience module = Ambience.INSTANCE;
      return module != null && module.isOn() && module.customTime.getValue()
         ? EnvironmentRendering.displayedTime(clock, original, true, (long)module.time.getValue())
         : original;
   }
}
