package Evelyn.client.mod.music;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.http.HttpClient;
import java.net.http.HttpClient.Redirect;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.resources.Identifier;

public final class MusicPlayerService {
   private final NeteaseApiClient api = new NeteaseApiClient();
   private final HttpClient http = HttpClient.newBuilder().followRedirects(Redirect.NORMAL).connectTimeout(Duration.ofSeconds(10L)).build();
   private final ExecutorService io = Executors.newSingleThreadExecutor(r -> {
      Thread t = new Thread(r, "AlienV4-MusicPlayer");
      t.setDaemon(true);
      return t;
   });
   private volatile Mp3JavaSoundPlayer currentPlayer;
   private volatile Future<?> currentTask;
   private volatile NeteaseSong currentSong;
   private volatile long songStartMs;
   private volatile long basePositionMs;
   private volatile boolean paused;
   private volatile float volume01 = 0.8F;
   private volatile List<LrcLine> lrcLines = List.of();
   private volatile MusicPlayerService.PlaybackState playbackState = MusicPlayerService.PlaybackState.IDLE;
   private volatile String lastError = "";
   private final AlbumArtManager albumArt = new AlbumArtManager();
   private volatile Identifier currentAlbumTex;
   private volatile MusicPlayerService.PlayMode playMode = MusicPlayerService.PlayMode.QUEUE;
   private final List<NeteaseSong> queue = new CopyOnWriteArrayList<>();
   private volatile int queueIndex = -1;
   private final AtomicLong sessionCounter = new AtomicLong(0L);
   private volatile boolean isPlayFromRunning = false;

   public MusicPlayerService() {
      NeteaseLoginManager.getInstance().setOnCookieChangeListener(cookies -> {
         if (cookies != null) {
            this.api.setAuthCookies(cookies);
         } else {
            this.api.clearAuthCookies();
         }
      });
      if (NeteaseLoginManager.getInstance().isLoggedIn()) {
         this.api.setAuthCookies(NeteaseLoginManager.getInstance().getLoginCookies());
      }
   }

   public NeteaseApiClient api() {
      return this.api;
   }

   public AlbumArtManager getAlbumArtManager() {
      return this.albumArt;
   }

   public synchronized void stop() {
      this.stop(true);
   }

   private synchronized void stop(boolean clearQueue) {
      this.sessionCounter.incrementAndGet();
      if (this.currentTask != null) {
         this.currentTask.cancel(true);
         this.currentTask = null;
      }

      if (this.currentPlayer != null) {
         this.currentPlayer.stop();
         this.currentPlayer.close();
         this.currentPlayer = null;
      }

      this.currentSong = null;
      this.lrcLines = List.of();
      this.songStartMs = 0L;
      this.basePositionMs = 0L;
      this.paused = false;
      this.playbackState = MusicPlayerService.PlaybackState.IDLE;
      this.lastError = "";
      this.currentAlbumTex = null;
      this.isPlayFromRunning = false;
      if (clearQueue) {
         this.queue.clear();
         this.queueIndex = -1;
      }
   }

   public synchronized void play(NeteaseSong song, boolean fadeIn) {
      Objects.requireNonNull(song, "song");
      this.stop(true);
      this.queue.clear();
      this.queueIndex = -1;
      this.playFromInternal(song, 0L);
   }

   public synchronized void pause() {
      if (this.currentSong != null && !this.paused) {
         this.paused = true;
         this.sessionCounter.incrementAndGet();
         if (this.currentPlayer != null) {
            this.basePositionMs = this.currentPlayer.getPlayedMs();
            this.currentPlayer.stop();
         } else {
            this.basePositionMs = this.getSongPositionMs();
         }

         this.playbackState = MusicPlayerService.PlaybackState.IDLE;
      }
   }

   public synchronized void resume() {
      if (this.currentSong != null && this.paused) {
         this.paused = false;
         this.playFromInternal(this.currentSong, this.basePositionMs);
      }
   }

   public synchronized void seekTo(long positionMs) {
      if (this.currentSong != null) {
         this.basePositionMs = Math.max(0L, positionMs);
         this.paused = false;
         this.playFromInternal(this.currentSong, this.basePositionMs);
      }
   }

