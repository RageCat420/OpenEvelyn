package Evelyn.client.api.utils.player;

import Evelyn.client.api.utils.math.EffectRefreshPolicy;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

public final class AutoPotRefreshTiming {
   private final BooleanSetting earlyRefresh;
   private final SliderSetting refreshSeconds;

   public AutoPotRefreshTiming(Module module) {
      this.earlyRefresh = module.add(new BooleanSetting("EarlyRefresh", false).setParent());
      this.refreshSeconds = module.add(
         new SliderSetting(
               "RefreshSeconds",
               3.0,
               0.0,
               30.0,
               0.1,
               () -> this.earlyRefresh.getValue() && this.earlyRefresh.isOpen()
            )
            .setSuffix("s")
      );
   }

   public static boolean hasEffectForRefresh(LocalPlayer player, Holder<MobEffect> effect, AutoPotRefreshTiming timing) {
      if (!player.hasEffect(effect)) {
         return false;
      }

      if (!timing.earlyRefresh.getValue()) {
         return true;
      }

      MobEffectInstance instance = player.getEffect(effect);
      return instance != null
         && !EffectRefreshPolicy.expiresSoon(true, instance.isInfiniteDuration(), instance.getDuration(), timing.refreshSeconds.getValue());
   }
}
