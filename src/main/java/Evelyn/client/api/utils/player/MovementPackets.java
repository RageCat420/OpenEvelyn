package Evelyn.client.api.utils.player;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class MovementPackets {
   private MovementPackets() {
   }

   public static boolean horizontalCollision() {
      LocalPlayer player = Minecraft.getInstance().player;
      return player != null && player.horizontalCollision;
   }
}
