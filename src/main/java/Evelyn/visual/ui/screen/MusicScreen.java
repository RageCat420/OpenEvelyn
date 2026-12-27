package Evelyn.visual.ui.screen;

import Evelyn.visual.module.MenuThemes;
import Evelyn.visual.module.modules.player.NetEaseMusicModule;
import Evelyn.visual.render.SkijaRenderer;
import Evelyn.visual.render.SkijaUi;
import Evelyn.visual.ui.UiTheme;
import Evelyn.visual.ui.prism.PrismStyle;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.humbleui.skija.Canvas;
import io.github.humbleui.skija.Image;
import io.github.humbleui.skija.Paint;
import io.github.humbleui.skija.SamplingMode;
import io.github.humbleui.skija.impl.Managed;
import io.github.humbleui.types.RRect;
import io.github.humbleui.types.Rect;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import top.fpsmaster.music.QrCode;
import tritium.ncm.OptionsUtil;
import tritium.ncm.api.CloudMusicApi;
import tritium.ncm.music.AudioPlayer;
import tritium.ncm.music.CloudMusic;
import tritium.ncm.music.MusicProvider;
import tritium.ncm.music.NcmLyrics;
import tritium.ncm.music.QRCodeGenerator;
import tritium.ncm.music.QqMusic;
import tritium.ncm.music.CloudMusic.QrLoginState;
import tritium.ncm.music.NcmLyrics.Line;
import tritium.ncm.music.dto.Music;
import tritium.ncm.music.dto.PlayList;
import tritium.utils.json.JsonUtils;

public final class MusicScreen extends AbstractSkijaScreen {
   private static final int TITLE_HEIGHT = 36;
   private static final int PLAYER_HEIGHT = 48;
   private static final int ROW_HEIGHT = 34;
   private static final int TEXT = -1;
   private static final int TEXT_MUTED = -1879048193;
   private static final int OUTLINE = 536870911;
   private static final Identifier LOGO_TEXTURE = Identifier.fromNamespaceAndPath("setsuna", "textures/hud/watermark_logo.png");
   private static final Paint COVER_PAINT = new Paint().setAntiAlias(true).setDither(true);
   private static final Paint BACKGROUND_PAINT = new Paint().setAntiAlias(true).setDither(true);
   private static final String CONTROL_PREVIOUS = "H";
   private static final String CONTROL_PAUSE = "A";
   private static final String CONTROL_PLAY = "B";
   private static final String CONTROL_NEXT = "E";
   private static final String MUSIC_HOME = "A";
   private static final String MUSIC_SEARCH = "K";
   private static final String MUSIC_LIKE = "C";
   private static final String MUSIC_DAILY = "D";
   private static final String MUSIC_VOLUME_LOW = "I";
   private static final String MUSIC_VOLUME_HIGH = "J";
   private static final String CLIENT_REFRESH = "D";
   private static final String CLIENT_CLOSE = "p";
   private static final HttpClient COVER_HTTP = HttpClient.newBuilder().followRedirects(Redirect.NORMAL).connectTimeout(Duration.ofSeconds(8L)).build();
   private final Screen parent;
   private final UiControls.TextInput search = new UiControls.TextInput(128);
   private EditBox searchInput;
   private final List<MusicScreen.ClickRegion> clickRegions = new ArrayList<>();
   private final Map<String, Image> coverImages = new HashMap<>();
   private final Map<String, Float> interactionAnimations = new HashMap<>();
   private final Set<String> loadingCovers = ConcurrentHashMap.newKeySet();
   private final Map<String, Long> coverRetryAt = new ConcurrentHashMap<>();
   private MusicScreen.Page page = MusicScreen.Page.HOME;
   private MusicProvider provider = MusicProvider.NETEASE;
   private PlayList selectedPlaylist;
   private List<PlayList> recommendations = List.of();
   private List<Music> homeSongs = List.of();
   private List<Music> visibleSongs = List.of();
   private List<Music> playlistSongs = List.of();
   private float contentScroll;
   private boolean searching;
   private boolean accountBusy;
   private boolean playQueued;
   private boolean loadingPage;
   private boolean loadingHome;
   private boolean draggingProgress;
   private boolean draggingVolume;
   private float pendingSeek = -1.0F;
   private int searchGeneration;
   private int pageRequestGeneration;
   private String status = "Ready";
   private boolean statusError;
   private boolean disposed;
   private volatile QrLoginState qrLoginState = QrLoginState.IDLE;
   private Thread qrLoginThread;
   private Image qrImage;
   private String qrImageAddress = "";
   private boolean nowPlayingView;
   private float nowPlayingTransition;
   private long lastFrameNanos = System.nanoTime();
   private float preferredVolume = 0.25F;
   private boolean preferredVolumeChanged;
   private AudioPlayer volumePlayer;
   private Image customBackground;
   private final float[] spectrumBars = new float[56];
   private float panelTransition;
   private float pageTransition = 1.0F;
   private float navHighlightY = Float.NaN;
   private float frameDelta;
   private boolean closing;
   private boolean closeReady;

   public MusicScreen(Screen screen) {
      super(Component.literal("Music"));
      this.parent = screen;
      this.search.setPlaceholder("Search...");
   }

   @Override
   protected int backdropColor() {
      return setAlpha(this.backgroundColor(), 184);
   }

   protected void init() {
      this.disposed = false;
      boolean searchWasFocused = this.search.isFocused();
      this.searchInput = new EditBox(this.font, 0, 0, 1, 1, Component.literal("Music search"));
      this.searchInput.setMaxLength(128);
      this.searchInput.setBordered(false);
      this.searchInput.setCanLoseFocus(true);
      this.searchInput.setValue(this.search.text());
      this.searchInput.setResponder(this.search::setText);
      this.searchInput.active = searchWasFocused;
      this.addWidget(this.searchInput);
      if (searchWasFocused) {
         this.setFocused(this.searchInput);
      }

      if (this.customBackground != null) {
         this.customBackground.close();
      }

      this.customBackground = MusicBackgroundSettings.loadImage();
      MusicScreen.Layout layout2 = this.layout();
      this.updateInputBounds(layout2);
      this.initializeProvider();
   }

   @Override
   protected void drawScreen(Canvas canvas) {
      if (MenuThemes.prismForScreen()) {
         PrismStyle.backdrop(canvas, this.width, this.height, this.mouseX, this.mouseY, false, false);
      }

      SkijaUi.withFont("Client", () -> this.drawMusicScreen(canvas));
   }

   private void drawMusicScreen(Canvas canvas) {
      this.updateViewTransition();
      MusicScreen.Layout layout3 = this.libraryLayout();
      this.updateInputBounds(layout3);
      this.clickRegions.clear();
      float easeOutCubic2 = easeOutCubic(this.panelTransition);
      float panelScale = 0.955F + easeOutCubic2 * 0.045F;
      int save2 = canvas.save();

      try {
         canvas.translate(this.width * 0.5F, this.height * 0.5F);
         canvas.scale(panelScale, panelScale);
         canvas.translate(-this.width * 0.5F, -this.height * 0.5F);
         this.drawLibrary(canvas, layout3);
         if (this.nowPlayingTransition > 0.001F && CloudMusic.currentlyPlaying != null) {
            this.clickRegions.clear();
            float easeOutCubic3 = easeOutCubic(this.nowPlayingTransition);
            MusicScreen.Layout layout2 = this.nowPlayingLayout();
            int save3 = canvas.save();

            try {
               canvas.translate(0.0F, (1.0F - easeOutCubic3) * Math.max(1, this.height));
               SkijaUi.dropShadowRounded(
                  canvas,
                  layout2.frame.x(),
                  layout2.frame.y(),
                  layout2.frame.width(),
                  layout2.frame.height(),
                  6.0F,
                  5.0F,
                  18.0F,
                  -1342177280
               );
               canvas.clipRRect(RRect.makeXYWH(layout2.frame.x(), layout2.frame.y(), layout2.frame.width(), layout2.frame.height(), 6.0F));
               this.drawNowPlaying(canvas, layout2);
            } finally {
               canvas.restoreToCount(save3);
            }

            if (!this.nowPlayingView || this.nowPlayingTransition < 0.92F) {
               this.clickRegions.clear();
            }
         }
      } finally {
         canvas.restoreToCount(save2);
      }

      if (this.panelTransition < 0.92F || this.closing) {
         this.clickRegions.clear();
      }
   }

   private void drawLibrary(Canvas canvas, MusicScreen.Layout layout2) {
      this.drawWindow(canvas, layout2);
      int save2 = canvas.save();

      try {
         canvas.clipRRect(RRect.makeXYWH(layout2.frame.x(), layout2.frame.y(), layout2.frame.width(), layout2.frame.height(), 6.0F));
         this.drawSidebar(canvas, layout2);
         this.drawTopBar(canvas, layout2);
         int save3 = canvas.save();

         try {
            canvas.clipRect(Rect.makeXYWH(layout2.content.x(), layout2.content.y(), layout2.content.width(), layout2.content.height()));
            float easeOutCubic2 = easeOutCubic(this.pageTransition);
            canvas.translate((1.0F - easeOutCubic2) * 12.0F, 0.0F);
            if (!this.hasAccount()) {
               this.drawLogin(canvas, layout2);
            } else {
               this.drawContent(canvas, layout2);
            }
         } finally {
            canvas.restoreToCount(save3);
         }

         this.drawPlayer(canvas, layout2);
      } finally {
         canvas.restoreToCount(save2);
      }
   }

   private void drawWindow(Canvas canvas, MusicScreen.Layout layout2) {
      UiControls.Box box = layout2.frame;
      if (MenuThemes.prismForScreen()) {
         PrismStyle.glass(canvas, box.x() - 1.0F, box.y() - 1.0F, box.width() + 2.0F, box.height() + 2.0F, 7.0F, this.mouseX, this.mouseY, 1.0F, false);
      }

      SkijaUi.dropShadowRounded(canvas, box.x(), box.y(), box.width(), box.height(), 6.0F, 5.0F, 18.0F, -1342177280);
      int save2 = canvas.save();

      try {
         canvas.clipRRect(RRect.makeXYWH(box.x(), box.y(), box.width(), box.height(), 6.0F));
         SkijaUi.rounded(canvas, box.x(), box.y(), box.width(), box.height(), 6.0F, this.backgroundColor());
         if (this.customBackground != null) {
            drawImageCover(canvas, this.customBackground, box, NetEaseMusicModule.INSTANCE.backgroundOpacity.get() * 255 / 100);
            SkijaUi.rounded(canvas, box.x(), box.y(), box.width(), box.height(), 6.0F, setAlpha(this.backgroundColor(), 92));
         }

         SkijaUi.fill(
            canvas,
            layout2.main.x(),
            layout2.main.y(),
            layout2.main.width(),
            layout2.main.height(),
            this.customBackground == null ? this.surfaceColor() : setAlpha(this.surfaceColor(), 178)
         );
         SkijaUi.line(
            canvas, layout2.sidebar.x() + layout2.sidebar.width(), box.y(), layout2.sidebar.x() + layout2.sidebar.width(), box.y() + box.height(), 0.6F, 536870911
         );
         SkijaUi.gradient(canvas, box.x(), box.y(), box.width(), 2.0F, this.accent(), this.secondary(), false, 0.0F);
      } finally {
         canvas.restoreToCount(save2);
      }
   }

   private void drawTopBar(Canvas canvas, MusicScreen.Layout layout2) {
      SkijaUi.fill(
         canvas,
         layout2.main.x(),
         layout2.frame.y(),
         layout2.main.width(),
         36.0F,
         this.customBackground == null ? this.backgroundColor() : setAlpha(this.backgroundColor(), 205)
      );
      SkijaUi.line(
         canvas,
         layout2.main.x(),
         layout2.frame.y() + 36.0F,
         layout2.frame.x() + layout2.frame.width(),
         layout2.frame.y() + 36.0F,
         0.6F,
         536870911
      );
      this.search.draw(canvas, this.mouseX, this.mouseY, this.accent(), setAlpha(this.accent(), 24), 654311423);
      this.drawProviderSelector(canvas, layout2);
      this.drawSmallIconButton(canvas, layout2.back, "p", SkijaUi.IconSet.CLIENT_ICONS, true, false, 8.0F);
      this.clickRegions.add(new MusicScreen.ClickRegion(MusicScreen.Action.BACK, null, layout2.back));
   }

   private void drawProviderSelector(Canvas canvas, MusicScreen.Layout layout2) {
      float startX = layout2.search.x() + layout2.search.width() + 8.0F;
      float availableWidth = Math.max(0.0F, layout2.back.x() - startX - 7.0F);
      float gap = 3.0F;
      float buttonWidth = Math.min(58.0F, Math.max(34.0F, (availableWidth - gap) * 0.5F));
      if (!(availableWidth < 71.0F)) {
         UiControls.Box box = new UiControls.Box(startX, layout2.frame.y() + 9.0F, buttonWidth, 18.0F);
         UiControls.Box box2 = new UiControls.Box(startX + buttonWidth + gap, layout2.frame.y() + 9.0F, buttonWidth, 18.0F);
         this.drawProviderButton(canvas, box, MusicProvider.NETEASE, buttonWidth < 48.0F ? "NE" : "NetEase");
         this.drawProviderButton(canvas, box2, MusicProvider.QQ, "QQ");
      }
   }

   private void drawProviderButton(Canvas canvas, UiControls.Box box, MusicProvider musicProvider, String text) {
      boolean selected = this.provider == musicProvider;
      boolean contains2 = box.contains(this.mouseX, this.mouseY);
      SkijaUi.rounded(
         canvas,
         box.x(),
         box.y(),
         box.width(),
         box.height(),
         3.0F,
         selected ? setAlpha(this.accent(), 48) : (contains2 ? 419430399 : 218103807)
      );
      UiControls.centeredText(canvas, text, box, selected ? this.accent() : -1879048193, false);
      this.clickRegions.add(new MusicScreen.ClickRegion(MusicScreen.Action.SOURCE, musicProvider, box));
   }

