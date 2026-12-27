package Evelyn.client.mod.modules.impl.combat.piston;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

public final class PistonLook {
   private static LocalPlayer owner;
   private static Direction direction;
   private static float yaw;
   private static float pitch;
   private static long started;
   private static boolean updated;
   private static boolean placing;

   private PistonLook() {
   }

   private static boolean held(Entity entity) {
      if (owner != null && entity == owner) {
         Minecraft client = Minecraft.getInstance();
         return client.player == owner && client.level == owner.level();
      } else {
         return false;
      }
   }

   public static void begin(LocalPlayer player, Direction direction2) {
      if (!held(player) || direction != direction2) {
         release();
         yaw = player.getYRot();
         pitch = player.getXRot();
         owner = player;
         direction = direction2;
         updated = false;
         placing = false;
         started = player.level().getGameTime();
         player.setYRot(direction2.toYRot());
         player.setXRot(0.0F);
      }
   }

   public static boolean ready(LocalPlayer player, Direction direction2) {
      return held(player) && direction == direction2 && updated;
   }

   public static boolean expired(LocalPlayer player) {
      return owner != null && (!held(player) || player.level().getGameTime() - started > 8L);
   }

   public static void playerUpdated(LocalPlayer player) {
      if (held(player) && Math.abs(Mth.wrapDegrees(player.getYRot() - direction.toYRot())) < 0.01F && Math.abs(player.getXRot()) < 0.01F) {
         updated = true;
      }
   }

   public static boolean mouseTurn(Entity entity, double deltaYaw, double deltaPitch) {
      if (!held(entity)) {
         return false;
      }

      yaw += (float)deltaYaw * 0.15F;
      pitch = Mth.clamp(pitch + (float)deltaPitch * 0.15F, -90.0F, 90.0F);
      return true;
   }

   public static void placing(LocalPlayer player) {
      placing = held(player);
   }

   public static boolean hasPlayerView(LocalPlayer player) {
      return !placing && held(player);
   }

   public static float viewYaw() {
      return yaw;
   }

   public static float viewPitch() {
      return pitch;
   }

   public static void release() {
      LocalPlayer player = owner;
      if (player != null && held(player)) {
         player.setYRot(yaw);
         player.setXRot(pitch);
         player.yRotO = yaw;
         player.xRotO = pitch;
      }

      owner = null;
      direction = null;
      updated = false;
      placing = false;
   }
}
