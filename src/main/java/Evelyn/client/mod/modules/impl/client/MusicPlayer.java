package Evelyn.client.mod.modules.impl.client;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.Render2DEvent;
import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.api.utils.render.Render2DUtil;
import Evelyn.client.api.utils.render.TextUtil;
import Evelyn.client.mod.gui.music.MusicPlayerScreen;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.client.mod.music.MusicPlayerConfig;
import Evelyn.client.mod.music.MusicPlayerService;
import Evelyn.client.mod.music.NeteaseSong;
import java.awt.Color;
import net.minecraft.resources.Identifier;

public final class MusicPlayer extends Module {
   public static final MusicPlayerService SERVICE = new MusicPlayerService();
   public static final MusicPlayerConfig CFG = MusicPlayerConfig.load();
   public final EnumSetting<MusicPlayer.Source> source = this.add(new EnumSetting<>("Source", getConfiguredSource()).injectTask(this::applyAndSaveConfig));
   public final SliderSetting bitrate = this.add(
      new SliderSetting(
            "Bitrate",
            CFG.gdBitrate,
            128.0,
            999.0,
            1.0
         )
         .injectTask(this::applyAndSaveConfig)
   );
   public final SliderSetting lyricOffsetY = this.add(new SliderSetting("LyricOffsetY", 0, -200, 200));
   public final SliderSetting hudX = this.add(new SliderSetting("HudX", 10, 0, 800));
   public final SliderSetting hudY = this.add(new SliderSetting("HudY", 10, 0, 600));
   public final SliderSetting hudScale = this.add(
      new SliderSetting(
         "HudScale",
         1.0,
         0.5,
         2.0,
         0.1
      )
   );
   private final MusicPlayer.MusicHudRenderer musicHudRenderer = new MusicPlayer.MusicHudRenderer();
   private boolean hudRendererSubscribed = false;

   public MusicPlayer() {
      super("MusicPlayer", Module.Category.Client);
      this.setChinese("音乐播放器");
      SERVICE.setVolume01(CFG.volume01);
      this.applyAndSaveConfig();
   }

   private static MusicPlayer.Source getConfiguredSource() {
      if (CFG != null && CFG.gdSource != null) {
         try {
            return MusicPlayer.Source.valueOf(CFG.gdSource.trim().toLowerCase());
         } catch (Throwable ignored) {
            return MusicPlayer.Source.netease;
         }
      } else {
         return MusicPlayer.Source.netease;
      }
   }

   private void applyAndSaveConfig() {
      int requested = this.bitrate == null ? CFG.gdBitrate : this.bitrate.getValueInt();
      int br = requested >= 870 ? 999 : (requested >= 530 ? 740 : (requested >= 256 ? 320 : (requested >= 160 ? 192 : 128)));
      SERVICE.api().setGdSource(this.source == null ? CFG.gdSource : this.source.getValue().name());
      SERVICE.api().setGdBitrate(br);
      CFG.gdSource = SERVICE.api().getGdSource();
      CFG.gdBitrate = SERVICE.api().getGdBitrate();
      CFG.save();
   }

   @Override
   public void onEnable() {
      if (nullCheck()) {
         this.state = false;
         FlowerClient.EVENT_BUS.unsubscribe(this);
      } else {
         if (!this.hudRendererSubscribed) {
            FlowerClient.EVENT_BUS.subscribe(this.musicHudRenderer);
            this.hudRendererSubscribed = true;
         }

         this.applyAndSaveConfig();
         mc.setScreen(new MusicPlayerScreen(SERVICE, CFG));
         this.state = false;
         FlowerClient.EVENT_BUS.unsubscribe(this);
      }
   }

   @Override
   public void onDisable() {
   }

