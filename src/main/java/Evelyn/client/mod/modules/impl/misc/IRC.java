package Evelyn.client.mod.modules.impl.misc;

import Evelyn.client.chat.ChatClient;
import Evelyn.client.core.impl.CommandManager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;

public class IRC extends Module {
   public static IRC INSTANCE;
   private static final long a = 15000L;
   private static long b = 0L;
   public final BooleanSetting ircFriend = this.add(new BooleanSetting("IrcFriend", true));
   private final BooleanSetting hideAdmin = this.add(new BooleanSetting("HideAdmin", false, () -> ChatClient.isAdmin()));
   private final BooleanSetting chatHide = this.add(new BooleanSetting("ChatHide", false, () -> ChatClient.isAdmin()));

   public IRC() {
      super("IRC", Module.Category.Misc);
      this.setChinese("IRC");
      INSTANCE = this;
      this.state = true;
      this.ircFriend.injectTask(() -> {
         if (!this.ircFriend.getValue()) {
            a("disabled IrcFriend");
         } else {
            CommandManager.sendMessage("§a[IRC] IrcFriend enabled");
         }
      });
      this.hideAdmin.injectTask(() -> {
         if (this.hideAdmin.getValue() && !ChatClient.isAdmin()) {
            this.hideAdmin.setValueWithoutTask(false);
            CommandManager.sendMessage("§c[IRC] Only Admin can enable HideAdmin");
         }
      });
      this.chatHide.injectTask(() -> {
         if (this.chatHide.getValue() && !ChatClient.isAdmin()) {
            this.chatHide.setValueWithoutTask(false);
            CommandManager.sendMessage("§c[IRC] Only Admin can enable ChatHide");
         }
      });
   }

   public static boolean isIrcFriendOn() {
      return isLocalIrcFriendEnabled();
   }

   public static boolean isLocalIrcFriendEnabled() {
      return (INSTANCE == null || INSTANCE.isOn() && INSTANCE.ircFriend.getValue());
   }

   public static boolean isIrcFriendCooldownActive() {
      return System.currentTimeMillis() < b;
   }

   public static long ircFriendCooldownRemainingMs() {
      return Math.max(0L, b - System.currentTimeMillis());
   }

   public static boolean shouldProtectIrcUser(String text) {
      return ChatClient.isIrcUser(text) && ChatClient.isIrcFriendEnabled(text) && (isLocalIrcFriendEnabled() || isIrcFriendCooldownActive());
   }

   public static String ircStatusPrefix(String text3) {
      if (!ChatClient.isIrcUser(text3)) {
         return "";
      }

      String text4 = ChatClient.getIrcName(text3);
      String text6 = text4.isEmpty() ? "IRC" : text4;
      String text = ChatClient.getIrcClient(text3);
      String text2 = text.isEmpty() ? "" : "§d[" + text + "] ";
      String text5 = ChatClient.isIrcFriendEnabled(text3) ? "§a[Friend] " : "";
      return text5 + text2 + ChatClient.getIrcColorCode(text3) + "[" + text6 + "] §r";
   }

   private static void a(String text) {
      b = Math.max(b, System.currentTimeMillis() + 15000L);
      String text2 = "[IRC] " + text + "; IrcFriend protection cooldown: 15s";
      CommandManager.sendMessage("§e" + text2);
      ChatClient.send(text2);
   }

   public static boolean isHideAdmin() {
      return INSTANCE != null && INSTANCE.hideAdmin.getValue() && ChatClient.isAdmin();
   }

   public static boolean isChatHide() {
      return INSTANCE != null && INSTANCE.chatHide.getValue() && ChatClient.isAdmin();
   }

   @Override
   public void toggle() {
      if (this.isOn()) {
         a("disabled IRC");
      }

      super.toggle();
   }

   @Override
   public String flowerConfigClassId() {
      return "IrcModule";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.ircFriend == setting) {
         return "ircFriend";
      } else if (this.hideAdmin == setting) {
         return "hideAdmin";
      } else {
         return this.chatHide == setting ? "chatHide" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
