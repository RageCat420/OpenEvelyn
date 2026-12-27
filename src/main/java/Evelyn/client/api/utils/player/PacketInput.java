package Evelyn.client.api.utils.player;

import net.minecraft.world.entity.player.Input;

public final class PacketInput {
   private PacketInput() {
   }

   public static Input withSneak(Input input, boolean sneak) {
      return new Input(input.forward(), input.backward(), input.left(), input.right(), input.jump(), sneak, input.sprint());
   }
}
