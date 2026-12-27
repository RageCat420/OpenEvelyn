package Evelyn.visual.ui.hud;

import Evelyn.visual.event.events.Render2DEvent;
import Evelyn.visual.module.modules.player.NetEaseMusicModule;
import Evelyn.visual.render.SkijaUi;
import Evelyn.visual.setting.settings.BooleanSetting;
import Evelyn.visual.setting.settings.ColorSetting;
import Evelyn.visual.setting.settings.DoubleSetting;
import Evelyn.visual.setting.settings.EnumSetting;
import Evelyn.visual.ui.UiTheme;
import io.github.humbleui.skija.Canvas;
import io.github.humbleui.skija.Image;
import io.github.humbleui.skija.Paint;
import io.github.humbleui.skija.SamplingMode;
import io.github.humbleui.types.RRect;
import io.github.humbleui.types.Rect;
import java.awt.Color;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import tritium.ncm.music.AudioPlayer;
import tritium.ncm.music.CloudMusic;
import tritium.ncm.music.NcmLyrics;
import tritium.ncm.music.NcmLyrics.Line;
import tritium.ncm.music.dto.Music;

public final class MusicLyricsHUD extends EpsilonHudModule {
   public static final MusicLyricsHUD INSTANCE = new MusicLyricsHUD();
   private static final HttpClient COVER_HTTP = HttpClient.newBuilder().followRedirects(Redirect.NORMAL).connectTimeout(Duration.ofSeconds(8L)).build();
   private static final Paint COVER_PAINT = new Paint().setAntiAlias(true).setDither(true);
   private static final String CONTROL_PREVIOUS = "H";
   private static final String CONTROL_PAUSE = "A";
   private static final String CONTROL_PLAY = "B";
   private static final String CONTROL_NEXT = "E";
   private static final int COVER_CACHE_LIMIT = 24;
   public final EnumSetting<MusicLyricsHUD.AlignMode> align = this.add(new EnumSetting<>("Align", MusicLyricsHUD.AlignMode.Center));
   public final DoubleSetting widthSetting = this.add(
      new DoubleSetting(
         "Width",
         280.0,
         160.0,
         520.0,
         5.0
      )
   );
   public final DoubleSetting scale = this.add(
      new DoubleSetting(
         "Scale",
         1.0,
         0.6,
         1.6,
         0.05
      )
   );
   public final BooleanSetting background = this.add(new BooleanSetting("Background", true));
   public final ColorSetting backgroundColor = this.add(
      new ColorSetting("Background Color", new Color(UiTheme.withAlpha(UiTheme.SURFACE, 174), true), true).visibleWhen(this.background::get)
   );
   public final BooleanSetting border = this.add(new BooleanSetting("Border", true));
   public final ColorSetting borderColor = this.add(
      new ColorSetting("Border Color", new Color(UiTheme.withAlpha(UiTheme.BORDER, 190), true), true).visibleWhen(this.border::get)
   );
   public final DoubleSetting borderWidth = this.add(
      new DoubleSetting(
            "Border Width",
            1.0,
            0.5,
            4.0,
            0.1
         )
         .visibleWhen(this.border::get)
   );
   public final DoubleSetting borderRadius = this.add(
      new DoubleSetting(
            "Border Radius",
            4.0,
            0.0,
            18.0,
            0.5
         )
         .visibleWhen(() -> this.background.get() || this.border.get())
   );
   public final BooleanSetting musicPlayer = this.add(new BooleanSetting("Music Player", false));
   public final ColorSetting activeColor = this.add(new ColorSetting("Text Color", new Color(245, 248, 247, 245)));
   public final ColorSetting inactiveColor = this.add(new ColorSetting("Next Line Color", new Color(166, 178, 174, 175)));
   private final Map<String, Image> coverImages = new LinkedHashMap<>();
   private final Set<String> loadingCovers = ConcurrentHashMap.newKeySet();
   private final Map<String, Long> coverRetryAt = new ConcurrentHashMap<>();
   private String lastLine = "";
   private float changeAnimation;

