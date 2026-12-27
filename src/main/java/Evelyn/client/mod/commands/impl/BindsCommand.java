package Evelyn.client.mod.commands.impl;

import Evelyn.client.FlowerClient;
import Evelyn.client.mod.commands.Command;
import Evelyn.client.mod.modules.Module;
import java.util.ArrayList;
import java.util.List;

public class BindsCommand extends Command {
   public BindsCommand() {
      super("binds", "");
   }

   @Override
   public void runCommand(String[] array) {
      List<String> binds = new ArrayList<>();
      for (Module module : FlowerClient.MODULE.getModules()) {
         if (module.getBindSetting().getValue() != -1) {
            binds.add("§f" + module.getDisplayName() + " §7- §r" + module.getBindSetting().getKeyString());
         }
      }

      StringBuilder builder = new StringBuilder();
      int count = 0;
      for (String text : binds) {
         if (count == 0) {
            builder = new StringBuilder(text);
         } else {
            builder.append("§7, ").append(text);
         }

         if (++count >= 3) {
            this.sendChatMessage(builder.toString());
            count = 0;
         }
      }

      if (count > 0) {
         this.sendChatMessage(builder.toString());
      }
   }

   @Override
   public String[] getAutocorrect(int count, List<String> list) {
      return null;
   }
}
