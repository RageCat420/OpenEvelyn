package Evelyn.visual.ui.screen;

import Evelyn.visual.manager.AltManager;
import Evelyn.visual.module.MenuThemes;
import Evelyn.visual.render.SkijaUi;
import Evelyn.visual.ui.UiTheme;
import Evelyn.visual.ui.prism.PrismStyle;
import Evelyn.visual.util.alt.Alt;
import Evelyn.visual.util.alt.MicrosoftAuthService;
import io.github.humbleui.skija.Canvas;
import java.time.Duration;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class AltManagerScreen extends AbstractSkijaScreen {
   private static final float CARD_HEIGHT = 46.0F;
   private static final float CARD_GAP = 8.0F;
   private final Screen parent;
   private final UiControls.TextInput offlineName = new UiControls.TextInput(
      16, false, value -> value == 95 || value >= 48 && value <= 57 || value >= 65 && value <= 90 || value >= 97 && value <= 122
   );
   private final UiControls.TextInput minecraftToken = new UiControls.TextInput(4096, true);
   private List<Alt> accounts = List.of();
   private Alt selected;
   private int firstVisible;
   private boolean loginRunning;
   private String status = "Select an account";
   private boolean statusError;

   public AltManagerScreen(Screen screen) {
      super(Component.literal("Alt Manager"));
      this.parent = screen;
      this.offlineName.setPlaceholder("Offline username");
      this.minecraftToken.setPlaceholder("Minecraft access token");
   }

   protected void init() {
      AltManager.INSTANCE.load();
      this.refreshAccounts();
      this.updateInputBounds(this.layout());
   }

   @Override
   protected void drawScreen(Canvas canvas) {
      AltManagerScreen.Layout layout2 = this.layout();
      this.updateInputBounds(layout2);
      this.clampFirstVisible(layout2);
      if (MenuThemes.prismForScreen()) {
         PrismStyle.backdrop(canvas, this.width, this.height, this.mouseX, this.mouseY, false, false);
      } else {
         ScreenBackdrop.draw(canvas, this.width, this.height, 160);
      }

      UiControls.panel(canvas, layout2.workspace);
      this.drawTopBar(canvas, layout2);
      this.drawGrid(canvas, layout2);
      this.drawActionBar(canvas, layout2);
      this.drawStatusBar(canvas, layout2);
   }

   private void drawTopBar(Canvas canvas, AltManagerScreen.Layout layout2) {
      float titleX = layout2.topBar.x() + 14.0F;
      String text2 = MenuThemes.prismForScreen() ? "账号管理" : "ALT MANAGER";
      UiControls.brand(canvas, text2, titleX, layout2.topBar.y() + 8.0F, 20.0F, -854792, 13.0F, 1.4F);
      float titleWidth = UiControls.brandWidth(text2, 13.0F, 1.4F);
      SkijaUi.text(
         canvas,
         this.accounts.size() + (MenuThemes.prismForScreen() ? " 个账号" : " accounts"),
         titleX + titleWidth + 12.0F,
         layout2.topBar.y() + 12.0F,
         12.0F,
         -10722190,
         7.0F
      );
      UiControls.button(
         canvas, layout2.back, MenuThemes.prismForScreen() ? "返回" : "Back", layout2.back.contains(this.mouseX, this.mouseY), true, UiControls.Tone.NORMAL
      );
   }

   private void drawGrid(Canvas canvas, AltManagerScreen.Layout layout2) {
      UiControls.Box box2 = layout2.grid;
      SkijaUi.rounded(canvas, box2.x(), box2.y(), box2.width(), box2.height(), 6.0F, 855638016);
      if (this.accounts.isEmpty()) {
         UiControls.centeredText(
            canvas,
            MenuThemes.prismForScreen() ? "尚未保存账号" : "No saved accounts",
            new UiControls.Box(box2.x() + 8.0F, box2.y(), box2.width() - 16.0F, box2.height()),
            UiTheme.TEXT_FAINT,
            false
         );
      } else {
         Alt alt2 = AltManager.INSTANCE.getLastAlt().orElse(null);
         int accent2 = UiTheme.accent();
         int visibleCount = this.visibleCards(layout2);

         for (int index = 0; index < visibleCount && this.firstVisible + index < this.accounts.size(); index++) {
            Alt alt = this.accounts.get(this.firstVisible + index);
            UiControls.Box box = this.cardBox(layout2, index);
            boolean isSelected = sameAccount(alt, this.selected);
            boolean matches = sameAccount(alt, alt2) || alt.getUsername().equalsIgnoreCase(AltManager.INSTANCE.getCurrentUsername());
            boolean contains2 = box.contains(this.mouseX, this.mouseY);
            UiControls.card(canvas, box, contains2, isSelected);
            float avatarSize = Math.min(26.0F, Math.max(0.0F, box.height() - 4.0F));
            float avatarX = box.x() + 8.0F;
            float avatarY = box.y() + (box.height() - avatarSize) * 0.5F;
            int discColor;
            int letterColor;
            if (isSelected) {
               discColor = accent2;
               letterColor = UiControls.onAccent(accent2);
            } else if (matches) {
               discColor = UiTheme.withAlpha(accent2, 150);
               letterColor = -854792;
            } else {
               discColor = -937680335;
               letterColor = -6643024;
            }

            UiControls.disc(canvas, avatarX, avatarY, avatarSize, discColor);
            UiControls.centeredText(canvas, firstLetter(alt.getUsername()), new UiControls.Box(avatarX, avatarY, avatarSize, avatarSize), letterColor, true);
            if (box.height() < 31.0F) {
               if (box.height() > 9.0F) {
                  SkijaUi.boldText(
                     canvas, UiControls.ellipsize(alt.getUsername(), box.width() - avatarSize - 25.0F), avatarX + avatarSize + 5.0F, box.y(), box.height(), -854792, 8.0F
                  );
               }
            } else {
               float textX = avatarX + avatarSize + 10.0F;
               float textWidth = box.x() + box.width() - textX - 10.0F;
               SkijaUi.boldText(canvas, UiControls.ellipsize(alt.getUsername(), textWidth, true), textX, box.y() + 9.0F, 15.0F, -854792);
               SkijaUi.text(canvas, UiControls.ellipsize(accountType(alt), textWidth), textX, box.y() + 25.0F, 12.0F, matches ? accent2 : -10722190);
               if (matches) {
                  UiControls.disc(canvas, box.x() + box.width() - 13.0F, box.y() + 8.0F, 5.0F, accent2);
               }
            }
         }
      }
   }

   private void drawActionBar(Canvas canvas, AltManagerScreen.Layout layout2) {
      SkijaUi.boldText(canvas, MenuThemes.prismForScreen() ? "离线账号" : "ADD OFFLINE", layout2.offlineName.x(), layout2.offlineName.y() - 13.0F, 11.0F, -10722190, 7.0F);
      this.offlineName.draw(canvas, this.mouseX, this.mouseY);
      UiControls.button(
         canvas, layout2.add, MenuThemes.prismForScreen() ? "添加" : "Add", layout2.add.contains(this.mouseX, this.mouseY), !this.loginRunning, UiControls.Tone.NORMAL
      );
      SkijaUi.boldText(
         canvas,
         MenuThemes.prismForScreen() ? "Minecraft 访问令牌" : "DIRECT TOKEN",
         layout2.minecraftToken.x(),
         layout2.minecraftToken.y() - 13.0F,
         11.0F,
         -10722190,
         7.0F
      );
      this.minecraftToken.draw(canvas, this.mouseX, this.mouseY);
      UiControls.button(
         canvas,
         layout2.tokenLogin,
         MenuThemes.prismForScreen() ? "登录" : "Use",
         layout2.tokenLogin.contains(this.mouseX, this.mouseY),
         !this.loginRunning,
         UiControls.Tone.NORMAL
      );
      UiControls.button(
         canvas,
         layout2.microsoft,
         MenuThemes.prismForScreen()
            ? (this.loginRunning ? "正在登录 Microsoft…" : "Microsoft 设备登录")
            : (this.loginRunning ? "Microsoft login in progress..." : "Microsoft device login"),
         layout2.microsoft.contains(this.mouseX, this.mouseY),
         !this.loginRunning,
         UiControls.Tone.PRIMARY
      );
      UiControls.button(
         canvas,
         layout2.login,
         MenuThemes.prismForScreen() ? "使用所选账号" : "Use selected",
         layout2.login.contains(this.mouseX, this.mouseY),
         this.selected != null && !this.loginRunning,
         UiControls.Tone.NORMAL
      );
      UiControls.button(
         canvas,
         layout2.remove,
         MenuThemes.prismForScreen() ? "移除" : "Remove",
         layout2.remove.contains(this.mouseX, this.mouseY),
         this.selected != null && !this.loginRunning,
         UiControls.Tone.DANGER
      );
   }

   private void drawStatusBar(Canvas canvas, AltManagerScreen.Layout layout2) {
      SkijaUi.fill(canvas, layout2.statusBar.x(), layout2.statusBar.y(), layout2.statusBar.width(), layout2.statusBar.height(), UiTheme.argb(150, 8, 12, 14));
      int statusError2 = this.statusError ? UiTheme.DANGER : (this.loginRunning ? UiTheme.INFO : UiTheme.TEXT_MUTED);
      SkijaUi.rounded(canvas, layout2.statusBar.x() + 10.0F, layout2.statusBar.y() + 9.0F, 5.0F, 5.0F, 2.5F, statusError2);
      SkijaUi.text(
         canvas,
         UiControls.ellipsize(MenuThemes.prismForScreen() && this.status.equals("Select an account") ? "请选择账号" : this.status, layout2.statusBar.width() - 80.0F),
         layout2.statusBar.x() + 21.0F,
         layout2.statusBar.y() + 4.0F,
         layout2.statusBar.height() - 4.0F,
         statusError2,
         8.0F
      );
      String text2 = MenuThemes.prismForScreen()
         ? (this.loginRunning ? "连接中" : (this.statusError ? "失败" : "就绪"))
         : (this.loginRunning ? "WORKING" : (this.statusError ? "FAILED" : "READY"));
      float labelWidth = SkijaUi.boldTextWidth(text2, 7.0F);
      SkijaUi.boldText(
         canvas, text2, layout2.statusBar.x() + layout2.statusBar.width() - labelWidth - 10.0F, layout2.statusBar.y() + 4.0F, layout2.statusBar.height() - 4.0F, statusError2, 7.0F
      );
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      AltManagerScreen.Layout layout2 = this.layout();
      this.updateInputBounds(layout2);
      if (event.button() == 0) {
         boolean nameClicked = this.offlineName.click(event.x(), event.y(), doubleClick);
         boolean tokenClicked = this.minecraftToken.click(event.x(), event.y(), doubleClick);
         if (nameClicked || tokenClicked) {
            return true;
         }
      }

      Alt alt = this.accountAt(layout2, event.x(), event.y());
      if (alt != null) {
         this.selected = alt;
         this.setStatus("Selected " + alt.getUsername(), false);
         if (event.button() == 1) {
            this.removeSelected();
         } else if (event.button() == 0 && doubleClick) {
            this.loginSelected();
         }

         return true;
      } else {
         if (event.button() != 0) {
            return false;
         }

         if (layout2.back.contains(event.x(), event.y())) {
            this.onClose();
         } else if (layout2.add.contains(event.x(), event.y()) && !this.loginRunning) {
            this.addOffline();
         } else if (layout2.microsoft.contains(event.x(), event.y()) && !this.loginRunning) {
            this.startMicrosoftLogin();
         } else if (layout2.tokenLogin.contains(event.x(), event.y()) && !this.loginRunning) {
            this.startTokenLogin();
         } else if (layout2.login.contains(event.x(), event.y()) && this.selected != null && !this.loginRunning) {
            this.loginSelected();
         } else if (layout2.remove.contains(event.x(), event.y()) && this.selected != null && !this.loginRunning) {
            this.removeSelected();
         }

         return true;
      }
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
      AltManagerScreen.Layout layout2 = this.layout();
      if (!layout2.grid.contains(mouseX, mouseY)) {
         return false;
      }

      int scrollDelta = verticalAmount > 0.0 ? -layout2.columns : (verticalAmount < 0.0 ? layout2.columns : 0);
      this.firstVisible += scrollDelta;
      this.clampFirstVisible(layout2);
      return true;
   }

   public boolean keyPressed(KeyEvent keyEvent) {
      if (keyEvent.key() == 258) {
         if (this.offlineName.isFocused()) {
            this.offlineName.blur();
            this.minecraftToken.focus();
         } else {
            this.minecraftToken.blur();
            this.offlineName.focus();
         }

         return true;
      } else if (this.offlineName.isFocused() && keyEvent.isConfirmation()) {
         this.addOffline();
         return true;
      } else if (this.minecraftToken.isFocused() && keyEvent.isConfirmation()) {
         this.startTokenLogin();
         return true;
      } else if (this.offlineName.keyPressed(keyEvent, this.minecraft) || this.minecraftToken.keyPressed(keyEvent, this.minecraft)) {
         return true;
      } else if (keyEvent.isEscape()) {
         this.onClose();
         return true;
      } else {
         return super.keyPressed(keyEvent);
      }
   }

   public boolean charTyped(CharacterEvent characterEvent) {
      return this.offlineName.charTyped(characterEvent) || this.minecraftToken.charTyped(characterEvent) || super.charTyped(characterEvent);
   }

   public void onClose() {
      this.minecraft.setScreen(this.parent);
   }

   private void addOffline() {
      if (!this.loginRunning) {
         String text2 = this.offlineName.text().trim();
         if (!AltManager.INSTANCE.addOfflineAlt(text2)) {
            this.setStatus("Invalid or duplicate offline username", true);
         } else {
            this.offlineName.clear();
            this.refreshAccounts();
            this.selected = this.accounts.stream().filter(account -> account.getUsername().equalsIgnoreCase(text2)).findFirst().orElse(this.selected);
            this.setStatus("Added " + text2, false);
         }
      }
   }

   private void startMicrosoftLogin() {
      this.loginRunning = true;
      this.setStatus("Requesting a Microsoft device code...", false);
      AltManager.INSTANCE.startMicrosoftDeviceLogin(new AltManagerScreen.LoginCallback("Microsoft login"), false);
   }

   private void startTokenLogin() {
      if (!this.loginRunning) {
         String text2 = this.minecraftToken.text().trim();
         if (text2.isEmpty()) {
            this.setStatus("Minecraft access token is empty", true);
         } else {
            this.loginRunning = true;
            this.setStatus("Checking Minecraft access token...", false);
            AltManager.INSTANCE.loginWithMinecraftToken(text2, new AltManagerScreen.LoginCallback("Token login"), false);
         }
      }
   }

   private void loginSelected() {
      Alt alt = this.selected;
      if (alt != null && !this.loginRunning) {
         if (!alt.isMicrosoft()) {
            AltManager.INSTANCE.login(alt);
            this.setStatus("Logged in as " + alt.getUsername(), false);
         } else {
            this.loginRunning = true;
            this.setStatus("Refreshing " + alt.getUsername() + "...", false);
            AltManager.INSTANCE.loginWithRefresh(alt, new AltManagerScreen.LoginCallback("Logged in"), false);
         }
      }
   }

   private void removeSelected() {
      Alt alt = this.selected;
      if (alt != null && !this.loginRunning) {
         AltManager.INSTANCE.removeAlt(alt);
         this.selected = null;
         this.refreshAccounts();
         this.setStatus("Removed " + alt.getUsername(), false);
      }
   }

   private void refreshAccounts() {
      String text = this.selected == null ? null : this.selected.getUsername();
      this.accounts = AltManager.INSTANCE.getAlts();
      this.selected = text == null
         ? AltManager.INSTANCE.getLastAlt().orElse(this.accounts.isEmpty() ? null : this.accounts.getFirst())
         : this.accounts
            .stream()
            .filter(account -> account.getUsername().equalsIgnoreCase(text))
            .findFirst()
            .orElse(this.accounts.isEmpty() ? null : this.accounts.getFirst());
   }

   private Alt accountAt(AltManagerScreen.Layout layout2, double x, double y) {
      if (!layout2.grid.contains(x, y)) {
         return null;
      }

      int visibleCount = this.visibleCards(layout2);

      for (int index = 0; index < visibleCount && this.firstVisible + index < this.accounts.size(); index++) {
         if (this.cardBox(layout2, index).contains(x, y)) {
            return this.accounts.get(this.firstVisible + index);
         }
      }

      return null;
   }

   private int visibleRows(AltManagerScreen.Layout layout2) {
      return Math.max(1, (int)((layout2.grid.height() + 8.0F) / (this.compactCardHeight(layout2) + 8.0F)));
   }

   private int visibleCards(AltManagerScreen.Layout layout2) {
      return this.visibleRows(layout2) * layout2.columns;
   }

   private UiControls.Box cardBox(AltManagerScreen.Layout layout2, int index) {
      int row = index / layout2.columns;
      int column = index % layout2.columns;
      float cardWidth = (layout2.grid.width() - 8.0F * (layout2.columns + 1)) / layout2.columns;
      float cardX = layout2.grid.x() + 8.0F + column * (cardWidth + 8.0F);
      float cardY = layout2.grid.y() + 8.0F + row * (this.compactCardHeight(layout2) + 8.0F);
      return new UiControls.Box(cardX, cardY, cardWidth, this.compactCardHeight(layout2));
   }

   private void clampFirstVisible(AltManagerScreen.Layout layout2) {
      int count = Math.max(1, (int)Math.ceil((double)this.accounts.size() / layout2.columns));
      int maxRow = Math.max(0, count - this.visibleRows(layout2));
      int row = Math.max(0, Math.min(this.firstVisible / layout2.columns, maxRow));
      this.firstVisible = row * layout2.columns;
   }

   private void setStatus(String text, boolean success) {
      this.status = text == null ? "" : text;
      this.statusError = success;
   }

   private void updateInputBounds(AltManagerScreen.Layout layout2) {
      this.offlineName.setBounds(layout2.offlineName);
      this.minecraftToken.setBounds(layout2.minecraftToken);
   }

   private AltManagerScreen.Layout layout() {
      float panelWidth = Math.min(720.0F, Math.max(320.0F, this.width - 24.0F));
      float panelHeight = Math.min(500.0F, Math.max(280.0F, this.height - 24.0F));
      panelWidth = Math.min(panelWidth, Math.max(0.0F, this.width - 8.0F));
      panelHeight = Math.min(panelHeight, Math.max(0.0F, this.height - 8.0F));
      float panelX = Math.max(4.0F, (this.width - panelWidth) * 0.5F);
      float panelY = Math.max(4.0F, (this.height - panelHeight) * 0.5F);
      UiControls.Box box3 = new UiControls.Box(panelX, panelY, panelWidth, panelHeight);
      UiControls.Box box8 = new UiControls.Box(panelX, panelY, panelWidth, 34.0F);
      UiControls.Box box7 = new UiControls.Box(panelX, panelY + panelHeight - 21.0F, panelWidth, 21.0F);
      UiControls.Box box6 = new UiControls.Box(panelX + panelWidth - 64.0F, panelY + 6.0F, 54.0F, 22.0F);
      boolean isCompact = MenuThemes.prismForScreen() && panelHeight < 270.0F;
      if (isCompact) {
         float contentX = panelX + 8.0F;
         float contentWidth = panelWidth - 16.0F;
         float gap = 4.0F;
         float rowHeight = 20.0F;
         float bottomY = box7.y() - 4.0F;
         float loginRowY = bottomY - rowHeight;
         float microsoftRowY = loginRowY - gap - rowHeight;
         float tokenRowY = microsoftRowY - gap - rowHeight - 2.0F;
         float nameRowY = tokenRowY - gap - rowHeight - 10.0F;
         float primaryWidth = Math.max(26.0F, contentWidth * 0.7F);
         float halfWidth = (contentWidth - gap) * 0.5F;
         UiControls.Box box2 = new UiControls.Box(contentX, panelY + 33.0F, contentWidth, Math.max(1.0F, nameRowY - 12.0F - (panelY + 33.0F)));
         return new AltManagerScreen.Layout(
            box3,
            box8,
            box7,
            box6,
            box2,
            new UiControls.Box(contentX, nameRowY, primaryWidth, rowHeight),
            new UiControls.Box(contentX + primaryWidth + gap, nameRowY, contentWidth - primaryWidth - gap, rowHeight),
            new UiControls.Box(contentX, tokenRowY, primaryWidth, rowHeight),
            new UiControls.Box(contentX + primaryWidth + gap, tokenRowY, contentWidth - primaryWidth - gap, rowHeight),
            new UiControls.Box(contentX, microsoftRowY, contentWidth, rowHeight),
            new UiControls.Box(contentX, loginRowY, halfWidth, rowHeight),
            new UiControls.Box(contentX + halfWidth + gap, loginRowY, halfWidth, rowHeight),
            contentWidth >= 330.0F ? 2 : 1
         );
      } else {
         float inset = 14.0F;
         float innerX = panelX + inset;
         float innerWidth = panelWidth - inset * 2.0F;
         int columns = panelWidth >= 560.0F ? 3 : (panelWidth >= 400.0F ? 2 : 1);
         float fieldHeight = 24.0F;
         float rowGap = 8.0F;
         float labelHeight = 15.0F;
         float formHeight = labelHeight + fieldHeight + rowGap + labelHeight + fieldHeight + rowGap + fieldHeight + rowGap + fieldHeight;
         float formTop = box7.y() - 8.0F - formHeight;
         float gridTop = panelY + 42.0F;
         UiControls.Box box5 = new UiControls.Box(panelX, gridTop, panelWidth, Math.max(62.0F, formTop - gridTop - 8.0F));
         float buttonWidth = Math.min(70.0F, Math.max(44.0F, innerWidth * 0.16F));
         float fieldWidth = innerWidth - buttonWidth - 8.0F;
         float nameY = formTop + labelHeight;
         UiControls.Box box9 = new UiControls.Box(innerX, nameY, fieldWidth, fieldHeight);
         UiControls.Box box11 = new UiControls.Box(innerX + fieldWidth + 8.0F, nameY, buttonWidth, fieldHeight);
         float tokenY = nameY + fieldHeight + rowGap + labelHeight;
         UiControls.Box box10 = new UiControls.Box(innerX, tokenY, fieldWidth, fieldHeight);
         UiControls.Box box13 = new UiControls.Box(innerX + fieldWidth + 8.0F, tokenY, buttonWidth, fieldHeight);
         float microsoftY = tokenY + fieldHeight + rowGap;
         UiControls.Box box = new UiControls.Box(innerX, microsoftY, innerWidth, fieldHeight);
         float loginY = microsoftY + fieldHeight + rowGap;
         float halfButtonWidth = (innerWidth - 8.0F) * 0.5F;
         UiControls.Box box12 = new UiControls.Box(innerX, loginY, halfButtonWidth, fieldHeight);
         UiControls.Box box4 = new UiControls.Box(innerX + halfButtonWidth + 8.0F, loginY, halfButtonWidth, fieldHeight);
         return new AltManagerScreen.Layout(box3, box8, box7, box6, box5, box9, box11, box10, box13, box, box12, box4, columns);
      }
   }

   private static boolean sameAccount(Alt alt2, Alt alt) {
      return alt2 != null && alt != null && alt2.getUsername().equalsIgnoreCase(alt.getUsername());
   }

   private static String firstLetter(String text) {
      return text != null && !text.isBlank() ? text.substring(0, 1).toUpperCase() : "?";
   }

   private static String accountType(Alt alt) {
      if (!alt.isMicrosoft()) {
         return "Offline account";
      }

      if (alt.isExpired()) {
         return alt.canRefresh() ? "Microsoft - refresh required" : "Minecraft token expired";
      }

      long toHours2 = Duration.ofSeconds(alt.getLeftExpiringTime()).toHours();
      return (alt.canRefresh() ? "Microsoft" : "Minecraft token") + " - " + toHours2 + "h left";
   }

   private float compactCardHeight(AltManagerScreen.Layout layout2) {
      return MenuThemes.prismForScreen() ? Math.max(1.0F, Math.min(46.0F, layout2.grid.height() - 16.0F)) : 46.0F;
   }

   private record Layout(
      UiControls.Box workspace,
      UiControls.Box topBar,
      UiControls.Box statusBar,
      UiControls.Box back,
      UiControls.Box grid,
      UiControls.Box offlineName,
      UiControls.Box add,
      UiControls.Box minecraftToken,
      UiControls.Box tokenLogin,
      UiControls.Box microsoft,
      UiControls.Box login,
      UiControls.Box remove,
      int columns
   ) {
   }

   private final class LoginCallback implements MicrosoftAuthService.LoginCallback {
      private final String successPrefix;

      private LoginCallback(String successPrefix) {
         this.successPrefix = successPrefix;
      }

      @Override
      public void setStatus(String text) {
         AltManagerScreen.this.minecraft.execute(() -> AltManagerScreen.this.setStatus(text, false));
      }

      @Override
      public void onSucceed(Alt alt) {
         AltManagerScreen.this.minecraft
            .execute(
               () -> {
                  AltManager.INSTANCE.login(alt);
                  AltManagerScreen.this.loginRunning = false;
                  AltManagerScreen.this.refreshAccounts();
                  AltManagerScreen.this.selected = AltManagerScreen.this.accounts
                     .stream()
                     .filter(account -> account.getUsername().equalsIgnoreCase(alt.getUsername()))
                     .findFirst()
                     .orElse(alt);
                  AltManagerScreen.this.setStatus(this.successPrefix + " as " + alt.getUsername(), false);
               }
            );
      }

      @Override
      public void onFailed(Exception error2) {
         AltManagerScreen.this.minecraft.execute(() -> {
            AltManagerScreen.this.loginRunning = false;
            String text = error2 == null ? "Unknown error" : error2.getMessage();
            AltManagerScreen.this.setStatus("Microsoft login failed: " + text, true);
         });
      }
   }
}
