package Evelyn.client.mod.modules.impl.misc;

import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

public final class ChatInfo extends Module {
   public static ChatInfo INSTANCE;
   public final BooleanSetting keepHistory = this.add(new BooleanSetting("KeepHistory", true));
   public final BooleanSetting keepVisible = this.add(new BooleanSetting("KeepVisible", true));
   public final BooleanSetting timestamp = this.add(new BooleanSetting("Timestamp", false));
   private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

   public ChatInfo() {
      super("ChatInfo", Module.Category.Misc);
      this.setChinese("聊天信息优化");
      INSTANCE = this;
   }

   public static boolean retainsHistory() {
      return INSTANCE != null && INSTANCE.isOn() && INSTANCE.keepHistory.getValue();
   }

   public static boolean retainsDisplay() {
      return INSTANCE != null && INSTANCE.isOn() && INSTANCE.keepVisible.getValue();
   }

   public static Component decorate(Component message) {
      return (Component)(INSTANCE != null && INSTANCE.isOn() && INSTANCE.timestamp.getValue()
         ? Component.empty().append(Component.literal("[" + LocalTime.now().format(TIMESTAMP_FORMATTER) + "] ").withStyle(ChatFormatting.GRAY)).append(message.copy())
         : message);
   }

   @Override
   public String flowerConfigClassId() {
      return "ChatInfo";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.keepHistory == setting) {
         return "keepHistory";
      } else if (this.keepVisible == setting) {
         return "keepVisible";
      } else {
         return this.timestamp == setting ? "timestamp" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
