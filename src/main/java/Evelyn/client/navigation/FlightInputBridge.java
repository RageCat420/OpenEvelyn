package Evelyn.client.navigation;

import Evelyn.client.api.utils.player.InputCompatibility;
import net.minecraft.client.player.ClientInput;
import net.minecraft.world.entity.player.Input;

public final class FlightInputBridge {
   private static ClientInput owned;
   private static Input physical;
   private static Input authored;
   private static float physicalForward;
   private static float physicalStrafe;

   public static void apply(ClientInput clientInput, float forwardInput, float strafeInput, boolean jumping, boolean sneaking) {
      if (clientInput == null) {
         release();
      } else {
         if (owned != clientInput) {
            release();
         }

         if (owned != clientInput || clientInput.keyPresses != authored) {
            owned = clientInput;
            physical = clientInput.keyPresses;
            physicalForward = InputCompatibility.forward(clientInput);
            physicalStrafe = InputCompatibility.strafe(clientInput);
         }

         InputCompatibility.setForward(clientInput, forwardInput);
         InputCompatibility.setStrafe(clientInput, strafeInput);
         InputCompatibility.setJumping(clientInput, jumping);
         InputCompatibility.setSneaking(clientInput, sneaking);
         authored = clientInput.keyPresses;
      }
   }

   public static void release() {
      if (owned != null && owned.keyPresses == authored && physical != null) {
         owned.keyPresses = physical;
         InputCompatibility.refresh(owned);
         InputCompatibility.setForward(owned, physicalForward);
         InputCompatibility.setStrafe(owned, physicalStrafe);
      }

      owned = null;
      physical = null;
      authored = null;
      physicalForward = 0.0F;
      physicalStrafe = 0.0F;
   }

   private FlightInputBridge() {
   }
}