   private MusicLyricsHUD() {
      super("Music HUD", 500, 900, 280.0F, 34.0F);
   }

   @Override
   public String id() {
      return "music-lyrics-hud";
   }

   @Override
   protected void renderHud(Render2DEvent event) {
      SkijaUi.withFont("Client", () -> {
         if (this.musicPlayer.get()) {
            this.renderPlayer(event);
         } else {
            this.renderLyrics(event);
         }
      });
   }

   private void renderLyrics(Render2DEvent event) {
      Music music = CloudMusic.currentlyPlaying;
      if (music != null && CloudMusic.player != null) {
         NcmLyrics.ensureLoaded(music);
         List list = NcmLyrics.getLines();
         if (list.isEmpty()) {
            this.updateBounds(this.defaultWidth(), this.defaultHeight());
         } else {
            float scaleValue = this.scale.get().floatValue();
            float widthSettingValue = Math.min(
               this.widthSetting.get().floatValue() * scaleValue, Math.max(4.0F, event.width() - 12.0F)
            );
            float panelHeight = 34.0F * scaleValue;
            float panelX = this.renderX(event, widthSettingValue);
            float panelY = this.renderY(event, panelHeight);
            this.updateBounds(widthSettingValue, panelHeight);

            int lineIndex;
            try {
               lineIndex = NcmLyrics.currentIndex(CloudMusic.player.getCurrentTimeMillis());
            } catch (Throwable error) {
               return;
            }

            lineIndex = Math.max(0, Math.min(list.size() - 1, lineIndex));
            String text3 = ((Line)list.get(lineIndex)).text();
            String text2 = lineIndex + 1 < list.size() ? ((Line)list.get(lineIndex + 1)).text() : "";
            if (!text3.equals(this.lastLine)) {
               this.lastLine = text3;
               this.changeAnimation = 1.0F;
            }

            this.changeAnimation = this.changeAnimation + (0.0F - this.changeAnimation) * 0.18F;
            Canvas canvas2 = event.canvas();
            float borderRadiusValue = Math.min(this.borderRadius.get().floatValue() * scaleValue, panelHeight * 0.5F);
            if (this.background.get()) {
               HudRenderUtil.coloredSurface(canvas2, panelX, panelY, widthSettingValue, panelHeight, borderRadiusValue, this.backgroundColor.argb(), HudFusionManager.Edges.NONE);
            }

            if (this.border.get()) {
               int argb2 = this.borderColor.argb();
               HudRenderUtil.border(
                  canvas2,
                  panelX,
                  panelY,
                  widthSettingValue,
                  panelHeight,
                  borderRadiusValue,
                  this.borderWidth.get().floatValue() * scaleValue,
                  1.0F,
                  HudRenderUtil.BorderMode.Single,
                  argb2,
                  argb2,
                  argb2,
                  argb2 >>> 24 & 0xFF
               );
            }

            float background2 = this.background.get() ? 12.0F * scaleValue : 4.0F * scaleValue;
            float contentWidth = widthSettingValue - background2 * 2.0F;
            float activeFontSize = (8.4F + this.changeAnimation * 0.45F) * scaleValue;
            float inactiveFontSize = 6.8F * scaleValue;
            this.drawAligned(
               canvas2,
               text3,
               panelX + background2,
               panelY + 3.0F * scaleValue - this.changeAnimation * scaleValue,
               contentWidth,
               15.0F * scaleValue,
               activeFontSize,
               this.activeColor.argb()
            );
            if (!text2.isBlank()) {
               this.drawAligned(
                  canvas2,
                  text2,
                  panelX + background2,
                  panelY + 18.0F * scaleValue,
                  contentWidth,
                  11.0F * scaleValue,
                  inactiveFontSize,
                  this.inactiveColor.argb()
               );
            }
         }
      } else {
         this.updateBounds(this.defaultWidth(), this.defaultHeight());
      }
   }

