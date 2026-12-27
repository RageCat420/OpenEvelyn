package Evelyn.client.mod.commands.impl;

import Evelyn.client.FlowerClient;
import Evelyn.client.core.impl.PlayerManager;
import Evelyn.client.mod.commands.Command;
import Evelyn.client.mod.gui.windows.WindowsScreen;
import Evelyn.client.mod.gui.windows.impl.ItemSelectWindow;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.Items;

public class TradeCommand extends Command {

   public TradeCommand() {
      super("trade", "[\"\"/name/reset/clear/list] | [add/remove] [name]");
   }

   @Override
   public void runCommand(String[] array) {
      if (array.length == 0) {
         PlayerManager.screenToOpen = new WindowsScreen(new ItemSelectWindow(FlowerClient.TRADE));
         return;
      }

      switch (array[0]) {
         case "reset":
            FlowerClient.TRADE.clear();
            FlowerClient.TRADE.add(Items.ENCHANTED_BOOK.getDescriptionId());
            FlowerClient.TRADE.add(Items.DIAMOND_BLOCK.getDescriptionId());
            this.sendChatMessage("§fItems list got reset");
            return;
         case "clear":
            FlowerClient.TRADE.clear();
            this.sendChatMessage("§fItems list got clear");
            return;
         case "list":
            if (FlowerClient.TRADE.getList().isEmpty()) {
               this.sendChatMessage("§fItems list is empty");
               return;
            }
            for (String item : FlowerClient.TRADE.getList()) {
               this.sendChatMessage("§a" + item);
            }
            return;
         case "add":
            if (array.length == 2) {
               FlowerClient.TRADE.add(array[1]);
               String status = FlowerClient.TRADE.inWhitelist(array[1]) ? " §ahas been added" : " §chas been removed";
               this.sendChatMessage("§f" + array[1] + status);
               return;
            }
            this.sendUsage();
            return;
         case "remove":
            if (array.length == 2) {
               FlowerClient.TRADE.remove(array[1]);
               String status = FlowerClient.TRADE.inWhitelist(array[1]) ? " §ahas been added" : " §chas been removed";
               this.sendChatMessage("§f" + array[1] + status);
               return;
            }
            this.sendUsage();
            return;
         default:
            if (array.length == 1) {
               String status = FlowerClient.TRADE.inWhitelist(array[0]) ? " §ais in whitelist" : " §cisn't in whitelist";
               this.sendChatMessage("§f" + array[0] + status);
               return;
            }
            this.sendUsage();
      }
   }

   @Override
   public String[] getAutocorrect(int count, List<String> list) {
      if (count != 1) {
         return null;
      }

      String typed = list.getLast().toLowerCase();
      boolean all = typed.equalsIgnoreCase(FlowerClient.getPrefix() + "trade");
      List<String> matches = new ArrayList<>();
      for (String option : List.of("add", "remove", "list", "reset", "clear")) {
         if (all || option.toLowerCase().startsWith(typed)) {
            matches.add(option);
         }
      }
      return matches.toArray(new String[0]);
   }
}
