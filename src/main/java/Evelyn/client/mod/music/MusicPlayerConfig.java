package Evelyn.client.mod.music;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;

public final class MusicPlayerConfig {
   private static final Gson GSON;
   public boolean desktopLyrics = true;
   public float volume01 = 0.8F;
   public String gdSource = "netease";
   public int gdBitrate = 320;
   public List<String> searchHistory = new ArrayList<>();
   public String lastQuery = "";
   public int lastScroll = 0;
   private static final String DEFAULT_SOURCE;

   public static Path path() {
      Path dir = Minecraft.getInstance().gameDirectory.toPath().resolve("alien").resolve("music");
      return dir.resolve("config.json");
   }

   public static MusicPlayerConfig load() {
      Path path2 = path();

      try {
         if (!Files.exists(path2)) {
            return new MusicPlayerConfig();
         }

         String text = Files.readString(path2, StandardCharsets.UTF_8);
         MusicPlayerConfig musicPlayerConfig = (MusicPlayerConfig)GSON.fromJson(text, MusicPlayerConfig.class);
         if (musicPlayerConfig == null) {
            return new MusicPlayerConfig();
         }

         if (musicPlayerConfig.searchHistory == null) {
            musicPlayerConfig.searchHistory = new ArrayList<>();
         }

         musicPlayerConfig.volume01 = clamp01(musicPlayerConfig.volume01);
         if (!isValidSource(musicPlayerConfig.gdSource)) {
            musicPlayerConfig.gdSource = DEFAULT_SOURCE;
         }

         if (!isValidBitrate(musicPlayerConfig.gdBitrate)) {
            musicPlayerConfig.gdBitrate = 320;
         }

         if (musicPlayerConfig.lastQuery == null) {
            musicPlayerConfig.lastQuery = "";
         }

         if (musicPlayerConfig.lastScroll < 0) {
            musicPlayerConfig.lastScroll = 0;
         }

         return musicPlayerConfig;
      } catch (Throwable error) {
         return new MusicPlayerConfig();
      }
   }

   public void save() {
      Path path2 = path();

      try {
         Files.createDirectories(path2.getParent());
         Files.writeString(path2, GSON.toJson(this), StandardCharsets.UTF_8);
      } catch (IOException error) {
      }
   }

   public void pushSearch(String q) {
      if (q != null) {
         String s = q.trim();
         if (!s.isEmpty()) {
            this.searchHistory.removeIf(x -> x != null && x.equalsIgnoreCase(s));
            this.searchHistory.add(0, s);
            if (this.searchHistory.size() > 30) {
               this.searchHistory = new ArrayList<>(this.searchHistory.subList(0, 30));
            }
         }
      }
   }

   private static float clamp01(float rawValue) {
      if (rawValue < 0.0F) {
         return 0.0F;
      } else {
         return rawValue > 1.0F ? 1.0F : rawValue;
      }
   }

   private static boolean isValidSource(String source) {
      if (source == null) {
         return false;
      }

      return switch (source.trim().toLowerCase()) {
         case "netease", "kuwo", "joox" -> true;
         default -> false;
      };
   }

   private static boolean isValidBitrate(int bitrate) {
      return bitrate == 128 || bitrate == 192 || bitrate == 320 || bitrate == 740 || bitrate == 999;
   }

   static {
      DEFAULT_SOURCE = "netease";
      GSON = new GsonBuilder().setPrettyPrinting().create();
   }
}