   private void renderPlayer(Render2DEvent event) {
      float scaleValue = this.scale.get().floatValue();
      float widthSettingValue = Math.min(
         Math.max(this.widthSetting.get().floatValue() * scaleValue, 240.0F * scaleValue),
         Math.max(4.0F, event.width() - 12.0F)
      );
      float panelHeight = 74.0F * scaleValue;
      float panelX = this.renderX(event, widthSettingValue);
      float panelY = this.renderY(event, panelHeight);
      this.updateBounds(widthSettingValue, panelHeight);
      Music music2 = CloudMusic.currentlyPlaying;
      AudioPlayer audioPlayer = CloudMusic.player;
      NetEaseMusicModule.ColorPreset colorPreset2 = NetEaseMusicModule.INSTANCE.colorPreset.get();
      float borderRadiusValue = Math.min(this.borderRadius.get().floatValue() * scaleValue, panelHeight * 0.5F);
      int accentColor = UiTheme.withAlpha(colorPreset2.accent(), 215);
      int secondaryColor = UiTheme.withAlpha(colorPreset2.secondary(), 200);
      Canvas canvas2 = event.canvas();
      SkijaUi.dropShadowRounded(
         canvas2, panelX, panelY, widthSettingValue, panelHeight, borderRadiusValue, 4.0F * scaleValue, 16.0F * scaleValue, -1744830464
      );
      SkijaUi.gradientDiagonal(canvas2, panelX, panelY, widthSettingValue, panelHeight, accentColor, secondaryColor, borderRadiusValue);
      if (this.background.get()) {
         SkijaUi.rounded(canvas2, panelX, panelY, widthSettingValue, panelHeight, borderRadiusValue, UiTheme.withAlpha(colorPreset2.background(), 124));
      }

      if (this.border.get()) {
         HudRenderUtil.border(
            canvas2,
            panelX,
            panelY,
            widthSettingValue,
            panelHeight,
            borderRadiusValue,
            Math.max(0.6F, this.borderWidth.get().floatValue() * scaleValue),
            1.0F,
            HudRenderUtil.BorderMode.Single,
            colorPreset2.card(),
            colorPreset2.card(),
            colorPreset2.card(),
            210
         );
      }

      float padding = 10.0F * scaleValue;
      float coverSize = Math.max(
         32.0F * scaleValue, Math.min(44.0F * scaleValue, panelHeight - 16.0F * scaleValue)
      );
      float coverX = panelX + padding;
      float coverY = panelY + (panelHeight - coverSize) * 0.5F;
      float coverRadius = Math.min(6.0F * scaleValue, coverSize * 0.25F);
      MusicLyricsHUD.Box box = new MusicLyricsHUD.Box(coverX, coverY, coverSize, coverSize);
      if (music2 != null) {
         this.drawCover(canvas2, "music-player:" + music2.cacheKey(), music2.getCoverUrl(96), box, coverRadius);
      } else {
         SkijaUi.rounded(canvas2, box.x(), box.y(), box.width(), box.height(), coverRadius, UiTheme.withAlpha(colorPreset2.card(), 192));
         SkijaUi.boldText(
            canvas2,
            "NCM",
            box.x() + box.width() * 0.18F,
            box.y() + 7.0F * scaleValue,
            box.height(),
            UiTheme.withAlpha(colorPreset2.secondary(), 220),
            7.0F * scaleValue
         );
      }

      float infoX = coverX + coverSize + 10.0F * scaleValue;
      float controlSize = 10.0F * scaleValue;
      float controlGap = 4.0F * scaleValue;
      float controlsWidth = controlSize * 3.0F + controlGap * 2.0F;
      float controlsX = panelX + widthSettingValue - padding - controlsWidth;
      float titleMaxWidth = Math.max(0.0F, controlsX - infoX - 8.0F * scaleValue);
      String text4 = music2 == null ? "Not Playing" : music2.getName();
      String text3 = music2 == null ? "NetEase / QQ Music" : music2.getArtistsName();
      SkijaUi.boldText(
         canvas2,
         HudRenderUtil.fit(text4, titleMaxWidth, 8.8F * scaleValue, true),
         infoX,
         panelY + 11.0F * scaleValue,
         14.0F * scaleValue,
         UiTheme.TEXT,
         8.8F * scaleValue
      );
      SkijaUi.text(
         canvas2,
         HudRenderUtil.fit(text3, titleMaxWidth, 6.8F * scaleValue, false),
         infoX,
         panelY + 26.0F * scaleValue,
         11.0F * scaleValue,
         -637534209,
         6.8F * scaleValue
      );
      String text5 = this.currentLyric(music2, audioPlayer);
      if (!text5.isBlank()) {
         float lyricMaxWidth = Math.max(0.0F, panelX + widthSettingValue - padding - infoX);
         SkijaUi.text(
            canvas2,
            HudRenderUtil.fit(text5, lyricMaxWidth, 6.7F * scaleValue, false),
            infoX,
            panelY + 39.0F * scaleValue,
            10.0F * scaleValue,
            -922746881,
            6.7F * scaleValue
         );
      }

      boolean isPlaying = music2 != null && audioPlayer != null && !audioPlayer.isPausing();
      int controlCardColor = UiTheme.withAlpha(colorPreset2.card(), 160);
      this.drawControl(canvas2, "H", controlsX, panelY + 8.0F * scaleValue, controlSize, controlCardColor, -251658241, 6.2F * scaleValue);
      this.drawControl(
         canvas2,
         isPlaying ? "A" : "B",
         controlsX + controlSize + controlGap,
         panelY + 8.0F * scaleValue,
         controlSize,
         controlCardColor,
         -251658241,
         6.2F * scaleValue
      );
      this.drawControl(
         canvas2,
         "E",
         controlsX + (controlSize + controlGap) * 2.0F,
         panelY + 8.0F * scaleValue,
         controlSize,
         controlCardColor,
         -251658241,
         6.2F * scaleValue
      );
      String text2 = formatDuration(this.currentTime(audioPlayer)) + " / " + formatDuration(this.totalTime(music2, audioPlayer));
      float timeWidth = SkijaUi.textWidth(text2, 6.2F * scaleValue);
      SkijaUi.text(
         canvas2,
         text2,
         panelX + widthSettingValue - padding - timeWidth,
         panelY + panelHeight - 23.0F * scaleValue,
         10.0F * scaleValue,
         -788529153,
         6.2F * scaleValue
      );
      float progressX = infoX;
      float progressY = panelY + panelHeight - 11.0F * scaleValue;
      float progressWidth = Math.max(0.0F, panelX + widthSettingValue - padding - progressX);
      SkijaUi.rounded(
         canvas2, progressX, progressY, progressWidth, 3.0F * scaleValue, 1.5F * scaleValue, UiTheme.withAlpha(colorPreset2.card(), 78)
      );
      float progress = this.playbackProgress(audioPlayer);
      if (progressWidth > 0.0F) {
         SkijaUi.rounded(canvas2, progressX, progressY, progressWidth * progress, 3.0F * scaleValue, 1.5F * scaleValue, colorPreset2.accent());
      }
   }

