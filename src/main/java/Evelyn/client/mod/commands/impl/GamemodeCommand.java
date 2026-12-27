package Evelyn.client.mod.commands.impl;

import Evelyn.client.mod.commands.Command;
import java.util.List;
import net.minecraft.world.level.GameType;

public class GamemodeCommand extends Command {
   public GamemodeCommand() {
      super("gamemode", "[gamemode]");
   }

   @Override
   public void runCommand(String[] array) {
      if (array.length == 0) {
         this.sendUsage();
         return;
      }

      String mode = array[0];
      if (mode.equalsIgnoreCase("survival")) {
         mc.gameMode.setLocalMode(GameType.SURVIVAL);
      } else if (mode.equalsIgnoreCase("creative")) {
         mc.gameMode.setLocalMode(GameType.CREATIVE);
      } else if (mode.equalsIgnoreCase("adventure")) {
         mc.gameMode.setLocalMode(GameType.ADVENTURE);
      } else if (mode.equalsIgnoreCase("spectator")) {
         mc.gameMode.setLocalMode(GameType.SPECTATOR);
      }
   }

   @Override
   public String[] getAutocorrect(int count, List<String> list) {
      return count == 1 ? new String[]{"survival", "creative", "adventure", "spectator"} : null;
   }
}