   private void playFromInternal(NeteaseSong song, long positionMs) {
      if (this.currentTask != null) {
         this.currentTask.cancel(true);
         this.currentTask = null;
      }

      if (this.currentPlayer != null) {
         this.currentPlayer.stop();
         this.currentPlayer.close();
         this.currentPlayer = null;
      }

      this.currentSong = song;
      this.basePositionMs = Math.max(0L, positionMs);
      this.songStartMs = System.currentTimeMillis();
      this.playbackState = MusicPlayerService.PlaybackState.LOADING;
      this.lastError = "";
      this.currentAlbumTex = this.albumArt.getOrRequest(song.id(), this.api.resolvePicUrl(song));
      long sessionId = this.sessionCounter.incrementAndGet();
      NeteaseSong songToPlay = song;
      long startPosition = this.basePositionMs;
      this.currentTask = this.io.submit(() -> {
         Mp3JavaSoundPlayer player = null;

         try {
            if (this.sessionCounter.get() != sessionId) {
               return;
            }

            URI audioUri;
            try {
               audioUri = this.api.streamUrl(songToPlay);
            } catch (Throwable t) {
               this.playbackState = MusicPlayerService.PlaybackState.ERROR;
               this.lastError = "获取音频地址失败: " + t.getMessage();
               this.scheduleNextOnError();
               return;
            }

            try (InputStream in = openStreamFollowRedirects(audioUri)) {
               if (this.sessionCounter.get() != sessionId) {
                  return;
               }

               try {
                  String lrc = this.api.lyric(songToPlay);
                  if (this.sessionCounter.get() == sessionId) {
                     this.lrcLines = LrcParser.parse(lrc);
                  }
               } catch (Throwable ignored) {
                  if (this.sessionCounter.get() == sessionId) {
                     this.lrcLines = List.of();
                  }
               }

               BufferedInputStream bin = new BufferedInputStream(in);
               if (looksLikeMp3(bin)) {
                  if (this.sessionCounter.get() != sessionId) {
                     return;
                  }

                  this.playbackState = MusicPlayerService.PlaybackState.PLAYING;
                  player = new Mp3JavaSoundPlayer(bin, startPosition);
                  synchronized (this) {
                     if (this.sessionCounter.get() != sessionId) {
                        player.close();
                        return;
                     }

                     this.currentPlayer = player;
                  }

                  player.setVolume01(this.volume01);
                  player.play();
                  if (this.sessionCounter.get() != sessionId) {
                     return;
                  }

                  synchronized (this) {
                     this.basePositionMs = player.getPlayedMs();
                     this.playbackState = MusicPlayerService.PlaybackState.IDLE;
                  }

                  this.scheduleNextSong();
                  return;
               }

               if (this.sessionCounter.get() == sessionId) {
                  this.playbackState = MusicPlayerService.PlaybackState.ERROR;
                  this.lastError = "Stream is not MP3 (possibly VIP/blocked).";
                  this.scheduleNextOnError();
               }

               return;
            }
         } catch (Throwable error) {
            Throwable t = error;
            if (this.sessionCounter.get() != sessionId) {
               return;
            }

            synchronized (this) {
               this.playbackState = MusicPlayerService.PlaybackState.ERROR;
               this.lastError = t.getClass().getSimpleName() + (t.getMessage() == null ? "" : ": " + t.getMessage());
            }

            if (!this.isVipOrBlockedError(error) && !this.lastError.contains("403") && !this.lastError.contains("404")) {
               this.scheduleNextSong();
            } else {
               System.out.println("[MusicPlayer] VIP/Error song skipped: " + songToPlay.name() + " - " + this.lastError);
               this.scheduleNextOnError();
            }
         } finally {
            synchronized (this) {
               if (this.currentPlayer == player && player != null) {
                  player.stop();
                  player.close();
                  this.currentPlayer = null;
               }

               this.currentTask = null;
            }
         }
      });
   }

