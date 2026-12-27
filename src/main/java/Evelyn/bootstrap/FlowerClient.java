package Evelyn.bootstrap;

import net.fabricmc.api.ModInitializer;

public final class FlowerClient implements ModInitializer {
   public void onInitialize() {
      Evelyn.client.FlowerClient.initialize();
   }

   static {
      System.setProperty("java.awt.headless", "false");
   }
}
