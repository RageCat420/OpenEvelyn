package Evelyn.asm.mixins;

import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.mod.modules.impl.misc.AutoReconnect;
import it.unimi.dsi.fastutil.Pair;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Button.Builder;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DisconnectedScreen.class)
public abstract class MixinDisconnectedScreen extends Screen {
   @Shadow
   @Final
   private LinearLayout layout;
   @Unique
   private Button reconnectBtn;
   @Unique
   private double time = -1.0;

   protected MixinDisconnectedScreen(Component title) {
      super(title);
   }

   @Inject(method = "init", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/layouts/LinearLayout;arrangeElements()V", shift = Shift.BEFORE))
   private void addButtons(CallbackInfo ci) {
      AutoReconnect reconnect = AutoReconnect.INSTANCE;
      if (reconnect == null) {
         return;
      }
      if (this.time < 0.0) {
         this.time = reconnect.delay.getValue() * 20.0;
      }

      if (reconnect.lastServerConnection != null) {
         this.reconnectBtn = new Builder(Component.literal(this.getText()), button -> this.tryConnecting()).build();
         this.layout.addChild(this.reconnectBtn);
      }
   }

   public void tick() {
      AutoReconnect reconnect = AutoReconnect.INSTANCE;
      if (reconnect != null && reconnect.rejoin() && reconnect.lastServerConnection != null) {
         if (this.time <= 0.0) {
            this.tryConnecting();
         } else {
            this.time--;
            if (this.reconnectBtn != null) {
               this.reconnectBtn.setMessage(Component.literal(this.getText()));
            }
         }
      }
   }

   @Unique
   private String getText() {
      String reconnectText = "Reconnect";
      AutoReconnect reconnect = AutoReconnect.INSTANCE;
      if (reconnect != null && reconnect.rejoin()) {
         reconnectText = reconnectText + " " + String.format("(%.1f)", this.time / 20.0);
      }

      return reconnectText;
   }

   @Unique
   private void tryConnecting() {
      AutoReconnect reconnect = AutoReconnect.INSTANCE;
      Pair<ServerAddress, ServerData> lastServer = reconnect == null ? null : reconnect.lastServerConnection;
      if (lastServer != null) {
         ConnectScreen.startConnecting(new TitleScreen(), Wrapper.mc, lastServer.left(), lastServer.right(), false, null);
      }
   }
}
