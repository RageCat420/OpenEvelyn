package Evelyn.client.mod.commands.impl;

import Evelyn.client.FlowerClient;
import Evelyn.client.core.Manager;
import Evelyn.client.mod.commands.Command;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;

public class KitCommand extends Command {
   public KitCommand() {
      super("kit", "[list] | [create/delete] [name]");
   }

   @Override
   public void runCommand(String[] parameters) {
      if (parameters.length == 0) {
         this.sendUsage();
      } else {
         String text = parameters[0];
         switch (text) {
            case "list":
               if (parameters.length == 1) {
                  try {
                     for (File file : Manager.getFolder().listFiles()) {
                        if (file.getName().endsWith(".kit")) {
                           String name = file.getName();
                           this.sendChatMessage("Kit: [" + name.substring(0, name.length() - 4) + "]");
                        }
                     }
                  } catch (Exception error3) {
                     error3.printStackTrace();
                  }

                  return;
               }

               this.sendUsage();
               return;
            case "create":
               if (parameters.length != 2) {
                  this.sendUsage();
                  return;
               }

               if (mc.player == null) {
                  return;
               }

               try {
                  File file = Manager.getFile(parameters[1] + ".kit");
                  PrintWriter printwriter = new PrintWriter(new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8));

                  for (int i = 0; i < 40; i++) {
                     printwriter.println(i + ":" + BuiltInRegistries.ITEM.getKey(mc.player.getInventory().getItem(i).getItem()).toString());
                  }

                  printwriter.close();
                  this.sendChatMessage("§fKit [" + parameters[1] + "] created (Saved Inventory & Armor - No Offhand)");
               } catch (Exception error) {
                  this.sendChatMessage("§fKit [" + parameters[1] + "] create failed");
                  error.printStackTrace();
               }

               return;
            case "delete":
               if (parameters.length == 2) {
                  try {
                     File file = Manager.getFile(parameters[1] + ".kit");
                     if (file.exists()) {
                        file.delete();
                     }

                     this.sendChatMessage("§fKit [" + parameters[1] + "] removed");
                  } catch (Exception error2) {
                     error2.printStackTrace();
                  }

                  return;
               }

               this.sendUsage();
               return;
            default:
               this.sendUsage();
         }
      }
   }

   @Override
   public String[] getAutocorrect(int count, List<String> seperated) {
      if (count != 1) {
         return null;
      }

      String input = seperated.getLast().toLowerCase();
      List<String> correct = new ArrayList<>();

      for (String x : List.of("list", "create", "delete")) {
         if (input.equalsIgnoreCase(FlowerClient.getPrefix() + "kit") || x.toLowerCase().startsWith(input)) {
            correct.add(x);
         }
      }

      int numCmds = correct.size();
      String[] commands = new String[numCmds];
      int i = 0;

      for (String xx : correct) {
         commands[i++] = xx;
      }

      return commands;
   }
}
