package Evelyn.client.api.utils.combat;

import Evelyn.client.FlowerClient;
import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.api.utils.math.MathUtil;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.EntityPackets;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.mod.modules.impl.client.AntiCheat;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class CombatUtil implements Wrapper {
   public static final Timer breakTimer = new Timer();
   public static boolean terrainIgnore = false;
   public static BlockPos modifyPos;
   public static BlockState modifyBlockState = Blocks.AIR.defaultBlockState();

   public static List<Player> getEnemies(double range) {
      List<Player> list = new ArrayList<>();

      for (AbstractClientPlayer player : FlowerClient.THREAD.getPlayers()) {
         if (isValid(player, range)) {
            list.add(player);
         }
      }

      list.sort(TargetPriority.comparator());
      return list;
   }

   public static boolean isHard(BlockPos pos) {
      Block block = getState(pos).getBlock();
      return block == Blocks.OBSIDIAN || block == Blocks.NETHERITE_BLOCK || block == Blocks.ENDER_CHEST || block == Blocks.BEDROCK || block == Blocks.ANVIL;
   }

   public static BlockState getState(BlockPos pos) {
      return mc.level.getBlockState(pos);
   }

   public static void attackCrystal(BlockPos pos, boolean rotate, boolean eatingPause) {
      attackCrystal(new AABB(pos), rotate, eatingPause);
   }

   public static void attackCrystal(AABB box, boolean rotate, boolean eatingPause) {
      for (EndCrystal entity : BlockUtil.getEndCrystals(box)) {
         attackWithDelay(entity, rotate, eatingPause);
      }
   }

   public static void attackCrystal(Entity crystal, boolean rotate, boolean usingPause) {
      if (breakTimer.passedMs((long)(AntiCheat.INSTANCE.attackDelay.getValue() * 1000.0))) {
         if (!usingPause || !mc.player.isUsingItem()) {
            if (crystal != null) {
               breakTimer.reset();
               if (rotate && AntiCheat.INSTANCE.attackRotate.getValue()) {
                  FlowerClient.ROTATION.lookAt(new Vec3(crystal.getX(), crystal.getY() + 0.25, crystal.getZ()));
               }

               mc.getConnection().send(EntityPackets.attack(crystal, mc.player.isShiftKeyDown()));
               mc.player.resetAttackStrengthTicker();
            }
         }
      }
   }

   public static void attackWithDelay(Entity entity, boolean rotate, boolean usingPause) {
      if (breakTimer.passed((long)(AntiCheat.INSTANCE.attackDelay.getValue() * 1000.0))
         && (!usingPause || !mc.player.isUsingItem())) {
         attack(entity, rotate);
      }
   }

   public static void attack(Entity entity, boolean rotate) {
      if (entity != null) {
         Vec3 attackVec = MathUtil.getClosestPointToBox(mc.player.getEyePosition(), entity.getBoundingBox());
         if (mc.player.getEyePosition().distanceTo(attackVec) > AntiCheat.INSTANCE.ieRange.getValue()) {
            return;
         }

         breakTimer.reset();
         if (rotate && AntiCheat.INSTANCE.attackRotate.getValue()) {
            FlowerClient.ROTATION.lookAt(attackVec);
         }

         mc.getConnection().send(EntityPackets.attack(entity, mc.player.isShiftKeyDown()));
         mc.player.resetAttackStrengthTicker();
         EntityUtil.swingHand(InteractionHand.MAIN_HAND, AntiCheat.INSTANCE.attackSwing.getValue());
         if (rotate && AntiCheat.INSTANCE.attackRotate.getValue()) {
            FlowerClient.ROTATION.snapBack();
         }
      }
   }

   public static boolean isntValid(Entity entity, double range) {
      return !isValid(entity, range);
   }

   public static boolean isValid(Entity entity, double range) {
      boolean invalid = entity == null
         || !entity.isAlive()
         || entity.equals(mc.player)
         || entity instanceof Player player && FlowerClient.FRIEND.isFriend(player)
         || mc.player.position().distanceTo(entity.position()) > range;
      return !invalid;
   }

   public static boolean isValid(Entity entity) {
      boolean invalid = entity == null
         || !entity.isAlive()
         || entity.equals(mc.player)
         || entity instanceof Player player && FlowerClient.FRIEND.isFriend(player);
      return !invalid;
   }

   public static Player getClosestEnemy(double distance) {
      Player closest = null;

      for (Player player : getEnemies(distance)) {
         if (closest == null) {
            closest = player;
         } else if (TargetPriority.compare(player, closest) < 0
            || TargetPriority.compare(player, closest) == 0 && mc.player.distanceToSqr(player.position()) < mc.player.distanceToSqr(closest)) {
            closest = player;
         }
      }

      return closest;
   }
}
