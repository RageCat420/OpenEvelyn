package Evelyn.client.mod.commands.impl;

import Evelyn.client.FlowerClient;
import Evelyn.client.core.impl.CommandManager;
import Evelyn.client.mod.commands.Command;
import Evelyn.client.mod.modules.impl.misc.Friend;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public class FriendCommand extends Command {
   public FriendCommand() {
      super("friend", "[list] | [add/del] [name]");
   }

   @Override
   public void runCommand(String[] array) {
      if (array.length == 0) {
         this.sendUsage();
         return;
      }

      String action = array[0].toLowerCase();
      switch (action) {
         case "list":
            this.listFriends();
            return;
         case "add":
            this.addFriend(array);
            return;
         case "del":
            this.removeFriend(array);
            return;
         default:
            if (array.length == 1) {
               String name = array[0];
               String status = FlowerClient.FRIEND.isFriend(name) ? " §ais friended" : " §cisn't friended";
               this.sendChatMessage("§f" + name + status);
               return;
            }
            this.sendUsage();
      }
   }

   private void listFriends() {
      if (FlowerClient.FRIEND.friendList.isEmpty()) {
         this.sendChatMessage("§fFriends list is empty");
         return;
      }

      List<String> friends = new ArrayList<>(FlowerClient.FRIEND.friendList);
      StringBuilder builder = new StringBuilder("§eFriends §a");
      for (int i = 0; i < friends.size(); i++) {
         if (i > 0) {
            builder.append(", ");
         }
         builder.append(friends.get(i));
         if ((i + 1) % 4 == 0 || i == friends.size() - 1) {
            this.sendChatMessage(builder.toString());
            builder = new StringBuilder("§a");
         }
      }
   }

   private void addFriend(String[] array) {
      if (array.length != 2) {
         this.sendUsage();
         return;
      }

      String name = array[1];
      if (FlowerClient.FRIEND.isFriend(name)) {
         this.sendChatMessage("§f" + name + " §eis already a friend");
         return;
      }

      FlowerClient.FRIEND.add(name);
      if (Friend.INSTANCE != null && Friend.INSTANCE.isOn()) {
         this.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0F, 1.2F);
      }
      CommandManager.sendMessage("§d♡ §a已添加好友§f: " + name + " §d♡ ﾐャ~");
      if (Friend.INSTANCE != null && Friend.INSTANCE.shouldSendMessage()) {
         Friend.INSTANCE.scheduleFriendMessage(name, true);
      }
   }

   private void removeFriend(String[] array) {
      if (array.length != 2) {
         this.sendUsage();
         return;
      }

      String name = array[1];
      if (!FlowerClient.FRIEND.isFriend(name)) {
         this.sendChatMessage("§f" + name + " §ewas not a friend");
         return;
      }

      FlowerClient.FRIEND.remove(name);
      if (Friend.INSTANCE != null && Friend.INSTANCE.isOn()) {
         this.playSound(SoundEvents.ITEM_BREAK.value(), 1.0F, 0.8F);
      }
      CommandManager.sendMessage("§7✖ §c已移除好友§f: " + name + " §7✖ 呜呜...");
      if (Friend.INSTANCE != null && Friend.INSTANCE.shouldSendMessage()) {
         Friend.INSTANCE.scheduleFriendMessage(name, false);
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
         boolean all = typed.equalsIgnoreCase(FlowerClient.getPrefix() + "friend");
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

         if (action.equals("del")) {
            return FlowerClient.FRIEND.friendList.stream().filter(name -> name.toLowerCase().startsWith(typed)).toArray(String[]::new);
         }
      }

      return null;
   }
}
