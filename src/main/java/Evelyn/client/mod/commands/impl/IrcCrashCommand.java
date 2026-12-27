package Evelyn.client.mod.commands.impl;

import Evelyn.client.chat.ChatClient;
import Evelyn.client.mod.commands.Command;
import java.util.List;

public class IrcCrashCommand extends Command {
   public IrcCrashCommand() {
      super("crash", "<IRC名>");
   }

   @Override
   public void runCommand(String[] parameters) {
      if (parameters.length == 0) {
         this.sendUsage();
      } else if (!ChatClient.isAdmin()) {
         this.sendChatMessage("§c[IRC] 权限不足：需要 Admin 权限");
      } else {
         String target = String.join(" ", parameters);
         ChatClient.send(";crash " + target);
      }
   }

   @Override
   public String[] getAutocorrect(int count, List<String> separated) {
      return count >= 1 ? ChatClient.getOnlineIrcNames().stream().filter(n -> n != null && !n.isEmpty()).toArray(String[]::new) : new String[0];
   }
}
