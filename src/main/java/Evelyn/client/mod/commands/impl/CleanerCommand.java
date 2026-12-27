package Evelyn.client.mod.commands.impl;

import Evelyn.client.FlowerClient;
import Evelyn.client.core.impl.PlayerManager;
import Evelyn.client.mod.commands.Command;
import Evelyn.client.mod.gui.windows.WindowsScreen;
import Evelyn.client.mod.gui.windows.impl.ItemSelectWindow;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.Items;

public class CleanerCommand extends Command {
   public CleanerCommand() {
      super("cleaner", "[\"\"/name/reset/clear/list] | [add/remove] [name]");
   }

   @Override
   public void runCommand(String[] array) {
      if (array.length == 0) {
         PlayerManager.screenToOpen = new WindowsScreen(new ItemSelectWindow(FlowerClient.CLEANER));
         return;
      }

      switch (array[0]) {
         case "reset":
            FlowerClient.CLEANER.clear();
            FlowerClient.CLEANER.add(Items.NETHERITE_SWORD.getDescriptionId());
            FlowerClient.CLEANER.add(Items.NETHERITE_PICKAXE.getDescriptionId());
            FlowerClient.CLEANER.add(Items.NETHERITE_HELMET.getDescriptionId());
            FlowerClient.CLEANER.add(Items.NETHERITE_CHESTPLATE.getDescriptionId());
            FlowerClient.CLEANER.add(Items.NETHERITE_LEGGINGS.getDescriptionId());
            FlowerClient.CLEANER.add(Items.NETHERITE_BOOTS.getDescriptionId());
            FlowerClient.CLEANER.add(Items.OBSIDIAN.getDescriptionId());
            FlowerClient.CLEANER.add(Items.ENDER_CHEST.getDescriptionId());
            FlowerClient.CLEANER.add(Items.ENDER_PEARL.getDescriptionId());
            FlowerClient.CLEANER.add(Items.ENCHANTED_GOLDEN_APPLE.getDescriptionId());
            FlowerClient.CLEANER.add(Items.EXPERIENCE_BOTTLE.getDescriptionId());
            FlowerClient.CLEANER.add(Items.COBWEB.getDescriptionId());
            FlowerClient.CLEANER.add(Items.POTION.getDescriptionId());
            FlowerClient.CLEANER.add(Items.SPLASH_POTION.getDescriptionId());
            FlowerClient.CLEANER.add(Items.TOTEM_OF_UNDYING.getDescriptionId());
            FlowerClient.CLEANER.add(Items.END_CRYSTAL.getDescriptionId());
            FlowerClient.CLEANER.add(Items.ELYTRA.getDescriptionId());
            FlowerClient.CLEANER.add(Items.FLINT_AND_STEEL.getDescriptionId());
            FlowerClient.CLEANER.add(Items.PISTON.getDescriptionId());
            FlowerClient.CLEANER.add(Items.STICKY_PISTON.getDescriptionId());
            FlowerClient.CLEANER.add(Items.REDSTONE_BLOCK.getDescriptionId());
            FlowerClient.CLEANER.add(Items.GLOWSTONE.getDescriptionId());
            FlowerClient.CLEANER.add(Items.RESPAWN_ANCHOR.getDescriptionId());
            FlowerClient.CLEANER.add(Items.ANVIL.getDescriptionId());
            this.sendChatMessage("§fItems list got reset");
            return;
         case "clear":
            FlowerClient.CLEANER.getList().clear();
            this.sendChatMessage("§fItems list got clear");
            return;
         case "list":
            if (FlowerClient.CLEANER.getList().isEmpty()) {
               this.sendChatMessage("§fItems list is empty");
               return;
            }
            for (String item : FlowerClient.CLEANER.getList()) {
               this.sendChatMessage("§a" + item);
            }
            return;
         case "add":
            if (array.length == 2) {
               FlowerClient.CLEANER.add(array[1]);
               String status = FlowerClient.CLEANER.inList(array[1]) ? " §ahas been added" : " §chas been removed";
               this.sendChatMessage("§f" + array[1] + status);
               return;
            }
            this.sendUsage();
            return;
         case "remove":
            if (array.length == 2) {
               FlowerClient.CLEANER.remove(array[1]);
               String status = FlowerClient.CLEANER.inList(array[1]) ? " §ahas been added" : " §chas been removed";
               this.sendChatMessage("§f" + array[1] + status);
               return;
            }
            this.sendUsage();
            return;
         default:
            if (array.length == 1) {
               String status = FlowerClient.CLEANER.inList(array[0]) ? " §ais in whitelist" : " §cisn't in whitelist";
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
      boolean all = typed.equalsIgnoreCase(FlowerClient.getPrefix() + "cleaner");
      List<String> matches = new ArrayList<>();
      for (String option : List.of("add", "remove", "list", "reset", "clear")) {
         if (all || option.toLowerCase().startsWith(typed)) {
            matches.add(option);
         }
      }
      return matches.toArray(new String[0]);
   }
}
