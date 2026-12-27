package Evelyn.client.mod.music;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.Writer;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;

public class NeteaseLoginManager {
   private static final String BASE_URL = "https://music.163.com";
   private final String sessionCookie;
   private static final HttpClient httpClient = HttpClient.newBuilder().followRedirects(Redirect.NORMAL).build();
   private String currentUnikey;
   private NeteaseLoginManager.LoginState loginState = NeteaseLoginManager.LoginState.NONE;
   private Map<String, String> loginCookies = new HashMap<>();
   private static NeteaseLoginManager INSTANCE;
   private ScheduledExecutorService scheduler;
   private AtomicBoolean polling = new AtomicBoolean(false);
   private Consumer<Map<String, String>> onCookieChangeListener;

   private static Path cookieSavePath() {
      return Minecraft.getInstance().gameDirectory.toPath().resolve("alien").resolve("music").resolve("login.json");
   }

   public static synchronized NeteaseLoginManager getInstance() {
      if (INSTANCE == null) {
         INSTANCE = new NeteaseLoginManager();
      }

      return INSTANCE;
   }

   public void setOnCookieChangeListener(Consumer<Map<String, String>> listener) {
      this.onCookieChangeListener = listener;
   }

   public NeteaseLoginManager() {
      String randomCsrf = UUID.randomUUID().toString().replace("-", "");
      this.sessionCookie = "os=pc; appver=2.9.7; osver=Microsoft-Windows-10-Professional-build-19044-64bit; channel=netease; __csrf=" + randomCsrf;
      this.loadCookiesFromDisk();
   }

   private void loadCookiesFromDisk() {
      try {
         Path p = cookieSavePath();
         if (!Files.exists(p)) {
            return;
         }

         String json = Files.readString(p, StandardCharsets.UTF_8);
         JsonObject obj = JsonParser.parseString(json).getAsJsonObject();
         Map<String, String> loaded = new HashMap<>();

         for (Entry<String, JsonElement> entry : obj.entrySet()) {
            loaded.put(entry.getKey(), entry.getValue().getAsString());
         }

         if (!loaded.isEmpty()) {
            this.loginCookies.putAll(loaded);
            this.loginState = NeteaseLoginManager.LoginState.SUCCESS;
            System.out.println("[NeteaseLoginManager] Loaded saved cookies, auto logged in.");
            if (this.onCookieChangeListener != null) {
               this.onCookieChangeListener.accept(new HashMap<>(this.loginCookies));
            }
         }
      } catch (Throwable e) {
         System.err.println("[NeteaseLoginManager] Failed to load cookies: " + e.getMessage());
      }
   }

   private void saveCookiesToDisk() {
      try {
         Path p = cookieSavePath();
         Files.createDirectories(p.getParent());
         JsonObject obj = new JsonObject();

         for (Entry<String, String> entry : this.loginCookies.entrySet()) {
            obj.addProperty(entry.getKey(), entry.getValue());
         }

         Files.writeString(p, new GsonBuilder().setPrettyPrinting().create().toJson(obj), StandardCharsets.UTF_8);
         System.out.println("[NeteaseLoginManager] Cookies saved to disk.");
      } catch (Throwable e) {
         System.err.println("[NeteaseLoginManager] Failed to save cookies: " + e.getMessage());
      }
   }

   private void deleteCookiesFromDisk() {
      try {
         Path p = cookieSavePath();
         Files.deleteIfExists(p);
      } catch (Throwable error) {
      }
   }

   public void reset() {
      this.stopPolling();
      this.loginState = NeteaseLoginManager.LoginState.NONE;
      this.loginCookies.clear();
      this.currentUnikey = null;
      this.deleteCookiesFromDisk();
      if (this.onCookieChangeListener != null) {
         this.onCookieChangeListener.accept(null);
      }
   }

   public CompletableFuture<String> fetchUnikey() {
      return CompletableFuture.supplyAsync(
         () -> {
            try {
               String url = "https://music.163.com/api/login/qrcode/unikey";
               String body = "type=1";
               HttpRequest request = HttpRequest.newBuilder()
                  .uri(URI.create(url))
                  .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                  .header("Referer", "https://music.163.com/")
                  .header("Content-Type", "application/x-www-form-urlencoded")
                  .header("Cookie", this.sessionCookie)
                  .POST(BodyPublishers.ofString(body))
                  .build();
               HttpResponse<String> response = httpClient.send(request, BodyHandlers.ofString(StandardCharsets.UTF_8));
               if (response.statusCode() == 200) {
                  JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
                  if (json.has("unikey")) {
                     this.currentUnikey = json.get("unikey").getAsString();
                     return this.currentUnikey;
                  }

                  if (json.has("data")) {
                     JsonObject data = json.getAsJsonObject("data");
                     if (data.has("unikey")) {
                        this.currentUnikey = data.get("unikey").getAsString();
                        return this.currentUnikey;
                     }
                  }
               }

               this.loginState = NeteaseLoginManager.LoginState.FAILED;
               throw new IOException("Failed to get unikey: HTTP " + response.statusCode());
            } catch (Exception e) {
               this.loginState = NeteaseLoginManager.LoginState.FAILED;
               throw new RuntimeException("Error in fetchUnikey: " + e.getMessage(), e);
            }
         }
      );
   }

