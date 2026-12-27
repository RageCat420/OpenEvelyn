package Evelyn.client.mod.gui.music;

import Evelyn.api.core.impl.FontManager;
import Evelyn.api.gui.fonts.FontRenderer;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.utils.render.Render2DUtil;
import Evelyn.client.mod.music.MusicPlayerConfig;
import Evelyn.client.mod.music.MusicPlayerService;
import Evelyn.client.mod.music.NeteaseLoginManager;
import Evelyn.client.mod.music.NeteaseSong;
import Evelyn.client.mod.music.NeteaseUser;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.NativeImage.Format;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class MusicPlayerScreen extends Screen {
   private final MusicPlayerService service;
   private final Minecraft mc;
   private final MusicPlayerConfig cfg;
   private final NeteaseLoginManager loginManager;
   private final Screen parent;
   private String searchText = "";
   private boolean searchFocused = false;
   private int searchCursorPos = 0;
   private long cursorBlinkStart = System.currentTimeMillis();
   private static final long CURSOR_BLINK_MS = 530L;
   private static final String ICON_LOOP_QUEUE = "↻";
   private static final String ICON_LOOP_ONE = "1";
   private static final String ICON_SONG = "?";
   private static final String ICON_LYRIC = "词";
   private static final String ICON_PLAY = ">";
   private static final String ICON_PAUSE = "||";
   private static final String ICON_VOL = "♪";
   private static final String ICON_PREV = "|<";
   private static final String ICON_NEXT = ">|";
   private static final String ICON_HEART = "♥";
   private static final int SIDEBAR_W = 130;
   private static final int BOTTOM_H = 60;
   private static final int TOP_H = 46;
   private static final int ROW_H = 38;
   private volatile boolean searching;
   private volatile List<NeteaseSong> results = List.of();
   private volatile List<NeteaseUser> userResults = List.of();
   private int scroll;
   private boolean draggingProgress = false;
   private boolean draggingVolume = false;
   private long dragSeekMs = -1L;
   private MusicPlayerScreen.SearchMode currentMode = MusicPlayerScreen.SearchMode.SONGS;
   private NeteaseUser selectedUser;
   private MusicPlayerScreen.SidebarItem activeSidebarItem = MusicPlayerScreen.SidebarItem.DISCOVER;
   private boolean showingLoginDialog = false;
   private String loginStatusMessage = "";
   private int loginStatusColor = -1;
   private DynamicTexture qrTexture;
   private Identifier qrTextureId;

   public MusicPlayerScreen(MusicPlayerService service, MusicPlayerConfig cfg) {
      this(service, cfg, null);
   }

   public MusicPlayerScreen(MusicPlayerService service, MusicPlayerConfig cfg, Screen parent) {
      super(Component.literal("Music Player"));
      this.parent = parent;
      this.service = service;
      this.mc = Minecraft.getInstance();
      this.cfg = cfg;
      this.loginManager = NeteaseLoginManager.getInstance();
   }

   protected void init() {
      this.scroll = Math.max(0, this.cfg.lastScroll);
      if (this.cfg.lastQuery != null && !this.cfg.lastQuery.isBlank()) {
         this.searchText = this.cfg.lastQuery;
         this.searchCursorPos = this.searchText.length();
         this.doSearch();
      }
   }

   private void cleanupQrResources() {
      if (this.qrTexture != null) {
         this.qrTexture.close();
         this.qrTexture = null;
      }

      if (this.qrTextureId != null) {
         this.mc.getTextureManager().release(this.qrTextureId);
         this.qrTextureId = null;
      }
   }

   private void logout() {
      this.loginManager.reset();
      this.service.api().clearAuthCookies();
      this.showingLoginDialog = false;
      this.cleanupQrResources();
      if (this.currentMode == MusicPlayerScreen.SearchMode.MY_LIKED) {
         this.currentMode = MusicPlayerScreen.SearchMode.SONGS;
         this.activeSidebarItem = MusicPlayerScreen.SidebarItem.DISCOVER;
         this.results = List.of();
      }
   }

   private void doSearch() {
      String q = this.searchText;
      if (q != null && !q.isBlank() && !this.searching) {
         this.cfg.pushSearch(q);
         this.cfg.lastQuery = q.trim();
         this.cfg.save();
         this.searching = true;
         this.results = List.of();
         this.userResults = List.of();
         this.currentMode = MusicPlayerScreen.SearchMode.SONGS;
         this.activeSidebarItem = MusicPlayerScreen.SidebarItem.DISCOVER;
         this.scroll = 0;
         CompletableFuture.runAsync(() -> {
            try {
               this.results = this.service.api().search(q.trim(), 50, 0);
            } catch (Throwable t) {
               System.err.println("[MusicPlayer] Search failed: " + t.getMessage());
               this.results = List.of();
            }
         }).whenComplete((ok, err) -> {
            this.searching = false;
            if (err != null) {
               System.err.println("[MusicPlayer] Search error: " + err.getMessage());
            }
         });
      }
   }

   private void doSearchUsers() {
      String q = this.searchText;
      if (q != null && !q.isBlank() && !this.searching) {
         this.cfg.pushSearch(q);
         this.cfg.lastQuery = q.trim();
         this.cfg.save();
         this.searching = true;
         this.results = List.of();
         this.userResults = List.of();
         this.currentMode = MusicPlayerScreen.SearchMode.USERS;
         this.activeSidebarItem = MusicPlayerScreen.SidebarItem.DISCOVER;
         this.scroll = 0;
         CompletableFuture.runAsync(() -> {
            try {
               this.userResults = this.service.api().searchUsers(q.trim(), 30, 0);
            } catch (Throwable t) {
               System.err.println("[MusicPlayer] SearchUser failed: " + t.getMessage());
               this.userResults = List.of();
            }
         }).whenComplete((ok, err) -> {
            this.searching = false;
            if (err != null) {
               System.err.println("[MusicPlayer] SearchUser error: " + err.getMessage());
            }
         });
      }
   }

   private void loadUserLikedSongs(NeteaseUser user) {
      if (user != null && !this.searching) {
         this.selectedUser = user;
         this.currentMode = MusicPlayerScreen.SearchMode.USER_LIKED;
         this.searching = true;
         this.results = List.of();
         this.scroll = 0;
         CompletableFuture.runAsync(() -> {
            try {
               this.results = this.service.api().getUserLikedSongs(user.userId(), 200);
            } catch (Throwable t) {
               this.results = List.of();
            }
         }).whenComplete((ok, err) -> this.searching = false);
      }
   }

   private void loadMyLikedSongs() {
      if (!this.searching) {
         this.currentMode = MusicPlayerScreen.SearchMode.MY_LIKED;
         this.activeSidebarItem = MusicPlayerScreen.SidebarItem.MY_LIKED;
         this.searching = true;
         this.results = List.of();
         this.userResults = List.of();
         this.scroll = 0;
         CompletableFuture.runAsync(() -> {
            try {
               long uid = this.fetchCurrentUserUid();
               if (uid <= 0L) {
                  System.err.println("[MusicPlayer] Cannot get current user uid");
                  this.results = List.of();
                  return;
               }

               this.results = this.service.api().getUserLikedSongs(uid, 200);
            } catch (Throwable t) {
               System.err.println("[MusicPlayer] Load my liked failed: " + t.getMessage());
               this.results = List.of();
            }
         }).whenComplete((ok, err) -> this.searching = false);
      }
   }

   private long fetchCurrentUserUid() {
      try {
         Map<String, String> cookies = this.loginManager.getLoginCookies();
         URI uri = URI.create("https://music.163.com/api/nuser/account/get");
         HttpClient client = HttpClient.newBuilder().followRedirects(Redirect.NORMAL).build();
         StringBuilder cookieStr = new StringBuilder();

         for (Entry<String, String> entry : cookies.entrySet()) {
            if (cookieStr.length() > 0) {
               cookieStr.append("; ");
            }

            cookieStr.append(entry.getKey()).append("=").append(entry.getValue());
         }

         HttpRequest req = HttpRequest.newBuilder(uri)
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
            .header("Referer", "https://music.163.com/")
            .header("Cookie", cookieStr.toString())
            .GET()
            .build();
         HttpResponse<String> resp = client.send(req, BodyHandlers.ofString(StandardCharsets.UTF_8));
         if (resp.statusCode() == 200) {
            JsonObject root = (JsonObject)new Gson().fromJson(resp.body(), JsonObject.class);
            if (root != null && root.has("account")) {
               JsonObject account = root.getAsJsonObject("account");
               if (account.has("id")) {
                  return account.get("id").getAsLong();
               }
            }

            if (root != null && root.has("profile")) {
               JsonObject profile = root.getAsJsonObject("profile");
               if (profile.has("userId")) {
                  return profile.get("userId").getAsLong();
               }
            }
         }
      } catch (Throwable t) {
         System.err.println("[MusicPlayer] fetchCurrentUserUid error: " + t.getMessage());
      }

      return -1L;
   }

   private void togglePlayPause() {
      if (this.service.getCurrentSong() != null) {
         if (this.service.getPlaybackState() == MusicPlayerService.PlaybackState.PLAYING && !this.service.isPaused()) {
            this.service.pause();
         } else {
            this.service.resume();
         }
      }
   }

   private void showLoginDialog() {
      this.showingLoginDialog = true;
      this.loginStatusMessage = "正在获取二维码...";
      this.loginStatusColor = -86;
      this.cleanupQrResources();
      this.loginManager.fetchUnikey().thenAccept(unikey -> {
         if (unikey != null) {
            this.generateQrTexture(unikey);
            this.loginManager.startPolling(unikey, new NeteaseLoginManager.LoginCallback() {
               @Override
               public void onStateChange(NeteaseLoginManager.LoginState newState, String message) {
                  MusicPlayerScreen.this.mc.execute(() -> {
                     MusicPlayerScreen.this.loginStatusMessage = message;
                     switch (newState) {
                        case WAITING_SCAN:
                           MusicPlayerScreen.this.loginStatusColor = -86;
                           break;
                        case SCANNED:
                           MusicPlayerScreen.this.loginStatusColor = -5570646;
                           break;
                        case SUCCESS:
                           MusicPlayerScreen.this.loginStatusColor = -16711936;
                           MusicPlayerScreen.this.showingLoginDialog = false;
                           MusicPlayerScreen.this.cleanupQrResources();
                           break;
                        case EXPIRED:
                           MusicPlayerScreen.this.loginStatusColor = -21846;
                           break;
                        case FAILED:
                           MusicPlayerScreen.this.loginStatusColor = -43691;
                     }
                  });
               }

               @Override
               public void onSuccess(Map<String, String> cookies) {
                  MusicPlayerScreen.this.mc.execute(() -> MusicPlayerScreen.this.service.api().setAuthCookies(cookies));
               }
            });
         }
      }).exceptionally(t -> {
         this.mc.execute(() -> {
            this.loginStatusMessage = "获取二维码失败";
            this.loginStatusColor = -43691;
         });
         return null;
      });
   }

   private void generateQrTexture(String unikey) {
      try {
         BufferedImage image = this.loginManager.generateQrCode(unikey);
         if (image != null) {
            NativeImage nativeImage = new NativeImage(Format.RGBA, image.getWidth(), image.getHeight(), false);

            for (int x = 0; x < image.getWidth(); x++) {
               for (int y = 0; y < image.getHeight(); y++) {
                  int rgb = image.getRGB(x, y);
                  int a = rgb >> 24 & 0xFF;
                  int r = rgb >> 16 & 0xFF;
                  int g = rgb >> 8 & 0xFF;
                  int b = rgb & 0xFF;
                  nativeImage.setPixelABGR(x, y, a << 24 | b << 16 | g << 8 | r);
               }
            }

            this.qrTexture = new DynamicTexture(() -> "FlowerClient dynamic image", nativeImage);
            this.qrTextureId = Identifier.fromNamespaceAndPath("alien", "music/qrcode_" + System.currentTimeMillis());
            this.mc.getTextureManager().register(this.qrTextureId, this.qrTexture);
         }
      } catch (Exception e) {
         System.err.println("[MusicPlayer] generateQrTexture failed: " + e.getMessage());
      }
   }

   public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
      int panelW = Math.min(680, this.width - 40);
      int panelH = Math.min(420, this.height - 40);
      int panelX = (this.width - panelW) / 2;
      int panelY = (this.height - panelH) / 2;
      if (FlowerClient.BLUR != null) {
         FlowerClient.BLUR.applyBlur(30.0F, panelX, panelY, panelW, panelH);
      }

      Render2DUtil.drawRoundedRect(context.pose(), panelX, panelY, panelW, panelH, 8.0F, new Color(20, 20, 23, 90));
      context.enableScissor(panelX, panelY, panelX + 130, panelY + panelH);
      Render2DUtil.drawRoundedRect(
         context.pose(), panelX, panelY, 260.0F, panelH, 8.0F, new Color(15, 15, 18, 50)
      );
      context.disableScissor();
      int sidebarLineH = panelH - 60;
      Render2DUtil.drawRect(context.pose(), panelX + 130 - 1, panelY, 1.0F, sidebarLineH, new Color(255, 255, 255, 12).getRGB());
      this.renderSidebar(context, mouseX, mouseY, panelX, panelY, panelH);
      this.renderTopBar(context, mouseX, mouseY, panelX + 130, panelY, panelW - 130);
      this.renderMainContent(context, mouseX, mouseY, panelX, panelY, panelW, panelH);
      this.renderBottomControlBar(context, mouseX, mouseY, panelX, panelY, panelW, panelH);
      if (this.showingLoginDialog) {
         this.drawLoginDialog(context, mouseX, mouseY, panelX, panelY, panelW, panelH);
      }
   }

   private void renderSidebar(GuiGraphicsExtractor ctx, int mouseX, int mouseY, int x, int y, int h) {
      FontManager.get(12.0F).drawString(ctx.pose(), "🎵 FlowerClient Music", x + 12, y + 20, -1);
      FontManager.get(9.0F).drawString(ctx.pose(), "发现", x + 15, y + 58, -8947849);
      boolean activeDiscover = this.activeSidebarItem == MusicPlayerScreen.SidebarItem.DISCOVER;
      boolean hoverDiscover = this.isHovered(mouseX, mouseY, x + 10, y + 74, 110, 26);
      Render2DUtil.drawRoundedRect(
         ctx.pose(),
         x + 10,
         y + 74,
         110.0F,
         26.0F,
         6.0F,
         new Color(255, 255, 255, activeDiscover ? 25 : (hoverDiscover ? 18 : 8))
      );
      if (activeDiscover) {
         Render2DUtil.drawRect(ctx.pose(), x + 10, y + 80, 3.0F, 14.0F, new Color(252, 60, 60).getRGB());
      }

      FontManager.get(10.0F).drawString(ctx.pose(), "发现音乐", x + 22, y + 82, activeDiscover ? -1 : -3355444);
      if (this.loginManager.isLoggedIn()) {
         FontManager.get(9.0F).drawString(ctx.pose(), "我的音乐", x + 15, y + 118, -8947849);
         boolean activeMyLiked = this.activeSidebarItem == MusicPlayerScreen.SidebarItem.MY_LIKED;
         boolean hoverMyLiked = this.isHovered(mouseX, mouseY, x + 10, y + 134, 110, 26);
         Render2DUtil.drawRoundedRect(
            ctx.pose(),
            x + 10,
            y + 134,
            110.0F,
            26.0F,
            6.0F,
            new Color(255, 255, 255, activeMyLiked ? 25 : (hoverMyLiked ? 18 : 8))
         );
         if (activeMyLiked) {
            Render2DUtil.drawRect(
               ctx.pose(), x + 10, y + 140, 3.0F, 14.0F, new Color(252, 60, 60).getRGB()
            );
         }

         FontManager.get(10.0F).drawString(ctx.pose(), "♥", x + 22, y + 142, new Color(252, 60, 60).getRGB());
         FontManager.get(10.0F).drawString(ctx.pose(), "我喜欢的音乐", x + 34, y + 142, activeMyLiked ? -1 : -3355444);
      }
   }

   private void renderTopBar(GuiGraphicsExtractor ctx, int mouseX, int mouseY, int x, int y, int w) {
      int searchX = x + 20;
      int searchY = y + 13;
      int searchW = 160;
      this.drawSearchField(ctx, mouseX, mouseY, searchX, searchY, searchW);
      int searchBtnX = searchX + searchW + 8;
      boolean hoverSong = this.isHovered(mouseX, mouseY, searchBtnX, searchY, 20, 20);
      FontManager.getIconFont(14.0F).drawString(ctx.pose(), "?", searchBtnX, searchY + 3, hoverSong ? -1 : -5592406);
      int loginX = x + w - 100;
      if (this.loginManager.isLoggedIn()) {
         Render2DUtil.drawCircle(ctx.pose(), loginX + 10, searchY + 7, 9.0F, new Color(252, 60, 60), 32);
         FontManager.get(10.0F).drawString(ctx.pose(), "已登录", loginX + 26, searchY + 4, -2236963);
         boolean hoverOut = this.isHovered(mouseX, mouseY, x + w - 30, searchY, 20, 20);
         FontManager.get(12.0F).drawString(ctx.pose(), "✕", x + w - 25, searchY + 3, hoverOut ? -43691 : -5592406);
      } else {
         boolean hoverLogin = this.isHovered(mouseX, mouseY, loginX, searchY, 80, 20);
         FontManager.get(10.0F).drawString(ctx.pose(), "点击登录", loginX + 25, searchY + 4, hoverLogin ? -1 : -5592406);
         Render2DUtil.drawCircle(ctx.pose(), loginX + 10, searchY + 7, 9.0F, new Color(80, 80, 80), 32);
      }
   }

   private void drawSearchField(GuiGraphicsExtractor ctx, int mouseX, int mouseY, int x, int y, int w) {
      Render2DUtil.drawRoundedRect(
         ctx.pose(), x, y, w, 20.0F, 4.0F, new Color(0, 0, 0, this.searchFocused ? 120 : 80)
      );
      Render2DUtil.drawRoundedStroke(
         ctx.pose(), x, y, w, 20.0F, 4.0F, new Color(255, 255, 255, this.searchFocused ? 60 : 25), 32
      );
      FontRenderer font = FontManager.get(10.0F);
      if (this.searchText.isEmpty()) {
         font.drawString(ctx.pose(), "Search...", x + 8, y + 6, -10066330);
      } else {
         String display = this.searchText;

         while (display.length() > 0 && font.getWidth(display) > w - 16) {
            display = display.substring(1);
         }

         font.drawString(ctx.pose(), display, x + 8, y + 6, -2236963);
         if (this.searchFocused) {
            boolean cursorVisible = (System.currentTimeMillis() - this.cursorBlinkStart) / 530L % 2L == 0L;
            if (cursorVisible) {
               String beforeCursor = this.searchText.substring(0, this.searchCursorPos);

               while (beforeCursor.length() > 0 && font.getWidth(beforeCursor) > w - 16) {
                  beforeCursor = beforeCursor.substring(1);
               }

               int cursorX = x + 8 + (int)font.getWidth(beforeCursor);
               Render2DUtil.drawRect(
                  ctx.pose(), cursorX, y + 4, 1.0F, 12.0F, new Color(255, 255, 255, 200).getRGB()
               );
            }
         }
      }

      if (this.searchFocused && this.searchText.isEmpty()) {
         boolean cursorVisible = (System.currentTimeMillis() - this.cursorBlinkStart) / 530L % 2L == 0L;
         if (cursorVisible) {
            Render2DUtil.drawRect(
               ctx.pose(), x + 8, y + 4, 1.0F, 12.0F, new Color(255, 255, 255, 200).getRGB()
            );
         }
      }
   }

   private void renderMainContent(GuiGraphicsExtractor ctx, int mouseX, int mouseY, int panelX, int panelY, int panelW, int panelH) {
      int x = panelX + 130;
      int y = panelY + 46;
      int w = panelW - 130;
      String title;
      if (this.currentMode == MusicPlayerScreen.SearchMode.MY_LIKED) {
         title = "我喜欢的音乐";
      } else if (this.currentMode == MusicPlayerScreen.SearchMode.USER_LIKED && this.selectedUser != null) {
         title = this.selectedUser.nickname() + " 的红心歌单";
      } else {
         title = this.searchText.isEmpty() ? "推荐内容" : this.searchText;
      }

      FontManager.get(14.0F).drawString(ctx.pose(), title, x + 20, y + 5, -1);
      if (this.currentMode == MusicPlayerScreen.SearchMode.SONGS && this.searchText.isEmpty()) {
         this.drawHistoryChips(ctx, mouseX, mouseY, x + 130, y + 5, w - 150);
      }

      int tabY = y + 32;
      if (this.currentMode == MusicPlayerScreen.SearchMode.USER_LIKED) {
         boolean hoverBack = this.isHovered(mouseX, mouseY, x + 20, tabY - 5, 40, 20);
         FontManager.get(10.0F).drawString(ctx.pose(), "< 返回", x + 16, tabY, hoverBack ? -1 : -6710887);
      } else if (this.currentMode != MusicPlayerScreen.SearchMode.MY_LIKED) {
         boolean hoverTabSong = this.isHovered(mouseX, mouseY, x + 20, tabY - 5, 30, 20);
         boolean hoverTabUser = this.isHovered(mouseX, mouseY, x + 60, tabY - 5, 30, 20);
         FontManager.get(11.0F)
            .drawString(ctx.pose(), "单曲", x + 20, tabY, !hoverTabSong && this.currentMode != MusicPlayerScreen.SearchMode.SONGS ? -6710887 : -1);
         if (this.currentMode == MusicPlayerScreen.SearchMode.SONGS) {
            Render2DUtil.drawRect(
               ctx.pose(), x + 23, tabY + 14, 18.0F, 2.0F, new Color(252, 60, 60).getRGB()
            );
         }

         FontManager.get(11.0F)
            .drawString(ctx.pose(), "用户", x + 60, tabY, !hoverTabUser && this.currentMode != MusicPlayerScreen.SearchMode.USERS ? -6710887 : -1);
         if (this.currentMode == MusicPlayerScreen.SearchMode.USERS) {
            Render2DUtil.drawRect(
               ctx.pose(), x + 63, tabY + 14, 18.0F, 2.0F, new Color(252, 60, 60).getRGB()
            );
         }
      }

      int headerY = y + 55;
      FontManager.get(9.0F).drawString(ctx.pose(), "#", x + 20, headerY, -8947849);
      FontManager.get(9.0F)
         .drawString(ctx.pose(), this.currentMode == MusicPlayerScreen.SearchMode.USERS ? "用户" : "标题", x + 85, headerY, -8947849);
      if (this.currentMode != MusicPlayerScreen.SearchMode.USERS) {
         FontManager.get(9.0F).drawString(ctx.pose(), "专辑", x + w / 2 + 10, headerY, -8947849);
         FontManager.get(9.0F).drawString(ctx.pose(), "时长", x + w - 60, headerY, -8947849);
      }

      int listY = headerY + 18;
      int listH = panelY + panelH - 60 - listY - 2;
      if (this.searching) {
         FontManager.get(10.0F).drawString(ctx.pose(), "加载中...", x + 20, listY + 15, -5592406);
      } else if (this.currentMode == MusicPlayerScreen.SearchMode.USERS) {
         this.drawUserTable(ctx, mouseX, mouseY, x + 15, listY, w - 30, listH);
      } else {
         this.drawSongTable(ctx, mouseX, mouseY, x + 15, listY, w - 30, listH);
      }
   }

   private void drawHistoryChips(GuiGraphicsExtractor ctx, int mouseX, int mouseY, int x, int y, int w) {
      if (this.cfg.searchHistory != null && !this.cfg.searchHistory.isEmpty()) {
         int cx = x;
         FontRenderer font = FontManager.get(9.0F);

         for (int i = 0; i < Math.min(5, this.cfg.searchHistory.size()); i++) {
            String q = this.cfg.searchHistory.get(i);
            if (q != null && !q.isBlank()) {
               int chipW = (int)font.getWidth(q) + 16;
               if (cx + chipW > x + w) {
                  break;
               }

               boolean hov = this.isHovered(mouseX, mouseY, cx, y, chipW, 16);
               Render2DUtil.drawRoundedRect(
                  ctx.pose(), cx, y, chipW, 16.0F, 8.0F, new Color(255, 255, 255, hov ? 35 : 18)
               );
               font.drawString(ctx.pose(), q, cx + 8, y + 4, hov ? -1 : -3355444);
               cx += chipW + 6;
            }
         }
      }
   }

   private void drawSongTable(GuiGraphicsExtractor ctx, int mouseX, int mouseY, int x, int y, int w, int h) {
      if (this.results != null && !this.results.isEmpty()) {
         ctx.enableScissor(x, y, x + w, y + h);
         int start = Math.max(0, this.scroll / 38);
         int maxVisible = Math.max(1, h / 38 + 2);
         int yy = y - this.scroll % 38;

         for (int i = start; i < Math.min(this.results.size(), start + maxVisible); i++) {
            NeteaseSong s = this.results.get(i);
            boolean hovered = this.isHovered(mouseX, mouseY, x, yy, w, 38);
            if (hovered) {
               Render2DUtil.drawRoundedRect(
                  ctx.pose(), x, yy, w, 38.0F, 4.0F, new Color(255, 255, 255, 20)
               );
            } else if (i % 2 == 1) {
               Render2DUtil.drawRoundedRect(
                  ctx.pose(), x, yy, w, 38.0F, 4.0F, new Color(255, 255, 255, 5)
               );
            }

            FontManager.get(9.0F).drawString(ctx.pose(), String.format("%02d", i + 1), x + 5, yy + 14, -10066330);
            Identifier tex = this.service.getAlbumTexFor(s);
            if (tex != null) {
               ctx.blit(
                  tex,
                  x + 30,
                  yy + 6,
                  0,
                  0,
                  26.0F,
                  26.0F,
                  26.0F,
                  26.0F
               );
            } else {
               Render2DUtil.drawRoundedRect(
                  ctx.pose(),
                  x + 30,
                  yy + 6,
                  26.0F,
                  26.0F,
                  4.0F,
                  new Color(80, 80, 80, 100)
               );
            }

            String title = s.name().length() > 20 ? s.name().substring(0, 19) + "..." : s.name();
            FontManager.get(10.0F).drawString(ctx.pose(), title, x + 65, yy + 8, -2236963);
            FontManager.get(8.0F).drawString(ctx.pose(), s.artists(), x + 65, yy + 22, -8947849);
            FontManager.get(9.0F).drawString(ctx.pose(), "单曲", x + w / 2 - 5, yy + 14, -7829368);
            String time = String.format("%02d:%02d", s.durationMs() / 1000L / 60L, s.durationMs() / 1000L % 60L);
            FontManager.get(9.0F).drawString(ctx.pose(), time, x + w - 45, yy + 14, -8947849);
            yy += 38;
         }

         ctx.disableScissor();
      }
   }

   private void drawUserTable(GuiGraphicsExtractor ctx, int mouseX, int mouseY, int x, int y, int w, int h) {
      if (this.userResults != null && !this.userResults.isEmpty()) {
         ctx.enableScissor(x, y, x + w, y + h);
         int start = Math.max(0, this.scroll / 38);
         int maxVisible = Math.max(1, h / 38 + 2);
         int yy = y - this.scroll % 38;

         for (int i = start; i < Math.min(this.userResults.size(), start + maxVisible); i++) {
            NeteaseUser u = this.userResults.get(i);
            boolean hovered = this.isHovered(mouseX, mouseY, x, yy, w, 38);
            if (hovered) {
               Render2DUtil.drawRoundedRect(
                  ctx.pose(), x, yy, w, 38.0F, 4.0F, new Color(255, 255, 255, 20)
               );
            } else if (i % 2 == 1) {
               Render2DUtil.drawRoundedRect(
                  ctx.pose(), x, yy, w, 38.0F, 4.0F, new Color(255, 255, 255, 5)
               );
            }

            FontManager.get(9.0F).drawString(ctx.pose(), String.format("%02d", i + 1), x + 5, yy + 14, -10066330);
            Render2DUtil.drawCircle(ctx.pose(), x + 43, yy + 19, 13.0F, new Color(80, 80, 80), 32);
            FontManager.get(10.0F).drawString(ctx.pose(), u.nickname(), x + 65, yy + 8, -2236963);
            String sig = u.signature() != null && !u.signature().isBlank() ? u.signature() : "UID: " + u.userId();
            if (sig.length() > 25) {
               sig = sig.substring(0, 24) + "...";
            }

            FontManager.get(8.0F).drawString(ctx.pose(), sig, x + 65, yy + 22, -8947849);
            yy += 38;
         }

         ctx.disableScissor();
      }
   }

   private void renderBottomControlBar(GuiGraphicsExtractor ctx, int mouseX, int mouseY, int panelX, int panelY, int panelW, int panelH) {
      int x = panelX;
      int w = panelW;
      int bottomY = panelY + panelH - 60;
      ctx.enableScissor(x, bottomY, x + w, panelY + panelH);
      Render2DUtil.drawRoundedRect(
         ctx.pose(), x, bottomY - 60, w, 120.0F, 8.0F, new Color(20, 20, 23, 60)
      );
      ctx.disableScissor();
      Render2DUtil.drawRect(ctx.pose(), x, bottomY, w, 1.0F, new Color(255, 255, 255, 12).getRGB());
      int barX = x;
      int barY = bottomY;
      int barW = w;
      boolean hoverProgress = this.isHovered(mouseX, mouseY, barX, barY - 4, barW, 10) || this.draggingProgress;
      int barHeight = hoverProgress ? 4 : 2;
      Render2DUtil.drawRect(ctx.pose(), barX, barY, barW, barHeight, new Color(255, 255, 255, 20).getRGB());
      NeteaseSong cur = this.service.getCurrentSong();
      if (cur != null && cur.durationMs() > 0L) {
         long pos = this.draggingProgress ? this.dragSeekMs : this.service.getSongPositionMs();
         double p = Math.max(0.0, Math.min(1.0, (double)pos / cur.durationMs()));
         int fillW = (int)Math.round(barW * p);
         Render2DUtil.drawRect(ctx.pose(), barX, barY, fillW, barHeight, new Color(252, 60, 60, 255).getRGB());
         if (hoverProgress) {
            Render2DUtil.drawCircle(
               ctx.pose(), barX + fillW, barY + barHeight / 2.0F, 5.0F, Color.WHITE, 32
            );
            if (this.draggingProgress) {
               this.dragSeekMs = (long)(
                  Math.max(0.0, Math.min(1.0, (double)(mouseX - barX) / barW))
                     * cur.durationMs()
               );
            }
         }
      }

      if (cur != null) {
         Identifier tex = this.service.getAlbumTexFor(cur);
         if (tex != null) {
            ctx.blit(
               tex,
               x + 15,
               bottomY + 10,
               0,
               0,
               40.0F,
               40.0F,
               40.0F,
               40.0F
            );
         } else {
            Render2DUtil.drawRoundedRect(
               ctx.pose(),
               x + 15,
               bottomY + 10,
               40.0F,
               40.0F,
               4.0F,
               new Color(80, 80, 80, 100)
            );
         }

         FontManager.get(10.0F).drawString(ctx.pose(), cur.name(), x + 65, bottomY + 16, -1);
         FontManager.get(8.0F).drawString(ctx.pose(), cur.artists(), x + 65, bottomY + 32, -7829368);
      }

      int centerX = x + w / 2;
      int centerY = bottomY + 30;
      boolean isLoopOne = this.service.getPlayMode() == MusicPlayerService.PlayMode.LOOP_ONE;
      boolean hoverMode = this.isHovered(mouseX, mouseY, centerX - 80, centerY - 15, 30, 30);
      FontRenderer f = FontManager.getIconFont(14.0F);
      String icon = isLoopOne ? "1" : "↻";
      f.drawString(
         ctx.pose(),
         icon,
         centerX - 65 - f.getWidth(icon) / 2.0F,
         centerY - f.getFontHeight(icon) / 2.0F,
         hoverMode ? -1 : -5592406
      );
      boolean hoverPrev = this.isHovered(mouseX, mouseY, centerX - 42, centerY - 15, 30, 30);
      FontRenderer fx = FontManager.get(16.0F);
      fx.drawString(
         ctx.pose(),
         "|<",
         centerX - 27 - fx.getWidth("|<") / 2.0F,
         centerY - fx.getFontHeight("|<") / 2.0F,
         hoverPrev ? -1 : -3355444
      );
      boolean isPlaying = this.service.getPlaybackState() == MusicPlayerService.PlaybackState.PLAYING && !this.service.isPaused();
      boolean hoverPlay = this.isHovered(mouseX, mouseY, centerX - 16, centerY - 16, 32, 32);
      Render2DUtil.drawCircle(ctx.pose(), centerX, centerY, 16.0F, new Color(252, 60, 60, hoverPlay ? 255 : 220), 32);
      FontRenderer fxx = FontManager.getIconFont(18.0F);
      String iconx = isPlaying ? "||" : ">";
      fxx.drawString(
         ctx.pose(),
         iconx,
         centerX - fxx.getWidth(iconx) / 2.0F,
         centerY - fxx.getFontHeight(iconx) / 2.0F,
         -1
      );
      boolean hoverNext = this.isHovered(mouseX, mouseY, centerX + 22, centerY - 15, 30, 30);
      FontRenderer fxxx = FontManager.get(16.0F);
      fxxx.drawString(
         ctx.pose(),
         ">|",
         centerX + 37 - fxxx.getWidth(">|") / 2.0F,
         centerY - fxxx.getFontHeight(">|") / 2.0F,
         hoverNext ? -1 : -3355444
      );
      boolean hoverLyric = this.isHovered(mouseX, mouseY, centerX + 60, centerY - 15, 30, 30);
      FontRenderer fxxxx = FontManager.getIconFont(14.0F);
      fxxxx.drawString(
         ctx.pose(),
         "词",
         centerX + 75 - fxxxx.getWidth("词") / 2.0F,
         centerY - fxxxx.getFontHeight("词") / 2.0F,
         this.cfg.desktopLyrics ? -246724 : (hoverLyric ? -1 : -5592406)
      );
      int rightX = x + w - 110;
      FontRenderer fxxxxx = FontManager.getIconFont(14.0F);
      fxxxxx.drawString(ctx.pose(), "♪", rightX, centerY - fxxxxx.getFontHeight("♪") / 2.0F, -5592406);
      int volBarX = rightX + 22;
      int volBarY = centerY - 1;
      int volBarW = 60;
      int volBarH = 3;
      boolean hoverVol = this.isHovered(mouseX, mouseY, volBarX - 5, volBarY - 5, volBarW + 10, 14) || this.draggingVolume;
      Render2DUtil.drawRoundedRect(ctx.pose(), volBarX, volBarY, volBarW, volBarH, 1.5F, new Color(255, 255, 255, 30));
      if (this.draggingVolume) {
         this.cfg.volume01 = Math.max(0.0F, Math.min(1.0F, (float)(mouseX - volBarX) / volBarW));
         this.service.setVolume01(this.cfg.volume01);
      }

      int fillVolW = (int)(volBarW * this.cfg.volume01);
      Render2DUtil.drawRoundedRect(ctx.pose(), volBarX, volBarY, fillVolW, volBarH, 1.5F, new Color(255, 255, 255, 200));
      if (hoverVol) {
         Render2DUtil.drawCircle(ctx.pose(), volBarX + fillVolW, volBarY + 1.5F, 4.0F, Color.WHITE, 32);
      }
   }

   private void drawLoginDialog(GuiGraphicsExtractor ctx, int mouseX, int mouseY, int panelX, int panelY, int panelW, int panelH) {
      int dialogW = 200;
      int dialogH = 240;
      int dialogX = panelX + (panelW - dialogW) / 2;
      int dialogY = panelY + (panelH - dialogH) / 2;
      Render2DUtil.drawRoundedRect(ctx.pose(), dialogX, dialogY, dialogW, dialogH, 8.0F, new Color(25, 25, 28, 240));
      Render2DUtil.drawRoundedStroke(ctx.pose(), dialogX, dialogY, dialogW, dialogH, 8.0F, new Color(255, 255, 255, 40), 48);
      FontManager.get(11.0F).drawString(ctx.pose(), "使用网易云App扫码登录", dialogX + 35, dialogY + 15, -1);
      if (this.qrTextureId != null) {
         ctx.blit(
            this.qrTextureId,
            dialogX + 25,
            dialogY + 40,
            0,
            0,
            150.0F,
            150.0F,
            150.0F,
            150.0F
         );
      } else {
         Render2DUtil.drawRoundedRect(
            ctx.pose(),
            dialogX + 25,
            dialogY + 40,
            150.0F,
            150.0F,
            4.0F,
            new Color(60, 60, 60, 200)
         );
      }

      FontManager.get(9.0F)
         .drawCenteredString(ctx.pose(), this.loginStatusMessage, dialogX + dialogW / 2, dialogY + 195, this.loginStatusColor);
      boolean hoverRefresh = this.isHovered(mouseX, mouseY, dialogX + 50, dialogY + dialogH - 30, 100, 20);
      Render2DUtil.drawRoundedRect(
         ctx.pose(),
         dialogX + 50,
         dialogY + dialogH - 30,
         100.0F,
         20.0F,
         4.0F,
         new Color(255, 255, 255, hoverRefresh ? 30 : 15)
      );
      FontManager.get(9.0F)
         .drawCenteredString(ctx.pose(), "↻ 重新获取", dialogX + dialogW / 2, dialogY + dialogH - 25, hoverRefresh ? -1 : -5592406);
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      double mouseX = event.x();
      double mouseY = event.y();
      int button = event.button();
      if (button != 0) {
         return super.mouseClicked(event, doubleClick);
      }

      int panelW = Math.min(680, this.width - 40);
      int panelH = Math.min(420, this.height - 40);
      int panelX = (this.width - panelW) / 2;
      int panelY = (this.height - panelH) / 2;
      int mainX = panelX + 130;
      int mainW = panelW - 130;
      int searchX = mainX + 20;
      int searchY = panelY + 13;
      int searchW = 160;
      if (this.showingLoginDialog) {
         int dialogW = 200;
         int dialogH = 240;
         int dialogX = panelX + (panelW - dialogW) / 2;
         int dialogY = panelY + (panelH - dialogH) / 2;
         if (this.isHovered(mouseX, mouseY, dialogX + 50, dialogY + dialogH - 30, 100, 20)) {
            this.loginManager.stopPolling();
            this.showLoginDialog();
            return true;
         }

         if (!this.isHovered(mouseX, mouseY, dialogX, dialogY, dialogW, dialogH)) {
            this.showingLoginDialog = false;
            this.loginManager.stopPolling();
            this.cleanupQrResources();
         }

         return true;
      } else {
         if (this.isHovered(mouseX, mouseY, searchX, searchY, searchW, 20)) {
            this.searchFocused = true;
            this.cursorBlinkStart = System.currentTimeMillis();
            this.searchCursorPos = this.searchText.length();
            return true;
         }

         this.searchFocused = false;
         if (this.isHovered(mouseX, mouseY, panelX + 10, panelY + 74, 110, 26)) {
            this.activeSidebarItem = MusicPlayerScreen.SidebarItem.DISCOVER;
            this.currentMode = MusicPlayerScreen.SearchMode.SONGS;
            if (!this.searchText.isBlank()) {
               this.doSearch();
            } else {
               this.results = List.of();
               this.userResults = List.of();
            }

            return true;
         } else {
            if (this.loginManager.isLoggedIn() && this.isHovered(mouseX, mouseY, panelX + 10, panelY + 134, 110, 26)) {
               this.loadMyLikedSongs();
               return true;
            }

            int searchBtnX = searchX + searchW + 8;
            if (this.isHovered(mouseX, mouseY, searchBtnX, searchY, 20, 20)) {
               if (this.currentMode == MusicPlayerScreen.SearchMode.USERS) {
                  this.doSearchUsers();
               } else {
                  this.doSearch();
               }

               return true;
            } else {
               int loginX = mainX + mainW - 100;
               if (this.loginManager.isLoggedIn() && this.isHovered(mouseX, mouseY, mainX + mainW - 30, panelY + 16, 20, 20)) {
                  this.logout();
                  return true;
               }

               if (!this.loginManager.isLoggedIn() && this.isHovered(mouseX, mouseY, loginX, panelY + 16, 80, 20)) {
                  this.showLoginDialog();
                  return true;
               }

               if (this.currentMode == MusicPlayerScreen.SearchMode.SONGS && this.searchText.isEmpty()) {
                  int cx = mainX + 130;
                  int cy = panelY + 46 + 5;
                  FontRenderer font = FontManager.get(9.0F);
                  if (this.cfg.searchHistory != null) {
                     for (int i = 0; i < Math.min(5, this.cfg.searchHistory.size()); i++) {
                        String q = this.cfg.searchHistory.get(i);
                        if (q != null && !q.isBlank()) {
                           int chipW = (int)font.getWidth(q) + 16;
                           if (cx + chipW > mainX + mainW - 20) {
                              break;
                           }

                           if (this.isHovered(mouseX, mouseY, cx, cy, chipW, 16)) {
                              this.searchText = q;
                              this.searchCursorPos = q.length();
                              this.doSearch();
                              return true;
                           }

                           cx += chipW + 6;
                        }
                     }
                  }
               }

               int tabY = panelY + 46 + 32;
               if (this.currentMode == MusicPlayerScreen.SearchMode.USER_LIKED) {
                  if (this.isHovered(mouseX, mouseY, mainX + 16, tabY - 5, 40, 20)) {
                     this.currentMode = MusicPlayerScreen.SearchMode.USERS;
                     return true;
                  }
               } else if (this.currentMode != MusicPlayerScreen.SearchMode.MY_LIKED) {
                  if (this.isHovered(mouseX, mouseY, mainX + 20, tabY - 5, 30, 20)) {
                     this.currentMode = MusicPlayerScreen.SearchMode.SONGS;
                     this.doSearch();
                     return true;
                  }

                  if (this.isHovered(mouseX, mouseY, mainX + 60, tabY - 5, 30, 20)) {
                     this.currentMode = MusicPlayerScreen.SearchMode.USERS;
                     this.doSearchUsers();
                     return true;
                  }
               }

               int listY = panelY + 46 + 73;
               int listH = panelY + panelH - 60 - listY - 2;
               if (this.isHovered(mouseX, mouseY, mainX + 15, listY, mainW - 30, listH)) {
                  int idx = (int)(mouseY - listY + this.scroll) / 38;
                  if (this.currentMode == MusicPlayerScreen.SearchMode.USERS) {
                     if (idx >= 0 && idx < this.userResults.size()) {
                        this.loadUserLikedSongs(this.userResults.get(idx));
                        return true;
                     }
                  } else if (idx >= 0 && idx < this.results.size()) {
                     this.service.setQueue(this.results, idx);
                     return true;
                  }
               }

               int bottomY = panelY + panelH - 60;
               int centerX = panelX + panelW / 2;
               int centerY = bottomY + 30;
               int rightX = panelX + panelW - 110;
               if (this.isHovered(mouseX, mouseY, panelX, bottomY - 4, panelW, 10)) {
                  if (this.service.getCurrentSong() != null) {
                     this.draggingProgress = true;
                  }

                  return true;
               } else if (this.isHovered(mouseX, mouseY, rightX + 22, centerY - 5, 60, 14)) {
                  this.draggingVolume = true;
                  return true;
               } else if (this.isHovered(mouseX, mouseY, centerX - 80, centerY - 15, 30, 30)) {
                  this.service
                     .setPlayMode(
                        this.service.getPlayMode() == MusicPlayerService.PlayMode.LOOP_ONE
                           ? MusicPlayerService.PlayMode.QUEUE
                           : MusicPlayerService.PlayMode.LOOP_ONE
                     );
                  return true;
               } else if (this.isHovered(mouseX, mouseY, centerX - 42, centerY - 15, 30, 30)) {
                  this.service.prev();
                  return true;
               } else if (this.isHovered(mouseX, mouseY, centerX - 16, centerY - 16, 32, 32)) {
                  this.togglePlayPause();
                  return true;
               } else if (this.isHovered(mouseX, mouseY, centerX + 22, centerY - 15, 30, 30)) {
                  this.service.next();
                  return true;
               } else if (this.isHovered(mouseX, mouseY, centerX + 60, centerY - 15, 30, 30)) {
                  this.cfg.desktopLyrics = !this.cfg.desktopLyrics;
                  this.cfg.save();
                  return true;
               } else {
                  return super.mouseClicked(event, doubleClick);
               }
            }
         }
      }
   }

   public boolean keyPressed(KeyEvent event) {
      int keyCode = event.key();
      int scanCode = event.scancode();
      int modifiers = event.modifiers();
      if (this.searchFocused) {
         switch (keyCode) {
            case 256:
               if (!this.searchText.isEmpty()) {
                  this.searchText = "";
                  this.searchCursorPos = 0;
               } else {
                  this.searchFocused = false;
               }

               return true;
            case 257:
            case 335:
               this.searchFocused = false;
               if (this.currentMode == MusicPlayerScreen.SearchMode.USERS) {
                  this.doSearchUsers();
               } else {
                  this.doSearch();
               }

               return true;
            case 259:
               if (this.searchCursorPos > 0) {
                  this.searchText = this.searchText.substring(0, this.searchCursorPos - 1) + this.searchText.substring(this.searchCursorPos);
                  this.searchCursorPos--;
                  this.cursorBlinkStart = System.currentTimeMillis();
               }

               return true;
            case 261:
               if (this.searchCursorPos < this.searchText.length()) {
                  this.searchText = this.searchText.substring(0, this.searchCursorPos) + this.searchText.substring(this.searchCursorPos + 1);
                  this.cursorBlinkStart = System.currentTimeMillis();
               }

               return true;
            case 262:
               if (this.searchCursorPos < this.searchText.length()) {
                  this.searchCursorPos++;
               }

               this.cursorBlinkStart = System.currentTimeMillis();
               return true;
            case 263:
               if (this.searchCursorPos > 0) {
                  this.searchCursorPos--;
               }

               this.cursorBlinkStart = System.currentTimeMillis();
               return true;
            case 268:
               this.searchCursorPos = 0;
               this.cursorBlinkStart = System.currentTimeMillis();
               return true;
            case 269:
               this.searchCursorPos = this.searchText.length();
               this.cursorBlinkStart = System.currentTimeMillis();
               return true;
            default:
               if (keyCode == 65 && (modifiers & 2) != 0) {
                  this.searchCursorPos = this.searchText.length();
                  return true;
               } else {
                  return true;
               }
         }
      } else if (keyCode == 256) {
         if (this.showingLoginDialog) {
            this.showingLoginDialog = false;
            this.loginManager.stopPolling();
            this.cleanupQrResources();
            return true;
         } else {
            this.onClose();
            return true;
         }
      } else {
         return super.keyPressed(event);
      }
   }

   public boolean charTyped(CharacterEvent event) {
      char chr = (char)event.codepoint();
      int modifiers = 0;
      if (this.searchFocused) {
         if (chr >= ' ' && chr != 127) {
            if (this.searchText.length() >= 60) {
               return true;
            }

            this.searchText = this.searchText.substring(0, this.searchCursorPos) + chr + this.searchText.substring(this.searchCursorPos);
            this.searchCursorPos++;
            this.cursorBlinkStart = System.currentTimeMillis();
            return true;
         } else {
            return true;
         }
      } else {
         return super.charTyped(event);
      }
   }

   public boolean mouseReleased(MouseButtonEvent event) {
      double mouseX = event.x();
      double mouseY = event.y();
      int button = event.button();
      if (this.draggingProgress && this.service.getCurrentSong() != null) {
         this.service.seekTo(this.dragSeekMs);
         this.dragSeekMs = -1L;
         this.draggingProgress = false;
         return true;
      } else if (this.draggingVolume) {
         this.draggingVolume = false;
         this.cfg.save();
         return true;
      } else {
         return super.mouseReleased(event);
      }
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double h, double v) {
      if (this.showingLoginDialog) {
         return false;
      }

      int listH = Math.min(420, this.height - 40) - 46 - 60 - 73;
      int contentSize = this.currentMode == MusicPlayerScreen.SearchMode.USERS ? this.userResults.size() : this.results.size();
      this.scroll = Math.max(0, Math.min(this.scroll - (int)(v * 38.0), Math.max(0, contentSize * 38 - listH)));
      this.cfg.lastScroll = this.scroll;
      this.cfg.save();
      return super.mouseScrolled(mouseX, mouseY, h, v);
   }

   public void onClose() {
      this.mc.setScreen(this.parent);
      if (this.loginManager != null) {
         this.loginManager.stopPolling();
      }

      this.cleanupQrResources();
   }

   public boolean isPauseScreen() {
      return false;
   }

   private boolean isHovered(double mx, double my, int x, int y, int w, int h) {
      return mx >= x && mx <= x + w && my >= y && my <= y + h;
   }

   private enum SearchMode {
      SONGS,
      USERS,
      USER_LIKED,
      MY_LIKED;
   }

   private enum SidebarItem {
      DISCOVER,
      MY_LIKED;
   }
}
