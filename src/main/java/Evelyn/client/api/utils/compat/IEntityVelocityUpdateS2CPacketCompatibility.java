package Evelyn.client.api.utils.compat;

import net.minecraft.world.phys.Vec3;

public interface IEntityVelocityUpdateS2CPacketCompatibility {
   Vec3 flower$getMovement();

   void flower$setMovement(Vec3 vec);

   default void setX(int velocityX) {
      Vec3 v = this.flower$getMovement();
      this.flower$setMovement(new Vec3(velocityX / 8000.0, v.y, v.z));
   }

   default void setY(int velocityY) {
      Vec3 v = this.flower$getMovement();
      this.flower$setMovement(new Vec3(v.x, velocityY / 8000.0, v.z));
   }

   default void setZ(int velocityZ) {
      Vec3 v = this.flower$getMovement();
      this.flower$setMovement(new Vec3(v.x, v.y, velocityZ / 8000.0));
   }

   default int getX() {
      return (int)Math.round(this.flower$getMovement().x * 8000.0);
   }

   default int getY() {
      return (int)Math.round(this.flower$getMovement().y * 8000.0);
   }

   default int getZ() {
      return (int)Math.round(this.flower$getMovement().z * 8000.0);
   }
}
