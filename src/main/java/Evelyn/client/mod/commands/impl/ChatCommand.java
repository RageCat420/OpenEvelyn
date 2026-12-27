package Evelyn.client.mod.commands.impl;

import Evelyn.client.chat.ChatClient;
import Evelyn.client.mod.commands.Command;
import java.util.List;

public class ChatCommand extends Command {
   public ChatCommand() {
      super("chat", "<消息内容>");
   }

   @Override
   public void runCommand(String[] array) {
      if (array.length == 0) {
         this.sendUsage();
      } else {
         ChatClient.send(String.join(" ", array));
      }
   }

   @Override
   public String[] getAutocorrect(int count, List<String> list) {
      return new String[0];
   }
}