   private void drawAligned(Canvas canvas, String text3, float x, float y, float maxWidth, float height, float fontSize, int color) {
      String text2 = HudRenderUtil.fit(text3, maxWidth, fontSize, false);
      float measuredWidth = SkijaUi.textWidth(text2, fontSize);

      float switch2 = switch ((MusicLyricsHUD.AlignMode)this.align.get()) {
         case Left -> x;
         case Center -> x + (maxWidth - measuredWidth) * 0.5F;
         case Right -> x + maxWidth - measuredWidth;
      };
      SkijaUi.text(canvas, text2, switch2, y, height, color, fontSize);
   }

   private void drawControl(Canvas canvas, String text, float x, float y, float size, int backgroundColor, int iconColor, float fontSize) {
      float cornerRadius = Math.max(2.0F, size * 0.28F);
      SkijaUi.rounded(canvas, x, y, size, size, cornerRadius, backgroundColor);
      float glyphWidth = SkijaUi.iconWidth(text, fontSize, SkijaUi.IconSet.TRITIUM_MUSIC);
      SkijaUi.icon(canvas, text, x + (size - glyphWidth) * 0.5F, y, size, iconColor, fontSize, SkijaUi.IconSet.TRITIUM_MUSIC);
   }

   @Override
   public int editorColor() {
      return this.activeColor.argb();
   }

