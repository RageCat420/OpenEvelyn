package Evelyn.client.mod.gui.accounts;

import Evelyn.client.core.Manager;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

public final class MinecraftTokenAccountsScreen extends Screen {
   private final Screen parent;
   private final MinecraftTokenAccountStore store;
   private List<MinecraftTokenAccountStore.SavedAccount> accounts = List.of();
   private EditBox tokenField;
   private Button addButton;
   private boolean busy;
   private int page;
   private int pageSize;
   private int panelX;
   private int panelWidth;
   private int rowTop;
   private String status = "仅接受 Minecraft access token；微软 OAuth token 无法直接使用。";
   private int statusColor = -4669744;
   private UUID deleteCandidate;
   private long deleteCandidateUntil;

   public MinecraftTokenAccountsScreen(Screen parent) {
      super(Component.literal("Minecraft Token 登录"));
      this.parent = parent;
      this.store = new MinecraftTokenAccountStore(Manager.getFolder().toPath());
   }

   protected void init() {
      super.init();
      this.panelWidth = Math.min(470, this.width - 32);
      this.panelX = (this.width - this.panelWidth) / 2;
      this.rowTop = 75;
      this.pageSize = Math.max(1, Math.min(7, (this.height - 225) / 29));

      try {
         this.accounts = this.store.list();
      } catch (Exception ignored) {
         this.accounts = List.of();
         this.setStatus("保存的账号列表无法读取。", false);
      }

      this.page = Math.min(this.page, Math.max(0, (this.accounts.size() - 1) / this.pageSize));
      int first = this.page * this.pageSize;
      int last = Math.min(this.accounts.size(), first + this.pageSize);

      for (int i = first; i < last; i++) {
         MinecraftTokenAccountStore.SavedAccount account = this.accounts.get(i);
         int y = this.rowTop + (i - first) * 29;
         this.addRenderableWidget(
            Button.builder(Component.literal("登录"), button -> this.loginSaved(account)).bounds(this.panelX + this.panelWidth - 126, y, 57, 21).build()
         );
         this.addRenderableWidget(
            Button.builder(Component.literal("删除"), button -> this.removeSaved(account)).bounds(this.panelX + this.panelWidth - 63, y, 57, 21).build()
         );
      }

      int controlsY = this.height - 136;
      ((Button)this.addRenderableWidget(Button.builder(Component.literal("上一页"), button -> this.changePage(-1)).bounds(this.panelX, controlsY, 76, 20).build()))
         .active = this.page > 0;
      ((Button)this.addRenderableWidget(
            Button.builder(Component.literal("下一页"), button -> this.changePage(1)).bounds(this.panelX + this.panelWidth - 76, controlsY, 76, 20).build()
         ))
         .active = last < this.accounts.size();
      this.tokenField = new EditBox(this.font, this.panelX, this.height - 94, this.panelWidth - 108, 22, Component.literal("Minecraft access token"));
      this.tokenField.setMaxLength(8192);
      this.tokenField.setHint(Component.literal("粘贴 Minecraft access token"));
      this.tokenField.addFormatter((text, start) -> Component.literal("*".repeat(text.length())).getVisualOrderText());
      this.addRenderableWidget(this.tokenField);
      this.addButton = (Button)this.addRenderableWidget(
         Button.builder(Component.literal("添加并登录"), button -> this.addAndLogin())
            .bounds(this.panelX + this.panelWidth - 102, this.height - 94, 102, 22)
            .build()
      );
      this.addRenderableWidget(Button.builder(Component.literal("IAS 账号"), button -> {
         try {
            this.minecraft.setScreen(IasAccountBridge.open(this));
         } catch (ReflectiveOperationException | LinkageError | IllegalStateException error) {
            this.setStatus("IAS 尚未安装或不兼容 Minecraft 26.1。Token 登录仍可使用。", false);
         }
      }).bounds(this.panelX, this.height - 55, 100, 21).build());
      this.addRenderableWidget(
         Button.builder(Component.literal("返回"), button -> this.onClose()).bounds(this.panelX + this.panelWidth - 100, this.height - 55, 100, 21).build()
      );
   }

   private void changePage(int direction) {
      this.page += direction;
      this.rebuildWidgets();
   }

   private void addAndLogin() {
      if (!this.busy && this.tokenField != null) {
         String token = this.tokenField.getValue().trim();
         this.tokenField.setValue("");
         if (token.isEmpty()) {
            this.setStatus("请先粘贴 Minecraft access token。", false);
         } else {
            this.beginLogin(token, true);
         }
      }
   }

   private void loginSaved(MinecraftTokenAccountStore.SavedAccount account) {
      if (!this.busy) {
         try {
            this.beginLogin(this.store.token(account.uuid()), false);
         } catch (Exception ignored) {
            this.setStatus("无法读取该账号的令牌，请删除后重新添加。", false);
         }
      }
   }