   private void drawSidebar(Canvas canvas, MusicScreen.Layout layout2) {
      SkijaUi.fill(
         canvas,
         layout2.sidebar.x(),
         layout2.frame.y(),
         layout2.sidebar.width(),
         layout2.frame.height(),
         this.customBackground == null ? this.sidebarColor() : setAlpha(this.sidebarColor(), 218)
      );
      this.drawSetsunaLogo(canvas, layout2.sidebar.x() + (layout2.sidebar.width() - 21.0F) * 0.5F, layout2.frame.y() + 8.0F, 21.0F);
      String text = this.profileName();
      UiControls.Box box = layout2.avatar;
      SkijaUi.rounded(canvas, box.x(), box.y(), box.width(), box.height(), box.width() * 0.5F, !this.hasAccount() ? 587202559 : setAlpha(this.accent(), 66));
      UiControls.centeredText(canvas, firstLetter(text), box, !this.hasAccount() ? -1879048193 : -1, true);
      if (!layout2.compact) {
         UiControls.centeredText(
            canvas,
            UiControls.ellipsize(text, layout2.sidebar.width() - 8.0F),
            new UiControls.Box(layout2.sidebar.x() + 4.0F, box.y() + box.height() + 3.0F, layout2.sidebar.width() - 8.0F, 12.0F),
            -1879048193,
            false
         );
      }

      float navY2 = layout2.navY;

      byte switch2 = switch (this.page) {
         case HOME, PLAYLIST -> 0;
         case SEARCH -> 1;
         case LIKED -> 2;
         case DAILY -> 3;
      };
      float navHighlightTargetY = navY2 + switch2 * 24;
      if (!Float.isFinite(this.navHighlightY)) {
         this.navHighlightY = navHighlightTargetY;
      }

      this.navHighlightY = this.navHighlightY + (navHighlightTargetY - this.navHighlightY) * Math.min(1.0F, this.frameDelta * 10.0F);
      SkijaUi.rounded(canvas, layout2.sidebar.x() + 5.0F, this.navHighlightY, layout2.sidebar.width() - 10.0F, 20.0F, 3.0F, setAlpha(this.accent(), 42));
      this.drawNav(canvas, layout2, "A", MenuThemes.prismForScreen() ? "首页" : "Home", MusicScreen.Page.HOME, navY2);
      this.drawNav(canvas, layout2, "K", MenuThemes.prismForScreen() ? "搜索" : "Search", MusicScreen.Page.SEARCH, navY2 + 24.0F);
      this.drawNav(canvas, layout2, "C", MenuThemes.prismForScreen() ? "喜欢" : "Like", MusicScreen.Page.LIKED, navY2 + 48.0F);
      this.drawNav(
         canvas,
         layout2,
         "D",
         MenuThemes.prismForScreen() ? (this.provider == MusicProvider.QQ ? "榜单" : "每日") : (this.provider == MusicProvider.QQ ? "Top" : "Daily"),
         MusicScreen.Page.DAILY,
         navY2 + 72.0F
      );
      this.drawSmallIconButton(canvas, layout2.reload, "D", SkijaUi.IconSet.CLIENT_ICONS, !this.accountBusy && !this.playQueued, false, 9.0F);
      this.drawSmallIconButton(canvas, layout2.logout, "p", SkijaUi.IconSet.CLIENT_ICONS, this.hasAccount() && !this.accountBusy && !this.playQueued, true, 8.0F);
      this.clickRegions.add(new MusicScreen.ClickRegion(MusicScreen.Action.RELOAD, null, layout2.reload));
      this.clickRegions.add(new MusicScreen.ClickRegion(MusicScreen.Action.LOGOUT, null, layout2.logout));
   }

   private void drawNav(Canvas canvas, MusicScreen.Layout layout2, String text3, String text2, MusicScreen.Page page2, float navY) {
      UiControls.Box box = new UiControls.Box(
         layout2.sidebar.x() + 6.0F, navY, layout2.sidebar.width() - 12.0F, 20.0F
      );
      boolean active = this.page == page2 || page2 == MusicScreen.Page.HOME && this.page == MusicScreen.Page.PLAYLIST;
      boolean contains2 = box.contains(this.mouseX, this.mouseY);
      float hoverProgress = this.animateInteraction("nav:" + text2, contains2);
      int bgColor = active ? 0 : withAlpha(620756991, hoverProgress);
      SkijaUi.rounded(canvas, box.x(), box.y(), box.width(), box.height(), 3.0F, bgColor);
      float iconSize = 8.0F;
      float textSize = 7.0F;
      float iconWidthPx = SkijaUi.iconWidth(text3, iconSize, SkijaUi.IconSet.TRITIUM_MUSIC);
      float labelWidth = SkijaUi.textWidth(text2, textSize);
      float iconTextGap = 4.0F;
      float contentX = box.x() + Math.max(3.0F, (box.width() - iconWidthPx - iconTextGap - labelWidth) * 0.5F);
      int textColor = active ? this.accent() : (contains2 ? -1 : -1459617793);
      SkijaUi.icon(canvas, text3, contentX, box.y(), box.height(), textColor, iconSize, SkijaUi.IconSet.TRITIUM_MUSIC);
      SkijaUi.text(canvas, text2, contentX + iconWidthPx + iconTextGap, box.y(), box.height(), textColor, textSize);
      this.clickRegions.add(new MusicScreen.ClickRegion(MusicScreen.Action.PAGE, page2, box));
   }

   private void drawLogin(Canvas canvas, MusicScreen.Layout layout2) {
      this.syncQrImage();
      UiControls.Box box2 = layout2.content;
      float loginBlockWidth = Math.min(286.0F, Math.max(120.0F, box2.width() - 30.0F));
      float loginBlockX = box2.x() + (box2.width() - loginBlockWidth) * 0.5F;
      SkijaUi.boldText(
         canvas,
         MenuThemes.prismForScreen() ? (this.provider == MusicProvider.QQ ? "QQ 音乐" : "网易云音乐") + " · 扫码登录" : this.provider.displayName() + " QR Login",
         loginBlockX,
         layout2.qrCode.y() - 23.0F,
         18.0F,
         -1,
         12.0F
      );
      UiControls.Box box = layout2.qrCode;
      SkijaUi.rounded(canvas, box.x() - 2.0F, box.y() - 2.0F, box.width() + 4.0F, box.height() + 4.0F, 4.0F, 889192447);
      SkijaUi.rounded(canvas, box.x(), box.y(), box.width(), box.height(), 3.0F, -1);
      if (this.qrImage != null) {
         canvas.drawImageRect(this.qrImage, Rect.makeXYWH(box.x(), box.y(), box.width(), box.height()));
      } else if (MenuThemes.prismForScreen()) {
         PrismStyle.glass(canvas, box.x(), box.y(), box.width(), box.height(), 3.0F, -1.0F, -1.0F, 1.0F, false);
         PrismStyle.emblem(canvas, box.x() + box.width() / 2.0F, box.y() + box.height() * 0.42F, box.width() * 0.21F);
         if (box.height() > 46.0F) {
            SkijaUi.text(
               canvas, "等待生成", box.x() + (box.width() - SkijaUi.textWidth("等待生成", 8.0F)) / 2.0F, box.y() + box.height() * 0.71F, 12.0F, -3488804, 8.0F
            );
         }
      } else {
         UiControls.centeredText(canvas, "...", box, -15722728, true);
      }

      this.drawMusicButton(
         canvas,
         layout2.qrLogin,
         MenuThemes.prismForScreen() ? (this.accountBusy ? "刷新二维码" : "生成二维码") : (this.accountBusy ? "Refresh QR code" : "Generate QR code"),
         !this.playQueued,
         true
      );
      String text2 = this.qrLoginStatus();
      if (MenuThemes.prismForScreen() && "Not loaded".equals(text2)) {
         text2 = "生成后，请用对应音乐应用扫码。";
      }

      SkijaUi.text(canvas, UiControls.ellipsize(text2, loginBlockWidth), loginBlockX, layout2.qrLogin.y() + 25.0F, 12.0F, this.statusError ? UiTheme.DANGER : -1879048193, 8.0F);
      this.clickRegions.add(new MusicScreen.ClickRegion(MusicScreen.Action.QR_LOGIN, null, layout2.qrLogin));
   }

   private void drawContent(Canvas canvas, MusicScreen.Layout layout2) {
      switch (this.page) {
         case HOME:
            this.drawHome(canvas, layout2);
            break;
         case SEARCH:
         case LIKED:
         case DAILY:
            this.drawSongPage(canvas, layout2);
            break;
         case PLAYLIST:
            this.drawPlaylist(canvas, layout2);
      }
   }

   private void drawHome(Canvas canvas, MusicScreen.Layout layout2) {
      List list = this.homePlaylists();
      if (this.homeSongs.isEmpty()) {
         this.primeHomeSongs();
      }

      UiControls.Box box = layout2.content;
      float padding = 14.0F;
      float bannerHeight = UiControls.clamp(box.height() * 0.34F, 72.0F, 126.0F);
      float cardGap = 8.0F;
      int columns = Math.max(2, Math.min(5, (int)((box.width() - padding * 2.0F) / 76.0F)));
      float cardWidth = Math.max(42.0F, (box.width() - padding * 2.0F - cardGap * (columns - 1)) / columns);
      int count = Math.min(this.homeSongs.size(), 18);
      float contentHeight = bannerHeight + cardWidth + 82.0F + count * 34;
      this.clampScroll(box.height(), contentHeight);
      float contentY = box.y() + this.contentScroll;
      UiControls.Box box3 = new UiControls.Box(
         box.x() + padding,
         contentY + 10.0F,
         box.width() - padding * 2.0F,
         bannerHeight - 10.0F
      );
      SkijaUi.rounded(canvas, box3.x(), box3.y(), box3.width(), box3.height(), 3.0F, -15590628);
      Music music2 = this.homeSongs.isEmpty() ? null : this.homeSongs.getFirst();
      if (music2 != null) {
         float coverWidth = Math.min(box3.width() * 0.43F, box3.height() * 1.55F);
         UiControls.Box box5 = new UiControls.Box(box3.x() + box3.width() - coverWidth, box3.y(), coverWidth, box3.height());
         this.drawCover(canvas, "music:" + music2.cacheKey(), music2.getCoverUrl(512), box5, 3.0F);
         SkijaUi.gradient(
            canvas,
            box5.x() - 1.0F,
            box5.y(),
            box5.width() * 0.58F,
            box5.height(),
            -15590628,
            1186588,
            false,
            0.0F
         );
         SkijaUi.text(
            canvas,
            "SETSUNA SELECTION",
            box3.x() + 14.0F,
            box3.y() + 12.0F,
            10.0F,
            this.accent(),
            6.0F
         );
         SkijaUi.boldText(
            canvas,
            UiControls.ellipsize(music2.getName(), box3.width() * 0.5F),
            box3.x() + 14.0F,
            box3.y() + 28.0F,
            24.0F,
            -1,
            15.0F
         );
         SkijaUi.text(
            canvas,
            UiControls.ellipsize(music2.getArtistsName(), box3.width() * 0.48F),
            box3.x() + 14.0F,
            box3.y() + 51.0F,
            13.0F,
            -1879048193,
            7.0F
         );
         UiControls.Box box4 = new UiControls.Box(
            box3.x() + 14.0F,
            box3.y() + box3.height() - 28.0F,
            58.0F,
            18.0F
         );
         this.drawMusicButton(canvas, box4, "Play now", !this.playQueued, true);
         this.clickRegions.add(new MusicScreen.ClickRegion(MusicScreen.Action.PLAY_SONG, new MusicScreen.SongClick(this.homeSongs, 0), box4));
      } else {
         SkijaUi.boldText(
            canvas,
            this.loadingHome ? "Loading your music" : "Your music, in one place",
            box3.x() + 14.0F,
            box3.y() + 25.0F,
            26.0F,
            -1,
            15.0F
         );
         SkijaUi.text(
            canvas,
            UiControls.ellipsize(this.displayStatus(), box3.width() - 28.0F),
            box3.x() + 14.0F,
            box3.y() + 55.0F,
            14.0F,
            -1879048193,
            7.0F
         );
      }

      float playlistsTitleY = contentY + bannerHeight + 9.0F;
      SkijaUi.boldText(canvas, "For you", box.x() + padding, playlistsTitleY, 18.0F, -1, 11.0F);
      SkijaUi.text(
         canvas,
         "CURATED PLAYLISTS",
         box.x() + padding + 46.0F,
         playlistsTitleY + 4.0F,
         10.0F,
         1493172223,
         5.5F
      );
      float rowY = playlistsTitleY + 21.0F;
      int count2 = Math.min(list.size(), columns);

      for (int index = 0; index < count2; index++) {
         PlayList playList = (PlayList)list.get(index);
         float cardX = box.x() + padding + index * (cardWidth + cardGap);
         UiControls.Box box2 = new UiControls.Box(cardX, rowY, cardWidth, cardWidth * 0.72F);
         if (intersects(box2, box)) {
            this.drawCover(canvas, "playlist:" + playList.cacheKey(), playList.getCoverUrl(), box2, 3.0F);
            if (box2.contains(this.mouseX, this.mouseY)) {
               SkijaUi.fill(canvas, box2.x(), box2.y(), box2.width(), box2.height(), 536870912);
               drawPlayDisc(
                  canvas,
                  box2.x() + box2.width() - 11.0F,
                  box2.y() + box2.height() - 11.0F,
                  8.0F,
                  -1,
                  -653783794
               );
            }

            SkijaUi.text(
               canvas,
               UiControls.ellipsize(playList.getName(), cardWidth),
               cardX,
               box2.y() + box2.height() + 3.0F,
               12.0F,
               -1,
               7.0F
            );
            this.clickRegions
               .add(
                  new MusicScreen.ClickRegion(
                     MusicScreen.Action.PLAYLIST, playList, new UiControls.Box(cardX, rowY, cardWidth, box2.height() + 15.0F)
                  )
               );
         }
      }

      float recentTitleY = rowY + cardWidth * 0.72F + 24.0F;
      SkijaUi.boldText(canvas, "Recently queued", box.x() + padding, recentTitleY, 17.0F, -1, 10.0F);
      this.drawSongs(
         canvas,
         box.x() + padding,
         recentTitleY + 20.0F,
         box.width() - padding * 2.0F,
         this.homeSongs.subList(0, count),
         box
      );
   }

   private void drawPlaylist(Canvas canvas, MusicScreen.Layout layout2) {
      if (this.selectedPlaylist == null) {
         this.page = MusicScreen.Page.HOME;
         this.drawHome(canvas, layout2);
      } else {
         if (this.loadingPage && this.playlistSongs.isEmpty() && this.selectedPlaylist.musics != null && !this.selectedPlaylist.musics.isEmpty()) {
            this.playlistSongs = safeCopy(this.selectedPlaylist.musics);
            this.loadingPage = false;
            this.setStatus(this.playlistSongs.size() + " songs", false);
         } else if (this.loadingPage
            && this.selectedPlaylist.musics != null
            && this.selectedPlaylist.musics.isEmpty()
            && (this.selectedPlaylist.musicsLoaded || !this.selectedPlaylist.musicsQueried)) {
            this.loadingPage = false;
            this.setStatus(this.selectedPlaylist.musicsLoaded ? "No songs" : "Playlist load failed", !this.selectedPlaylist.musicsLoaded);
         }

         UiControls.Box box2 = layout2.content;
         float count = 104 + this.playlistSongs.size() * 34;
         this.clampScroll(box2.height(), count);
         float contentY = box2.y() + this.contentScroll;
         UiControls.Box box = new UiControls.Box(
            box2.x() + 12.0F,
            contentY + 12.0F,
            72.0F,
            72.0F
         );
         SkijaUi.rounded(canvas, box.x(), box.y(), box.width(), box.height(), 6.0F, this.cardColor());
         this.drawCover(canvas, "playlist:" + this.selectedPlaylist.cacheKey(), this.selectedPlaylist.getCoverUrl(), box, 6.0F);
         float infoX = box.x() + box.width() + 12.0F;
         SkijaUi.boldText(
            canvas,
            UiControls.ellipsize(this.selectedPlaylist.getName(), box2.width() - 108.0F),
            infoX,
            contentY + 19.0F,
            19.0F,
            -1,
            12.0F
         );
         SkijaUi.text(
            canvas,
            playlistInfo(this.selectedPlaylist),
            infoX,
            contentY + 40.0F,
            12.0F,
            -1879048193,
            8.0F
         );
         UiControls.Box box3 = new UiControls.Box(
            infoX, contentY + 62.0F, 50.0F, 20.0F
         );
         UiControls.Box box4 = new UiControls.Box(
            infoX + 56.0F,
            contentY + 62.0F,
            62.0F,
            20.0F
         );
         this.drawMusicButton(canvas, box3, "Play", !this.playlistSongs.isEmpty() && !this.playQueued, true);
         this.drawMusicButton(canvas, box4, "Shuffle", !this.playlistSongs.isEmpty() && !this.playQueued, false);
         this.clickRegions.add(new MusicScreen.ClickRegion(MusicScreen.Action.PLAY_ALL, null, box3));
         this.clickRegions.add(new MusicScreen.ClickRegion(MusicScreen.Action.SHUFFLE, null, box4));
         this.drawSongs(
            canvas,
            box2.x() + 10.0F,
            contentY + 98.0F,
            box2.width() - 20.0F,
            this.playlistSongs,
            box2
         );
      }
   }

