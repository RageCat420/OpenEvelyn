package Evelyn.client.mod.modules.impl.combat.crystal;

import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class AutoCrystalDamage {
   public static final float BLAST_PROOF_RESISTANCE = 600.0F;
   public static final float POWER = 6.0F;
   public static final double RADIUS = 12.0;

   private AutoCrystalDamage() {
   }

   public static BlockPos getFirstCollision(Level level, Vec3 vec, Vec3 vec2, BlockPos pos2) {
      if (level != null && vec != null && vec2 != null) {
         BlockHitResult blockHitResult = (BlockHitResult)BlockGetter.traverseBlocks(vec, vec2, level, (blockGetter, blockPos) -> {
            BlockPos pos = blockPos.immutable();
            BlockState state2 = pos2 != null && pos2.equals(pos) ? Blocks.OBSIDIAN.defaultBlockState() : blockGetter.getBlockState(pos);
            VoxelShape voxelShape = state2.getCollisionShape(blockGetter, pos);
            return voxelShape.isEmpty() ? null : voxelShape.clip(vec, vec2, pos);
         }, defaultGetter -> null);
         return blockHitResult != null && blockHitResult.getType() != Type.MISS ? blockHitResult.getBlockPos().immutable() : null;
      } else {
         return null;
      }
   }

   public static float calculateNoResistance(Level level, LivingEntity target, AABB box, Vec3 vec, BlockPos pos, boolean throughBlocks) {
      return calculateInternal(level, target, box, vec, pos, throughBlocks, false, null, false, pos == null ? Set.of() : Set.of(pos), true);
   }

   public static float calculate(Level level, LivingEntity target, AABB box, Vec3 vec, BlockPos pos, boolean throughBlocks) {
      return calculate(level, target, box, vec, pos, throughBlocks, true);
   }

   public static float calculate(Level level, LivingEntity target, AABB box, Vec3 vec, BlockPos pos, boolean throughBlocks, boolean integerDamage) {
      return calculate(level, target, box, vec, pos, throughBlocks, integerDamage, null, false, pos == null ? Set.of() : Set.of(pos));
   }

   public static float calculate(Level level, LivingEntity target, AABB box, Vec3 vec, BlockPos pos, boolean throughBlocks, boolean integerDamage, Set<BlockPos> set) {
      return calculate(level, target, box, vec, pos, throughBlocks, integerDamage, set, false, pos == null ? Set.of() : Set.of(pos));
   }

   public static float calculate(
      Level level, LivingEntity target, AABB box, Vec3 vec, BlockPos pos, boolean throughBlocks, boolean integerDamage, Set<BlockPos> set, boolean ignoreTerrain
   ) {
      return calculate(level, target, box, vec, pos, throughBlocks, integerDamage, set, ignoreTerrain, pos == null ? Set.of() : Set.of(pos));
   }

   public static float calculate(
      Level level, LivingEntity target, AABB box, Vec3 vec, BlockPos pos, boolean throughBlocks, boolean integerDamage, Set<BlockPos> set, boolean ignoreTerrain, Set<BlockPos> set2
   ) {
      return calculateInternal(level, target, box, vec, pos, throughBlocks, integerDamage, set, ignoreTerrain, set2, false);
   }

   private static float calculateInternal(
      Level level,
      LivingEntity target,
      AABB box,
      Vec3 vec,
      BlockPos pos,
      boolean throughBlocks,
      boolean integerDamage,
      Set<BlockPos> set,
      boolean ignoreTerrain,
      Set<BlockPos> set2,
      boolean noResistance
   ) {
      if (level != null && target != null && box != null && vec != null) {
         if (!(target instanceof Player targetPlayer && (targetPlayer.isCreative() || targetPlayer.isSpectator()))) {
            Vec3 vec2 = new Vec3(
               (box.minX + box.maxX) * 0.5,
               box.minY,
               (box.minZ + box.maxZ) * 0.5
            );
            double distanceSqr = vec.distanceToSqr(vec2);
            if (distanceSqr > 144.0) {
               return 0.0F;
            }

            double distance = Math.sqrt(distanceSqr);
            float exposure2 = exposure(level, vec, box, pos, throughBlocks, set, ignoreTerrain, set2);
            if (exposure2 <= 0.0F) {
               return 0.0F;
            }

            double effectiveExposure = (1.0 - distance / 12.0) * exposure2;
            double rawDamage = (effectiveExposure * effectiveExposure + effectiveExposure)
                  * 0.5
                  * 7.0
                  * 12.0
               + 1.0;
            float damage = integerDamage ? (int)rawDamage : (float)rawDamage;
            return applyReductions(level.getDifficulty(), damage, target, noResistance);
         } else {
            return 0.0F;
         }
      } else {
         return 0.0F;
      }
   }

   public static float calculateEntity(Level level, Entity entity, Vec3 vec2, Set<BlockPos> set, boolean ignoreTerrain) {
      if (level != null && entity != null && vec2 != null) {
         if (level.getDifficulty() == Difficulty.PEACEFUL) {
            return 0.0F;
         }

         Vec3 vec = entity.position();
         double distanceSqr = vec2.distanceToSqr(vec);
         if (distanceSqr > 144.0) {
            return 0.0F;
         }

         double distance = Math.sqrt(distanceSqr);
         float exposure2 = exposure(level, vec2, entity.getBoundingBox(), null, false, set, ignoreTerrain, Set.of());
         if (exposure2 <= 0.0F) {
            return 0.0F;
         }

         double effectiveExposure = (1.0 - distance / 12.0) * exposure2;
         double rawDamage = (effectiveExposure * effectiveExposure + effectiveExposure)
               * 0.5
               * 7.0
               * 12.0
            + 1.0;
         return Math.max(0.0F, (int)rawDamage);
      } else {
         return 0.0F;
      }
   }

   public static float getExposure(Level level, Vec3 vec, AABB box) {
      return level != null && vec != null && box != null ? exposure(level, vec, box, null, false, null, false, Set.of()) : 0.0F;
   }

   private static float exposure(Level level, Vec3 vec, AABB box, BlockPos pos, boolean throughBlocks, Set<BlockPos> set, boolean ignoreTerrain, Set<BlockPos> set2) {
      double width = 1.0
         / ((box.maxX - box.minX) * 2.0 + 1.0);
      double height = 1.0
         / ((box.maxY - box.minY) * 2.0 + 1.0);
      double depth = 1.0
         / ((box.maxZ - box.minZ) * 2.0 + 1.0);
      double xOffset = (1.0 - Math.floor(1.0 / width) * width)
         / 2.0;
      double zOffset = (1.0 - Math.floor(1.0 / depth) * depth)
         / 2.0;
      if (!(width < 0.0) && !(height < 0.0) && !(depth < 0.0)) {
         int visibleSamples = 0;
         int totalSamples = 0;

         for (double progress = 0.0; progress <= 1.0; progress += width) {
            for (double progress2 = 0.0; progress2 <= 1.0; progress2 += height) {
               for (double progress3 = 0.0; progress3 <= 1.0; progress3 += depth) {
                  double sampleX = Mth.lerp(progress, box.minX, box.maxX) + xOffset;
                  double sampleY = Mth.lerp(progress2, box.minY + 0.01, box.maxY);
                  double sampleZ = Mth.lerp(progress3, box.minZ, box.maxZ) + zOffset;
                  Vec3 vec2 = new Vec3(sampleX, sampleY, sampleZ);
                  if (raycastVisible(level, vec2, vec, pos, throughBlocks, set, ignoreTerrain, set2)) {
                     visibleSamples++;
                  }

                  totalSamples++;
               }
            }
         }

         return totalSamples == 0 ? 0.0F : (float)visibleSamples / totalSamples;
      } else {
         return 0.0F;
      }
   }

   private static boolean raycastVisible(Level level, Vec3 vec, Vec3 vec2, BlockPos pos, boolean throughBlocks, Set<BlockPos> set, boolean ignoreTerrain, Set<BlockPos> set2) {
      BlockHitResult blockHitResult = (BlockHitResult)BlockGetter.traverseBlocks(
         vec,
         vec2,
         level,
         (blockGetter, rawPos) -> {
            BlockPos blockPos = rawPos.immutable();
            BlockState blockState = set2 != null && set2.contains(blockPos) || pos != null && pos.equals(blockPos)
               ? Blocks.OBSIDIAN.defaultBlockState()
               : blockGetter.getBlockState(blockPos);
            VoxelShape collisionShape = blockState.getCollisionShape(blockGetter, blockPos);
            return collisionShape.isEmpty() ? null : collisionShape.clip(vec, vec2, blockPos);
         },
         defaultGetter -> null
      );
      if (blockHitResult != null && blockHitResult.getType() != Type.MISS) {
         BlockPos pos2 = blockHitResult.getBlockPos();
         if (set != null && set.contains(pos2)) {
            return true;
         }

         BlockState state2 = set2 != null && set2.contains(pos2) || pos != null && pos.equals(pos2)
            ? Blocks.OBSIDIAN.defaultBlockState()
            : level.getBlockState(pos2);
         return ignoreTerrain && state2.getBlock().getExplosionResistance() < 35.0F
            ? true
            : throughBlocks && state2.getBlock().getExplosionResistance() < 600.0F;
      } else {
         return true;
      }
   }

   private static float applyReductions(Difficulty difficulty, float damage, LivingEntity target, boolean noResistance) {
      if (difficulty == Difficulty.PEACEFUL) {
         return 0.0F;
      }

      if (target instanceof Player) {
         if (difficulty == Difficulty.EASY) {
            damage = Math.min(damage * 0.5F + 1.0F, damage);
         } else if (difficulty == Difficulty.HARD) {
            damage *= 1.5F;
         }
      }

      float armorValue = target.getArmorValue();
      float toughness = (float)target.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
      float armorDivisor = 2.0F + toughness / 4.0F;
      float effectiveArmor = Mth.clamp(armorValue - damage / armorDivisor, armorValue * 0.2F, 20.0F);
      damage *= 1.0F - effectiveArmor / 25.0F;
      if (!noResistance) {
         MobEffectInstance effect = target.getEffect(MobEffects.RESISTANCE);
         if (effect != null) {
            int resistancePercent = (effect.getAmplifier() + 1) * 5;
            damage = Math.max(damage * (25 - resistancePercent) / 25.0F, 0.0F);
            if (damage <= 0.0F) {
               return 0.0F;
            }
         }
      }

      int protectionPoints = 0;

      for (EquipmentSlot equipmentSlot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
         ItemStack stack = target.getItemBySlot(equipmentSlot);
         if (!stack.isEmpty()) {
            for (Entry entry : stack.getEnchantments().entrySet()) {
               if (((Holder)entry.getKey()).is(Enchantments.BLAST_PROTECTION)) {
                  protectionPoints += entry.getIntValue() * 2;
               } else if (((Holder)entry.getKey()).is(Enchantments.PROTECTION)) {
                  protectionPoints += entry.getIntValue();
               }
            }
         }
      }

      float clampedProtection = Mth.clamp(protectionPoints, 0.0F, 20.0F);
      damage *= 1.0F - clampedProtection / 25.0F;
      return Math.max(damage, 0.0F);
   }
}
