package Evelyn.client.mod.modules.impl.combat.crystal.prediction;

import Evelyn.client.mod.modules.impl.client.AntiCheat;
import Evelyn.client.mod.modules.impl.misc.FakePlayer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class RemotePredictionTracker {
   public static final double TRACK_RANGE_SQR = 400.0;
   public static final int LATENCY_TICKS = 7;

   private RemotePredictionTracker() {
   }

   public static boolean isTrackableRemote(Player player) {
      return stateFor(player) != null;
   }

   public static void capture(RemotePlayer player, Vec3 previousTarget, Vec3 target) {
      Minecraft minecraft = Minecraft.getInstance();
      RemotePredictionState state = stateFor(player);
      if (player != null
         && minecraft.player != null
         && minecraft.level != null
         && AntiCheat.predictionEnabled()
         && player.level() == minecraft.level
         && !(player.distanceToSqr(minecraft.player) > 400.0)
         && state != null) {
         state.acceptTarget(player, previousTarget, target, AntiCheat.predictionFactor(), millis());
      }
   }

   public static void reset(RemotePlayer player, Vec3 target) {
      Minecraft minecraft = Minecraft.getInstance();
      RemotePredictionState state = stateFor(player);
      if (player != null
         && minecraft.player != null
         && minecraft.level != null
         && AntiCheat.predictionEnabled()
         && player.level() == minecraft.level
         && !(player.distanceToSqr(minecraft.player) > 400.0)
         && state != null) {
         state.reset(player, target, millis());
      }
   }

   public static void tick(LocalPlayer localPlayer) {
      if (localPlayer != null && localPlayer.level() != null) {
         long now = millis();

         for (Player player : localPlayer.level().players()) {
            if (player instanceof RemotePlayer remote) {
               RemotePredictionState state = stateFor(remote);
               if (state != null) {
                  state.resetIfStale(remote, now);
               }
            }
         }
      }
   }

   public static RemotePredictionState.Snapshot snapshot(Player player, int ticks) {
      if (!AntiCheat.predictionEnabled()) {
         return null;
      } else {
         RemotePredictionState state = stateFor(player);
         if (state == null) {
            return null;
         } else {
            return ticks == 7 ? latencySnapshot(state) : state.snapshot(ticks);
         }
      }
   }

   public static AABB box(Player player, int ticks) {
      RemotePredictionState.Snapshot snapshot = snapshot(player, ticks);
      return snapshot == null ? null : snapshot.box();
   }

   public static List<Vec3> path(Player player, int ticks) {
      if (!AntiCheat.predictionEnabled()) {
         return List.of();
      }

      RemotePredictionState state = stateFor(player);
      if (state == null) {
         return List.of();
      }

      int limit = ticks == 7 ? 7 : Math.max(0, Math.min(ticks, 7));
      List<Vec3> points = new ArrayList<>(limit + 1);
      points.add(player.position());

      for (int index = 0; index < limit; index++) {
         RemotePredictionState.Snapshot snapshot = state.snapshotAtIndex(index);
         if (snapshot != null) {
            points.add(snapshot.position());
         }
      }

      return List.copyOf(points);
   }

   public static RemotePredictionState.Snapshot latencySnapshot(Player player) {
      if (!AntiCheat.predictionEnabled()) {
         return null;
      }

      RemotePredictionState state = stateFor(player);
      return state == null ? null : latencySnapshot(state);
   }

   private static RemotePredictionState stateFor(Player player) {
      return player instanceof RemotePlayer && !FakePlayer.isFakePlayer(player) && player instanceof RemotePredictionAccess access
         ? access.lalahack$getRemotePredictionState()
         : null;
   }

   private static RemotePredictionState.Snapshot latencySnapshot(RemotePredictionState state) {
      int index = Math.max(0, Math.min(latencyTicks() - 1, 6));
      return state.snapshotAtIndex(index);
   }

   public static int latencyTicks() {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.player != null && minecraft.getConnection() != null) {
         PlayerInfo info = minecraft.getConnection().getPlayerInfo(minecraft.player.getUUID());
         int latency = info == null ? 0 : info.getLatency();
         return Math.max(0, Math.min(latency / 50, 4));
      } else {
         return 0;
      }
   }

   private static long millis() {
      return System.nanoTime() / 1000000L;
   }
}
