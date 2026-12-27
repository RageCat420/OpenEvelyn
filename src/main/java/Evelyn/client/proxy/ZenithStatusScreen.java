package Evelyn.client.proxy;

import java.net.URI;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

public class ZenithStatusScreen extends Screen {
   private final Screen parent;
   private final ServerData info;
   private boolean joining = false;
   private boolean switching = false;
   private Button openLoginBtn;
   private Button copyCodeBtn;

   public ZenithStatusScreen(Screen parent, ServerData info) {
      super(Component.literal("排队代理"));
      this.parent = parent;
      this.info = info;
   }

   protected void init() {
      super.init();
      int cx = this.width / 2;
      int cy = this.height / 2;
      ProxyManager.ensureStartedAsync();
      this.openLoginBtn = Button.builder(Component.literal("打开登录页"), b -> {
         String url = ProxyManager.getLoginUrl();
         if (!url.isEmpty()) {
            try {
               Util.getPlatform().openUri(new URI(url));
            } catch (Exception error) {
            }
         }
      }).bounds(cx - 155, cy + 30, 150, 20).build();
      this.copyCodeBtn = Button.builder(Component.literal("复制代码"), b -> {
         String code = ProxyManager.getLoginCode();
         if (!code.isEmpty()) {
            this.minecraft.keyboardHandler.setClipboard(code);
         }
      }).bounds(cx + 5, cy + 30, 150, 20).build();
      this.addRenderableWidget(this.openLoginBtn);
      this.addRenderableWidget(this.copyCodeBtn);
      this.addRenderableWidget(Button.builder(Component.literal("切换代理账号"), b -> {
         if (!this.switching) {
            this.switching = true;
            this.joining = false;
            ProxyManager.switchAccount();
            Thread t = new Thread(() -> {
               try {
                  Thread.sleep(500L);
               } catch (InterruptedException interrupted) {
               }

               ProxyManager.ensureStartedAsync();
            }, "Zenith-AccountSwitch");
            t.setDaemon(true);
            t.start();
            this.switching = false;
         }
      }).bounds(cx - 155, cy + 56, 150, 20).build());
      this.addRenderableWidget(
         Button.builder(Component.literal("取消"), b -> Minecraft.getInstance().setScreen(this.parent)).bounds(cx + 5, cy + 56, 150, 20).build()
      );
   }

   public void tick() {
      boolean login = ProxyManager.getState() == ProxyManager.State.LOGIN_REQUIRED;
      this.openLoginBtn.visible = login;
      this.copyCodeBtn.visible = login;
      if (!this.joining && ProxyManager.isReady()) {
         this.joining = true;
         Minecraft mc = Minecraft.getInstance();
         ServerAddress local = ServerAddress.parseString("localhost:" + ProxyManager.getListenPort());
         ConnectScreen.startConnecting(this.parent, mc, local, this.info, false, null);
      }
   }

   public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
      int cx = this.width / 2;
      int cy = this.height / 2;
      context.centeredText(this.font, Component.literal("§e排队代理 (ZenithProxy)"), cx, cy - 60, 16777215);
      context.centeredText(this.font, Component.literal(this.statusLine()), cx, cy - 38, -5592406);
      if (ProxyManager.getState() == ProxyManager.State.LOGIN_REQUIRED) {
         String url = ProxyManager.getLoginUrl();
         String code = ProxyManager.getLoginCode();
         context.centeredText(this.font, Component.literal("§f首次启用：请用浏览器打开下方链接并输入代码登录你的正版账号"), cx, cy - 18, 16777215);
         if (!url.isEmpty()) {
            context.centeredText(this.font, Component.literal("§7" + url), cx, cy - 4, -7829334);
         }

         if (!code.isEmpty()) {
            context.centeredText(this.font, Component.literal("代码: §a" + code), cx, cy + 10, 16777215);
         }
      } else {
         context.centeredText(this.font, Component.literal("§7就绪后将自动进入服务器…"), cx, cy - 4, -7829368);
      }

      super.extractRenderState(context, mouseX, mouseY, delta);
   }

   private String statusLine() {
      return switch (ProxyManager.getState()) {
         case INSTALLING -> "§e正在安装代理组件（首次需下载，请耐心等待）…";
         case STARTING -> "§e正在启动代理…";
         case LOGIN_REQUIRED -> "§b等待登录…";
         case CONNECTING -> "§e正在连接 " + ProxyManager.getTargetHost() + " …";
         case READY -> "§a已就绪，正在进入…";
         case FAILED -> "§c启动失败，请检查 zenithproxy/log 下的日志";
         default -> "§7准备中…";
      };
   }

   public boolean shouldCloseOnEsc() {
      return false;
   }
}
