package Evelyn.client.api.utils.compat;

import net.minecraft.world.entity.PositionMoveRotation;

public interface IPlayerPositionLookS2CPacketCompatibility {
   PositionMoveRotation flower$getChange();

   void flower$setChange(PositionMoveRotation positionMoveRotation);

   default void setYaw(float value) {
      PositionMoveRotation change = this.flower$getChange();
      this.flower$setChange(change.withRotation(value, change.xRot()));
   }

   default void setPitch(float value) {
      PositionMoveRotation change = this.flower$getChange();
      this.flower$setChange(change.withRotation(change.yRot(), value));
   }
}
