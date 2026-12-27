package Evelyn.client.mod.commands.impl;

import Evelyn.client.FlowerClient;
import Evelyn.client.api.utils.notebot.song.Song;
import Evelyn.client.mod.commands.Command;
import Evelyn.client.mod.modules.Module;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class ToggleCommand extends Command {
   public ToggleCommand() {
      super("toggle", "[module]");
   }

   @Override
   public void runCommand(String[] array) {
      if (array.length == 0) {
         this.sendUsage();
         return;
      }

      String text = array[0];
      Module module = FlowerClient.MODULE.getModuleByName(text);
      if (module == null) {
         this.sendChatMessage("§cUnknown module");
         return;
      }

      module.toggle();
   }

   @Override
   public String[] getAutocorrect(int count, List<String> list) {
      if (count != 1) {
         return null;
      }

      String typed = list.getLast().toLowerCase();
      boolean all = typed.equalsIgnoreCase(FlowerClient.getPrefix() + "toggle");
      List<String> matches = new ArrayList<>();
      for (Module module : FlowerClient.MODULE.getModules()) {
         if (all || module.getName().toLowerCase().startsWith(typed)) {
            matches.add(module.getName());
         }
      }
      return matches.toArray(new String[0]);
   }
}