   private void drawSongPage(Canvas canvas, MusicScreen.Layout layout2) {
      UiControls.Box box = layout2.content;
      float count = 48 + this.visibleSongs.size() * 34;
      this.clampScroll(box.height(), count);
      float contentY = box.y() + this.contentScroll;
      SkijaUi.boldText(
         canvas,
         this.pageTitle(),
         box.x() + 12.0F,
         contentY + 10.0F,
         18.0F,
         -1,
         11.0F
      );
      int statusError2 = this.statusError ? UiTheme.DANGER : -1879048193;
      SkijaUi.text(
         canvas,
         UiControls.ellipsize(this.loadingPage ? "Loading..." : this.displayStatus(), box.width() - 24.0F),
         box.x() + 12.0F,
         contentY + 27.0F,
         12.0F,
         statusError2,
         7.0F
      );
      this.drawSongs(
         canvas,
         box.x() + 10.0F,
         contentY + 47.0F,
         box.width() - 20.0F,
         this.visibleSongs,
         box
      );
   }

   private void drawSongs(Canvas canvas, float listX, float listY, float rowWidth, List<Music> list, UiControls.Box box2) {
      if (list.isEmpty()) {
         UiControls.centeredText(
            canvas,
            this.loadingPage ? "Loading..." : "No songs",
            new UiControls.Box(
               listX,
               Math.max(listY, box2.y() + 48.0F),
               rowWidth,
               Math.max(24.0F, box2.y() + box2.height() - Math.max(listY, box2.y() + 48.0F))
            ),
            -1879048193,
            false
         );
      } else {
         for (int index = 0; index < list.size(); index++) {
            Music music2 = (Music)list.get(index);
            float rowY = listY + index * 34;
            if (!(rowY + 30.0F < box2.y()) && !(rowY > box2.y() + box2.height())) {
               UiControls.Box box = new UiControls.Box(listX, rowY, rowWidth, 30.0F);
               boolean matches = music2.equals(CloudMusic.currentlyPlaying);
               int rowColor = matches ? setAlpha(this.accent(), 36) : (box.contains(this.mouseX, this.mouseY) ? 352321535 : 0);
               SkijaUi.rounded(canvas, box.x(), box.y(), box.width(), box.height(), 3.0F, rowColor);
               UiControls.Box box3 = new UiControls.Box(
                  box.x() + 5.0F,
                  box.y() + 4.0F,
                  22.0F,
                  22.0F
               );
               this.drawCover(canvas, "music:" + music2.cacheKey(), music2.getCoverUrl(64), box3, 2.0F);
               SkijaUi.text(
                  canvas,
                  String.format("%02d", index + 1),
                  box.x() + 32.0F,
                  box.y() + 9.0F,
                  12.0F,
                  matches ? this.accent() : 1426063359,
                  5.5F
               );
               float durationWidth = 40.0F;
               float nameWidth = box.width() > 290.0F
                  ? box.width() * 0.58F - 55.0F
                  : box.width() - 102.0F;
               SkijaUi.text(
                  canvas,
                  UiControls.ellipsize(music2.getName(), nameWidth),
                  box.x() + 48.0F,
                  box.y() + 4.0F,
                  13.0F,
                  -1,
                  8.0F
               );
               SkijaUi.text(
                  canvas,
                  UiControls.ellipsize(music2.getArtistsName(), nameWidth),
                  box.x() + 48.0F,
                  box.y() + 16.0F,
                  11.0F,
                  -1879048193,
                  7.0F
               );
               float durationX = box.x() + box.width() - durationWidth;
               if (box.width() > 290.0F) {
                  String text2 = qualityLabel(music2);
                  float badgeWidth = SkijaUi.textWidth(text2, 5.5F) + 8.0F;
                  float badgeX = durationX - badgeWidth - 8.0F;
                  float albumX = box.x() + box.width() * 0.58F;
                  float albumWidth = Math.max(0.0F, badgeX - albumX - 7.0F);
                  if (music2.getAlbum() != null && albumWidth > 18.0F) {
                     SkijaUi.text(
                        canvas,
                        UiControls.ellipsize(music2.getAlbum().getName(), albumWidth),
                        albumX,
                        box.y() + 9.0F,
                        12.0F,
                        1660944383,
                        6.0F
                     );
                  }

                  SkijaUi.rounded(
                     canvas,
                     badgeX,
                     box.y() + 8.0F,
                     badgeWidth,
                     13.0F,
                     2.0F,
                     setAlpha(this.secondary(), 31)
                  );
                  UiControls.centeredText(
                     canvas,
                     text2,
                     new UiControls.Box(badgeX, box.y() + 8.0F, badgeWidth, 13.0F),
                     this.secondary(),
                     false
                  );
               }

               SkijaUi.text(
                  canvas,
                  formatDuration((float)music2.getDuration()),
                  durationX,
                  box.y() + 9.0F,
                  12.0F,
                  -1879048193,
                  7.0F
               );
               this.clickRegions.add(new MusicScreen.ClickRegion(MusicScreen.Action.PLAY_SONG, new MusicScreen.SongClick(list, index), box));
            }
         }
      }
   }

   private void drawPlayer(Canvas canvas, MusicScreen.Layout layout2) {
      UiControls.Box box3 = layout2.player;
      SkijaUi.fill(canvas, box3.x(), box3.y(), box3.width(), box3.height(), MenuThemes.prismForScreen() ? -14672587 : -100069873);
      SkijaUi.line(canvas, box3.x(), box3.y(), box3.x() + box3.width(), box3.y(), 0.6F, 536870911);
      Music music2 = CloudMusic.currentlyPlaying;
      AudioPlayer audioPlayer = this.accountBusy ? null : CloudMusic.player;
      float progressRatio = this.playbackProgress(audioPlayer);
      UiControls.Box box5 = layout2.progress;
      boolean contains2 = box5.contains(this.mouseX, this.mouseY) || this.draggingProgress;
      SkijaUi.rounded(canvas, box5.x(), box5.y(), box5.width(), box5.height(), 2.0F, contains2 ? 1224736767 : 553648127);
      SkijaUi.rounded(canvas, box5.x(), box5.y(), box5.width() * progressRatio, box5.height(), 2.0F, this.accent());
      this.clickRegions.add(new MusicScreen.ClickRegion(MusicScreen.Action.PROGRESS, null, new UiControls.Box(box5.x(), box5.y() - 4.0F, box5.width(), 11.0F)));
      UiControls.Box box4 = layout2.playerCover;
      SkijaUi.rounded(canvas, box4.x(), box4.y(), box4.width(), box4.height(), 2.0F, this.cardColor());
      if (music2 != null) {
         this.drawCover(canvas, "music:" + music2.cacheKey(), music2.getCoverUrl(96), box4, 2.0F);
         this.clickRegions
            .add(
               new MusicScreen.ClickRegion(
                  MusicScreen.Action.NOW_PLAYING, null, new UiControls.Box(box4.x(), box4.y(), layout2.trackTextWidth + box4.width() + 8.0F, box4.height())
               )
            );
      }

      SkijaUi.text(
         canvas,
         UiControls.ellipsize(music2 == null ? (MenuThemes.prismForScreen() ? "未播放" : "Not Playing") : music2.getName(), layout2.trackTextWidth),
         box4.x() + box4.width() + 6.0F,
         box3.y() + 7.0F,
         12.0F,
         -1,
         7.0F
      );
      SkijaUi.text(
         canvas,
         UiControls.ellipsize(music2 == null ? (MenuThemes.prismForScreen() ? "—" : "None") : music2.getArtistsName(), layout2.trackTextWidth),
         box4.x() + box4.width() + 6.0F,
         box3.y() + 19.0F,
         11.0F,
         -1879048193,
         6.0F
      );
      boolean controlsEnabled = audioPlayer != null && !this.playQueued;
      this.drawPlayerButton(canvas, layout2.previous, "H", controlsEnabled);
      this.drawPlayerButton(canvas, layout2.pause, audioPlayer != null && !audioPlayer.isPausing() ? "A" : "B", controlsEnabled);
      this.drawPlayerButton(canvas, layout2.next, "E", controlsEnabled);
      this.clickRegions.add(new MusicScreen.ClickRegion(MusicScreen.Action.PREVIOUS, null, layout2.previous));
      this.clickRegions.add(new MusicScreen.ClickRegion(MusicScreen.Action.PAUSE, null, layout2.pause));
      this.clickRegions.add(new MusicScreen.ClickRegion(MusicScreen.Action.NEXT, null, layout2.next));
      if (music2 != null) {
         String text2 = formatDuration(this.currentTime(audioPlayer)) + " / " + formatDuration(this.totalTime(music2, audioPlayer));
         if (layout2.time.width() > 2.0F) {
            SkijaUi.text(canvas, UiControls.ellipsize(text2, layout2.time.width()), layout2.time.x(), layout2.time.y(), layout2.time.height(), -855638017, 6.0F);
         }

         this.drawLikeButton(canvas, layout2.like, this.isLiked(music2));
         this.clickRegions.add(new MusicScreen.ClickRegion(MusicScreen.Action.LIKE, music2, layout2.like));
      }

      float volumeLevel = this.currentVolume(audioPlayer);
      UiControls.Box box = layout2.volume;
      SkijaUi.rounded(canvas, box.x(), box.y(), box.width(), box.height(), 2.0F, 956301311);
      SkijaUi.rounded(canvas, box.x(), box.y(), box.width() * volumeLevel, box.height(), 2.0F, this.accent());
      drawVolumeKnob(canvas, box, volumeLevel);
      UiControls.Box box2 = new UiControls.Box(box.x() - 16.0F, box.y() - 6.0F, 13.0F, 14.0F);
      drawCenteredIcon(canvas, volumeLevel <= 0.01F ? "I" : "J", box2, -1191182337, 9.0F, SkijaUi.IconSet.TRITIUM_MUSIC);
      this.clickRegions
         .add(
            new MusicScreen.ClickRegion(
               MusicScreen.Action.VOLUME, null, new UiControls.Box(box2.x(), box.y() - 7.0F, box.x() + box.width() - box2.x() + 3.0F, 17.0F)
            )
         );
   }

   private void drawNowPlaying(Canvas canvas, MusicScreen.Layout layout2) {
      UiControls.Box box2 = layout2.frame;
      SkijaUi.fill(canvas, box2.x(), box2.y(), box2.width(), box2.height(), this.backgroundColor());
      if (this.customBackground != null) {
         drawImageCover(canvas, this.customBackground, box2, NetEaseMusicModule.INSTANCE.backgroundOpacity.get() * 255 / 100);
      }

      SkijaUi.gradient(
         canvas,
         box2.x(),
         box2.y(),
         box2.width(),
         box2.height(),
         setAlpha(mixColor(this.surfaceColor(), this.accent(), 0.12F), this.customBackground == null ? 255 : 205),
         setAlpha(this.backgroundColor(), this.customBackground == null ? 255 : 220),
         false,
         0.0F
      );
      Music music2 = CloudMusic.currentlyPlaying;
      AudioPlayer audioPlayer = this.accountBusy ? null : CloudMusic.player;
      if (music2 == null) {
         this.nowPlayingView = false;
      } else {
         NcmLyrics.ensureLoaded(music2);
         float padding = layout2.compact ? 10.0F : 18.0F;
         float headerHeight = 34.0F;
         float queueWidth = layout2.compact
            ? 0.0F
            : UiControls.clamp(box2.width() * 0.245F, 112.0F, 190.0F);
         float queueX = box2.x() + box2.width() - queueWidth;
         float maxCoverSize = UiControls.clamp(
            box2.width() * (layout2.compact ? 0.32F : 0.29F),
            92.0F,
            215.0F
         );
         float coverSize = Math.min(
            maxCoverSize - padding * 1.4F,
            Math.max(72.0F, box2.height() - headerHeight - 76.0F)
         );
         coverSize = Math.min(coverSize, box2.height() * 0.57F);
         float coverX = box2.x() + padding;
         float coverY = box2.y()
            + headerHeight
            + Math.max(10.0F, (box2.height() - headerHeight - 48.0F - coverSize) * 0.43F);
         UiControls.Box box = new UiControls.Box(coverX, coverY, coverSize, coverSize);
         this.drawNowPlayingHeader(canvas, layout2, music2);
         SkijaUi.dropShadowRounded(
            canvas,
            box.x(),
            box.y(),
            box.width(),
            box.height(),
            2.0F,
            4.0F,
            14.0F,
            -1744830464
         );
         this.drawCover(canvas, "music-large:" + music2.getId(), music2.getCoverUrl(1024), box, 2.0F);
         SkijaUi.fill(
            canvas, box.x(), box.y() + box.height() - 19.0F, box.width(), 19.0F, -1006105330
         );
         SkijaUi.text(
            canvas,
            "SETSUNA RECORDS",
            box.x() + 6.0F,
            box.y() + box.height() - 13.0F,
            10.0F,
            -1073741825,
            5.0F
         );
         String text2 = String.format("ST - %02d", Math.max(1, CloudMusic.curIdx + 1));
         SkijaUi.text(
            canvas,
            text2,
            box.x() + box.width() - SkijaUi.textWidth(text2, 5.0F) - 6.0F,
            box.y() + box.height() - 13.0F,
            10.0F,
            -1073741825,
            5.0F
         );
         if (music2.getAlbum() != null) {
            SkijaUi.text(
               canvas,
               "ALBUM",
               box.x(),
               box.y() + box.height() + 9.0F,
               9.0F,
               this.accent(),
               5.0F
            );
            SkijaUi.boldText(
               canvas,
               UiControls.ellipsize(music2.getAlbum().getName(), box.width()),
               box.x(),
               box.y() + box.height() + 20.0F,
               16.0F,
               -1,
               9.0F
            );
         }

         float detailsX = box.x() + box.width() + (layout2.compact ? 12 : 22);
         float detailsRight = queueWidth > 0.0F ? queueX - 18.0F : box2.x() + box2.width() - padding;
         float detailsWidth = Math.max(92.0F, detailsRight - detailsX);
         this.drawNowPlayingDetails(canvas, music2, audioPlayer, detailsX, coverY, detailsWidth, layout2);
         if (queueWidth > 0.0F) {
            this.drawQueue(canvas, music2, new UiControls.Box(queueX, box2.y() + headerHeight, queueWidth, box2.height() - headerHeight));
         }
      }
   }

