package Evelyn.client.core.impl;

import Evelyn.client.core.Manager;
import Evelyn.client.mod.modules.impl.misc.Friend;
import Evelyn.client.mod.modules.impl.misc.IRC;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import net.minecraft.world.entity.player.Player;
import org.apache.commons.io.IOUtils;

public class FriendManager extends Manager {
   public final ArrayList<String> friendList = new ArrayList<>();
   public static boolean a;

   private final boolean localOnly;

   public FriendManager() {
      this(false);
   }

   public FriendManager(boolean localOnly) {
      this.localOnly = localOnly;
      this.read();
   }

   public boolean contains(String name) {
      if (name == null) {
         return false;
      }

      for (String friend : this.friendList) {
         if (friend.equalsIgnoreCase(name)) {
            return true;
         }
      }

      return false;
   }

   public boolean isFriend(String name) {
      if (this.localOnly) {
         return this.contains(name);
      }
      if (IRC.shouldProtectIrcUser(name)) {
         return true;
      } else {
         boolean localIsTeammate = mc.player != null && Friend.INSTANCE != null && Friend.INSTANCE.isHardcodedFriend(mc.player.getGameProfile().name());
         if (!localIsTeammate && Friend.INSTANCE != null && Friend.INSTANCE.isHardcodedFriend(name)) {
            return true;
         } else {
            return Friend.INSTANCE != null && Friend.INSTANCE.isEnabled() ? this.contains(name) : false;
         }
      }
   }

   public boolean isFriend(Player entity) {
      return this.isFriend(entity.getGameProfile().name());
   }

   public void remove(String name) {
      this.friendList.remove(name);
   }

   public void add(String name) {
      if (!this.friendList.contains(name)) {
         this.friendList.add(name);
      }
   }

   public void friend(Player entity) {
      this.friend(entity.getGameProfile().name());
   }

   public void friend(String name) {
      if (this.friendList.contains(name)) {
         this.friendList.remove(name);
      } else {
         this.friendList.add(name);
      }
      if (this.localOnly) {
         this.save();
      }
   }

   public void read() {
      boolean var1 = XrayManager.a;

      try {
         File file = getFile("friends.txt");
         if (!file.exists()) {
            return;
         }

         for (String text : IOUtils.readLines(new FileInputStream(file), StandardCharsets.UTF_8)) {
            this.add(text);
            if (var1 || var1) {
               break;
            }
         }
      } catch (Exception error) {
         error.printStackTrace();
      }
   }

   public void save() {
      boolean var1 = XrayManager.a;

      try {
         File file = getFile("friends.txt");
         PrintWriter printWriter = new PrintWriter(new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8));

         for (String text : this.friendList) {
            if (var1) {
               return;
            }

            printWriter.println(text);
            if (var1) {
               a = !a;
               break;
            }
         }

         printWriter.close();
      } catch (Exception error) {
         error.printStackTrace();
         System.out.println("[HoPRC] Failed to save friends");
      }
   }

   public int getFriendCount() {
      return this.friendList.size();
   }

   public void clear() {
      this.friendList.clear();
   }



   
}
