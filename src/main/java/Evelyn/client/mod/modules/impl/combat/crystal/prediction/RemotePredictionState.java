package Evelyn.client.mod.modules.impl.combat.crystal.prediction;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class RemotePredictionState {
   public static final int SNAPSHOT_COUNT = 7;
   private static final long INVALID_DELTA_RESET_MS = 100L;
   private static final long STALE_RESET_MS = 150L;
   private static final double MAX_DELTA_SQR = 9.0;
   private static final double GRAVITY = 0.08;
   private static final double DRAG = 0.98;
   private final RemotePredictionState.Tracker[] trackers = new RemotePredictionState.Tracker[7];
   private long lastLerp;
   private Vec3 lastNetworkTarget;

   public void acceptTarget(RemotePlayer player, Vec3 previousTarget, Vec3 target, double factor, long now) {
      if (player != null && finite(previousTarget) && finite(target)) {
         Vec3 delta = target.subtract(previousTarget).scale(sanitizeFactor(factor));
         boolean invalidDelta = delta.lengthSqr() == 0.0 || delta.lengthSqr() > 9.0;
         boolean oldLerp = now - this.lastLerp >= 100L;
         this.lastLerp = now;
         this.lastNetworkTarget = target;
         if (invalidDelta) {
            if (oldLerp) {
               this.rebaseWithoutPrediction(player, target);
            }
         } else {
            RemotePredictionState.Tracker previous = null;

            for (int index = 0; index < this.trackers.length; index++) {
               RemotePredictionState.Tracker tracker = this.trackerAt(player, index);
               if (tracker == null) {
                  return;
               }

               tracker.lastPrediction = now;
               if (previous == null) {
                  tracker.player.moveTo(target);
                  tracker.player.setDeltaMovement(delta);
                  tracker.player.setOnGround(true);
               } else {
                  tracker.player.copyStateFrom(previous.player);
               }

               Vec3 velocity = tracker.player.getDeltaMovement();
               double y = tracker.player.onGround()
                  ? -0.0784
                  : (velocity.y - 0.08) * 0.98;
               tracker.player.setDeltaMovement(delta.x, y, delta.z);
               tracker.player.moveOneTick(tracker.player.getDeltaMovement());
               previous = tracker;
            }
         }
      }
   }

   public void reset(RemotePlayer player, Vec3 target, long now) {
      if (player != null && finite(target)) {
         this.lastNetworkTarget = target;
         this.lastLerp = now;
         this.rebaseWithoutPrediction(player, target);
      }
   }

   public void resetIfStale(RemotePlayer player, long now) {
      if (player != null) {
         Vec3 target = player.getInterpolation() == null ? null : player.getInterpolation().position();
         if (!finite(target)) {
            target = this.lastNetworkTarget;
         }

         if (finite(target)) {
            for (RemotePredictionState.Tracker tracker : this.trackers) {
               if (tracker == null || now - tracker.lastPrediction < 150L) {
                  break;
               }

               tracker.player.setDeltaMovement(Vec3.ZERO);
               tracker.player.moveTo(target);
            }
         }
      }
   }

   public RemotePredictionState.Snapshot snapshot(int ticks) {
      return ticks <= 0 ? null : this.snapshotAtIndex(Math.min(ticks - 1, this.trackers.length - 1));
   }

   public RemotePredictionState.Snapshot snapshotAtIndex(int index) {
      if (index >= 0 && index < this.trackers.length && this.trackers[index] != null) {
         RemotePredictionState.Tracker tracker = this.trackers[index];
         return new RemotePredictionState.Snapshot(
            tracker.player.getBoundingBox(), tracker.player.getDeltaMovement(), tracker.player.onGround(), tracker.lastPrediction
         );
      } else {
         return null;
      }
   }

   public static AABB simulateLocalLatency(Player source) {
      return simulateLocal(source, RemotePredictionTracker.latencyTicks());
   }

   public static AABB simulateLocal(Player source, int ticks) {
      PredictionPlayer prediction = PredictionPlayer.create(source);
      if (prediction != null && ticks > 0) {
         Vec3 input = new Vec3(source.xxa, source.yya, source.zza);

         for (int tick = 0; tick < Math.max(0, Math.min(ticks, 16)); tick++) {
            prediction.travelWithInput(input);
         }

         return prediction.getBoundingBox();
      } else {
         return source == null ? new AABB(Vec3.ZERO, Vec3.ZERO) : source.getBoundingBox();
      }
   }

   public static List<Vec3> simulateLocalPath(Player source, int ticks) {
      PredictionPlayer prediction = PredictionPlayer.create(source);
      if (prediction != null && ticks > 0) {
         Vec3 input = new Vec3(source.xxa, source.yya, source.zza);
         List<Vec3> positions = new ArrayList<>(Math.min(ticks, 16) + 1);
         positions.add(prediction.position());

         for (int tick = 0; tick < Math.max(0, Math.min(ticks, 16)); tick++) {
            prediction.travelWithInput(input);
            positions.add(prediction.position());
         }

         return List.copyOf(positions);
      } else {
         return List.of();
      }
   }

   private RemotePredictionState.Tracker trackerAt(RemotePlayer source, int index) {
      RemotePredictionState.Tracker tracker = this.trackers[index];
      if (tracker != null) {
         return tracker;
      }

      PredictionPlayer prediction = PredictionPlayer.create(source);
      if (prediction == null) {
         return null;
      }

      tracker = new RemotePredictionState.Tracker(prediction);
      this.trackers[index] = tracker;
      return tracker;
   }

   private void rebaseWithoutPrediction(RemotePlayer source, Vec3 target) {
      for (int index = 0; index < this.trackers.length; index++) {
         RemotePredictionState.Tracker tracker = this.trackerAt(source, index);
         if (tracker != null) {
            tracker.player.moveTo(target);
         }
      }
   }

   private static boolean finite(Vec3 position) {
      return position != null && Double.isFinite(position.x) && Double.isFinite(position.y) && Double.isFinite(position.z);
   }

   private static double sanitizeFactor(double factor) {
      return Double.isFinite(factor)
         ? Math.max(0.1, Math.min(factor, 3.0))
         : 1.0;
   }

   public record Snapshot(AABB box, Vec3 velocity, boolean onGround, long lastPrediction) {
      public Vec3 position() {
         return new Vec3(
            (this.box.minX + this.box.maxX) * 0.5,
            this.box.minY,
            (this.box.minZ + this.box.maxZ) * 0.5
         );
      }
   }

   private static final class Tracker {
      private final PredictionPlayer player;
      private long lastPrediction;

      private Tracker(PredictionPlayer player) {
         this.player = player;
      }
   }
}
