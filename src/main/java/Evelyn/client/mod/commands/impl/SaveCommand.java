package Evelyn.client.mod.commands.impl;

import Evelyn.client.FlowerClient;
import Evelyn.client.core.Manager;
import Evelyn.client.core.impl.ConfigManager;
import Evelyn.client.mod.commands.Command;
import java.io.File;
import java.util.List;

public class SaveCommand extends Command {
   public SaveCommand() {
      super("save", "[binds/module/all] <name>");
   }

   @Override
   public void runCommand(String[] array) {
      if (array.length == 0) {
         this.sendChatMessage("§fSaving..");
         FlowerClient.save();
         return;
      }

      String mode = array[0].toLowerCase();
      if (mode.equals("binds")) {
         if (array.length < 2) {
            this.sendUsage();
            return;
         }
         this.saveNamed(array[1], "Binds", "§fSaving binds config named §b", "§aBind config saved: §f", FlowerClient.CONFIG::saveBinds);
         return;
      }

      if (mode.equals("module")) {
         if (array.length < 2) {
            this.sendUsage();
            return;
         }
         this.saveNamed(array[1], "Modules", "§fSaving module config named §b", "§aModule config saved: §f", FlowerClient.CONFIG::saveModules);
         return;
      }

      if (mode.equals("all")) {
         if (array.length < 2) {
            this.sendUsage();
            return;
         }
         this.saveNamed(array[1], "All", "§fSaving all config named §b", "§aAll config saved: §f", FlowerClient::save);
         return;
      }

      this.sendUsage();
   }

   private void saveNamed(String name, String folder, String startMessage, String doneMessage, Runnable saveAction) {
      this.sendChatMessage(startMessage + name);
      this.ensureFolder("cfg" + File.separator + folder);
      File file = Manager.getFile("cfg" + File.separator + folder + File.separator + name + ".cfg");
      File previous = ConfigManager.options;
      try {
         ConfigManager.options = file;
         saveAction.run();
      } finally {
         ConfigManager.options = previous;
      }
      this.sendChatMessage(doneMessage + name);
   }

   @Override
   public String[] getAutocorrect(int count, List<String> list) {
      if (count == 1) {
         return new String[]{"binds", "module", "all"};
      }

      if (count == 2) {
         if (list.size() < 2) {
            return null;
         }

         String mode = list.get(1).toLowerCase();
         if (mode.equals("binds")) {
            return this.listConfigs("Binds");
         }
         if (mode.equals("module")) {
            return this.listConfigs("Modules");
         }
         if (mode.equals("all")) {
            return this.listConfigs("All");
         }
      }
      return null;
   }

   private void ensureFolder(String text) {
      File file = Manager.getFile(text);
      if (!file.exists()) {
         file.mkdirs();
      }
   }

   private String[] listConfigs(String folder) {
      File file = Manager.getFile("cfg" + File.separator + folder);
      if (!file.exists() || !file.isDirectory()) {
         return null;
      }

      File[] files = file.listFiles((dir, name) -> name.endsWith(".cfg"));
      if (files == null || files.length == 0) {
         return null;
      }

      String[] names = new String[files.length];
      for (int i = 0; i < files.length; i++) {
         String fileName = files[i].getName();
         names[i] = fileName.substring(0, fileName.length() - 4);
      }
      return names;
   }
}
