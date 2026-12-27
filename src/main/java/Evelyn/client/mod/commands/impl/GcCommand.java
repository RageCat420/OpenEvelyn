package Evelyn.client.mod.commands.impl;

import Evelyn.client.mod.commands.Command;
import java.util.List;

public class GcCommand extends Command {
   private static final String a;

   public GcCommand() {
      super(a, "");
   }

   @Override
   public void runCommand(String[] array) {
      System.gc();
   }

   @Override
   public String[] getAutocorrect(int var1, List<String> list) {
      return null;
   }



   
   
   static {
      a = "gc";
   }
}
