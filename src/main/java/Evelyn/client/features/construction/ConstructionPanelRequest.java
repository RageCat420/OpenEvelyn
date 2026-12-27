package Evelyn.client.features.construction;

import Evelyn.client.mod.modules.impl.player.ConstructionModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;

public final class ConstructionPanelRequest implements Runnable {
   private final Minecraft mc = Minecraft.getInstance();
   private final ConstructionModule module;
   private final Screen origin = this.mc.screen;
   private final LocalPlayer player;
   private final ClientPacketListener connection;

   public ConstructionPanelRequest(ConstructionModule constructionModule) {
      this.player = this.mc.player;
      this.connection = this.mc.getConnection();
      this.module = constructionModule;
   }

   @Override
   public void run() {
      if (this.mc.player == this.player && this.mc.getConnection() == this.connection) {
         if (this.mc.screen == null || this.mc.screen == this.origin) {
            if (this.module.isOff()) {
               this.module.enable();
            }

            if (this.module.isOn()) {
               this.mc.setScreen(new ConstructionScreen(this.module));
            }
         }
      }
   }
}
