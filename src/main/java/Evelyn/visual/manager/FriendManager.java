package Evelyn.visual.manager;

import Evelyn.client.FlowerClient;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import net.minecraft.world.entity.player.Player;

public final class FriendManager {
   public static final FriendManager INSTANCE = new FriendManager();
   private final Set<String> friends = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
   private final Map<String, String> aliases = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
   public static boolean a;

   private FriendManager() {
   }

   public boolean isFriend(Player targetPlayer) {
      String text = targetPlayer.getGameProfile().name();
      return text != null && (this.friends.contains(text) || FlowerClient.FRIEND != null && FlowerClient.FRIEND.isFriend(text));
   }

   public boolean isFriend(String text) {
      return text != null && (this.friends.contains(text) || FlowerClient.FRIEND != null && FlowerClient.FRIEND.isFriend(text));
   }

   public boolean add(String text) {
      return text != null && !text.isBlank() ? this.friends.add(text.trim()) : false;
   }

   public boolean remove(String text) {
      if (text != null && this.friends.remove(text)) {
         this.aliases.remove(text);
         return true;
      } else {
         return false;
      }
   }

   public void clear() {
      this.friends.clear();
      this.aliases.clear();
   }

   public List<String> all() {
      return List.copyOf(this.friends);
   }

   public List<FriendManager.Friend> entries() {
      return this.friends.stream().map(text -> new FriendManager.Friend(text, this.aliases.get(text))).toList();
   }

   public boolean setAlias(String text, String text2) {
      if (this.isFriend(text) && text2 != null && !text2.isBlank()) {
         this.aliases.put(text, text2.trim());
         return true;
      } else {
         return false;
      }
   }

   public String alias(String text) {
      return text == null ? null : this.aliases.get(text);
   }

   public record Friend(String name, String alias) {
   }
}