   private void beginLogin(String token, boolean save) {
      if (this.minecraft != null && this.minecraft.player == null && this.minecraft.level == null) {
         this.busy = true;
         if (this.addButton != null) {
            this.addButton.active = false;
         }

         this.setStatus("正在向 Minecraft 验证账号…", true);
         Thread worker = new Thread(() -> {
            MinecraftTokenLogin.Profile profile;
            try {
               profile = MinecraftTokenLogin.validate(token);
               if (save) {
                  this.store.put(profile.name(), profile.uuid(), token);
               }
            } catch (MinecraftTokenLogin.InvalidTokenException ignored) {
               this.minecraft.execute(() -> this.finishFailure("Token 已失效或不是 Minecraft access token。"));
               return;
            } catch (Exception ignored) {
               this.minecraft.execute(() -> this.finishFailure("验证或保存失败，请检查网络和账号文件。"));
               return;
            }

            this.minecraft.execute(() -> {
               if (this.minecraft.screen != this) {
                  this.busy = false;
               } else {
                  this.setStatus("正在切换至 " + profile.name() + "…", true);
                  MinecraftTokenLogin.switchSession(this.minecraft, this, profile, token).whenComplete((result, error) -> this.minecraft.execute(() -> {
                     if (error != null) {
                        this.finishFailure("账号切换失败，请在主菜单重试。");
                     } else {
                        this.busy = false;
                        this.setStatus("已登录：" + profile.name(), true);
                        this.rebuildWidgets();
                     }
                  }));
               }
            });
         }, "Minecraft-Token-Login");
         worker.setDaemon(true);
         worker.start();
      } else {
         this.setStatus("请先退出世界再切换账号。", false);
      }
   }

   private void removeSaved(MinecraftTokenAccountStore.SavedAccount account) {
      if (!this.busy) {
         long now = System.currentTimeMillis();
         if (account.uuid().equals(this.deleteCandidate) && now <= this.deleteCandidateUntil) {
            this.deleteCandidate = null;

            try {
               this.store.remove(account.uuid());
               this.setStatus("已移除 " + account.name() + "。", true);
               this.rebuildWidgets();
            } catch (Exception ignored) {
               this.setStatus("删除账号失败。", false);
            }
         } else {
            this.deleteCandidate = account.uuid();
            this.deleteCandidateUntil = now + 5000L;
            this.setStatus("再次点击“删除”以移除 " + account.name() + "。", false);
         }
      }
   }

   private void finishFailure(String message) {
      this.busy = false;
      if (this.addButton != null) {
         this.addButton.active = true;
      }

      this.setStatus(message, false);
   }

   private void setStatus(String message, boolean success) {
      this.status = message;
      this.statusColor = success ? -7019073 : -22360;
   }

   public void extractBackground(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
      context.fillGradient(0, 0, this.width, this.height, -16184296, -15265243);
   }

   public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
      context.centeredText(this.font, this.title, this.width / 2, 22, -1);
      context.text(this.font, "当前：" + this.minecraft.getUser().getName(), this.panelX, 46, -2827540);
      int first = this.page * this.pageSize;
      int last = Math.min(this.accounts.size(), first + this.pageSize);
      if (this.accounts.isEmpty()) {
         context.centeredText(this.font, "还没有保存的 Token 账号", this.width / 2, this.rowTop + 10, -7826772);
      }

      for (int i = first; i < last; i++) {
         MinecraftTokenAccountStore.SavedAccount account = this.accounts.get(i);
         int y = this.rowTop + (i - first) * 29;
         context.fill(this.panelX, y - 2, this.panelX + this.panelWidth, y + 23, 1714038080);
         context.text(this.font, account.name(), this.panelX + 8, y + 6, -1);
      }

      context.centeredText(
         this.font,
         this.page + 1 + " / " + Math.max(1, (this.accounts.size() + this.pageSize - 1) / this.pageSize),
         this.width / 2,
         this.height - 132,
         -5327155
      );
      context.text(this.font, this.status, this.panelX, this.height - 113, this.statusColor);
      super.extractRenderState(context, mouseX, mouseY, delta);
   }

   public boolean keyPressed(KeyEvent event) {
      int keyCode = event.key();
      int scanCode = event.scancode();
      int modifiers = event.modifiers();
      if (keyCode == 257 && this.tokenField != null && this.tokenField.isFocused()) {
         this.addAndLogin();
         return true;
      } else {
         return super.keyPressed(event);
      }
   }

   public void onClose() {
      if (this.tokenField != null) {
         this.tokenField.setValue("");
      }

      if (this.minecraft != null) {
         this.minecraft.setScreen(this.parent);
      }
   }

   public void removed() {
      if (this.tokenField != null) {
         this.tokenField.setValue("");
      }

      super.removed();
   }
}
