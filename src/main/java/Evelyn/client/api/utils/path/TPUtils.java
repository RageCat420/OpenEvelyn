package Evelyn.client.api.utils.path;

import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.api.utils.player.MovementPackets;
import com.google.common.collect.Lists;
import java.util.List;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.StatusOnly;

public class TPUtils implements Wrapper {
   public static void teleportWithBack(net.minecraft.world.phys.Vec3 newPos, TPUtils.TeleportType type, Runnable runnable) {
      switch (type) {
         case Legacy:
            legacyTeleportWithBack(newPos, runnable);
            break;
         case New:
            newTeleportWithBack(newPos, runnable);
      }
   }

   public static void legacyTeleportWithBack(net.minecraft.world.phys.Vec3 newPos, Runnable runnable) {
      List<Vec3> tpPath = PathUtils.computePath(newPos);
      tpPath.removeFirst();
      tpPath.forEach(vec3 -> mc.player.connection.send(new Pos(vec3.x(), vec3.y(), vec3.z(), false, MovementPackets.horizontalCollision())));
      runnable.run();
      tpPath = Lists.reverse(tpPath);
      tpPath.removeFirst();
      tpPath.forEach(vec3 -> mc.player.connection.send(new Pos(vec3.x(), vec3.y(), vec3.z(), false, MovementPackets.horizontalCollision())));
      mc.player.connection.send(new Pos(mc.player.getX(), mc.player.getY(), mc.player.getZ(), false, MovementPackets.horizontalCollision()));
   }

   public static void newTeleportWithBack(net.minecraft.world.phys.Vec3 newPos, Runnable runnable) {
      int packetsRequired = (int)Math.ceil(mc.player.position().distanceTo(newPos) / 10.0) - 1;

      for (int i = 0; i < packetsRequired; i++) {
         mc.player.connection.send(new StatusOnly(true, MovementPackets.horizontalCollision()));
      }

      mc.player.connection.send(new Pos(newPos.x, newPos.y, newPos.z, true, MovementPackets.horizontalCollision()));
      runnable.run();

      for (int i = 0; i < packetsRequired; i++) {
         mc.player.connection.send(new StatusOnly(true, MovementPackets.horizontalCollision()));
      }

      mc.player.connection.send(new Pos(mc.player.getX(), mc.player.getY(), mc.player.getZ(), false, MovementPackets.horizontalCollision()));
   }

   public static void newTeleport(net.minecraft.world.phys.Vec3 newPos) {
      int packetsRequired = (int)Math.ceil(mc.player.position().distanceTo(newPos) / 10.0) - 1;

      for (int i = 0; i < packetsRequired; i++) {
         mc.player.connection.send(new StatusOnly(true, MovementPackets.horizontalCollision()));
      }

      mc.player.connection.send(new Pos(newPos.x, newPos.y, newPos.z, true, MovementPackets.horizontalCollision()));
   }

   public enum TeleportType {
      Legacy,
      New;
   }
}