   private void drawNowPlayingHeader(Canvas canvas, MusicScreen.Layout layout2, Music music) {
      UiControls.Box box = layout2.frame;
      this.drawSetsunaLogo(canvas, box.x() + 12.0F, box.y() + 7.0F, 20.0F);
      String text2 = "NOW PLAYING";
      SkijaUi.text(
         canvas,
         text2,
         box.x() + (box.width() - SkijaUi.textWidth(text2, 5.0F)) * 0.5F,
         box.y() + 6.0F,
         9.0F,
         1728053247,
         5.0F
      );
      String text3 = UiControls.ellipsize(music.getName() + " / Radio", box.width() * 0.28F);
      SkijaUi.text(
         canvas,
         text3,
         box.x() + (box.width() - SkijaUi.textWidth(text3, 6.0F)) * 0.5F,
         box.y() + 16.0F,
         12.0F,
         -1,
         6.0F
      );
      UiControls.Box box2 = layout2.back;
      boolean contains2 = box2.contains(this.mouseX, this.mouseY);
      SkijaUi.outline(
         canvas,
         box2.x(),
         box2.y(),
         box2.width(),
         box2.height(),
         box2.height() * 0.5F,
         0.7F,
         contains2 ? this.accent() : 855638015
      );
      UiControls.centeredText(canvas, "v", box2, contains2 ? this.accent() : -1879048193, true);
      this.clickRegions.add(new MusicScreen.ClickRegion(MusicScreen.Action.LIBRARY, null, box2));
      SkijaUi.line(
         canvas,
         box.x(),
         box.y() + 34.0F,
         box.x() + box.width(),
         box.y() + 34.0F,
         0.6F,
         536870911
      );
   }

   private void drawNowPlayingDetails(Canvas canvas, Music music, AudioPlayer audioPlayer, float detailsX, float detailsY, float contentWidth, MusicScreen.Layout layout2) {
      int count2 = CloudMusic.playList == null ? 0 : CloudMusic.playList.size();
      String text3 = String.format("%02d / %02d", Math.max(1, CloudMusic.curIdx + 1), Math.max(1, count2));
      SkijaUi.text(canvas, text3, detailsX, detailsY - 2.0F, 11.0F, this.accent(), 5.5F);
      float titleFontSize = contentWidth < 150.0F ? 14.0F : 18.0F;
      SkijaUi.boldText(
         canvas,
         UiControls.ellipsize(music.getName(), contentWidth - 24.0F),
         detailsX,
         detailsY + 12.0F,
         27.0F,
         -1,
         titleFontSize
      );
      SkijaUi.text(
         canvas,
         UiControls.ellipsize(music.getArtistsName(), contentWidth - 24.0F),
         detailsX,
         detailsY + 40.0F,
         14.0F,
         -1191182337,
         7.0F
      );
      UiControls.Box box = new UiControls.Box(
         detailsX + contentWidth - 22.0F,
         detailsY + 16.0F,
         19.0F,
         19.0F
      );
      this.drawLikeButton(canvas, box, this.isLiked(music));
      this.clickRegions.add(new MusicScreen.ClickRegion(MusicScreen.Action.LIKE, music, box));
      List list = NcmLyrics.getLines();
      float lyricsY = detailsY + 74.0F;
      if (list.isEmpty()) {
         SkijaUi.text(
            canvas,
            NcmLyrics.isLoading() ? "Loading lyrics..." : "Instrumental / No lyrics",
            detailsX,
            lyricsY + 15.0F,
            15.0F,
            1493172223,
            8.0F
         );
      } else {
         int count = Math.max(0, Math.min(list.size() - 1, NcmLyrics.currentIndex(this.currentTime(audioPlayer))));
         if (count > 0) {
            drawLyricLine(canvas, ((Line)list.get(count - 1)).text(), detailsX, lyricsY, contentWidth, 956301311, 6.5F);
         }

         drawLyricLine(canvas, ((Line)list.get(count)).text(), detailsX, lyricsY + 19.0F, contentWidth, -1, 10.0F);
         if (count + 1 < list.size()) {
            drawLyricLine(
               canvas, ((Line)list.get(count + 1)).text(), detailsX, lyricsY + 42.0F, contentWidth, 1358954495, 7.0F
            );
         }
      }

      float waveformY = layout2.progress.y() - 43.0F;
      this.drawWaveform(canvas, detailsX, waveformY, contentWidth, 25.0F, audioPlayer);
      float elapsedTime = this.currentTime(audioPlayer);
      float totalDuration = this.totalTime(music, audioPlayer);
      float timeY = layout2.progress.y() - 15.0F;
      SkijaUi.text(canvas, formatDuration(elapsedTime), detailsX, timeY, 10.0F, -1879048193, 5.5F);
      String text2 = "-" + formatDuration(Math.max(0.0F, totalDuration - elapsedTime));
      SkijaUi.text(
         canvas,
         text2,
         detailsX + contentWidth - SkijaUi.textWidth(text2, 5.5F),
         timeY,
         10.0F,
         -1879048193,
         5.5F
      );
      UiControls.Box box3 = layout2.progress;
      SkijaUi.rounded(canvas, box3.x(), box3.y(), box3.width(), box3.height(), 2.0F, 687865855);
      SkijaUi.rounded(canvas, box3.x(), box3.y(), box3.width() * this.playbackProgress(audioPlayer), box3.height(), 2.0F, this.accent());
      this.clickRegions
         .add(
            new MusicScreen.ClickRegion(
               MusicScreen.Action.PROGRESS,
               null,
               new UiControls.Box(box3.x(), box3.y() - 5.0F, box3.width(), 12.0F)
            )
         );
      boolean controlsEnabled = audioPlayer != null && !this.playQueued;
      this.drawPlayerButton(canvas, layout2.previous, "H", controlsEnabled);
      int pauseBackground = controlsEnabled ? this.accent() : 721420287;
      SkijaUi.rounded(
         canvas, layout2.pause.x(), layout2.pause.y(), layout2.pause.width(), layout2.pause.height(), layout2.pause.height() * 0.5F, pauseBackground
      );
      drawCenteredIcon(
         canvas,
         audioPlayer != null && !audioPlayer.isPausing() ? "A" : "B",
         layout2.pause,
         controlsEnabled ? -16379887 : 1224736767,
         11.0F,
         SkijaUi.IconSet.TRITIUM_CONTROLS
      );
      this.drawPlayerButton(canvas, layout2.next, "E", controlsEnabled);
      this.clickRegions.add(new MusicScreen.ClickRegion(MusicScreen.Action.PREVIOUS, null, layout2.previous));
      this.clickRegions.add(new MusicScreen.ClickRegion(MusicScreen.Action.PAUSE, null, layout2.pause));
      this.clickRegions.add(new MusicScreen.ClickRegion(MusicScreen.Action.NEXT, null, layout2.next));
      UiControls.Box box2 = layout2.volume;
      SkijaUi.rounded(canvas, box2.x(), box2.y(), box2.width(), box2.height(), 2.0F, 687865855);
      SkijaUi.rounded(canvas, box2.x(), box2.y(), box2.width() * this.currentVolume(audioPlayer), box2.height(), 2.0F, this.accent());
      drawVolumeKnob(canvas, box2, this.currentVolume(audioPlayer));
      this.clickRegions
         .add(
            new MusicScreen.ClickRegion(
               MusicScreen.Action.VOLUME,
               null,
               new UiControls.Box(
                  box2.x() - 7.0F,
                  box2.y() - 7.0F,
                  box2.width() + 14.0F,
                  17.0F
               )
            )
         );
   }

   private void drawQueue(Canvas canvas, Music music3, UiControls.Box box2) {
      SkijaUi.fill(canvas, box2.x(), box2.y(), box2.width(), box2.height(), -2147022068);
      SkijaUi.line(canvas, box2.x(), box2.y(), box2.x(), box2.y() + box2.height(), 0.6F, 536870911);
      SkijaUi.text(
         canvas,
         "UP NEXT",
         box2.x() + 13.0F,
         box2.y() + 16.0F,
         10.0F,
         this.secondary(),
         5.0F
      );
      SkijaUi.boldText(
         canvas,
         "Play queue",
         box2.x() + 13.0F,
         box2.y() + 30.0F,
         22.0F,
         -1,
         13.0F
      );
      List list = safeCopy(CloudMusic.playList);
      if (list.isEmpty()) {
         SkijaUi.text(
            canvas,
            "Queue is empty",
            box2.x() + 13.0F,
            box2.y() + 60.0F,
            13.0F,
            -1879048193,
            7.0F
         );
      } else {
         int visibleRows = Math.max(1, (int)((box2.height() - 63.0F) / 37.0F));
         int count = Math.max(0, Math.min(CloudMusic.curIdx, list.size() - visibleRows));
         float listY = box2.y() + 58.0F;

         for (int index = 0; index < visibleRows && count + index < list.size(); index++) {
            int queueIndex = count + index;
            Music music2 = (Music)list.get(queueIndex);
            UiControls.Box box = new UiControls.Box(
               box2.x() + 8.0F, listY + index * 37, box2.width() - 16.0F, 33.0F
            );
            boolean matches = music2.equals(music3);
            if (box.contains(this.mouseX, this.mouseY) || matches) {
               SkijaUi.rounded(
                  canvas, box.x(), box.y(), box.width(), box.height(), 2.0F, matches ? setAlpha(this.accent(), 31) : 268435455
               );
            }

            UiControls.Box box3 = new UiControls.Box(
               box.x() + 21.0F,
               box.y() + 4.0F,
               25.0F,
               25.0F
            );
            this.drawCover(canvas, "music:" + music2.cacheKey(), music2.getCoverUrl(64), box3, 1.0F);
            SkijaUi.text(
               canvas,
               matches ? "||" : String.format("%02d", queueIndex + 1),
               box.x() + 2.0F,
               box.y() + 10.0F,
               12.0F,
               matches ? this.accent() : 1224736767,
               5.0F
            );
            SkijaUi.text(
               canvas,
               UiControls.ellipsize(music2.getName(), box.width() - 79.0F),
               box.x() + 51.0F,
               box.y() + 5.0F,
               12.0F,
               matches ? this.accent() : -1,
               6.5F
            );
            SkijaUi.text(
               canvas,
               UiControls.ellipsize(music2.getArtistsName(), box.width() - 79.0F),
               box.x() + 51.0F,
               box.y() + 17.0F,
               10.0F,
               -1879048193,
               5.5F
            );
            String text2 = formatDuration((float)music2.getDuration());
            SkijaUi.text(
               canvas,
               text2,
               box.x() + box.width() - SkijaUi.textWidth(text2, 5.0F) - 3.0F,
               box.y() + 11.0F,
               10.0F,
               1660944383,
               5.0F
            );
            this.clickRegions.add(new MusicScreen.ClickRegion(MusicScreen.Action.PLAY_SONG, new MusicScreen.SongClick(list, queueIndex), box));
         }
      }
   }

   private static void drawLyricLine(Canvas canvas, String text2, float x, float y, float maxWidth, int color, float fontSize) {
      SkijaUi.text(canvas, UiControls.ellipsize(text2, maxWidth), x, y, 17.0F, color, fontSize);
   }

   private void drawWaveform(Canvas canvas, float x, float y, float width, float height, AudioPlayer audioPlayer) {
      int count = Math.max(18, Math.min(this.spectrumBars.length, (int)(width / 4.2F)));
      float step = width / count;
      float[] array = AudioPlayer.bandValues;
      boolean count2 = audioPlayer != null && !audioPlayer.isPausing() && array != null && array.length > 1;

      for (int index = 0; index < count; index++) {
         float level = count2 ? spectrumLevel(array, index, count) : 0.0F;
         level = UiControls.clamp(
            (float)Math.sqrt(Math.max(0.0F, level)) * 1.18F,
            0.0F,
            1.0F
         );
         float smoothingSpeed = level > this.spectrumBars[index] ? 15.0F : 7.0F;
         this.spectrumBars[index] = this.spectrumBars[index]
            + (level - this.spectrumBars[index]) * Math.min(1.0F, this.frameDelta * smoothingSpeed);
         float barRatio = 0.08F + this.spectrumBars[index] * 0.92F;
         float barHeight = Math.max(2.0F, height * barRatio);
         int alpha = 80 + Math.round(this.spectrumBars[index] * 175.0F);
         int barColor = alpha << 24 | this.accent() & 16777215;
         SkijaUi.rounded(
            canvas,
            x + index * step,
            y + (height - barHeight) * 0.5F,
            Math.max(1.0F, step * 0.48F),
            barHeight,
            1.0F,
            barColor
         );
      }
   }

   private static float spectrumLevel(float[] array, int bandIndex, int bandCount) {
      float startFraction = (float)Math.pow((float)bandIndex / bandCount, 1.55);
      float endFraction = (float)Math.pow((bandIndex + 1.0F) / bandCount, 1.55);
      int count = Math.max(0, Math.min(array.length - 1, (int)(startFraction * array.length)));
      int count2 = Math.max(count + 1, Math.min(array.length, (int)Math.ceil(endFraction * array.length)));
      float peakLevel = 0.0F;

      for (int index = count; index < count2; index++) {
         float sample = array[index];
         if (Float.isFinite(sample)) {
            peakLevel = Math.max(peakLevel, sample);
         }
      }

      return peakLevel;
   }

   private static void drawPlayDisc(Canvas canvas, float centerX, float centerY, float radius, int textColor, int discColor) {
      Paint paint = new Paint().setAntiAlias(true).setColor(discColor);

      try {
         canvas.drawCircle(centerX, centerY, radius, paint);
      } catch (Throwable error2) {
         if (paint != null) {
            try {
               paint.close();
            } catch (Throwable error) {
               error2.addSuppressed(error);
            }
         }

         throw error2;
      }

      if (paint != null) {
         paint.close();
      }

      SkijaUi.text(
         canvas,
         ">",
         centerX - 2.2F,
         centerY - 4.4F,
         9.0F,
         textColor,
         6.0F
      );
   }

   private static void drawVolumeKnob(Canvas canvas, UiControls.Box box, float volume) {
      float knobX = box.x() + box.width() * UiControls.clamp(volume, 0.0F, 1.0F);
      float knobY = box.y() + box.height() * 0.5F;
      Paint paint = new Paint().setAntiAlias(true).setColor(-720897);

      try {
         canvas.drawCircle(knobX, knobY, 2.4F, paint);
      } catch (Throwable error) {
         if (paint != null) {
            try {
               paint.close();
            } catch (Throwable error2) {
               error.addSuppressed(error2);
            }
         }

         throw error;
      }

      if (paint != null) {
         paint.close();
      }
   }

