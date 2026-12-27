package Evelyn.client.mod.commands.impl;

import Evelyn.client.FlowerClient;
import Evelyn.client.mod.commands.Command;
import Evelyn.client.mod.modules.Module;
import java.util.ArrayList;
import java.util.List;

public class TCommand extends Command {
   public TCommand() {
      super("t", "[module]");
   }

   @Override
   public void runCommand(String[] array) {
      if (array.length == 0) {
         this.sendUsage();
         return;
      }

      Module module = FlowerClient.MODULE.getModuleByName(array[0]);
      if (module == null) {
         this.sendChatMessage("§fUnknown module!");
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
      boolean all = typed.equalsIgnoreCase(FlowerClient.getPrefix() + "t");
      List<String> matches = new ArrayList<>();
      for (Module module : FlowerClient.MODULE.getModules()) {
         if (all || module.getName().toLowerCase().startsWith(typed)) {
            matches.add(module.getName());
         }
      }
      return matches.toArray(new String[0]);
   }
}