   private void scheduleNextSong() {
      this.io.submit(() -> {
         synchronized (this) {
            this.playNextInQueueIfAny();
         }
      });
   }

   private void scheduleNextOnError() {
      this.io.submit(() -> {
         synchronized (this) {
            this.playNextInQueueAfterError();
         }
      });
   }

   private synchronized void playNextInQueueAfterError() {
      if (!this.queue.isEmpty()) {
         boolean wasLoopOne = this.playMode == MusicPlayerService.PlayMode.LOOP_ONE;
         int next = this.queueIndex + 1;
         if (next >= 0 && next < this.queue.size()) {
            this.queueIndex = next;
            NeteaseSong nextSong = this.queue.get(this.queueIndex);
            this.basePositionMs = 0L;
            this.paused = false;
            System.out.println("[MusicPlayer] Skipping to next: " + nextSong.name());
            this.playFromInternal(nextSong, 0L);
         } else if (this.queue.size() > 0) {
            this.queueIndex = 0;
            NeteaseSong nextSong = this.queue.get(this.queueIndex);
            this.basePositionMs = 0L;
            this.paused = false;
            this.playFromInternal(nextSong, 0L);
         }
      }
   }

   private boolean isVipOrBlockedError(Throwable t) {
      String msg = t.getMessage();
      return msg == null
         ? false
         : msg.contains("403")
            || msg.contains("404")
            || msg.contains("付费")
            || msg.contains("VIP")
            || msg.contains("版权")
            || msg.contains("blocked")
            || msg.contains("denied")
            || msg.contains("unavailable");
   }

   public synchronized void setQueue(List<NeteaseSong> songs, int startIndex) {
      this.stop(false);
      this.queue.clear();
      if (songs != null) {
         this.queue.addAll(songs);
      }

      this.queueIndex = Math.max(0, Math.min(startIndex, this.queue.size() - 1));
      if (this.queueIndex >= 0 && this.queueIndex < this.queue.size()) {
         NeteaseSong first = this.queue.get(this.queueIndex);
         this.paused = false;
         this.playFromInternal(first, 0L);
      }
   }

   private synchronized void playNextInQueueIfAny() {
      if (this.playMode == MusicPlayerService.PlayMode.LOOP_ONE && this.currentSong != null) {
         if (this.lastError == null || !this.lastError.contains("403") && !this.lastError.contains("404")) {
            this.paused = false;
            this.basePositionMs = 0L;
            this.playFromInternal(this.currentSong, 0L);
         } else {
            this.playNextInQueueAfterError();
         }
      } else if (!this.queue.isEmpty()) {
         int next = this.queueIndex + 1;
         if (next >= 0 && next < this.queue.size()) {
            this.queueIndex = next;
            NeteaseSong nextSong = this.queue.get(this.queueIndex);
            this.basePositionMs = 0L;
            this.paused = false;
            this.playFromInternal(nextSong, 0L);
         }
      }
   }

   public synchronized void setVolume01(float v) {
      this.volume01 = Math.max(0.0F, Math.min(1.0F, v));
      if (this.currentPlayer != null) {
         this.currentPlayer.setVolume01(this.volume01);
      }
   }

   public float getVolume01() {
      return this.volume01;
   }

   public MusicPlayerService.PlaybackState getPlaybackState() {
      return this.playbackState;
   }

   public String getLastError() {
      return this.lastError;
   }

   public boolean isPaused() {
      return this.paused;
   }

   public Identifier getCurrentAlbumTex() {
      NeteaseSong s = this.currentSong;
      if (s != null) {
         Identifier id = this.albumArt.getOrRequest(s.id(), this.api.resolvePicUrl(s));
         if (id != null) {
            this.currentAlbumTex = id;
         }
      }

      return this.currentAlbumTex;
   }

   public Identifier getAlbumTexFor(NeteaseSong song) {
      if (song == null) {
         return null;
      }

      String picUrl = song == this.currentSong ? this.api.resolvePicUrl(song) : song.picUrl();
      Identifier id = this.albumArt.getOrRequest(song.id(), picUrl);
      if (song == this.currentSong && id != null) {
         this.currentAlbumTex = id;
      }

      return id;
   }

