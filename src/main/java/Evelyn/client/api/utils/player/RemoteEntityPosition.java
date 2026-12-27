package Evelyn.client.api.utils.player;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class RemoteEntityPosition {
   private RemoteEntityPosition() {
   }

   public static Vec3 position(Entity entity) {
      return entity.getPositionCodec().getBase();
   }

   public static AABB box(Entity entity, boolean proneOffset) {
      AABB box = entity.getBoundingBox().move(position(entity).subtract(entity.position()));
      if (proneOffset && (entity.getPose() == Pose.FALL_FLYING || entity.getPose() == Pose.SWIMMING)) {
         box = box.move(
            entity.calculateViewVector(
                  entity.getInterpolation() == null ? entity.getXRot() : entity.getInterpolation().xRot(),
                  entity.getInterpolation() == null ? entity.getYRot() : entity.getInterpolation().yRot()
               )
               .scale(0.9)
         );
      }

      return box;
   }
}
