package Evelyn.visual.util.player;

import Evelyn.visual.ui.hud.TargetHud;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class HealthDetectionUtils {
   private HealthDetectionUtils() {
   }

   public static float getHealth(LivingEntity target) {
      if (target == null) {
         return 0.0F;
      }

      if (TargetHud.INSTANCE.healthDetection.is(TargetHud.HealthDetection.Hoplite) && target instanceof Player targetPlayer) {
         Float float2 = TabHealthUtils.getTabHealth(targetPlayer);
         if (float2 != null) {
            return float2;
         }
      }

      return getEntityHealth(target);
   }

   public static float getEntityHealth(LivingEntity target) {
      return target == null ? 0.0F : target.getHealth() + target.getAbsorptionAmount();
   }
}
