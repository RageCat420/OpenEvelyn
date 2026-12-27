package Evelyn.client.mod.modules.impl.combat;

import Evelyn.client.FlowerClient;
import Evelyn.client.api.utils.combat.CombatUtil;
import Evelyn.client.api.utils.math.MathUtil;
import Evelyn.client.api.utils.player.EntityPackets;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.mod.modules.impl.client.AntiCheat;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class CrystalHit {
   static final double SERVER_REACH = 6.0;

   private CrystalHit() {
   }

   public static boolean send(Entity entity, boolean rotate) {
      Minecraft client = Minecraft.getInstance();
      if (entity != null && client.player != null && client.getConnection() != null) {
         Vec3 vec2 = client.player.getEyePosition();
         Vec3 vec = MathUtil.getClosestPointToBox(vec2, entity.getBoundingBox());
         if (vec2.distanceTo(vec) > 6.0) {
            return false;
         }

         CombatUtil.breakTimer.reset();
         if (rotate && AntiCheat.INSTANCE.attackRotate.getValue()) {
            FlowerClient.ROTATION.lookAt(vec);
         }

         client.getConnection().send(EntityPackets.attack(entity, client.player.isShiftKeyDown()));
         client.player.resetAttackStrengthTicker();
         EntityUtil.swingHand(InteractionHand.MAIN_HAND, AntiCheat.INSTANCE.attackSwing.getValue());
         return true;
      } else {
         return false;
      }
   }

   public static void attack(Entity entity, boolean rotate) {
      send(entity, rotate);
   }
}
