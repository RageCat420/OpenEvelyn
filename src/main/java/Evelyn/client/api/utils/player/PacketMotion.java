package Evelyn.client.api.utils.player;

import java.util.Set;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.phys.Vec3;

public final class PacketMotion {
   private PacketMotion() {
   }

   public static Vec3 explosion(ClientboundExplodePacket packet) {
      return packet.playerKnockback().orElse(Vec3.ZERO);
   }

   public static Vec3 correctionOffset(Vec3 reference, ClientboundPlayerPositionPacket packet) {
      Vec3 position = packet.change().position();
      Set<Relative> relatives = packet.relatives();
      return new Vec3(
         relatives.contains(Relative.X) ? position.x : position.x - reference.x,
         relatives.contains(Relative.Y) ? position.y : position.y - reference.y,
         relatives.contains(Relative.Z) ? position.z : position.z - reference.z
      );
   }

   public static PositionMoveRotation preservingView(
      PositionMoveRotation current, PositionMoveRotation change, Set<Relative> relatives, float serverYaw, float serverPitch
   ) {
      PositionMoveRotation resolved = PositionMoveRotation.calculateAbsolute(current.withRotation(serverYaw, serverPitch), change, relatives);
      return resolved.withRotation(current.yRot(), current.xRot());
   }
}
