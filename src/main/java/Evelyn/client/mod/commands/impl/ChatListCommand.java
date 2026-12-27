package Evelyn.client.mod.commands.impl;

import Evelyn.client.chat.ChatClient;
import Evelyn.client.mod.commands.Command;
import java.util.List;

public class ChatListCommand extends Command {
   private static final String COMMAND_NAME;

   public ChatListCommand() {
      super(COMMAND_NAME, "");
   }

   @Override
   public void runCommand(String[] array) {
      ChatClient.fetchHistory();
   }

   @Override
   public String[] getAutocorrect(int count, List<String> list) {
      return new String[0];
   }



   
   
   static {
      COMMAND_NAME = "chatlist";
   }
}