   @Override
   public String flowerConfigClassId() {
      return "MusicPlayer";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.source == setting) {
         return "source";
      } else if (this.bitrate == setting) {
         return "bitrate";
      } else if (this.lyricOffsetY == setting) {
         return "lyricOffsetY";
      } else if (this.hudX == setting) {
         return "hudX";
      } else if (this.hudY == setting) {
         return "hudY";
      } else {
         return this.hudScale == setting ? "hudScale" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public class MusicHudRenderer {
      @EventListener
      public void onRender2D(Render2DEvent e) {
         if (MusicPlayer.CFG.desktopLyrics) {
            NeteaseSong cur = MusicPlayer.SERVICE.getCurrentSong();
            if (cur != null) {
               if (Wrapper.mc != null && Wrapper.mc.getWindow() != null) {
                  int sw = Wrapper.mc.getWindow().getGuiScaledWidth();
                  int sh = Wrapper.mc.getWindow().getGuiScaledHeight();
                  long pos = MusicPlayer.SERVICE.getSongPositionMs();
                  String line = MusicPlayer.SERVICE.getLyricAt(pos);
                  String next = MusicPlayer.SERVICE.getNextLyricAt(pos);
                  int y = sh - 54 + MusicPlayer.this.lyricOffsetY.getValueInt();
                  if (line != null && !line.isBlank()) {
                     TextUtil.drawCenteredString(e.drawContext, line, sw / 2.0, y, Color.WHITE.getRGB(), true);
                     if (next != null && !next.isBlank()) {
                        TextUtil.drawCenteredString(
                           e.drawContext, next, sw / 2.0, y + 14, new Color(255, 255, 255, 150).getRGB(), true
                        );
                     }
                  } else {
                     String songInfo = cur.name() + " - " + cur.artists();
                     if (songInfo.length() > 40) {
                        songInfo = songInfo.substring(0, 37) + "...";
                     }

                     TextUtil.drawCenteredString(
                        e.drawContext, "♪ " + songInfo + " ♪", sw / 2.0, y, new Color(180, 180, 180).getRGB(), true
                     );
                     TextUtil.drawCenteredString(
                        e.drawContext, "暂无歌词", sw / 2.0, y + 14, new Color(120, 120, 120).getRGB(), true
                     );
                  }

                  float sc = (float)MusicPlayer.this.hudScale.getValue();
                  int barW = Math.round(160.0F * sc);
                  int barH = Math.round(40.0F * sc);
                  int bx = Math.max(0, Math.min(sw - barW, MusicPlayer.this.hudX.getValueInt()));
                  int by = Math.max(0, Math.min(sh - barH, MusicPlayer.this.hudY.getValueInt()));
                  Render2DUtil.drawRect(e.drawContext.pose(), bx, by, barW, barH, new Color(0, 0, 0, 170));
                  Render2DUtil.drawRectWithOutline(e.drawContext.pose(), bx, by, barW, barH, new Color(0, 0, 0, 0), new Color(255, 255, 255, 70));
                  int art = Math.round(30.0F * sc);
                  int padX = Math.round(6.0F * sc);
                  int artY = by + (barH - art) / 2;
                  Identifier tex = MusicPlayer.SERVICE.getCurrentAlbumTex();
                  if (tex != null) {
                     e.drawContext.blit(tex, bx + padX, artY, 0, 0, art, art, art, art);
                  } else {
                     Render2DUtil.drawRect(e.drawContext.pose(), bx + padX, artY, art, art, new Color(60, 60, 60, 160));
                  }

                  int textX = bx + Math.round(46.0F * sc);
                  String drawName = cur.name();
                  String drawArtist = cur.artists();
                  if (drawName != null && drawName.length() > 13) {
                     drawName = drawName.substring(0, 12) + "...";
                  }

                  if (drawArtist != null && drawArtist.length() > 16) {
                     drawArtist = drawArtist.substring(0, 15) + "...";
                  }

                  TextUtil.drawString(e.drawContext, drawName, textX, by + Math.round(8.0F * sc), -1, false);
                  TextUtil.drawString(
                     e.drawContext, drawArtist, textX, by + Math.round(22.0F * sc), new Color(210, 210, 210).getRGB(), false
                  );
               }
            }
         }
      }
   }

   public enum Source {
      netease,
      kuwo,
      joox;
   }
}
