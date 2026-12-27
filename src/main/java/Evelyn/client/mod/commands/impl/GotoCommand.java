package Evelyn.client.mod.commands.impl;

import Evelyn.client.mod.commands.Command;
import Evelyn.client.mod.modules.impl.movement.ElytraFlight;
import java.util.List;
import net.minecraft.core.BlockPos;

public class GotoCommand extends Command {
   public GotoCommand() {
      super("goto", "[x] [y] [z] | stop");
   }

   @Override
   public void runCommand(String[] parameters) {
      if (parameters.length == 0) {
         this.sendUsage();
      } else {
         String action = parameters[0].toLowerCase();
         if (action.equals("stop")) {
            ElytraFlight.INSTANCE.stopGoto();
            this.sendChatMessage("§c[AutoPilot] Navigation sequence aborted. Returning to manual control.");
         } else if (parameters.length == 3) {
            try {
               int x = Integer.parseInt(parameters[0]);
               int y = Integer.parseInt(parameters[1]);
               int z = Integer.parseInt(parameters[2]);
               BlockPos target = new BlockPos(x, y, z);
               ElytraFlight.INSTANCE.startGoto(target);
               this.sendChatMessage(String.format("§b[AutoPilot] Trajectory locked §8[§f%d, %d, %d§8]§b. Engaging hybrid navigation...", x, y, z));
            } catch (NumberFormatException e) {
               this.sendChatMessage("§4[AutoPilot] Critical Error: Invalid telemetry data. Coordinates must be integers.");
            }
         } else {
            this.sendUsage();
         }
      }
   }

   @Override
   public String[] getAutocorrect(int count, List<String> seperated) {
      if (count == 1) {
         return new String[]{"stop", "<x>"};
      } else if (count == 2 && !seperated.get(0).equalsIgnoreCase("stop")) {
         return new String[]{"<y>"};
      } else {
         return count == 3 && !seperated.get(0).equalsIgnoreCase("stop") ? new String[]{"<z>"} : null;
      }
   }
}
