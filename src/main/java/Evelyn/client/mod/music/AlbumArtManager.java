package Evelyn.client.mod.music;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

public final class AlbumArtManager {
   private static final int MAX_CACHE_SIZE = 100;
   private final Set<Long> inFlight = ConcurrentHashMap.newKeySet();
   private final Map<Long, AlbumArtManager.CachedTexture> cache = new LinkedHashMap<Long, AlbumArtManager.CachedTexture>(
      16, 0.75F, true
   ) {
      @Override
      protected boolean removeEldestEntry(Entry<Long, AlbumArtManager.CachedTexture> eldest) {
         if (this.size() > 100) {
            Minecraft.getInstance().execute(() -> eldest.getValue().destroy());
            return true;
         } else {
            return false;
         }
      }
   };
   private volatile String lastDebug = "";

   public String getLastDebug() {
      return this.lastDebug;
   }

   public Identifier getOrRequest(long songId, String picUrl) {
      if (songId <= 0L) {
         return null;
      }

      if (picUrl != null && !picUrl.isBlank()) {
         Minecraft mc = Minecraft.getInstance();
         Identifier id = Identifier.fromNamespaceAndPath("alien", "music/album_" + songId);
         synchronized (this.cache) {
            AlbumArtManager.CachedTexture cached = this.cache.get(songId);
            if (cached != null) {
               cached.lastAccessTime = System.currentTimeMillis();
               return cached.id;
            }
         }

         if (!this.inFlight.add(songId)) {
            return null;
         }

         CompletableFuture.runAsync(() -> {
            try {
               NativeImage img = downloadNativeImage(picUrl);
               if (img != null) {
                  mc.execute(() -> {
                     try {
                        DynamicTexture texture = new DynamicTexture(() -> "FlowerClient dynamic image", img);
                        mc.getTextureManager().register(id, texture);
                        synchronized (this.cache) {
                           this.cache.put(songId, new AlbumArtManager.CachedTexture(id, texture));
                        }

                        this.lastDebug = "albumArt ok id=" + songId;
                     } catch (Throwable tx) {
                        this.lastDebug = "albumArt register fail id=" + songId;
                     }
                  });
                  return;
               }

               this.lastDebug = "albumArt fail id=" + songId;
            } catch (Throwable t) {
               this.lastDebug = "albumArt ex id=" + songId + " " + t.getClass().getSimpleName();
               return;
            } finally {
               this.inFlight.remove(songId);
            }
         });
         return null;
      } else {
         return null;
      }
   }

   public void clearAll() {
      Minecraft mc = Minecraft.getInstance();
      mc.execute(() -> {
         synchronized (this.cache) {
            for (AlbumArtManager.CachedTexture ct : this.cache.values()) {
               ct.destroy();
            }

            this.cache.clear();
         }
      });
      this.inFlight.clear();
   }

   public void cleanupOld(long maxAgeMs) {
      long now = System.currentTimeMillis();
      Minecraft mc = Minecraft.getInstance();
      mc.execute(() -> {
         synchronized (this.cache) {
            Iterator<Entry<Long, AlbumArtManager.CachedTexture>> it = this.cache.entrySet().iterator();

            while (it.hasNext()) {
               Entry<Long, AlbumArtManager.CachedTexture> entry = it.next();
               if (now - entry.getValue().lastAccessTime > maxAgeMs) {
                  entry.getValue().destroy();
                  it.remove();
               }
            }
         }
      });
   }

   private static NativeImage downloadNativeImage(String picUrl) {
      NativeImage img = tryDownload(picUrl, true);
      return img != null ? img : tryDownload(picUrl, false);
   }

   private static NativeImage tryDownload(String picUrl, boolean useParam) {
      try {
         String url = picUrl;
         if (url.startsWith("http://")) {
            url = "https://" + url.substring("http://".length());
         }

         if (useParam && !url.contains("param=")) {
            url = url + (url.contains("?") ? "&" : "?") + "param=130y130";
         }

         HttpURLConnection conn = (HttpURLConnection)URI.create(url).toURL().openConnection();
         conn.setInstanceFollowRedirects(true);
         conn.setConnectTimeout(6000);
         conn.setReadTimeout(10000);
         conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 6.1; WOW64; Trident/7.0; rv:11.0) like Gecko");
         conn.setRequestProperty("Accept", "image/jpeg, image/png");
         int code = conn.getResponseCode();
         if (code == 200) {
            try (InputStream in = conn.getInputStream()) {
               return NativeImage.read(in);
            }
         }
      } catch (Throwable error) {
      }

      return null;
   }

   private static class CachedTexture {
      final Identifier id;
      final DynamicTexture texture;
      long lastAccessTime;

      CachedTexture(Identifier id, DynamicTexture texture) {
         this.id = id;
         this.texture = texture;
         this.lastAccessTime = System.currentTimeMillis();
      }

      void destroy() {
         try {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.getTextureManager() != null) {
               mc.getTextureManager().release(this.id);
            }

            if (this.texture != null) {
               this.texture.close();
            }
         } catch (Throwable error) {
         }
      }
   }
}
