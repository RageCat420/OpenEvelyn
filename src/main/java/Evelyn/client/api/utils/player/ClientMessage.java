package Evelyn.client.api.utils.player;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.network.chat.Component;

public final class ClientMessage {
   private ClientMessage() {
   }

   public static void display(Component message, boolean actionBar) {
      Gui gui = Minecraft.getInstance().gui;
      if (actionBar) {
         gui.setOverlayMessage(message, false);
      } else {
         gui.getChat().addClientSystemMessage(message);
      }
   }
}
