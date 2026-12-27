package Evelyn.client.chat;

import Evelyn.client.api.utils.render.LegacyChatText;
import Evelyn.client.mod.modules.impl.hud.IrcChatHUD;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;

/** Compatibility API for the offline build, which has no IRC session or transport. */
public final class ChatClient {
   public static final String IRC_USER_COLOR_CODE = "§d";
   public static final String IRC_ADMIN_COLOR_CODE = "§c";
   public static final int IRC_ADMIN_COLOR_RGB = -43691;
   private static final String OFFLINE_MESSAGE = "§e[Chat] 当前为离线版，IRC 聊天不可用";

   private ChatClient() {
   }

   public static boolean isIrcUser(String name) {
      return false;
   }

   public static String getIrcName(String name) {
      return "";
   }

   public static String getIrcClient(String name) {
      return "evelyn";
   }

   public static boolean isIrcAdmin(String name) {
      return false;
   }

   public static boolean isIrcFriendEnabled(String name) {
      return false;
   }

   public static String getIrcColorCode(String name) {
      return IRC_USER_COLOR_CODE;
   }

   public static boolean isRegisteredUser(String name) {
      return false;
   }

   public static String getUserTagPrefix(String name) {
      return "";
   }

   public static int getIrcDisplayColor(String name, int fallbackColor) {
      return fallbackColor;
   }

   public static boolean isAdmin() {
      return false;
   }

   public static List<String> getOnlineIrcNames() {
      return List.of();
   }

   public static Map<String, IrcUserInfo> getIrcUserInfo() {
      return Map.of();
   }

   public static void init() {
      // This build has no IRC service to start.
   }

   public static void stop() {
      // This build owns no IRC connections or workers to stop.
   }

   public static void send(String message) {
      if (message != null && !message.isBlank()) {
         showOfflineMessage();
      }
   }

   public static void fetchHistory() {
      showOfflineMessage();
   }

   public static void ensureUsersPolling() {
      // Name tags still call this hook, but offline builds never poll.
   }

   private static void showOfflineMessage() {
      Minecraft mc = Minecraft.getInstance();
      if (mc != null) {
         mc.execute(() -> {
            if (!IrcChatHUD.routeMessage(OFFLINE_MESSAGE) && mc.gui != null) {
               mc.gui.getChat().addClientSystemMessage(LegacyChatText.parse(OFFLINE_MESSAGE));
            }
         });
      }
   }

   public record IrcUserInfo(String ircName, int x, int y, int z, boolean isHidden, String dim, boolean isAdmin, boolean ircFriend, String client) {
   }
}
