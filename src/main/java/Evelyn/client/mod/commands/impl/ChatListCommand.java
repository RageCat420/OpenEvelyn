package Evelyn.client.mod.commands.impl;

import Evelyn.client.chat.ChatClient;
import Evelyn.client.mod.commands.Command;
import java.util.List;

public class ChatListCommand extends Command {
   private static final String a;

   public ChatListCommand() {
      super(a, "");
   }

   @Override
   public void runCommand(String[] array) {
      ChatClient.fetchHistory();
   }

   @Override
   public String[] getAutocorrect(int var1, List<String> list) {
      return new String[0];
   }



   
   
   static {
      a = "chatlist";
   }
}
