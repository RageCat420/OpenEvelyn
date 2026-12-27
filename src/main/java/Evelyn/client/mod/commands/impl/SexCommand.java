package Evelyn.client.mod.commands.impl;

import Evelyn.client.chat.ChatClient;
import Evelyn.client.mod.commands.Command;
import java.util.List;

public class SexCommand extends Command {
   public SexCommand() {
      super("sex", "<IRCName>");
   }

   @Override
   public void runCommand(String[] parameters) {
      if (parameters.length == 0) {
         this.sendUsage();
      } else {
         String target = String.join(" ", parameters);
         ChatClient.send(";sex " + target);
      }
   }

   @Override
   public String[] getAutocorrect(int count, List<String> separated) {
      return count >= 1 ? ChatClient.getOnlineIrcNames().stream().filter(n -> n != null && !n.isEmpty()).toArray(String[]::new) : new String[0];
   }
}