   private void drawSetsunaLogo(Canvas canvas, float x, float y, float size) {
      if (MenuThemes.prismForScreen()) {
         PrismStyle.emblem(canvas, x + size / 2.0F, y + size / 2.0F, size * 0.45F);
      } else {
         try (SkijaRenderer.BorrowedImage borrowedImage = SkijaRenderer.borrowTexture(LOGO_TEXTURE)) {
            if (borrowedImage != null) {
               Rect rect = Rect.makeXYWH(0.0F, 0.0F, borrowedImage.image().getWidth(), borrowedImage.image().getHeight());
               canvas.drawImageRect(borrowedImage.image(), rect, Rect.makeXYWH(x, y, size, size));
               return;
            }
         } catch (Throwable error) {
         }

         SkijaUi.boldText(canvas, "S", x + 3.0F, y, size, this.accent(), size * 0.65F);
      }
   }

   private void drawPlayerButton(Canvas canvas, UiControls.Box box, String text, boolean enabled) {
      float hoverProgress = this.animateInteraction("player:" + text + ":" + Math.round(box.x()), enabled && box.contains(this.mouseX, this.mouseY));
      int bgColor = !enabled ? 184549375 : withAlpha(this.accent(), hoverProgress * 0.28F);
      SkijaUi.rounded(canvas, box.x(), box.y(), box.width(), box.height(), box.height() * 0.5F, bgColor);
      drawCenteredIcon(
         canvas, text, box, enabled ? mixColor(-1, this.accent(), hoverProgress) : 1224736767, 10.0F, SkijaUi.IconSet.TRITIUM_CONTROLS
      );
   }

   private void drawLikeButton(Canvas canvas, UiControls.Box box, boolean liked) {
      boolean contains2 = box.contains(this.mouseX, this.mouseY);
      float hoverProgress = this.animateInteraction("like:" + Math.round(box.x()), contains2);
      int bgColor = liked ? mixColor(setAlpha(this.accent(), 54), setAlpha(this.secondary(), 92), hoverProgress) : mixColor(318767103, setAlpha(this.accent(), 36), hoverProgress);
      SkijaUi.rounded(canvas, box.x(), box.y(), box.width(), box.height(), 5.0F, bgColor);
      drawCenteredIcon(canvas, "C", box, liked ? this.secondary() : -1191182337, 9.0F, SkijaUi.IconSet.TRITIUM_MUSIC);
   }

   private void drawMusicButton(Canvas canvas, UiControls.Box box, String text, boolean enabled, boolean primary) {
      if (MenuThemes.prismForScreen()) {
         UiControls.button(canvas, box, text, box.contains(this.mouseX, this.mouseY), enabled, primary ? UiControls.Tone.PRIMARY : UiControls.Tone.NORMAL);
      } else {
         float hoverProgress = this.animateInteraction("music:" + text + ":" + Math.round(box.x()), enabled && box.contains(this.mouseX, this.mouseY));
         int bgColor = enabled && primary ? this.accent() : 1224736767;
         int fillColor = !enabled ? 318767103 : (primary ? mixColor(this.accent(), this.secondary(), hoverProgress * 0.32F) : mixColor(318767103, 687865855, hoverProgress));
         SkijaUi.rounded(canvas, box.x(), box.y(), box.width(), box.height(), 5.0F, bgColor);
         SkijaUi.rounded(canvas, box.x() + 1.0F, box.y() + 1.0F, box.width() - 2.0F, box.height() - 2.0F, 4.0F, fillColor);
         UiControls.centeredText(canvas, text, box, enabled ? -1 : 1526726655, true);
      }
   }

   private void drawSmallIconButton(Canvas canvas, UiControls.Box box, String text, SkijaUi.IconSet iconSet, boolean enabled, boolean danger, float iconSize) {
      float hoverProgress = this.animateInteraction("small:" + text + ":" + Math.round(box.x()), enabled && box.contains(this.mouseX, this.mouseY));
      int bgColor = !enabled ? 251658239 : (danger ? mixColor(484463186, 1491096146, hoverProgress) : mixColor(setAlpha(this.accent(), 28), setAlpha(this.accent(), 56), hoverProgress));
      SkijaUi.rounded(canvas, box.x(), box.y(), box.width(), box.height(), 5.0F, bgColor);
      drawCenteredIcon(canvas, text, box, enabled ? (danger ? -24410 : -1) : 1258291199, iconSize, iconSet);
   }

   private static void drawCenteredIcon(Canvas canvas, String text, UiControls.Box box, int color, float iconSize, SkijaUi.IconSet iconSet) {
      float glyphWidth = SkijaUi.iconWidth(text, iconSize, iconSet);
      SkijaUi.icon(canvas, text, box.x() + (box.width() - glyphWidth) * 0.5F, box.y(), box.height(), color, iconSize, iconSet);
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (event.button() != 0) {
         return false;
      }

      if (!this.closing && !(this.panelTransition < 0.92F)) {
         MusicScreen.Layout layout2 = this.layout();
         this.updateInputBounds(layout2);
         if (!this.nowPlayingView && this.nowPlayingTransition <= 0.001F && this.search.click(event.x(), event.y(), doubleClick)) {
            this.focusSearchInput(doubleClick);
            return true;
         }

         this.blurSearchInput();

         for (MusicScreen.ClickRegion clickRegion : List.copyOf(this.clickRegions)) {
            if (clickRegion.box.contains(event.x(), event.y()) && (!isContentAction(clickRegion.action) || layout2.content.contains(event.x(), event.y()))) {
               if (clickRegion.action == MusicScreen.Action.PROGRESS && CloudMusic.player != null && !this.accountBusy) {
                  this.draggingProgress = true;
                  this.updateSeek(layout2.progress, event.x());
                  return true;
               } else if (clickRegion.action == MusicScreen.Action.VOLUME) {
                  this.draggingVolume = true;
                  this.updateVolume(layout2.volume, event.x());
                  return true;
               } else {
                  this.handleClick(clickRegion);
                  return true;
               }
            }
         }

         return true;
      } else {
         return true;
      }
   }

