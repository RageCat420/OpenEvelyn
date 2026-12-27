package Evelyn.client.mod.modules.impl.misc;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.SendMessageEvent;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.StringSetting;

public class ChatAppend extends Module {
   public static ChatAppend INSTANCE;
   private final StringSetting message = this.add(new StringSetting("Text", "Alien"));

   public ChatAppend() {
      super("ChatAppend", Module.Category.Misc);
      this.setChinese("消息后缀");
      INSTANCE = this;
   }

   @EventListener
   public void onSendMessage(SendMessageEvent event) {
      if (!nullCheck() && !event.isCancelled() && !AutoReconnect.inQueueServer) {
         String message = event.message;
         if (!message.startsWith("/")
            && !message.startsWith("!")
            && !message.startsWith("$")
            && !message.startsWith("#")
            && !message.endsWith(this.message.getValue())) {
            String suffix = this.message.getValue();
            message = message + " " + suffix;
            event.message = message;
         }
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "ChatAppend";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      return this.message == setting ? "message" : super.flowerConfigSettingFieldId(setting);
   }
}