   public String getAlbumArtDebug() {
      return this.albumArt.getLastDebug();
   }

   public void setPlayMode(MusicPlayerService.PlayMode mode) {
      if (mode != null) {
         this.playMode = mode;
      }
   }

   public MusicPlayerService.PlayMode getPlayMode() {
      return this.playMode;
   }

   public synchronized boolean next() {
      if (this.queue.isEmpty()) {
         return false;
      } else {
         int next = this.queueIndex + 1;
         if (next >= 0 && next < this.queue.size()) {
            this.queueIndex = next;
            this.paused = false;
            this.basePositionMs = 0L;
            this.playFromInternal(this.queue.get(this.queueIndex), 0L);
            return true;
         } else {
            return false;
         }
      }
   }

   public synchronized boolean prev() {
      if (this.queue.isEmpty()) {
         return false;
      } else {
         int prev = this.queueIndex - 1;
         if (prev >= 0 && prev < this.queue.size()) {
            this.queueIndex = prev;
            this.paused = false;
            this.basePositionMs = 0L;
            this.playFromInternal(this.queue.get(this.queueIndex), 0L);
            return true;
         } else {
            return false;
         }
      }
   }

   public NeteaseSong getCurrentSong() {
      return this.currentSong;
   }

   public long getSongPositionMs() {
      if (this.paused) {
         return Math.max(0L, this.basePositionMs);
      } else {
         return this.currentPlayer != null ? Math.max(0L, this.currentPlayer.getPlayedMs()) : Math.max(0L, this.basePositionMs);
      }
   }

   public List<LrcLine> getLrcLines() {
      return this.lrcLines;
   }

   public String getLyricAt(long timeMs) {
      List<LrcLine> lines = this.lrcLines;
      int idx = LrcParser.findLineIndex(lines, timeMs);
      return idx >= 0 && idx < lines.size() ? lines.get(idx).text() : "";
   }

   public String getNextLyricAt(long timeMs) {
      List<LrcLine> lines = this.lrcLines;
      int idx = LrcParser.findLineIndex(lines, timeMs);
      int next = idx + 1;
      return next >= 0 && next < lines.size() ? lines.get(next).text() : "";
   }

   public void cleanup() {
      this.stop(true);
      this.albumArt.clearAll();
   }

   private static InputStream openStreamFollowRedirects(URI uri) throws IOException {
      URL url = uri.toURL();
      int i = 0;

      while (i < 5) {
         HttpURLConnection conn = (HttpURLConnection)url.openConnection();
         conn.setInstanceFollowRedirects(false);
         conn.setConnectTimeout(10000);
         conn.setReadTimeout(20000);
         conn.setRequestProperty("User-Agent", "Mozilla/5.0");
         conn.setRequestProperty("Referer", "https://music.163.com/");
         int code = conn.getResponseCode();
         if (code >= 300 && code < 400) {
            String loc = conn.getHeaderField("Location");
            if (loc != null && !loc.isBlank()) {
               try {
                  url = url.toURI().resolve(loc).toURL();
               } catch (Exception e) {
                  url = URI.create(loc).toURL();
               }

               i++;
               continue;
            }

            throw new IOException("redirect without Location");
         }

         if (code != 200) {
            throw new IOException("http " + code);
         }

         return conn.getInputStream();
      }

      throw new IOException("too many redirects");
   }

   private static boolean looksLikeMp3(BufferedInputStream in) throws IOException {
      in.mark(64);
      byte[] b = new byte[16];
      int n = in.read(b);
      in.reset();
      if (n < 4) {
         return false;
      }

      if (b[0] == 73 && b[1] == 68 && b[2] == 51) {
         return true;
      }

      int b0 = b[0] & 255;
      int b1 = b[1] & 255;
      return b0 == 255 && (b1 & 224) == 224;
   }

   public enum PlayMode {
      QUEUE,
      LOOP_ONE;
   }

   public enum PlaybackState {
      IDLE,
      LOADING,
      PLAYING,
      ERROR;
   }
}
