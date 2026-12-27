package Evelyn.client.mod.commands.impl;

import Evelyn.client.FlowerClient;
import Evelyn.client.core.impl.CommandManager;
import Evelyn.client.mod.commands.Command;
import Evelyn.client.mod.modules.impl.misc.PearlRun;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public class PearlWhitelistCommand extends Command {
   public PearlWhitelistCommand() {
      super("pearlwl", "[list] | [add/del] [name]");
   }

   @Override
   public void runCommand(String[] array) {
      if (array.length == 0) {
         this.sendUsage();
         return;
      }

      if (PearlRun.INSTANCE == null) {
         CommandManager.sendMessage("§cPearlRun module is not initialized!");
         return;
      }

      List<String> whitelist = PearlRun.INSTANCE.whitelist;
      switch (array[0].toLowerCase()) {
         case "list":
            if (whitelist.isEmpty()) {
               this.sendChatMessage("§fPearl Whitelist is empty");
               return;
            }
            this.sendChatMessage("§ePearl Whitelist: §a" + String.join(", ", whitelist));
            return;
         case "add":
            if (array.length != 2) {
               this.sendUsage();
               return;
            }

            String added = array[1];
            if (whitelist.contains(added)) {
               this.sendChatMessage("§f" + added + " §eis already in the whitelist");
               return;
            }

            whitelist.add(added);
            PearlRun.INSTANCE.saveWhitelist();
            this.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0F, 1.2F);
            CommandManager.sendMessage("§d✿ §a已添加珍珠白名单§f: " + added + " §d✿");
            return;
         case "del":
            if (array.length != 2) {
               this.sendUsage();
               return;
            }

            String removed = array[1];
            if (!whitelist.contains(removed)) {
               this.sendChatMessage("§f" + removed + " §ewas not in the whitelist");
               return;
            }

            whitelist.remove(removed);
            PearlRun.INSTANCE.saveWhitelist();
            this.playSound(SoundEvents.ITEM_BREAK.value(), 1.0F, 0.8F);
            CommandManager.sendMessage("§7✖ §c已移除珍珠白名单§f: " + removed + " §7✖");
            return;
         default:
            if (array.length == 1) {
               String status = whitelist.contains(array[0]) ? " §ais in pearl whitelist" : " §cisn't in pearl whitelist";
               this.sendChatMessage("§f" + array[0] + status);
               return;
            }
            this.sendUsage();
      }
   }

   private void playSound(SoundEvent soundEvent, float volume, float pitch) {
      if (mc.level != null && mc.player != null) {
         mc.level.playSound(mc.player, mc.player.blockPosition(), soundEvent, SoundSource.PLAYERS, volume, pitch);
      }
   }

   @Override
   public String[] getAutocorrect(int count, List<String> list) {
      if (list.isEmpty()) {
         return null;
      }

      String typed = list.get(list.size() - 1).toLowerCase();
      if (count == 1) {
         boolean all = typed.equalsIgnoreCase(FlowerClient.getPrefix() + "pearlwl");
         List<String> matches = new ArrayList<>();
         for (String option : List.of("add", "del", "list")) {
            if (all || option.startsWith(typed)) {
               matches.add(option);
            }
         }
         return matches.toArray(new String[0]);
      }

      if (count == 2) {
         String action = list.get(0).toLowerCase();
         if (action.equals("add") && mc.level != null) {
            return mc.level.players()
               .stream()
               .map(player -> player.getGameProfile().name())
               .filter(name -> name.toLowerCase().startsWith(typed))
               .toArray(String[]::new);
         }

         if (action.equals("del") && PearlRun.INSTANCE != null) {
            return PearlRun.INSTANCE.whitelist.stream().filter(name -> name.toLowerCase().startsWith(typed)).toArray(String[]::new);
         }
      }

      return null;
   }
}
