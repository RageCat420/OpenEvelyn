package Evelyn.client.mod.commands.impl;

import Evelyn.client.FlowerClient;
import Evelyn.client.core.impl.ConfigManager;
import Evelyn.client.mod.commands.Command;
import java.util.List;

public class ReloadCommand extends Command {
   public ReloadCommand() {
      super("reload", "");
   }

   @Override
   public void runCommand(String[] array) {
      this.sendChatMessage("§fReloading..");
      FlowerClient.CONFIG = new ConfigManager();
      FlowerClient.CONFIG.load();
      FlowerClient.CLEANER.read();
      FlowerClient.XRAY.read();
      FlowerClient.TRADE.read();
      FlowerClient.FRIEND.read();
   }

   @Override
   public String[] getAutocorrect(int count, List<String> list) {
      return null;
   }
}
