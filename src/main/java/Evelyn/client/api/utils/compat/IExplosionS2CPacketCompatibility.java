package Evelyn.client.api.utils.compat;

import java.util.Optional;
import net.minecraft.world.phys.Vec3;

public interface IExplosionS2CPacketCompatibility {
   Optional<Vec3> flower$getKnockback();

   void flower$setKnockback(Optional<Vec3> optional);

   default void setVelocityX(float velocityX) {
      this.flower$setKnockback(this.flower$getKnockback().map(v -> new Vec3(velocityX, v.y, v.z)));
   }

   default void setVelocityY(float velocityY) {
      this.flower$setKnockback(this.flower$getKnockback().map(v -> new Vec3(v.x, velocityY, v.z)));
   }

   default void setVelocityZ(float velocityZ) {
      this.flower$setKnockback(this.flower$getKnockback().map(v -> new Vec3(v.x, v.y, velocityZ)));
   }

   default float getX() {
      return (float)this.flower$getKnockback().orElse(Vec3.ZERO).x;
   }

   default float getY() {
      return (float)this.flower$getKnockback().orElse(Vec3.ZERO).y;
   }

   default float getZ() {
      return (float)this.flower$getKnockback().orElse(Vec3.ZERO).z;
   }
}