   public BufferedImage generateQrCode(String unikey) {
      try {
         String qrContent = "https://music.163.com/login?codekey=" + unikey;
         Writer writer = new QRCodeWriter();
         BitMatrix matrix = writer.encode(qrContent, BarcodeFormat.QR_CODE, 200, 200);
         BufferedImage image = new BufferedImage(200, 200, 1);

         for (int x = 0; x < 200; x++) {
            for (int y = 0; y < 200; y++) {
               image.setRGB(x, y, matrix.get(x, y) ? -16777216 : -1);
            }
         }

         return image;
      } catch (Exception e) {
         e.printStackTrace();
         return null;
      }
   }

   public void startPolling(String unikey, NeteaseLoginManager.LoginCallback callback) {
      if (!this.polling.get()) {
         if (this.scheduler == null || this.scheduler.isShutdown()) {
            this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
               Thread t = new Thread(r, "NeteaseLogin-Polling");
               t.setDaemon(true);
               return t;
            });
         }

         this.polling.set(true);
         this.scheduler
            .scheduleAtFixedRate(
               () -> {
                  if (this.polling.get()) {
                     try {
                        long timestamp = System.currentTimeMillis();
                        String url = "https://music.163.com/api/login/qrcode/client/login?t=" + timestamp;
                        String body = "key=" + unikey + "&type=1";
                        HttpRequest request = HttpRequest.newBuilder()
                           .uri(URI.create(url))
                           .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                           .header("Referer", "https://music.163.com/")
                           .header("Content-Type", "application/x-www-form-urlencoded")
                           .header("Cookie", this.sessionCookie)
                           .POST(BodyPublishers.ofString(body))
                           .build();
                        HttpResponse<String> response = httpClient.send(request, BodyHandlers.ofString(StandardCharsets.UTF_8));
                        if (response.statusCode() == 200) {
                           JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
                           int code = json.get("code").getAsInt();
                           switch (code) {
                              case 800:
                                 this.loginState = NeteaseLoginManager.LoginState.EXPIRED;
                                 this.polling.set(false);
                                 callback.onStateChange(this.loginState, "二维码已过期，请点击刷新");
                                 break;
                              case 801:
                                 this.loginState = NeteaseLoginManager.LoginState.WAITING_SCAN;
                                 callback.onStateChange(this.loginState, "请使用网易云音乐 APP 扫码");
                                 break;
                              case 802:
                                 this.loginState = NeteaseLoginManager.LoginState.SCANNED;
                                 callback.onStateChange(this.loginState, "已扫码，请在手机上确认登录");
                                 break;
                              case 803:
                                 this.loginState = NeteaseLoginManager.LoginState.SUCCESS;
                                 this.polling.set(false);

                                 for (String cookieStr : response.headers().allValues("Set-Cookie")) {
                                    String[] parts = cookieStr.split(";")[0].split("=", 2);
                                    if (parts.length == 2) {
                                       this.loginCookies.put(parts[0].trim(), parts[1].trim());
                                    }
                                 }

                                 if (json.has("cookie")) {
                                    String[] cookies = json.get("cookie").getAsString().split("; ");

                                    for (String cookie : cookies) {
                                       String[] parts = cookie.split("=", 2);
                                       if (parts.length == 2) {
                                          this.loginCookies.put(parts[0].trim(), parts[1].trim());
                                       }
                                    }
                                 }

                                 this.saveCookiesToDisk();
                                 if (this.onCookieChangeListener != null) {
                                    this.onCookieChangeListener.accept(new HashMap<>(this.loginCookies));
                                 }

                                 callback.onSuccess(this.loginCookies);
                                 callback.onStateChange(this.loginState, "登录成功");
                                 break;
                              case 8821:
                                 this.loginState = NeteaseLoginManager.LoginState.FAILED;
                                 this.polling.set(false);
                                 callback.onStateChange(this.loginState, "网易云风控拦截，请刷新重试");
                                 break;
                              default:
                                 System.out.println("[NeteaseLoginManager] Unknown code: " + code);
                           }
                        }
                     } catch (Exception e) {
                        callback.onStateChange(NeteaseLoginManager.LoginState.FAILED, "网络错误: " + e.getMessage());
                        this.polling.set(false);
                     }
                  }
               },
               0L,
               2L,
               TimeUnit.SECONDS
            );
      }
   }

   public void stopPolling() {
      this.polling.set(false);
      if (this.scheduler != null && !this.scheduler.isShutdown()) {
         this.scheduler.shutdown();

         try {
            if (!this.scheduler.awaitTermination(2L, TimeUnit.SECONDS)) {
               this.scheduler.shutdownNow();
            }
         } catch (InterruptedException e) {
            this.scheduler.shutdownNow();
         }

         this.scheduler = null;
      }
   }

   public NeteaseLoginManager.LoginState getLoginState() {
      return this.loginState;
   }

   public Map<String, String> getLoginCookies() {
      return new HashMap<>(this.loginCookies);
   }

   public boolean isLoggedIn() {
      return this.loginState == NeteaseLoginManager.LoginState.SUCCESS && !this.loginCookies.isEmpty();
   }

   public interface LoginCallback {
      void onStateChange(NeteaseLoginManager.LoginState loginState, String text);

      void onSuccess(Map<String, String> map);
   }

   public enum LoginState {
      NONE,
      WAITING_SCAN,
      SCANNED,
      SUCCESS,
      EXPIRED,
      FAILED;
   }
}
