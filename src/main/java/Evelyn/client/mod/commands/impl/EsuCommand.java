package Evelyn.client.mod.commands.impl;

import Evelyn.client.FlowerClient;
import Evelyn.client.mod.commands.Command;
import Evelyn.client.mod.modules.Module;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URL;
import java.util.List;
import net.minecraft.network.chat.Component;

public class EsuCommand extends Command {
   public EsuCommand() {
      super("esu", "");
   }

   @Override
   public void runCommand(String[] parameters) {
      if (parameters.length == 1) {
         FlowerClient.THREAD.execute(() -> {
            try {
               URL url = new URL("https://api.xywlapi.cc/qqapi?qq=" + parameters[0]);
               BufferedReader in = new BufferedReader(new InputStreamReader(url.openStream()));

               String inputLine;
               while ((inputLine = in.readLine()) != null) {
                  if (Module.nullCheck()) {
                     return;
                  }

                  mc.player.sendSystemMessage(Component.nullToEmpty(inputLine));
               }
            } catch (Exception error) {
               error.printStackTrace();
            }
         });
      }
   }

   @Override
   public String[] getAutocorrect(int count, List<String> seperated) {
      return null;
   }
}
