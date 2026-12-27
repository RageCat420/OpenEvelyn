package Evelyn.client.mod.commands.impl;

import Evelyn.client.FlowerClient;
import Evelyn.client.core.impl.PlayerNameList;
import Evelyn.client.mod.commands.Command;
import Evelyn.client.mod.modules.impl.client.ClientSetting;
import java.util.List;
import java.util.Locale;

public final class PlayerListCommand extends Command {
   private final boolean mace;

   public PlayerListCommand(boolean mace) {
      super(mace ? "macedog" : "dog", "[add/del] [name] | list | clear");
      this.mace = mace;
   }

   private PlayerNameList list() {
      return this.mace ? FlowerClient.MACE_DOG : FlowerClient.DOG;
   }

   @Override
   public void runCommand(String[] array) {
      boolean chinese = ClientSetting.INSTANCE.chinese.getValue();
      if (array.length == 1) {
         String action = array[0];
         if (action.equalsIgnoreCase("list")) {
            String label = this.mace ? "MaceDog" : "Dog";
            this.sendChatMessage("§f" + label + ": " + String.join(", ", this.list().names()));
            return;
         }

         if (action.equalsIgnoreCase("clear")) {
            this.list().clear();
            this.sendChatMessage(chinese ? "§a名单已清空" : "§aList cleared");
            return;
         }
      }

      if (array.length != 2) {
         this.sendUsage();
         return;
      }

      try {
         String action = array[0].toLowerCase(Locale.ROOT);
         boolean changed;
         if (action.equals("add")) {
            changed = this.list().add(array[1]);
         } else if (action.equals("del") || action.equals("remove")) {
            changed = this.list().remove(array[1]);
         } else {
            this.sendUsage();
            return;
         }

         String result = changed
            ? (chinese ? " §a名单已更新" : " §aList updated")
            : (chinese ? " §7名单未改变" : " §7List unchanged");
         this.sendChatMessage("§f" + array[1] + result);
      } catch (RuntimeException error) {
         this.sendChatMessage(chinese ? "§c名单保存失败，请检查日志" : "§cCould not save list; check the log");
         error.printStackTrace();
      }
   }

   @Override
   public String[] getAutocorrect(int arg, List<String> list) {
      if (arg == 1) {
         return new String[]{"add", "del", "list", "clear"};
      }

      if (arg == 2 && !list.isEmpty()) {
         if (list.get(0).equalsIgnoreCase("del")) {
            return this.list().names().toArray(String[]::new);
         }

         if (mc.level != null) {
            return mc.level.players().stream().map(player -> player.getGameProfile().name()).toArray(String[]::new);
         }
      }

      return null;
   }
}
