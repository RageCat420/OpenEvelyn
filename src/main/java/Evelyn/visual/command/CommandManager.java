package Evelyn.visual.command;

import Evelyn.client.mod.modules.impl.client.ClientSetting;

public final class CommandManager {
   public static final CommandManager INSTANCE = new CommandManager();
   public static final String DEFAULT_PREFIX = ";";
   public static final int DEFAULT_HINT_COUNT = 5;
   private int hintCount = 5;

   public String prefix() {
      ClientSetting clientSetting = ClientSetting.INSTANCE;
      return clientSetting == null ? ";" : clientSetting.prefix.getValue();
   }

   public void setPrefix(String text) {
      ClientSetting clientSetting = ClientSetting.INSTANCE;
      if (clientSetting != null && text != null && !text.isBlank()) {
         clientSetting.prefix.setValue(text);
      }
   }

   public int hintCount() {
      return this.hintCount;
   }

   public void setHintCount(int count) {
      this.hintCount = Math.max(0, Math.min(30, count));
   }
}
