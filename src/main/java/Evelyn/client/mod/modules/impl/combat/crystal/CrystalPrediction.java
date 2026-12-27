package Evelyn.client.mod.modules.impl.combat.crystal;

import Evelyn.client.mod.modules.impl.combat.crystal.prediction.RemotePredictionState;
import Evelyn.client.mod.modules.impl.combat.crystal.prediction.RemotePredictionTracker;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class CrystalPrediction {
   public static final int MAX_TICKS = 7;
   private static final int LOCAL_MAX_TICKS = 50;
   private static final double EPSILON_SQR = 1.0E-8;

   private CrystalPrediction() {
   }

   public static AABB predict(Level level, Player player, int ticks, CrystalPrediction.Settings settings) {
      if (player == null) {
         return new AABB(Vec3.ZERO, Vec3.ZERO);
      } else if (ticks <= 0) {
         return player.getBoundingBox();
      } else if (RemotePredictionTracker.isTrackableRemote(player)) {
         AABB tracked = RemotePredictionTracker.box(player, normalizeRemoteTicks(ticks));
         return tracked == null ? player.getBoundingBox() : tracked;
      } else {
         return predictLocal(level, player, ticks, settings);
      }
   }

   public static boolean hasTrackedSnapshot(Player player, int ticks) {
      return RemotePredictionTracker.isTrackableRemote(player) && RemotePredictionTracker.snapshot(player, normalizeRemoteTicks(ticks)) != null;
   }

   public static List<CrystalPrediction.PredictionPath> paths(
      Level level, Player localPlayer, boolean includeSelf, int ticks, CrystalPrediction.Settings settings, double range
   ) {
      return collectPaths(level, localPlayer, includeSelf, ticks, settings, range, true, false, false);
   }

   public static List<CrystalPrediction.PredictionPath> facingPaths(
      Level level, Player localPlayer, boolean includeSelf, int ticks, CrystalPrediction.Settings settings, double range, boolean targetVelocity
   ) {
      return collectPaths(level, localPlayer, includeSelf, ticks, settings, range, !targetVelocity, true, targetVelocity);
   }

   private static List<CrystalPrediction.PredictionPath> collectPaths(
      Level level,
      Player localPlayer,
      boolean includeSelf,
      int ticks,
      CrystalPrediction.Settings settings,
      double range,
      boolean useTrackedRemote,
      boolean facingDirection,
      boolean targetVelocity
   ) {
      if (level != null && localPlayer != null && ticks > 0 && !(range <= 0.0)) {
         List<CrystalPrediction.PredictionPath> paths = new ArrayList<>();

         for (Player player : level.getEntitiesOfClass(Player.class, localPlayer.getBoundingBox().inflate(range), Entity::isAlive)) {
            if (!player.isSpectator() && (player != localPlayer || includeSelf)) {
               List<Vec3> positions = useTrackedRemote && RemotePredictionTracker.isTrackableRemote(player)
                  ? RemotePredictionTracker.path(player, normalizeRemoteTicks(ticks))
                  : velocityPath(player, ticks, settings, facingDirection, targetVelocity && player != localPlayer);
               if (positions.size() > 1) {
                  paths.add(new CrystalPrediction.PredictionPath(player.getUUID(), player.getId(), List.copyOf(positions)));
               }
            }
         }

         return List.copyOf(paths);
      } else {
         return List.of();
      }
   }

   private static AABB predictLocal(Level level, Player player, int ticks, CrystalPrediction.Settings settings) {
      if (level == null) {
         return player.getBoundingBox();
      } else {
         return ticks >= 7 ? RemotePredictionState.simulateLocalLatency(player) : RemotePredictionState.simulateLocal(player, ticks);
      }
   }

   private static List<Vec3> velocityPath(Player player, int ticks, CrystalPrediction.Settings settings, boolean facingDirection, boolean targetVelocity) {
      List<Vec3> positions = new ArrayList<>(Math.min(ticks, 50) + 1);
      AABB box = player.getBoundingBox();
      positions.add(player.position());
      int limit = Math.min(Math.max(ticks, 0), 50);

      for (int tick = 0; tick < limit; tick++) {
         Vec3 requested = localMove(player, tick, settings);
         if (facingDirection) {
            requested = facingMove(player, requested, targetVelocity);
         }

         if (requested == null || !finite(requested)) {
            break;
         }

         Vec3 resolved = collide(player.level(), player, box, requested);
         if (!finite(resolved)) {
            break;
         }

         box = box.move(resolved);
         Vec3 position = boxPosition(box);
         if (positions.get(positions.size() - 1).distanceToSqr(position) > 1e-08) {
            positions.add(position);
         }
      }

      return positions;
   }

   private static int normalizeRemoteTicks(int ticks) {
      return ticks >= 7 ? 7 : Math.max(0, Math.min(ticks, 7));
   }

   private static Vec3 facingMove(Player player, Vec3 velocity, boolean targetVelocity) {
      if (velocity != null && !targetVelocity) {
         double horizontalSpeed = Math.hypot(velocity.x, velocity.z);
         if (horizontalSpeed <= 1e-08) {
            return new Vec3(0.0, velocity.y, 0.0);
         }

         double yaw = Math.toRadians(player.getYRot() + 90.0F);
         return new Vec3(Math.cos(yaw) * horizontalSpeed, velocity.y, Math.sin(yaw) * horizontalSpeed);
      } else {
         return Vec3.ZERO;
      }
   }

   private static Vec3 localMove(Player player, int tick, CrystalPrediction.Settings settings) {
      Vec3 velocity = player.getDeltaMovement();
      if (!finite(velocity)) {
         return null;
      }

      double y = velocity.y > 0.0 ? velocity.y * settings.yPlusFactor() : velocity.y * settings.yMinusFactor();
      if (settings.gravity()) {
         y = velocity.y - 0.04 * settings.gravityFactor() * tick;
      }

      return new Vec3(velocity.x, y, velocity.z);
   }

   private static Vec3 collide(Level level, Player player, AABB box, Vec3 requested) {
      return level != null && !(requested.lengthSqr() <= 1e-08)
         ? Entity.collideBoundingBox(player, requested, box, level, new ArrayList(level.getEntityCollisions(player, box.expandTowards(requested))))
         : requested;
   }

   private static Vec3 boxPosition(AABB box) {
      return new Vec3(
         (box.minX + box.maxX) * 0.5, box.minY, (box.minZ + box.maxZ) * 0.5
      );
   }

   private static boolean finite(Vec3 vector) {
      return vector != null && Double.isFinite(vector.x) && Double.isFinite(vector.y) && Double.isFinite(vector.z);
   }

   public record PredictionPath(UUID playerId, int entityId, List<Vec3> positions) {
   }

   public record Settings(boolean gravity, double gravityFactor, double yPlusFactor, double yMinusFactor) {
      public Settings {
         gravityFactor = sanitize(gravityFactor);
         yPlusFactor = sanitize(yPlusFactor);
         yMinusFactor = sanitize(yMinusFactor);
      }

      private static double sanitize(double factor) {
         return Double.isFinite(factor)
            ? Math.max(0.0, Math.min(factor, 5.0))
            : 1.0;
      }
   }
}
