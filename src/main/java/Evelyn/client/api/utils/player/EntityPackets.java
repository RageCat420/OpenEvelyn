package Evelyn.client.api.utils.player;

import java.util.Objects;
import java.util.OptionalInt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class EntityPackets {
   private EntityPackets() {
   }

   public static ServerboundAttackPacket attack(Entity target, boolean secondaryAction) {
      return attack(target.getId());
   }

   public static ServerboundAttackPacket attack(int targetId) {
      return new ServerboundAttackPacket(targetId);
   }

   public static ServerboundInteractPacket interact(Entity target, boolean secondaryAction, InteractionHand hand) {
      return interact(
         target.getId(),
         secondaryAction,
         hand,
         new Vec3(0.0, target.getBbHeight() * 0.5, 0.0)
      );
   }

   public static ServerboundInteractPacket interact(int targetId, boolean secondaryAction, InteractionHand hand, Vec3 location) {
      return new ServerboundInteractPacket(targetId, Objects.requireNonNull(hand), Objects.requireNonNull(location), secondaryAction);
   }

   public static ServerboundInteractPacket interactAt(Entity target, boolean secondaryAction, InteractionHand hand, Vec3 location) {
      return interact(target.getId(), secondaryAction, hand, location);
   }

   public static Entity target(Packet<?> packet) {
      OptionalInt targetId = targetId(packet);
      if (targetId.isEmpty()) {
         return null;
      }

      ClientLevel level = Minecraft.getInstance().level;
      return level == null ? null : level.getEntity(targetId.getAsInt());
   }

   public static OptionalInt targetId(Packet<?> packet) {
      if (packet instanceof ServerboundAttackPacket attack) {
         return OptionalInt.of(attack.entityId());
      } else {
         return packet instanceof ServerboundInteractPacket interact ? OptionalInt.of(interact.entityId()) : OptionalInt.empty();
      }
   }
}
