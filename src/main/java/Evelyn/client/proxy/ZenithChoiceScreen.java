package Evelyn.client.proxy;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;

public class ZenithChoiceScreen extends Screen {
   private final Screen parent;
   private final ServerAddress address;
   private final ServerData info;

   public ZenithChoiceScreen(Screen parent, ServerAddress address, ServerData info) {
      super(Component.literal("连接方式"));
      this.parent = parent;
      this.address = address;
      this.info = info;
   }

   protected void init() {
      super.init();
      int cx = this.width / 2;
      int cy = this.height / 2;
      this.addRenderableWidget(
         Button.builder(Component.literal("排队代理 (ZenithProxy)"), b -> Minecraft.getInstance().setScreen(new ZenithStatusScreen(this.parent, this.info)))
            .bounds(cx - 155, cy + 10, 150, 20)
            .build()
      );
      this.addRenderableWidget(Button.builder(Component.literal("直接连接"), b -> {
         Minecraft mc = Minecraft.getInstance();
         ProxyManager.requestDirectConnect();
         ConnectScreen.startConnecting(this.parent, mc, this.address, this.info, false, null);
      }).bounds(cx + 5, cy + 10, 150, 20).build());
      this.addRenderableWidget(
         Button.builder(Component.literal("取消"), b -> Minecraft.getInstance().setScreen(this.parent)).bounds(cx - 75, cy + 36, 150, 20).build()
      );
   }

   public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
      int cx = this.width / 2;
      int cy = this.height / 2;
      context.centeredText(this.font, Component.literal("§e" + ProxyManager.getTargetHost()), cx, cy - 40, 16777215);
      context.centeredText(this.font, Component.literal("§7请选择连接方式"), cx, cy - 20, -5592406);
      super.extractRenderState(context, mouseX, mouseY, delta);
   }

   public boolean shouldCloseOnEsc() {
      return true;
   }
}
