package Evelyn.client.mod.modules.impl.misc;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.SendMessageEvent;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.StringSetting;

public class ChatPrefix extends Module {
   public static ChatPrefix INSTANCE;
   private final StringSetting message = this.add(new StringSetting("Text", "FlowerClient"));

   public ChatPrefix() {
      super("ChatPrefix", Module.Category.Misc);
      this.setChinese("消息前缀");
      INSTANCE = this;
   }

   @EventListener
   public void onSendMessage(SendMessageEvent event) {
      if (!nullCheck() && !event.isCancelled() && !AutoReconnect.inQueueServer) {
         String outgoing = event.message;
         if (outgoing != null && !outgoing.startsWith("/") && !outgoing.startsWith("!") && !outgoing.startsWith("$") && !outgoing.startsWith("#")) {
            String prefix = this.message.getValue().trim();
            if (!prefix.isEmpty() && !outgoing.equals(prefix) && !outgoing.startsWith(prefix + " ")) {
               event.message = prefix + " " + outgoing;
            }
         }
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "ChatPrefix";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      return this.message == setting ? "message" : super.flowerConfigSettingFieldId(setting);
   }
}