   public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
      MusicScreen.Layout layout2 = this.layout();
      if (this.draggingProgress) {
         this.updateSeek(layout2.progress, event.x());
         return true;
      } else if (this.draggingVolume) {
         this.updateVolume(layout2.volume, event.x());
         return true;
      } else {
         return super.mouseDragged(event, deltaX, deltaY);
      }
   }

   public boolean mouseReleased(MouseButtonEvent event) {
      if (!this.draggingProgress && !this.draggingVolume) {
         return super.mouseReleased(event);
      }

      AudioPlayer audioPlayer = this.accountBusy ? null : CloudMusic.player;
      if (this.draggingProgress && audioPlayer != null && this.pendingSeek >= 0.0F) {
         audioPlayer.setPlaybackTime(this.pendingSeek);
      }

      this.draggingProgress = false;
      this.draggingVolume = false;
      this.pendingSeek = -1.0F;
      return true;
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
      MusicScreen.Layout layout2 = this.layout();
      if (!layout2.content.contains(mouseX, mouseY)) {
         return false;
      }

      this.contentScroll = this.contentScroll + (float)verticalAmount * 24.0F;
      this.contentScroll = Math.min(0.0F, this.contentScroll);
      return true;
   }

   public boolean keyPressed(KeyEvent keyEvent) {
      if (!this.nowPlayingView && this.search.isFocused()) {
         if (keyEvent.isConfirmation()) {
            this.startSearch();
            this.blurSearchInput();
            return true;
         }

         if (keyEvent.isEscape()) {
            this.blurSearchInput();
            return true;
         }

         if (this.searchInput != null && this.searchInput.keyPressed(keyEvent)) {
            return true;
         }
      }

      if (keyEvent.key() == 32 && CloudMusic.player != null) {
         this.togglePause();
         return true;
      }

      if (!keyEvent.isEscape()) {
         return super.keyPressed(keyEvent);
      }

      if (!this.nowPlayingView && !(this.nowPlayingTransition > 0.01F)) {
         this.onClose();
      } else {
         this.nowPlayingView = false;
      }

      return true;
   }

   public boolean charTyped(CharacterEvent characterEvent) {
      return !this.nowPlayingView && this.search.isFocused() && this.searchInput != null && this.searchInput.charTyped(characterEvent) || super.charTyped(characterEvent);
   }

   public void onClose() {
      if (!this.closing) {
         this.closing = true;
         this.nowPlayingView = false;
         this.search.blur();
      }
   }

   public void tick() {
      super.tick();
      if (this.closeReady) {
         this.closeReady = false;
         this.minecraft.setScreen(this.parent);
      }
   }

   public void removed() {
      this.disposed = true;
      this.cancelQrLogin();
      this.closeQrImage();
      QRCodeGenerator.clear();
      this.coverImages.values().stream().filter(Objects::nonNull).forEach(Managed::close);
      this.coverImages.clear();
      this.loadingCovers.clear();
      if (this.customBackground != null) {
         this.customBackground.close();
         this.customBackground = null;
      }

      super.removed();
   }

   private void handleClick(MusicScreen.ClickRegion clickRegion) {
      switch (clickRegion.action) {
         case BACK:
            this.onClose();
            break;
         case NOW_PLAYING:
            if (CloudMusic.currentlyPlaying != null) {
               this.nowPlayingView = true;
            }
            break;
         case LIBRARY:
            this.nowPlayingView = false;
            break;
         case PAGE:
            this.openPage((MusicScreen.Page)clickRegion.payload);
            break;
         case SOURCE:
            this.switchProvider((MusicProvider)clickRegion.payload);
            break;
         case PLAYLIST:
            this.openPlaylist((PlayList)clickRegion.payload);
            break;
         case PLAY_SONG:
            MusicScreen.SongClick songClick = (MusicScreen.SongClick)clickRegion.payload;
            this.play(songClick.source, songClick.index);
            break;
         case PLAY_ALL:
            this.play(this.playlistSongs, 0);
            break;
         case SHUFFLE:
            ArrayList list = new ArrayList<>(this.playlistSongs);
            Collections.shuffle(list);
            this.play(list, 0);
            break;
         case PREVIOUS:
            if (CloudMusic.player != null && !this.playQueued && !this.accountBusy) {
               CloudMusic.prev();
               this.setStatus("Previous track", false);
            }
            break;
         case PAUSE:
            this.togglePause();
            break;
         case NEXT:
            if (CloudMusic.player != null && !this.playQueued && !this.accountBusy) {
               CloudMusic.next();
               this.setStatus("Next track", false);
            }
            break;
         case LIKE:
            this.toggleLike((Music)clickRegion.payload);
            break;
         case RELOAD:
            this.reloadAccount();
            break;
         case LOGOUT:
            this.logoutCookie();
            break;
         case QR_LOGIN:
            this.startQrLogin();
         case PROGRESS:
         case VOLUME:
      }
   }

   private void openPage(MusicScreen.Page page2) {
      int generation = ++this.pageRequestGeneration;
      this.page = page2;
      this.selectedPlaylist = null;
      this.contentScroll = 0.0F;
      this.pageTransition = 0.0F;
      this.loadingPage = false;
      if (page2 == MusicScreen.Page.LIKED || page2 == MusicScreen.Page.DAILY) {
         this.visibleSongs = List.of();
      }

      if (page2 == MusicScreen.Page.SEARCH) {
         this.focusSearchInput(false);
      } else if (page2 == MusicScreen.Page.LIKED) {
         this.loadLiked(generation);
      } else if (page2 == MusicScreen.Page.DAILY) {
         this.loadDaily(generation);
      }
   }

   private void openPlaylist(PlayList playList) {
      this.selectedPlaylist = playList;
      this.page = MusicScreen.Page.PLAYLIST;
      this.playlistSongs = List.of();
      this.contentScroll = 0.0F;
      this.pageTransition = 0.0F;
      this.loadingPage = true;
      this.setStatus("Loading " + playList.getName() + "...", false);
      playList.loadMusicsWithCallback(list -> this.minecraft.execute(() -> {
         if (!this.disposed && this.selectedPlaylist == playList) {
            this.playlistSongs = safeCopy(list);
            this.loadingPage = false;
            this.setStatus(this.playlistSongs.size() + " songs", false);
         }
      }));
   }

   private void startSearch() {
      String text2 = this.search.text().trim();
      if (!text2.isEmpty() && !this.searching && !this.accountBusy) {
         this.searching = true;
         this.loadingPage = true;
         int generation = ++this.searchGeneration;
         this.page = MusicScreen.Page.SEARCH;
         this.pageRequestGeneration++;
         this.selectedPlaylist = null;
         this.contentScroll = 0.0F;
         this.pageTransition = 0.0F;
         this.setStatus("Searching " + text2 + "...", false);
         MusicProvider musicProvider = this.provider;
         CompletableFuture.<List>supplyAsync(() -> musicProvider == MusicProvider.QQ ? QqMusic.search(text2) : CloudMusic.search(text2))
            .whenComplete((searchResults, error) -> this.minecraft.execute(() -> {
               if (!this.disposed && this.provider == musicProvider && generation == this.searchGeneration) {
                  this.searching = false;
                  this.loadingPage = false;
                  if (error == null && searchResults != null) {
                     this.visibleSongs = safeCopy(searchResults);
                     this.setStatus(this.visibleSongs.size() + " results", false);
                  } else {
                     this.visibleSongs = List.of();
                     this.setStatus("Search failed: " + errorMessage(error), true);
                  }
               }
            }));
      } else {
         if (text2.isEmpty()) {
            this.setStatus("Search text is empty", true);
         }
      }
   }

   private void loadLiked(int generation) {
      if (this.provider == MusicProvider.QQ) {
         this.visibleSongs = List.of();
         this.loadingPage = false;
         this.setStatus("QQ Music liked songs are not available", false);
      } else if (CloudMusic.profile != null && CloudMusic.likeList != null && !CloudMusic.likeList.isEmpty()) {
         this.visibleSongs = List.of();
         this.loadingPage = true;
         this.setStatus("Loading liked songs...", false);
         List<Long> list = List.copyOf(CloudMusic.likeList);
         CompletableFuture.<List<Music>>supplyAsync(() -> loadSongDetails(list)).whenComplete((likedSongs, error) -> this.minecraft.execute(() -> {
            if (!this.disposed && this.page == MusicScreen.Page.LIKED && generation == this.pageRequestGeneration) {
               this.loadingPage = false;
               if (error == null && likedSongs != null) {
                  this.visibleSongs = likedSongs;
                  this.setStatus(this.visibleSongs.size() + " songs", false);
               } else {
                  this.visibleSongs = List.of();
                  this.setStatus("Liked songs failed: " + errorMessage(error), true);
               }
            }
         }));
      } else {
         this.visibleSongs = List.of();
         this.loadingPage = false;
         this.setStatus("No liked songs", false);
      }
   }

   private void loadDaily(int generation) {
      this.visibleSongs = List.of();
      this.loadingPage = true;
      this.setStatus(this.provider == MusicProvider.QQ ? "Loading QQ Music toplist..." : "Loading daily songs...", false);
      if (this.provider == MusicProvider.QQ) {
         CompletableFuture.<List>supplyAsync(QqMusic::toplist).whenComplete((list, error2) -> this.minecraft.execute(() -> {
            if (!this.disposed && this.provider == MusicProvider.QQ && this.page == MusicScreen.Page.DAILY && generation == this.pageRequestGeneration) {
               this.loadingPage = false;
               this.visibleSongs = error2 == null && list != null ? safeCopy(list) : List.of();
               this.setStatus(error2 == null ? this.visibleSongs.size() + " songs" : "QQ Music toplist failed: " + errorMessage(error2), error2 != null);
            }
         }));
      } else {
         CompletableFuture.<JsonObject>supplyAsync(() -> CloudMusicApi.recommendSongs().toJsonObject())
            .whenComplete((json, error) -> this.minecraft.execute(() -> {
               if (!this.disposed && this.page == MusicScreen.Page.DAILY && generation == this.pageRequestGeneration) {
                  this.loadingPage = false;
                  if (error == null && json != null) {
                     JsonObject json2 = json.getAsJsonObject("data");
                     this.visibleSongs = parseSongs(json2 == null ? null : json2.getAsJsonArray("dailySongs"));
                     this.setStatus(this.visibleSongs.size() + " songs", false);
                  } else {
                     this.visibleSongs = List.of();
                     this.setStatus("Daily songs failed: " + errorMessage(error), true);
                  }
               }
            }));
      }
   }

   private void loadHomeRecommendations() {
      if (!this.loadingHome && this.hasAccount()) {
         this.loadingHome = true;
         this.setStatus("Loading recommendations...", false);
         if (this.provider == MusicProvider.QQ) {
            CompletableFuture.<MusicScreen.QqHomeData>supplyAsync(() -> new MusicScreen.QqHomeData(QqMusic.recommendations(), QqMusic.toplist()))
               .whenComplete((qqHomeData, error2) -> this.minecraft.execute(() -> {
                  if (!this.disposed && this.provider == MusicProvider.QQ) {
                     this.loadingHome = false;
                     if (error2 == null && qqHomeData != null) {
                        this.recommendations = safePlaylists(qqHomeData.playlists());
                        this.homeSongs = safeCopy(qqHomeData.songs());
                        this.setStatus(this.recommendations.size() + " recommendations", false);
                     } else {
                        this.recommendations = safePlaylists(QqMusic.playLists);
                        this.homeSongs = List.of();
                        this.setStatus("QQ Music recommendations failed: " + errorMessage(error2), true);
                     }
                  }
               }));
         } else {
            CompletableFuture.<JsonObject>supplyAsync(() -> CloudMusicApi.recommendResource().toJsonObject())
               .whenComplete((json2, error) -> this.minecraft.execute(() -> {
                  if (!this.disposed && this.provider == MusicProvider.NETEASE) {
                     this.loadingHome = false;
                     if (error == null && json2 != null) {
                        ArrayList list = new ArrayList();
                        JsonArray array = json2.getAsJsonArray("recommend");
                        if (array != null) {
                           for (JsonElement json3 : array) {
                              JsonObject json = json3.getAsJsonObject().deepCopy();
                              if (json.has("picUrl")) {
                                 json.addProperty("coverImgUrl", json.get("picUrl").getAsString());
                              }

                              if (json.has("playcount")) {
                                 json.addProperty("playCount", json.get("playcount").getAsLong());
                              }

                              list.add((PlayList)JsonUtils.parse(json, PlayList.class));
                           }
                        }

                        this.recommendations = List.copyOf(list);
                        this.setStatus(this.recommendations.size() + " recommendations", false);
                        this.primeHomeSongs();
                     } else {
                        this.recommendations = safePlaylists(CloudMusic.playLists);
                        this.setStatus("Using saved playlists", false);
                        this.primeHomeSongs();
                     }
                  }
               }));
         }
      }
   }

   private void primeHomeSongs() {
      if (this.homeSongs.isEmpty()) {
         if (this.provider == MusicProvider.QQ) {
            this.loadHomeRecommendations();
         } else if (CloudMusic.playList != null && !CloudMusic.playList.isEmpty()) {
            this.homeSongs = safeCopy(CloudMusic.playList);
         } else {
            List list = this.homePlaylists();
            if (!list.isEmpty()) {
               PlayList playList2 = (PlayList)list.getFirst();
               playList2.loadMusicsWithCallback(loadedSongs -> this.minecraft.execute(() -> {
                  if (!this.disposed && this.homeSongs.isEmpty()) {
                     this.homeSongs = safeCopy(loadedSongs);
                  }
               }));
            }
         }
      }
   }

   private void reloadAccount() {
      if (!this.playQueued) {
         if (this.provider == MusicProvider.QQ) {
            if (!QqMusic.hasCredentials()) {
               this.startQrLogin();
            } else if (!this.accountBusy) {
               this.accountBusy = true;
               this.setStatus("Restoring QQ Music account...", false);
               CompletableFuture.runAsync(QqMusic::reloadAccount).whenComplete((qqRestoreResult, error) -> this.minecraft.execute(() -> {
                  if (!this.disposed && this.provider == MusicProvider.QQ) {
                     this.accountBusy = false;
                     if (error == null && QqMusic.isLoggedIn()) {
                        this.resetProviderContent();
                        this.setStatus("Logged in as " + this.profileName(), false);
                        this.loadHomeRecommendations();
                     } else {
                        this.setStatus(error == null ? QqMusic.status : "Account restore failed: " + errorMessage(error), true);
                        this.startQrLogin();
                     }
                  }
               }));
            }
         } else {
            String text = CloudMusic.loadCookie();
            if (text.isBlank()) {
               this.startQrLogin();
            } else if (!this.accountBusy) {
               this.accountBusy = true;
               this.setStatus("Restoring NetEase account...", false);
               CompletableFuture.runAsync(() -> CloudMusic.loadNCM(text)).whenComplete((neteaseRestoreResult, error2) -> this.minecraft.execute(() -> {
                  if (!this.disposed && this.provider == MusicProvider.NETEASE) {
                     this.accountBusy = false;
                     if (error2 == null && CloudMusic.profile != null) {
                        this.recommendations = List.of();
                        this.homeSongs = List.of();
                        this.setStatus("Logged in as " + CloudMusic.profile.getName(), false);
                        this.loadHomeRecommendations();
                     } else {
                        this.setStatus(error2 == null ? CloudMusic.status : "Account restore failed: " + errorMessage(error2), true);
                        this.startQrLogin();
                     }
                  }
               }));
            }
         }
      }
   }

   private void startQrLogin() {
      if (!this.playQueued) {
         this.cancelQrLogin();
         this.closeQrImage();
         QRCodeGenerator.clear();
         this.accountBusy = true;
         this.qrLoginState = QrLoginState.CREATING;
         this.setStatus("Generating QR code...", false);
         MusicProvider musicProvider = this.provider;
         Thread thread2 = new Thread(() -> {
            Throwable loginError = null;
            if (musicProvider == MusicProvider.QQ) {
               try {
                  QrCode qrCode = QqMusic.createQrCode();
                  this.qrLoginState = QrLoginState.WAITING_SCAN;
                  long now = System.currentTimeMillis() + 180000L;

                  while (!Thread.currentThread().isInterrupted() && System.currentTimeMillis() < now) {
                     top.fpsmaster.music.QrLoginState qrLoginState2 = QqMusic.checkQrCode(qrCode);
                     this.qrLoginState = mapQqLoginState(qrLoginState2);
                     if (qrLoginState2 == top.fpsmaster.music.QrLoginState.CONFIRMED) {
                        QqMusic.reloadAccount();
                        break;
                     }

                     if (qrLoginState2 == top.fpsmaster.music.QrLoginState.EXPIRED || qrLoginState2 == top.fpsmaster.music.QrLoginState.ERROR) {
                        break;
                     }

                     Thread.sleep(2500L);
                  }

                  if (!Thread.currentThread().isInterrupted() && !QqMusic.isLoggedIn() && this.qrLoginState != QrLoginState.FAILED) {
                     this.qrLoginState = QrLoginState.EXPIRED;
                  }
               } catch (Throwable error) {
                  if (!(error instanceof InterruptedException)) {
                     loginError = error;
                  }

                  Thread.currentThread().interrupt();
               }
            } else {
               String text = CloudMusic.qrCodeLogin(qrState -> {
                  if (this.qrLoginThread == Thread.currentThread()) {
                     this.qrLoginState = qrState;
                  }
               });
               if (!text.isBlank() && !Thread.currentThread().isInterrupted()) {
                  try {
                     CloudMusic.loadNCM(text);
                  } catch (Throwable error2) {
                     loginError = error2;
                  }
               }
            }

            Throwable error3 = loginError;
            Thread thread = Thread.currentThread();
            this.minecraft.execute(() -> this.finishQrLogin(thread, musicProvider, error3));
         }, "Setsuna-" + musicProvider.name() + "-QR-Login");
         thread2.setDaemon(true);
         this.qrLoginThread = thread2;
         thread2.start();
      }
   }

   private void finishQrLogin(Thread thread, MusicProvider musicProvider, Throwable error) {
      if (!this.disposed && this.qrLoginThread == thread && this.provider == musicProvider) {
         this.qrLoginThread = null;
         this.accountBusy = false;
         if (error == null && this.hasAccount()) {
            this.closeQrImage();
            QRCodeGenerator.clear();
            this.recommendations = List.of();
            this.homeSongs = List.of();
            this.setStatus("Logged in as " + this.profileName(), false);
            this.loadHomeRecommendations();
         } else {
            this.statusError = this.qrLoginState == QrLoginState.FAILED;
            this.setStatus(error == null ? this.qrLoginStatus() : "QR login failed: " + errorMessage(error), this.statusError);
         }
      }
   }

   private void logoutCookie() {
      if (!this.accountBusy && !this.playQueued && this.hasAccount()) {
         this.accountBusy = true;
         this.setStatus("Logging out...", false);
         CompletableFuture.runAsync(() -> {
            if (this.provider == MusicProvider.QQ) {
               QqMusic.clearLogin();
            } else {
               CloudMusic.onStop();
               OptionsUtil.setCookie("");
               CloudMusic.saveCookie("");
               CloudMusic.profile = null;
               CloudMusic.playLists = new CopyOnWriteArrayList();
               CloudMusic.likeList = new CopyOnWriteArrayList();
               CloudMusic.playList = new ArrayList();
               CloudMusic.currentlyPlaying = null;
               CloudMusic.status = "Not logged in";
            }
         }).whenComplete((void2, error) -> this.minecraft.execute(() -> {
            if (!this.disposed) {
               this.accountBusy = false;
               if (error != null) {
                  this.setStatus("Logout failed: " + errorMessage(error), true);
               } else {
                  this.recommendations = List.of();
                  this.homeSongs = List.of();
                  this.visibleSongs = List.of();
                  this.playlistSongs = List.of();
                  this.selectedPlaylist = null;
                  this.page = MusicScreen.Page.HOME;
                  this.setStatus("Logged out", false);
                  this.startQrLogin();
               }
            }
         }));
      }
   }

   private void initializeProvider() {
      if (this.hasAccount()) {
         if (this.recommendations.isEmpty()) {
            this.loadHomeRecommendations();
         }

         this.primeHomeSongs();
      } else {
         if (this.provider == MusicProvider.QQ ? QqMusic.hasCredentials() : !CloudMusic.loadCookie().isBlank()) {
            this.reloadAccount();
         } else {
            this.startQrLogin();
         }
      }
   }

   private void switchProvider(MusicProvider musicProvider) {
      if (musicProvider != null && musicProvider != this.provider && !this.playQueued && (!this.accountBusy || this.qrLoginThread != null)) {
         this.cancelQrLogin();
         this.closeQrImage();
         QRCodeGenerator.clear();
         this.provider = musicProvider;
         this.searchGeneration++;
         this.pageRequestGeneration++;
         this.resetProviderContent();
         this.page = MusicScreen.Page.HOME;
         this.contentScroll = 0.0F;
         this.pageTransition = 0.0F;
         this.setStatus("Switching to " + this.provider.displayName() + "...", false);
         this.initializeProvider();
      }
   }

   private void resetProviderContent() {
      this.recommendations = List.of();
      this.homeSongs = List.of();
      this.visibleSongs = List.of();
      this.playlistSongs = List.of();
      this.selectedPlaylist = null;
      this.loadingPage = false;
      this.loadingHome = false;
      this.searching = false;
   }

   private boolean hasAccount() {
      return this.provider == MusicProvider.QQ ? QqMusic.isLoggedIn() : CloudMusic.profile != null;
   }

   private String profileName() {
      if (this.provider == MusicProvider.QQ) {
         return QqMusic.profile == null ? "OFFLINE" : QqMusic.profile.getNickname();
      } else {
         return CloudMusic.profile == null ? "OFFLINE" : CloudMusic.profile.getName();
      }
   }

   private static QrLoginState mapQqLoginState(top.fpsmaster.music.QrLoginState qrLoginState2) {
      return switch (qrLoginState2) {
         case WAITING -> QrLoginState.WAITING_SCAN;
         case SCANNED -> QrLoginState.WAITING_CONFIRMATION;
         case CONFIRMED -> QrLoginState.AUTHORIZED;
         case EXPIRED -> QrLoginState.EXPIRED;
         case ERROR -> QrLoginState.FAILED;
         default -> throw new MatchException(null, null);
      };
   }

   private void play(List<Music> list, int startIndex) {
      if (list != null && !list.isEmpty() && !this.playQueued && !this.accountBusy) {
         List list2 = safeCopy(list);
         int count = Math.max(0, Math.min(startIndex, list2.size() - 1));
         Music music = (Music)list2.get(count);
         this.playQueued = true;
         this.setStatus("Queueing " + music.getName() + "...", false);
         CompletableFuture.runAsync(() -> CloudMusic.play(list2, count)).whenComplete((playResult, error) -> this.minecraft.execute(() -> {
            if (!this.disposed) {
               this.playQueued = false;
               this.setStatus(error == null ? "Playing " + music.getName() : "Playback failed: " + errorMessage(error), error != null);
            }
         }));
      }
   }

   private void togglePause() {
      AudioPlayer audioPlayer = CloudMusic.player;
      if (audioPlayer != null && !this.playQueued && !this.accountBusy) {
         try {
            if (audioPlayer.isPausing()) {
               audioPlayer.unpause();
               this.setStatus("Playback resumed", false);
            } else {
               audioPlayer.pause();
               this.setStatus("Playback paused", false);
            }
         } catch (RuntimeException error) {
            this.setStatus("Playback control failed: " + errorMessage(error), true);
         }
      }
   }

   private void toggleLike(Music music) {
      if (this.provider != MusicProvider.QQ && (music == null || music.getProvider() != MusicProvider.QQ)) {
         if (music != null && CloudMusic.likeList != null && CloudMusic.profile != null) {
            boolean wasLiked = this.isLiked(music);
            if (wasLiked) {
               CloudMusic.likeList.remove(music.getId());
            } else if (!CloudMusic.likeList.contains(music.getId())) {
               CloudMusic.likeList.add(music.getId());
            }

            CompletableFuture.runAsync(() -> music.setLike(!wasLiked)).whenComplete((void2, error) -> {
               if (error != null) {
                  if (wasLiked && !CloudMusic.likeList.contains(music.getId())) {
                     CloudMusic.likeList.add(music.getId());
                  } else if (!wasLiked) {
                     CloudMusic.likeList.remove(music.getId());
                  }

                  this.minecraft.execute(() -> this.setStatus("Like update failed: " + errorMessage(error), true));
               }
            });
         }
      } else {
         this.setStatus("QQ Music liked-song updates are not available", false);
      }
   }

   private void updateSeek(UiControls.Box box, double mouseX) {
      AudioPlayer audioPlayer = this.accountBusy ? null : CloudMusic.player;
      if (audioPlayer != null && !(audioPlayer.getTotalTimeMillis() <= 0.0F)) {
         float progress = UiControls.clamp(
            (float)((mouseX - box.x()) / Math.max(1.0F, box.width())), 0.0F, 1.0F
         );
         this.pendingSeek = audioPlayer.getTotalTimeMillis() * progress;
      }
   }

   private void updateVolume(UiControls.Box box, double mouseX) {
      float volume = UiControls.clamp(
         (float)((mouseX - box.x()) / Math.max(1.0F, box.width())), 0.0F, 1.0F
      );
      this.preferredVolume = volume;
      this.preferredVolumeChanged = true;
      AudioPlayer audioPlayer = this.accountBusy ? null : CloudMusic.player;
      if (audioPlayer != null) {
         audioPlayer.setVolume(volume);
         this.volumePlayer = audioPlayer;
      }
   }

   private void syncQrImage() {
      String text = QRCodeGenerator.getLastAddress();
      if (!text.isBlank() && !text.equals(this.qrImageAddress)) {
         byte[] array = QRCodeGenerator.getQrPng();
         if (array.length != 0) {
            try {
               Image image = Image.makeFromEncoded(array);
               if (image == null) {
                  return;
               }

               this.closeQrImage();
               this.qrImage = image;
               this.qrImageAddress = text;
            } catch (RuntimeException error) {
               this.setStatus("Unable to render QR code", true);
            }
         }
      }
   }

   private void closeQrImage() {
      if (this.qrImage != null) {
         this.qrImage.close();
         this.qrImage = null;
      }

      this.qrImageAddress = "";
   }

   private void cancelQrLogin() {
      Thread thread = this.qrLoginThread;
      this.qrLoginThread = null;
      if (thread != null) {
         thread.interrupt();
      }

      this.accountBusy = false;
   }

   private String qrLoginStatus() {
      return switch (this.qrLoginState) {
         case IDLE -> this.displayStatus();
         case CREATING -> "Generating QR code...";
         case WAITING_SCAN -> "Waiting for scan in " + this.provider.displayName();
         case WAITING_CONFIRMATION -> "Scanned - confirm login on your phone";
         case AUTHORIZED -> "Login confirmed, loading your library...";
         case EXPIRED -> "QR code expired - generate a new one";
         case FAILED -> "QR login request failed - try again";
         default -> throw new MatchException(null, null);
      };
   }

   private void drawCover(Canvas canvas, String text2, String text, UiControls.Box box, float radius) {
      Image image = this.coverImages.get(text2);
      if (image == null) {
         SkijaUi.rounded(canvas, box.x(), box.y(), box.width(), box.height(), radius, -11849666);
         this.requestCover(text2, text);
      } else {
         int save2 = canvas.save();

         try {
            canvas.clipRRect(RRect.makeXYWH(box.x(), box.y(), box.width(), box.height(), radius));
            float width2 = image.getWidth();
            float height2 = image.getHeight();
            float height3 = box.width() / box.height();
            float imageAspect = width2 / height2;
            float sourceWidth = width2;
            float sourceHeight = height2;
            if (height3 > imageAspect) {
               sourceHeight = width2 / height3;
            } else {
               sourceWidth = height2 * height3;
            }

            float cropX = (width2 - sourceWidth) * 0.5F;
            float cropY = (height2 - sourceHeight) * 0.5F;
            canvas.drawImageRect(
               image,
               Rect.makeXYWH(cropX, cropY, sourceWidth, sourceHeight),
               Rect.makeXYWH(box.x(), box.y(), box.width(), box.height()),
               SamplingMode.MITCHELL,
               COVER_PAINT,
               true
            );
         } finally {
            canvas.restoreToCount(save2);
         }
      }
   }

   private void requestCover(String text2, String text) {
      if (text != null && !text.isBlank() && !this.loadingCovers.contains(text2) && this.coverRetryAt.getOrDefault(text2, 0L) <= System.currentTimeMillis()) {
         this.loadingCovers.add(text2);
         CompletableFuture.<byte[]>supplyAsync(() -> downloadCover(text)).whenComplete((coverBytes, error2) -> this.minecraft.execute(() -> {
            this.loadingCovers.remove(text2);
            if (!this.disposed) {
               if (error2 == null && coverBytes != null && coverBytes.length != 0) {
                  try {
                     Image image = Image.makeFromEncoded(coverBytes);
                     if (image == null) {
                        this.coverRetryAt.put(text2, System.currentTimeMillis() + 30000L);
                        return;
                     }

                     Image image2 = this.coverImages.put(text2, image);
                     if (image2 != null) {
                        image2.close();
                     }

                     this.trimCoverCache();
                  } catch (RuntimeException error) {
                     this.coverRetryAt.put(text2, System.currentTimeMillis() + 30000L);
                  }
               } else {
                  this.coverRetryAt.put(text2, System.currentTimeMillis() + 30000L);
               }
            }
         }));
      }
   }

   private static byte[] downloadCover(String text) {
      try {
         HttpRequest httpRequest = HttpRequest.newBuilder(URI.create(text)).timeout(Duration.ofSeconds(12L)).header("User-Agent", "Setsuna/1.0").GET().build();
         HttpResponse httpResponse = COVER_HTTP.send(httpRequest, BodyHandlers.ofByteArray());
         return httpResponse.statusCode() >= 200 && httpResponse.statusCode() < 300 ? (byte[])httpResponse.body() : null;
      } catch (Exception error) {
         return null;
      }
   }

   private void trimCoverCache() {
      while (this.coverImages.size() > 96) {
         String text = this.coverImages.keySet().iterator().next();
         Image image = this.coverImages.remove(text);
         if (image != null) {
            image.close();
         }
      }
   }

   private float playbackProgress(AudioPlayer audioPlayer) {
      if (audioPlayer != null && !(audioPlayer.getTotalTimeMillis() <= 0.0F)) {
         float currentTimeMillis = this.draggingProgress && this.pendingSeek >= 0.0F ? this.pendingSeek : audioPlayer.getCurrentTimeMillis();
         return UiControls.clamp(currentTimeMillis / audioPlayer.getTotalTimeMillis(), 0.0F, 1.0F);
      } else {
         return 0.0F;
      }
   }

   private float currentVolume(AudioPlayer audioPlayer) {
      if (audioPlayer == null) {
         return this.preferredVolume;
      }

      if (audioPlayer != this.volumePlayer) {
         this.volumePlayer = audioPlayer;
         if (this.preferredVolumeChanged) {
            audioPlayer.setVolume(this.preferredVolume);
         } else {
            this.preferredVolume = UiControls.clamp(audioPlayer.getVolume(), 0.0F, 1.0F);
         }
      }

      return this.preferredVolumeChanged ? this.preferredVolume : UiControls.clamp(audioPlayer.getVolume(), 0.0F, 1.0F);
   }

   private float currentTime(AudioPlayer audioPlayer) {
      if (this.draggingProgress && this.pendingSeek >= 0.0F) {
         return this.pendingSeek;
      } else {
         return audioPlayer == null ? 0.0F : audioPlayer.getCurrentTimeMillis();
      }
   }

   private float totalTime(Music music, AudioPlayer audioPlayer) {
      return audioPlayer != null && !(audioPlayer.getTotalTimeMillis() <= 0.0F) ? audioPlayer.getTotalTimeMillis() : (float)music.getDuration();
   }

   private static boolean isContentAction(MusicScreen.Action action) {
      return action == MusicScreen.Action.PLAYLIST
         || action == MusicScreen.Action.PLAY_SONG
         || action == MusicScreen.Action.PLAY_ALL
         || action == MusicScreen.Action.SHUFFLE;
   }

   private boolean isLiked(Music music) {
      return music != null && music.getProvider() == MusicProvider.NETEASE && CloudMusic.likeList != null && CloudMusic.likeList.contains(music.getId());
   }

   private void clampScroll(float viewportHeight, float contentHeight) {
      float maxScroll = Math.max(0.0F, contentHeight - viewportHeight);
      this.contentScroll = UiControls.clamp(this.contentScroll, -maxScroll, 0.0F);
   }

   private static boolean intersects(UiControls.Box box2, UiControls.Box box) {
      return box2.x() < box.x() + box.width()
         && box2.x() + box2.width() > box.x()
         && box2.y() < box.y() + box.height()
         && box2.y() + box2.height() > box.y();
   }

   private List<PlayList> homePlaylists() {
      List list = this.provider == MusicProvider.QQ ? QqMusic.playLists : CloudMusic.playLists;
      return this.recommendations.isEmpty() ? safePlaylists(list) : this.recommendations;
   }

   private String displayStatus() {
      if (!this.searching && !this.accountBusy && !this.playQueued && !this.loadingPage && !this.loadingHome && !this.statusError) {
         Music music = CloudMusic.currentlyPlaying;
         if (music != null && music.getProvider() == this.provider && CloudMusic.status != null && !CloudMusic.status.isBlank()) {
            return CloudMusic.status;
         }

         String text = this.provider == MusicProvider.QQ ? QqMusic.status : CloudMusic.status;
         return text != null && !text.isBlank() ? text : this.status;
      } else {
         return this.status;
      }
   }

   private void setStatus(String text, boolean success) {
      this.status = text == null ? "" : text;
      this.statusError = success;
   }

   private void updateInputBounds(MusicScreen.Layout layout2) {
      this.search.setBounds(layout2.search);
      if (this.searchInput != null) {
         this.searchInput
            .setRectangle(
               Math.round(layout2.search.x()),
               Math.round(layout2.search.y()),
               Math.max(1, Math.round(layout2.search.width())),
               Math.max(1, Math.round(layout2.search.height()))
            );
      }
   }

   private void focusSearchInput(boolean selectAll) {
      this.search.focus();
      if (this.searchInput != null) {
         this.searchInput.active = true;
         this.setFocused(this.searchInput);
         this.searchInput.setCursorPosition(this.searchInput.getValue().length());
         this.searchInput.setHighlightPos(selectAll ? 0 : this.searchInput.getCursorPosition());
      }
   }

   private void blurSearchInput() {
      this.search.blur();
      if (this.searchInput != null) {
         if (this.getFocused() == this.searchInput) {
            this.setFocused(null);
         } else {
            this.searchInput.setFocused(false);
         }

         this.searchInput.active = false;
      }
   }

   private MusicScreen.Layout layout() {
      return !this.nowPlayingView && !(this.nowPlayingTransition > 0.5F) ? this.libraryLayout() : this.nowPlayingLayout();
   }

   private MusicScreen.Layout libraryLayout() {
      UiControls.Box box3 = this.windowFrame();
      float width2 = box3.width();
      float height2 = box3.height();
      float frameX = box3.x();
      float frameY = box3.y();
      boolean compact = height2 < 250.0F || width2 < 430.0F;
      float sidebarWidth = UiControls.clamp(width2 * 0.11F, compact ? 56.0F : 62.0F, 76.0F);
      UiControls.Box box7 = new UiControls.Box(frameX, frameY, sidebarWidth, height2);
      UiControls.Box box2 = new UiControls.Box(frameX + sidebarWidth, frameY, width2 - sidebarWidth, height2);
      UiControls.Box box16 = new UiControls.Box(box2.x(), frameY + height2 - 48.0F, box2.width(), 48.0F);
      UiControls.Box box6 = new UiControls.Box(box2.x(), frameY + 36.0F, box2.width(), Math.max(1.0F, box16.y() - (frameY + 36.0F)));
      UiControls.Box box13 = new UiControls.Box(frameX + width2 - 27.0F, frameY + 8.0F, 18.0F, 18.0F);
      float avatarSize = compact ? 20.0F : 25.0F;
      UiControls.Box box19 = new UiControls.Box(box7.x() + (box7.width() - avatarSize) * 0.5F, frameY + height2 - 48.0F - avatarSize - 12.0F, avatarSize, avatarSize);
      float navY = frameY + 36.0F + 14.0F;
      float searchWidth = Math.min(210.0F, Math.max(72.0F, Math.min(box2.width() * 0.48F, box2.width() - 155.0F)));
      UiControls.Box box11 = new UiControls.Box(box2.x() + 13.0F, frameY + 9.0F, searchWidth, 18.0F);
      UiControls.Box box4 = new UiControls.Box(box7.x() + 8.0F, frameY + height2 - 27.0F, 20.0F, 18.0F);
      UiControls.Box box15 = new UiControls.Box(box7.x() + box7.width() - 28.0F, frameY + height2 - 27.0F, 20.0F, 18.0F);
      float qrLoginWidth = Math.min(286.0F, Math.max(120.0F, box6.width() - 30.0F));
      float qrLoginX = box6.x() + (box6.width() - qrLoginWidth) * 0.5F;
      float qrCodeSize = MenuThemes.prismForScreen()
         ? Math.min(112.0F, Math.max(21.0F, box6.height() - 78.0F))
         : UiControls.clamp(box6.height() - 80.0F, 64.0F, 112.0F);
      float qrBlockHeight = qrCodeSize + 65.0F;
      float qrCodeY = box6.y() + Math.max(5.0F, (box6.height() - qrBlockHeight) * 0.5F);
      UiControls.Box box12 = new UiControls.Box(box6.x() + (box6.width() - qrCodeSize) * 0.5F, qrCodeY + 22.0F, qrCodeSize, qrCodeSize);
      UiControls.Box box9 = new UiControls.Box(qrLoginX, box12.y() + qrCodeSize + 6.0F, qrLoginWidth, 21.0F);
      UiControls.Box box5 = new UiControls.Box(box16.x() + 8.0F, box16.y() + 2.0F, box16.width() - 16.0F, 2.0F);
      UiControls.Box box20 = new UiControls.Box(box16.x() + 8.0F, box16.y() + 9.0F, 31.0F, 31.0F);
      float controlsX = box16.x() + box16.width() * 0.54F;
      UiControls.Box box = new UiControls.Box(controlsX - 38.0F, box16.y() + 12.0F, 20.0F, 20.0F);
      UiControls.Box box10 = new UiControls.Box(controlsX - 8.0F, box16.y() + 12.0F, 20.0F, 20.0F);
      UiControls.Box box17 = new UiControls.Box(controlsX + 22.0F, box16.y() + 12.0F, 20.0F, 20.0F);
      boolean narrowPlayer = box16.width() < 300.0F;
      float rightControlsX = box16.x() + box16.width() - (narrowPlayer ? 53 : 69);
      UiControls.Box box18 = narrowPlayer
         ? new UiControls.Box(box16.x() + box16.width() - 39.0F, box16.y() + 8.0F, 17.0F, 17.0F)
         : new UiControls.Box(rightControlsX - 38.0F, box16.y() + 9.0F, 18.0F, 18.0F);
      UiControls.Box box14 = narrowPlayer
         ? new UiControls.Box(box16.x() + box16.width() - 1.0F, box16.y() + 7.0F, 0.0F, 12.0F)
         : new UiControls.Box(rightControlsX, box16.y() + 7.0F, 61.0F, 12.0F);
      UiControls.Box box8 = new UiControls.Box(rightControlsX, box16.y() + 28.0F, narrowPlayer ? 45.0F : 56.0F, 3.0F);
      float trackTextWidth = Math.max(24.0F, box.x() - (box20.x() + box20.width() + 12.0F));
      return new MusicScreen.Layout(
         box3,
         box7,
         box2,
         box6,
         box16,
         box13,
         box19,
         navY,
         box11,
         box4,
         box15,
         box12,
         box9,
         box5,
         box20,
         box,
         box10,
         box17,
         box18,
         box14,
         box8,
         trackTextWidth,
         compact
      );
   }

   private MusicScreen.Layout nowPlayingLayout() {
      UiControls.Box box2 = this.windowFrame();
      float width2 = box2.width();
      float height2 = box2.height();
      boolean compact = width2 < 520.0F || height2 < 260.0F;
      float queueWidth = compact
         ? 0.0F
         : UiControls.clamp(width2 * 0.245F, 112.0F, 190.0F);
      float maxCoverSize = UiControls.clamp(
         width2 * (compact ? 0.32F : 0.29F),
         92.0F,
         215.0F
      );
      float detailsX = box2.x()
         + 18.0F
         + Math.min(
            maxCoverSize - 18.0F,
            Math.min(maxCoverSize - 18.0F, Math.max(72.0F, height2 - 110.0F))
         )
         + (compact ? 12 : 22);
      float detailsRight = queueWidth > 0.0F
         ? box2.x() + width2 - queueWidth - 18.0F
         : box2.x() + width2 - 12.0F;
      float detailsWidth = Math.max(92.0F, detailsRight - detailsX);
      float controlsY = box2.y() + height2 - 39.0F;
      float controlsCenterX = detailsX + detailsWidth * 0.5F;
      UiControls.Box box8 = new UiControls.Box(
         controlsCenterX - 46.0F, controlsY, 22.0F, 22.0F
      );
      UiControls.Box box7 = new UiControls.Box(
         controlsCenterX - 12.0F, controlsY - 2.0F, 26.0F, 26.0F
      );
      UiControls.Box box = new UiControls.Box(
         controlsCenterX + 26.0F, controlsY, 22.0F, 22.0F
      );
      UiControls.Box box5 = new UiControls.Box(detailsX, controlsY - 10.0F, detailsWidth, 2.0F);
      UiControls.Box box3 = new UiControls.Box(
         detailsRight - Math.min(62.0F, detailsWidth * 0.34F),
         box2.y() + height2 - 10.0F,
         Math.min(62.0F, detailsWidth * 0.34F),
         2.0F
      );
      UiControls.Box box9 = new UiControls.Box(
         box2.x() + width2 - 30.0F,
         box2.y() + 7.0F,
         20.0F,
         20.0F
      );
      UiControls.Box box6 = box2;
      UiControls.Box box4 = new UiControls.Box(0.0F, 0.0F, 0.0F, 0.0F);
      return new MusicScreen.Layout(
         box2,
         box4,
         box6,
         box6,
         box4,
         box9,
         box4,
         0.0F,
         box4,
         box4,
         box4,
         box4,
         box4,
         box5,
         box4,
         box8,
         box7,
         box,
         box4,
         box4,
         box3,
         detailsWidth,
         compact
      );
   }

   private UiControls.Box windowFrame() {
      if (!MenuThemes.prismForScreen() || this.width >= 430 && this.height >= 240) {
         float maxFrameWidth = Math.max(1.0F, this.width - 16.0F);
         float maxFrameHeight = Math.max(1.0F, this.height - 16.0F);
         float frameWidth = Math.min(640.0F, Math.max(320.0F, this.width * 0.72F));
         float frameHeight = Math.min(430.0F, Math.max(220.0F, this.height * 0.82F));
         frameWidth = Math.min(frameWidth, maxFrameWidth);
         frameHeight = Math.min(frameHeight, maxFrameHeight);
         return new UiControls.Box((this.width - frameWidth) * 0.5F, (this.height - frameHeight) * 0.5F, frameWidth, frameHeight);
      } else {
         return new UiControls.Box(3.0F, 3.0F, Math.max(1, this.width - 6), Math.max(1, this.height - 6));
      }
   }

   private void updateViewTransition() {
      long now = System.nanoTime();
      float deltaSeconds = Math.min(
         0.05F, Math.max(0.0F, (float)(now - this.lastFrameNanos) / 1e+09F)
      );
      this.lastFrameNanos = now;
      this.frameDelta = deltaSeconds;
      float closing2 = this.closing ? 0.0F : 1.0F;
      this.panelTransition = this.panelTransition
         + (closing2 - this.panelTransition)
            * Math.min(1.0F, deltaSeconds * (this.closing ? 12.0F : 8.0F));
      this.pageTransition = this.pageTransition
         + (1.0F - this.pageTransition) * Math.min(1.0F, deltaSeconds * 8.0F);
      float nowPlayingView2 = this.nowPlayingView ? 1.0F : 0.0F;
      float nowPlayingView3 = this.nowPlayingView ? 7.5F : 10.5F;
      this.nowPlayingTransition = this.nowPlayingTransition + (nowPlayingView2 - this.nowPlayingTransition) * Math.min(1.0F, deltaSeconds * nowPlayingView3);
      if (Math.abs(nowPlayingView2 - this.nowPlayingTransition) < 0.001F) {
         this.nowPlayingTransition = nowPlayingView2;
      }

      if (this.closing && this.panelTransition < 0.01F) {
         this.closeReady = true;
      }
   }

   private static float easeOutCubic(float progress) {
      float clamped = UiControls.clamp(progress, 0.0F, 1.0F);
      float inverse = 1.0F - clamped;
      return 1.0F - inverse * inverse * inverse;
   }

   private float animateInteraction(String text, boolean hovered) {
      float interactionAnimations2 = this.interactionAnimations.getOrDefault(text, 0.0F);
      float target = hovered ? 1.0F : 0.0F;
      interactionAnimations2 += (target - interactionAnimations2) * Math.min(1.0F, this.frameDelta * 12.0F);
      if (Math.abs(target - interactionAnimations2) < 0.002F) {
         interactionAnimations2 = target;
      }

      this.interactionAnimations.put(text, interactionAnimations2);
      return interactionAnimations2;
   }

   private static int withAlpha(int color, float alpha) {
      int alphaChannel = Math.round((color >>> 24 & 0xFF) * UiControls.clamp(alpha, 0.0F, 1.0F));
      return alphaChannel << 24 | color & 16777215;
   }

   private static int mixColor(int fromColor, int toColor, float factor) {
      float clamped = UiControls.clamp(factor, 0.0F, 1.0F);
      int alpha = Math.round((fromColor >>> 24 & 0xFF) + ((toColor >>> 24 & 0xFF) - (fromColor >>> 24 & 0xFF)) * clamped);
      int red = Math.round((fromColor >>> 16 & 0xFF) + ((toColor >>> 16 & 0xFF) - (fromColor >>> 16 & 0xFF)) * clamped);
      int green = Math.round((fromColor >>> 8 & 0xFF) + ((toColor >>> 8 & 0xFF) - (fromColor >>> 8 & 0xFF)) * clamped);
      int blue = Math.round((fromColor & 0xFF) + ((toColor & 0xFF) - (fromColor & 0xFF)) * clamped);
      return alpha << 24 | red << 16 | green << 8 | blue;
   }

   private static int setAlpha(int color, int alpha) {
      return Math.max(0, Math.min(255, alpha)) << 24 | color & 16777215;
   }

   private int accent() {
      return MenuThemes.prismForScreen() ? -6426396 : NetEaseMusicModule.INSTANCE.colorPreset.get().accent();
   }

   private int secondary() {
      return MenuThemes.prismForScreen() ? -1207867 : NetEaseMusicModule.INSTANCE.colorPreset.get().secondary();
   }

   private int backgroundColor() {
      return MenuThemes.prismForScreen() ? -15724767 : NetEaseMusicModule.INSTANCE.colorPreset.get().background();
   }

   private int surfaceColor() {
      return MenuThemes.prismForScreen() ? -14672587 : NetEaseMusicModule.INSTANCE.colorPreset.get().surface();
   }

   private int sidebarColor() {
      return MenuThemes.prismForScreen() ? -15724767 : NetEaseMusicModule.INSTANCE.colorPreset.get().sidebar();
   }

   private int cardColor() {
      return MenuThemes.prismForScreen() ? -13949119 : NetEaseMusicModule.INSTANCE.colorPreset.get().card();
   }

   private static void drawImageCover(Canvas canvas, Image image, UiControls.Box box, int opacity) {
      if (image != null && !(box.width() <= 0.0F) && !(box.height() <= 0.0F)) {
         float width2 = image.getWidth();
         float height2 = image.getHeight();
         float height3 = box.width() / box.height();
         float imageAspect = width2 / height2;
         float sourceWidth = width2;
         float sourceHeight = height2;
         if (height3 > imageAspect) {
            sourceHeight = width2 / height3;
         } else {
            sourceWidth = height2 * height3;
         }

         float cropX = (width2 - sourceWidth) * 0.5F;
         float cropY = (height2 - sourceHeight) * 0.5F;
         int save2 = canvas.save();

         try {
            canvas.clipRRect(RRect.makeXYWH(box.x(), box.y(), box.width(), box.height(), 6.0F));
            BACKGROUND_PAINT.setAlpha(Math.max(0, Math.min(255, opacity)));
            canvas.drawImageRect(
               image,
               Rect.makeXYWH(cropX, cropY, sourceWidth, sourceHeight),
               Rect.makeXYWH(box.x(), box.y(), box.width(), box.height()),
               SamplingMode.MITCHELL,
               BACKGROUND_PAINT,
               true
            );
         } finally {
            BACKGROUND_PAINT.setAlpha(255);
            canvas.restoreToCount(save2);
         }
      }
   }

   private static List<Music> parseSongs(JsonArray array) {
      ArrayList list = new ArrayList();
      if (array != null) {
         for (JsonElement json : array) {
            list.add((Music)JsonUtils.parse(CloudMusic.normalizeSong(json.getAsJsonObject()), Music.class));
         }
      }

      return List.copyOf(list);
   }

   private static List<Music> loadSongDetails(List<Long> list) {
      if (list != null && !list.isEmpty()) {
         ArrayList list2 = new ArrayList();

         for (short index = 0; index < list.size(); index += 400) {
            List list3 = list.subList(index, Math.min(list.size(), index + 400));
            JsonObject json = CloudMusicApi.songDetail(list3).toJsonObject();
            list2.addAll(parseSongs(json.getAsJsonArray("songs")));
         }

         return List.copyOf(list2);
      } else {
         return List.of();
      }
   }

   private static List<Music> safeCopy(List<Music> list) {
      return list != null && !list.isEmpty() ? List.copyOf(list) : List.of();
   }

   private static List<PlayList> safePlaylists(List<PlayList> list) {
      return list != null && !list.isEmpty() ? List.copyOf(list) : List.of();
   }

   private static String playlistInfo(PlayList playList) {
      int count = playList.musicsLoaded && playList.musics != null ? playList.musics.size() : playList.getCount();
      return count + " songs / " + formatCount(playList.getPlayCount()) + " plays";
   }

   private static String formatCount(long count) {
      if (count >= 100000000L) {
         return String.format("%.1fB", count / 1e+08);
      } else if (count >= 10000L) {
         return String.format("%.1fW", count / 10000.0);
      } else {
         return count >= 1000L ? String.format("%.1fK", count / 1000.0) : Long.toString(count);
      }
   }

   private static String formatDuration(float durationMs) {
      long totalSeconds = Math.max(0L, Math.round(durationMs / 1000.0));
      return "%d:%02d".formatted(totalSeconds / 60L, totalSeconds % 60L);
   }

   private static String qualityLabel(Music music) {
      if (music.isHiRes()) {
         return "HI-RES";
      } else if (music.isDolbyAtmos()) {
         return "DOLBY";
      } else if (music.isInstrumental()) {
         return "INST";
      } else {
         return music.isDirty() ? "EXPLICIT" : "NCM";
      }
   }

   private static String firstLetter(String text) {
      return text != null && !text.isBlank() ? text.substring(0, 1).toUpperCase() : "?";
   }

   private String pageTitle() {
      return switch (this.page) {
         case HOME -> "Home";
         case SEARCH -> "Search Results";
         case LIKED -> "Liked Songs";
         case DAILY -> "Daily Songs";
         case PLAYLIST -> this.selectedPlaylist == null ? "Playlist" : this.selectedPlaylist.getName();
      };
   }

   private static String errorMessage(Throwable error3) {
      if (error3 == null) {
         return "Unknown error";
      }

      Throwable error2 = error3.getCause() == null ? error3 : error3.getCause();
      String text = error2.getMessage();
      return text != null && !text.isBlank() ? text : error2.getClass().getSimpleName();
   }

   private enum Action {
      BACK,
      NOW_PLAYING,
      LIBRARY,
      PAGE,
      SOURCE,
      PLAYLIST,
      PLAY_SONG,
      PLAY_ALL,
      SHUFFLE,
      PREVIOUS,
      PAUSE,
      NEXT,
      LIKE,
      RELOAD,
      LOGOUT,
      QR_LOGIN,
      PROGRESS,
      VOLUME;
   }

   private record ClickRegion(MusicScreen.Action action, Object payload, UiControls.Box box) {
   }

   private record Layout(
      UiControls.Box frame,
      UiControls.Box sidebar,
      UiControls.Box main,
      UiControls.Box content,
      UiControls.Box player,
      UiControls.Box back,
      UiControls.Box avatar,
      float navY,
      UiControls.Box search,
      UiControls.Box reload,
      UiControls.Box logout,
      UiControls.Box qrCode,
      UiControls.Box qrLogin,
      UiControls.Box progress,
      UiControls.Box playerCover,
      UiControls.Box previous,
      UiControls.Box pause,
      UiControls.Box next,
      UiControls.Box like,
      UiControls.Box time,
      UiControls.Box volume,
      float trackTextWidth,
      boolean compact
   ) {
   }

   private enum Page {
      HOME,
      SEARCH,
      LIKED,
      DAILY,
      PLAYLIST;
   }

   private record QqHomeData(List<PlayList> playlists, List<Music> songs) {
   }

   private record SongClick(List<Music> source, int index) {
   }
}
