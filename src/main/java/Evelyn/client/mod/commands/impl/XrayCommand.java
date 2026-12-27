package Evelyn.client.mod.commands.impl;

import Evelyn.client.FlowerClient;
import Evelyn.client.core.impl.PlayerManager;
import Evelyn.client.mod.commands.Command;
import Evelyn.client.mod.gui.windows.WindowsScreen;
import Evelyn.client.mod.gui.windows.impl.ItemSelectWindow;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

public class XrayCommand extends Command {

   public XrayCommand() {
      super("xray", "[\"\"/name/reset/clear/list] | [add/remove] [name]");
   }

   @Override
   public void runCommand(String[] array) {
      if (array.length == 0) {
         PlayerManager.screenToOpen = new WindowsScreen(new ItemSelectWindow(FlowerClient.XRAY));
         return;
      }

      switch (array[0]) {
         case "reset":
            FlowerClient.XRAY.clear();
            FlowerClient.XRAY.add(Blocks.DIAMOND_ORE.getDescriptionId());
            FlowerClient.XRAY.add(Blocks.DEEPSLATE_DIAMOND_ORE.getDescriptionId());
            FlowerClient.XRAY.add(Blocks.GOLD_ORE.getDescriptionId());
            FlowerClient.XRAY.add(Blocks.NETHER_GOLD_ORE.getDescriptionId());
            FlowerClient.XRAY.add(Blocks.IRON_ORE.getDescriptionId());
            FlowerClient.XRAY.add(Blocks.DEEPSLATE_IRON_ORE.getDescriptionId());
            FlowerClient.XRAY.add(Blocks.REDSTONE_ORE.getDescriptionId());
            FlowerClient.XRAY.add(Blocks.EMERALD_ORE.getDescriptionId());
            FlowerClient.XRAY.add(Blocks.DEEPSLATE_EMERALD_ORE.getDescriptionId());
            FlowerClient.XRAY.add(Blocks.DEEPSLATE_REDSTONE_ORE.getDescriptionId());
            FlowerClient.XRAY.add(Blocks.COAL_ORE.getDescriptionId());
            FlowerClient.XRAY.add(Blocks.DEEPSLATE_COAL_ORE.getDescriptionId());
            FlowerClient.XRAY.add(Blocks.ANCIENT_DEBRIS.getDescriptionId());
            FlowerClient.XRAY.add(Blocks.NETHER_QUARTZ_ORE.getDescriptionId());
            FlowerClient.XRAY.add(Blocks.LAPIS_ORE.getDescriptionId());
            FlowerClient.XRAY.add(Blocks.DEEPSLATE_LAPIS_ORE.getDescriptionId());
            this.sendChatMessage("§fBlocks list got reset");
            return;
         case "clear":
            FlowerClient.XRAY.clear();
            this.sendChatMessage("§fBlocks list got clear");
            return;
         case "list":
            if (FlowerClient.XRAY.getList().isEmpty()) {
               this.sendChatMessage("§fBlocks list is empty");
               return;
            }
            for (String block : FlowerClient.XRAY.getList()) {
               this.sendChatMessage("§a" + block);
            }
            return;
         case "add":
            if (array.length == 2) {
               FlowerClient.XRAY.add(array[1]);
               String status = FlowerClient.XRAY.inWhitelist(array[1]) ? " §ahas been added" : " §chas been removed";
               this.sendChatMessage("§f" + array[1] + status);
               return;
            }
            this.sendUsage();
            return;
         case "remove":
            if (array.length == 2) {
               FlowerClient.XRAY.remove(array[1]);
               String status = FlowerClient.XRAY.inWhitelist(array[1]) ? " §ahas been added" : " §chas been removed";
               this.sendChatMessage("§f" + array[1] + status);
               return;
            }
            this.sendUsage();
            return;
         default:
            if (array.length == 1) {
               String status = FlowerClient.XRAY.inWhitelist(array[0]) ? " §ais in whitelist" : " §cisn't in whitelist";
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
      boolean all = typed.equalsIgnoreCase(FlowerClient.getPrefix() + "xray");
      List<String> matches = new ArrayList<>();
      for (String option : List.of("add", "remove", "list", "reset", "clear")) {
         if (all || option.toLowerCase().startsWith(typed)) {
            matches.add(option);
         }
      }
      return matches.toArray(new String[0]);
   }
}
