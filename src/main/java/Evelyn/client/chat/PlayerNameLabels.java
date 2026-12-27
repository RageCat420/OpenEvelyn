package Evelyn.client.chat;

import Evelyn.client.FlowerClient;

public final class PlayerNameLabels {
   private PlayerNameLabels() {
   }

   public static String prefix(String text) {
      return prefix(text, ChatClient.isIrcUser(text));
   }

   public static String prefix(String text, boolean var1) {
      if (EnemyLabels.hasNameTagPrefix(text)) {
         return EnemyLabels.nameTagPrefix(text);
      } else if (var1) {
         String text2 = ChatClient.getIrcName(text);
         String text3 = text2.isEmpty() ? "IRC" : text2;
         String text4 = ChatClient.isIrcFriendEnabled(text) ? "§a[Friend] " : "";
         return text4 + ChatClient.getIrcColorCode(text) + "[" + text3 + "] §r";
      } else {
         return FlowerClient.FRIEND != null && FlowerClient.FRIEND.isFriend(text) ? "§a[Friend] §r" : "";
      }
   }
}