   @Override
   public String getInfo() {
      return this.musicPlayer.get() ? "PLAYER" : this.align.get().name();
   }

   private void drawCover(Canvas canvas, String text, String text2, MusicLyricsHUD.Box box, float radius) {
      Image image = this.coverImages.get(text);
      if (image == null) {
         SkijaUi.rounded(canvas, box.x(), box.y(), box.width(), box.height(), radius, this.cardColor());
         this.requestCover(text, text2);
      } else {
         int save2 = canvas.save();

         try {
            canvas.clipRRect(RRect.makeXYWH(box.x(), box.y(), box.width(), box.height(), radius));
            canvas.drawImageRect(
               image,
               Rect.makeXYWH(0.0F, 0.0F, image.getWidth(), image.getHeight()),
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

   private void requestCover(String text, String text2) {
      if (text2 != null && !text2.isBlank() && !this.loadingCovers.contains(text) && this.coverRetryAt.getOrDefault(text, 0L) <= System.currentTimeMillis()) {
         this.loadingCovers.add(text);
         CompletableFuture.<byte[]>supplyAsync(() -> downloadCover(text2)).whenComplete((coverBytes, error) -> this.mc.execute(() -> {
            this.loadingCovers.remove(text);
            if (error == null && coverBytes != null && coverBytes.length != 0) {
               try {
                  Image image = Image.makeFromEncoded(coverBytes);
                  if (image == null) {
                     this.coverRetryAt.put(text, System.currentTimeMillis() + 30000L);
                     return;
                  }

                  Image image2 = this.coverImages.put(text, image);
                  if (image2 != null) {
                     image2.close();
                  }

                  this.trimCoverCache();
               } catch (RuntimeException error2) {
                  this.coverRetryAt.put(text, System.currentTimeMillis() + 30000L);
               }
            } else {
               this.coverRetryAt.put(text, System.currentTimeMillis() + 30000L);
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
      while (this.coverImages.size() > 24) {
         String text = this.coverImages.keySet().iterator().next();
         Image image = this.coverImages.remove(text);
         if (image != null) {
            image.close();
         }
      }
   }

   private int cardColor() {
      return NetEaseMusicModule.INSTANCE.colorPreset.get().card();
   }

   private float playbackProgress(AudioPlayer audioPlayer) {
      return audioPlayer != null && !(audioPlayer.getTotalTimeMillis() <= 0.0F)
         ? HudRenderUtil.clamp(audioPlayer.getCurrentTimeMillis() / audioPlayer.getTotalTimeMillis(), 0.0F, 1.0F)
         : 0.0F;
   }

   private float currentTime(AudioPlayer audioPlayer) {
      return audioPlayer == null ? 0.0F : audioPlayer.getCurrentTimeMillis();
   }

   private float totalTime(Music music, AudioPlayer audioPlayer) {
      return audioPlayer != null && !(audioPlayer.getTotalTimeMillis() <= 0.0F)
         ? audioPlayer.getTotalTimeMillis()
         : (float)(music == null ? 0L : music.getDuration());
   }

   private String currentLyric(Music music, AudioPlayer audioPlayer) {
      if (music != null && audioPlayer != null) {
         try {
            NcmLyrics.ensureLoaded(music);
            List list = NcmLyrics.getLines();
            if (list.isEmpty()) {
               return "";
            }

            int lineIndex = NcmLyrics.currentIndex(audioPlayer.getCurrentTimeMillis());
            return lineIndex >= 0 && lineIndex < list.size() ? ((Line)list.get(lineIndex)).text() : "";
         } catch (Throwable error) {
            return "";
         }
      } else {
         return "";
      }
   }

   private static String formatDuration(float millis) {
      long totalSeconds = Math.max(0L, Math.round(millis / 1000.0));
      return "%d:%02d".formatted(totalSeconds / 60L, totalSeconds % 60L);
   }

   public enum AlignMode {
      Left,
      Center,
      Right;
   }

   private record Box(float x, float y, float width, float height) {
   }
}
