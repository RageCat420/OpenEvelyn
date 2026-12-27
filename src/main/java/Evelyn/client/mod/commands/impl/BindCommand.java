package Evelyn.client.mod.commands.impl;

import Evelyn.client.FlowerClient;
import Evelyn.client.mod.commands.Command;
import Evelyn.client.mod.modules.Module;
import java.util.ArrayList;
import java.util.List;

public class BindCommand extends Command {
   public BindCommand() {
      super("bind", "[module] [key]");
   }

   @Override
   public void runCommand(String[] array) {
      if (array.length == 0) {
         this.sendUsage();
         return;
      }

      Module module = FlowerClient.MODULE.getModuleByName(array[0]);
      if (module == null) {
         this.sendChatMessage("§4Unknown module!");
         return;
      }

      if (array.length == 1) {
         this.sendChatMessage("§fPlease specify a §bkey§f.");
         return;
      }

      String key = array[1];
      if (key == null) {
         this.sendChatMessage("§4Unknown Error");
         return;
      }

      if (module.setBind(key.toUpperCase())) {
         this.sendChatMessage("§fBind for §r" + module.getName() + "§f set to §r" + key.toUpperCase());
      }
   }

   @Override
   public String[] getAutocorrect(int count, List<String> list) {
      if (count != 1) {
         return null;
      }

      String typed = list.getLast().toLowerCase();
      boolean all = typed.equalsIgnoreCase(FlowerClient.getPrefix() + "bind");
      List<String> matches = new ArrayList<>();
      for (Module module : FlowerClient.MODULE.getModules()) {
         if (all || module.getName().toLowerCase().startsWith(typed)) {
            matches.add(module.getName());
         }
      }
      return matches.toArray(new String[0]);
   }
}
