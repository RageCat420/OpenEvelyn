package Evelyn.client.api.utils.player;

import Evelyn.asm.accessors.IVec3d;
import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.mod.modules.impl.movement.HoleSnap;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

public class MovementUtil implements Wrapper {
   public static boolean isMoving() {
      return InputCompatibility.forward(mc.player.input) != 0.0
         || InputCompatibility.strafe(mc.player.input) != 0.0
         || HoleSnap.INSTANCE.isOn();
   }

   public static boolean isStatic() {
      return mc.player.getDeltaMovement().x() == 0.0
         && mc.player.onGround()
         && mc.player.getDeltaMovement().z() == 0.0;
   }

   public static boolean isJumping() {
      return InputCompatibility.jumping(mc.player.input);
   }

   public static double getDistance2D() {
      double xDist = mc.player.getX() - mc.player.xo;
      double zDist = mc.player.getZ() - mc.player.zo;
      return Math.sqrt(xDist * xDist + zDist * zDist);
   }

   public static double getJumpSpeed() {
      double defaultSpeed = 0.0;
      if (mc.player.hasEffect(MobEffects.JUMP_BOOST)) {
         int amplifier = ((MobEffectInstance)mc.player.getActiveEffectsMap().get(MobEffects.JUMP_BOOST)).getAmplifier();
         defaultSpeed += (amplifier + 1) * 0.1;
      }

      return defaultSpeed;
   }

   public static double[] directionSpeed(double speed) {
      float forward = InputCompatibility.forward(mc.player.input);
      float side = InputCompatibility.strafe(mc.player.input);
      return directionSpeed(speed, forward, side);
   }

   public static double[] directionSpeed(double speed, float yaw) {
      double sin = Math.sin(Math.toRadians(yaw + 90.0F));
      double cos = Math.cos(Math.toRadians(yaw + 90.0F));
      return new double[]{speed * cos, speed * sin};
   }

   private static double[] directionSpeed(double speed, float forward, float side) {
      float yaw = mc.player.yRotO + (mc.player.getYRot() - mc.player.yRotO) * mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
      if (forward != 0.0F) {
         if (side > 0.0F) {
            yaw += forward > 0.0F ? -45.0F : 45.0F;
         } else if (side < 0.0F) {
            yaw += forward > 0.0F ? 45.0F : -45.0F;
         }

         side = 0.0F;
         if (forward > 0.0F) {
            forward = 1.0F;
         } else if (forward < 0.0F) {
            forward = -1.0F;
         }
      }

      double sin = Math.sin(Math.toRadians(yaw + 90.0F));
      double cos = Math.cos(Math.toRadians(yaw + 90.0F));
      double posX = forward * speed * cos + side * speed * sin;
      double posZ = forward * speed * sin - side * speed * cos;
      return new double[]{posX, posZ};
   }

   public static double getMotionX() {
      return mc.player.getDeltaMovement().x;
   }

   public static void setMotionX(double x) {
      ((IVec3d)mc.player.getDeltaMovement()).setX(x);
   }

   public static double getMotionY() {
      return mc.player.getDeltaMovement().y;
   }

   public static void setMotionY(double y) {
      ((IVec3d)mc.player.getDeltaMovement()).setY(y);
   }

   public static double getMotionZ() {
      return mc.player.getDeltaMovement().z;
   }

   public static void setMotionZ(double z) {
      ((IVec3d)mc.player.getDeltaMovement()).setZ(z);
   }

   public static double getSpeed(boolean slowness) {
      double defaultSpeed = 0.2873;
      return getSpeed(slowness, defaultSpeed);
   }

   public static double getSpeed(boolean slowness, double defaultSpeed) {
      if (mc.player.hasEffect(MobEffects.SPEED)) {
         int amplifier = ((MobEffectInstance)mc.player.getActiveEffectsMap().get(MobEffects.SPEED)).getAmplifier();
         defaultSpeed *= 1.0 + 0.2 * (amplifier + 1);
      }

      if (slowness && mc.player.hasEffect(MobEffects.SLOWNESS)) {
         int amplifier = ((MobEffectInstance)mc.player.getActiveEffectsMap().get(MobEffects.SLOWNESS)).getAmplifier();
         defaultSpeed /= 1.0 + 0.2 * (amplifier + 1);
      }

      if (mc.player.isShiftKeyDown()) {
         defaultSpeed /= 5.0;
      }

      return defaultSpeed;
   }
}
