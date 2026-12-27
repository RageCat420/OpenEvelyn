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
         BlockHitResult blockHitResult = (BlockHitResult)BlockGetter.traverseBlocks(vec, vec2, level, (var3x, var4x) -> {
            BlockPos pos = var4x.immutable();
            BlockState state2 = pos2 != null && pos2.equals(pos) ? Blocks.OBSIDIAN.defaultBlockState() : var3x.getBlockState(pos);
            VoxelShape voxelShape = state2.getCollisionShape(var3x, pos);
            return voxelShape.isEmpty() ? null : voxelShape.clip(vec, vec2, pos);
         }, var0x -> null);
         return blockHitResult != null && blockHitResult.getType() != Type.MISS ? blockHitResult.getBlockPos().immutable() : null;
      } else {
         return null;
      }
   }

   public static float calculateNoResistance(Level level, LivingEntity target, AABB box, Vec3 vec, BlockPos pos, boolean var5) {
      return calculateInternal(level, target, box, vec, pos, var5, false, null, false, pos == null ? Set.of() : Set.of(pos), true);
   }

   public static float calculate(Level level, LivingEntity target, AABB box, Vec3 vec, BlockPos pos, boolean var5) {
      return calculate(level, target, box, vec, pos, var5, true);
   }

   public static float calculate(Level level, LivingEntity target, AABB box, Vec3 vec, BlockPos pos, boolean var5, boolean var6) {
      return calculate(level, target, box, vec, pos, var5, var6, null, false, pos == null ? Set.of() : Set.of(pos));
   }

   public static float calculate(Level level, LivingEntity target, AABB box, Vec3 vec, BlockPos pos, boolean var5, boolean var6, Set<BlockPos> set) {
      return calculate(level, target, box, vec, pos, var5, var6, set, false, pos == null ? Set.of() : Set.of(pos));
   }

   public static float calculate(
      Level level, LivingEntity target, AABB box, Vec3 vec, BlockPos pos, boolean var5, boolean var6, Set<BlockPos> set, boolean var8
   ) {
      return calculate(level, target, box, vec, pos, var5, var6, set, var8, pos == null ? Set.of() : Set.of(pos));
   }

   public static float calculate(
      Level level, LivingEntity target, AABB box, Vec3 vec, BlockPos pos, boolean var5, boolean var6, Set<BlockPos> set, boolean var8, Set<BlockPos> set2
   ) {
      return calculateInternal(level, target, box, vec, pos, var5, var6, set, var8, set2, false);
   }

   private static float calculateInternal(
      Level level,
      LivingEntity target,
      AABB box,
      Vec3 vec,
      BlockPos pos,
      boolean var5,
      boolean var6,
      Set<BlockPos> set,
      boolean var8,
      Set<BlockPos> set2,
      boolean var10
   ) {
      if (level != null && target != null && box != null && vec != null) {
         if (!(target instanceof Player targetPlayer && (targetPlayer.isCreative() || targetPlayer.isSpectator()))) {
            Vec3 vec2 = new Vec3(
               (box.minX + box.maxX) * 0.5,
               box.minY,
               (box.minZ + box.maxZ) * 0.5
            );
            double var13 = vec.distanceToSqr(vec2);
            if (var13 > 144.0) {
               return 0.0F;
            }

            double var15 = Math.sqrt(var13);
            float var17 = exposure(level, vec, box, pos, var5, set, var8, set2);
            if (var17 <= 0.0F) {
               return 0.0F;
            }

            double var18 = (1.0 - var15 / 12.0) * var17;
            double var20 = (var18 * var18 + var18)
                  * 0.5
                  * 7.0
                  * 12.0
               + 1.0;
            float var22 = var6 ? (int)var20 : (float)var20;
            return applyReductions(level.getDifficulty(), var22, target, var10);
         } else {
            return 0.0F;
         }
      } else {
         return 0.0F;
      }
   }

   public static float calculateEntity(Level level, Entity entity, Vec3 vec2, Set<BlockPos> set, boolean var4) {
      if (level != null && entity != null && vec2 != null) {
         if (level.getDifficulty() == Difficulty.PEACEFUL) {
            return 0.0F;
         }

         Vec3 vec = entity.position();
         double var6 = vec2.distanceToSqr(vec);
         if (var6 > 144.0) {
            return 0.0F;
         }

         double var8 = Math.sqrt(var6);
         float var10 = exposure(level, vec2, entity.getBoundingBox(), null, false, set, var4, Set.of());
         if (var10 <= 0.0F) {
            return 0.0F;
         }

         double var11 = (1.0 - var8 / 12.0) * var10;
         double var13 = (var11 * var11 + var11)
               * 0.5
               * 7.0
               * 12.0
            + 1.0;
         return Math.max(0.0F, (int)var13);
      } else {
         return 0.0F;
      }
   }

   public static float getExposure(Level level, Vec3 vec, AABB box) {
      return level != null && vec != null && box != null ? exposure(level, vec, box, null, false, null, false, Set.of()) : 0.0F;
   }

   private static float exposure(Level level, Vec3 vec, AABB box, BlockPos pos, boolean var4, Set<BlockPos> set, boolean var6, Set<BlockPos> set2) {
      double var8 = 1.0
         / ((box.maxX - box.minX) * 2.0 + 1.0);
      double var10 = 1.0
         / ((box.maxY - box.minY) * 2.0 + 1.0);
      double var12 = 1.0
         / ((box.maxZ - box.minZ) * 2.0 + 1.0);
      double var14 = (1.0 - Math.floor(1.0 / var8) * var8)
         / 2.0;
      double var16 = (1.0 - Math.floor(1.0 / var12) * var12)
         / 2.0;
      if (!(var8 < 0.0) && !(var10 < 0.0) && !(var12 < 0.0)) {
         int var18 = 0;
         int var19 = 0;

         for (double var20 = 0.0; var20 <= 1.0; var20 += var8) {
            for (double var22 = 0.0; var22 <= 1.0; var22 += var10) {
               for (double var24 = 0.0; var24 <= 1.0; var24 += var12) {
                  double var26 = Mth.lerp(var20, box.minX, box.maxX) + var14;
                  double var28 = Mth.lerp(var22, box.minY + 0.01, box.maxY);
                  double var30 = Mth.lerp(var24, box.minZ, box.maxZ) + var16;
                  Vec3 vec2 = new Vec3(var26, var28, var30);
                  if (raycastVisible(level, vec2, vec, pos, var4, set, var6, set2)) {
                     var18++;
                  }

                  var19++;
               }
            }
         }

         return var19 == 0 ? 0.0F : (float)var18 / var19;
      } else {
         return 0.0F;
      }
   }

   private static boolean raycastVisible(Level level, Vec3 vec, Vec3 vec2, BlockPos pos, boolean var4, Set<BlockPos> set, boolean var6, Set<BlockPos> set2) {
      BlockHitResult blockHitResult = (BlockHitResult)BlockGetter.traverseBlocks(
         vec,
         vec2,
         level,
         (var4x, var5x) -> {
            BlockPos var6x = var5x.immutable();
            BlockState var7x = set2 != null && set2.contains(var6x) || pos != null && pos.equals(var6x)
               ? Blocks.OBSIDIAN.defaultBlockState()
               : var4x.getBlockState(var6x);
            VoxelShape var8x = var7x.getCollisionShape(var4x, var6x);
            return var8x.isEmpty() ? null : var8x.clip(vec, vec2, var6x);
         },
         var0x -> null
      );
      if (blockHitResult != null && blockHitResult.getType() != Type.MISS) {
         BlockPos pos2 = blockHitResult.getBlockPos();
         if (set != null && set.contains(pos2)) {
            return true;
         }

         BlockState state2 = set2 != null && set2.contains(pos2) || pos != null && pos.equals(pos2)
            ? Blocks.OBSIDIAN.defaultBlockState()
            : level.getBlockState(pos2);
         return var6 && state2.getBlock().getExplosionResistance() < 35.0F
            ? true
            : var4 && state2.getBlock().getExplosionResistance() < 600.0F;
      } else {
         return true;
      }
   }

   private static float applyReductions(Difficulty difficulty, float var1, LivingEntity target, boolean var3) {
      if (difficulty == Difficulty.PEACEFUL) {
         return 0.0F;
      }

      if (target instanceof Player) {
         if (difficulty == Difficulty.EASY) {
            var1 = Math.min(var1 * 0.5F + 1.0F, var1);
         } else if (difficulty == Difficulty.HARD) {
            var1 *= 1.5F;
         }
      }

      float var4 = target.getArmorValue();
      float var5 = (float)target.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
      float var6 = 2.0F + var5 / 4.0F;
      float var7 = Mth.clamp(var4 - var1 / var6, var4 * 0.2F, 20.0F);
      var1 *= 1.0F - var7 / 25.0F;
      if (!var3) {
         MobEffectInstance effect = target.getEffect(MobEffects.RESISTANCE);
         if (effect != null) {
            int var9 = (effect.getAmplifier() + 1) * 5;
            var1 = Math.max(var1 * (25 - var9) / 25.0F, 0.0F);
            if (var1 <= 0.0F) {
               return 0.0F;
            }
         }
      }

      int var18 = 0;

      for (EquipmentSlot equipmentSlot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
         ItemStack stack = target.getItemBySlot(equipmentSlot);
         if (!stack.isEmpty()) {
            for (Entry entry : stack.getEnchantments().entrySet()) {
               if (((Holder)entry.getKey()).is(Enchantments.BLAST_PROTECTION)) {
                  var18 += entry.getIntValue() * 2;
               } else if (((Holder)entry.getKey()).is(Enchantments.PROTECTION)) {
                  var18 += entry.getIntValue();
               }
            }
         }
      }

      float var20 = Mth.clamp(var18, 0.0F, 20.0F);
      var1 *= 1.0F - var20 / 25.0F;
      return Math.max(var1, 0.0F);
   }
}
