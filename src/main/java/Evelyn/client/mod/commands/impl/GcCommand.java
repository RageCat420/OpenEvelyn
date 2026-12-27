package Evelyn.client.mod.commands.impl;

import Evelyn.client.mod.commands.Command;
import java.util.List;

public class GcCommand extends Command {
   private static final String COMMAND_NAME;

   public GcCommand() {
      super(COMMAND_NAME, "");
   }

   @Override
   public void runCommand(String[] array) {
      System.gc();
   }

   @Override
   public String[] getAutocorrect(int count, List<String> list) {
      return null;
   }



   
   
   static {
      COMMAND_NAME = "gc";
   }
}
