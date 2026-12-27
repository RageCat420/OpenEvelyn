package Evelyn.client.mod.modules.impl.combat;

import Evelyn.client.mod.modules.impl.combat.crystal.AutoCrystalDamage;
import Evelyn.client.mod.modules.impl.combat.crystal.CrystalPrediction;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class CrystalTuning {
   private static final float SKIP = 1000000.0F;
   private static final double COLLIDE_BONUS = 1.0;
   private static final CrystalPrediction.Settings MOTION = new CrystalPrediction.Settings(true, 1.0, 1.0, 1.0);
   public static SliderSetting placeWallRange;
   public static SliderSetting breakWallRange;
   public static SliderSetting feetPriority;
   public static BooleanSetting collide;
   private static int cachedPlayer = Integer.MIN_VALUE;
   private static long cachedAt;
   private static final AABB[] cachedBoxes = new AABB[2];

   private CrystalTuning() {
   }

   public static void install(CrystalBot crystalBot) {
      breakWallRange = crystalBot.add(new SliderSetting("BreakWallRange", 6.0, 1.0, 6.0, 0.1, new CrystalExtras.Visible(crystalBot.page, CrystalBot.Page.BREAK, null)));
      placeWallRange = crystalBot.add(new SliderSetting("PlaceWallRange", 6.0, 1.0, 6.0, 0.1, new CrystalExtras.Visible(crystalBot.page, CrystalBot.Page.PLACE, null)));
      feetPriority = crystalBot.add(new SliderSetting("FeetPriority", 1.0, 0.0, 6.0, 0.1, new CrystalExtras.Visible(crystalBot.page, CrystalBot.Page.PLACE, null)));
      collide = crystalBot.add(new BooleanSetting("Collide", false, new CrystalExtras.Visible(crystalBot.page, CrystalBot.Page.FACEPLACE, crystalBot.facePlace)));
   }

   static boolean blocked(double distanceSqr, SliderSetting sliderSetting) {
      return sliderSetting != null && sliderSetting.getValue() < 6.0 && distanceSqr > sliderSetting.getValue() * sliderSetting.getValue();
   }

   private static boolean crystalHidden(Vec3 vec) {
      Minecraft client = Minecraft.getInstance();
      if (client.player != null && client.level != null && vec != null && blocked(client.player.distanceToSqr(vec), breakWallRange)) {
         Vec3 vec2 = client.player.getEyePosition();

         for (double yOffset : new double[]{1.0, 1.9, 0.1}) {
            if (AutoCrystalDamage.getFirstCollision(client.level, vec2, vec.add(0.0, yOffset, 0.0), null) == null) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private static boolean baseHidden(BlockPos pos) {
      Minecraft client = Minecraft.getInstance();
      if (client.player != null && client.level != null) {
         Vec3 vec = client.player.getEyePosition();
         Vec3 vec2 = Vec3.atCenterOf(pos);
         if (!blocked(vec.distanceToSqr(vec2), placeWallRange)) {
            return false;
         }

         for (Direction direction : Direction.values()) {
            Vec3 vec3 = new Vec3(direction.getStepX(), direction.getStepY(), direction.getStepZ());
            if (!(vec.subtract(vec2).dot(vec3) <= 0.5)) {
               BlockPos pos2 = AutoCrystalDamage.getFirstCollision(client.level, vec, vec2.add(vec3.scale(0.49)), null);
               if (pos2 == null || pos2.equals(pos)) {
                  return false;
               }
            }
         }

         return true;
      } else {
         return false;
      }
   }

   public static float breakSelf(Level level, LivingEntity target, AABB box, Vec3 vec, BlockPos pos, boolean ignoreTerrain) {
      return crystalHidden(vec) ? 1000000.0F : CrystalExtras.breakDamage(level, target, box, vec, pos, ignoreTerrain);
   }

   public static float placeSelf(Level level, LivingEntity target, AABB box, Vec3 vec, BlockPos pos, boolean ignoreTerrain) {
      return baseHidden(BlockPos.containing(vec.x, vec.y - 0.5, vec.z)) ? 1000000.0F : CrystalExtras.placeDamage(level, target, box, vec, pos, ignoreTerrain);
   }

   public static boolean holdAttack(int entityId, Vec3 vec) {
      return crystalHidden(vec) || CrystalExtras.holdAttack(entityId, vec);
   }

   static boolean feetLevel(BlockPos pos, double targetY) {
      return pos.getY() + 1 == Mth.floor(targetY + 1.0E-4);
   }

   public static double score(double damage, BlockPos pos, Player targetPlayer) {
      if (pos != null && targetPlayer != null) {
         if (feetPriority != null && feetPriority.getValue() > 0.0 && feetLevel(pos, targetPlayer.getY())) {
            damage += feetPriority.getValue();
         }

         return runningInto(targetPlayer, pos) ? damage + 1.0 : damage;
      } else {
         return damage;
      }
   }

   static boolean hits(AABB box2, AABB box, BlockPos pos) {
      double centerX = (box.minX + box.maxX - box2.minX - box2.maxX) * 0.5;
      double minY2 = box.minY - box2.minY;
      double centerZ = (box.minZ + box.maxZ - box2.minZ - box2.maxZ) * 0.5;
      return centerX * centerX + minY2 * minY2 + centerZ * centerZ > 3.49E-4 && box.inflate(0.0341, 0.0, 0.0341).intersects(new AABB(pos));
   }

   private static boolean runningInto(Player targetPlayer, BlockPos pos) {
      if (collide != null && collide.getValue() && targetPlayer != null && pos != null) {
         AABB box = targetPlayer.getBoundingBox();
         if (box.getCenter().distanceToSqr(Vec3.atCenterOf(pos)) > 12.0) {
            return false;
         }

         long now = System.nanoTime();
         if (cachedPlayer != targetPlayer.getId() || now - cachedAt > 20000000L) {
            Minecraft client = Minecraft.getInstance();

            for (int index = 1; index <= 2; index++) {
               cachedBoxes[index - 1] = CrystalPrediction.predict(client.level, targetPlayer, index, MOTION);
            }

            cachedPlayer = targetPlayer.getId();
            cachedAt = now;
         }

         for (AABB box2 : cachedBoxes) {
            if (box2 != null && hits(box, box2, pos)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static boolean fastFace(boolean targetLowHealth) {
      CrystalBot crystalBot = CrystalBot.INSTANCE;
      return targetLowHealth || crystalBot != null && runningInto(crystalBot.target, crystalBot.getPlacePos());
   }
}
