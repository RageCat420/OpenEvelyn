package Evelyn.client.mod.commands.impl;

import Evelyn.client.mod.commands.Command;
import Evelyn.client.mod.modules.impl.client.ClientSetting;
import java.util.List;

public class PrefixCommand extends Command {
   public PrefixCommand() {
      super("prefix", "[prefix]");
   }

   @Override
   public void runCommand(String[] array) {
      if (array.length == 0) {
         this.sendUsage();
         return;
      }

      if (array[0].startsWith("/")) {
         this.sendChatMessage("§fPlease specify a valid §bprefix.");
         return;
      }

      ClientSetting.INSTANCE.prefix.setValue(array[0]);
      this.sendChatMessage("§bPrefix §fset to §e" + array[0]);
   }

   @Override
   public String[] getAutocorrect(int count, List<String> list) {
      return null;
   }
}
