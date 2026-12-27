package Evelyn.visual.util.alt;

import Evelyn.visual.Setsuna;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpRequest.Builder;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;

public final class MicrosoftAuthService {
   private static final String CLIENT_ID = "c52aed44-3b4d-4215-99c5-824033d2bc0f";
   private static final String DEVICE_CODE_URL = "https://login.microsoftonline.com/consumers/oauth2/v2.0/devicecode";
   private static final String TOKEN_URL = "https://login.microsoftonline.com/consumers/oauth2/v2.0/token";
   private static final String AUTH_SCOPE = "XboxLive.signin offline_access";
   private final Gson gson = new GsonBuilder().disableHtmlEscaping().create();
   private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(12L)).build();

   public CompletableFuture<Alt> loginDeviceCode(MicrosoftAuthService.LoginCallback loginCallback) {
      MicrosoftAuthService.LoginCallback loginCallback2 = loginCallback == null ? MicrosoftAuthService.LoginCallback.NOOP : loginCallback;
      return CompletableFuture.supplyAsync(() -> {
         try {
            loginCallback2.setStatus("Requesting Microsoft device code...");
            MicrosoftAuthService.DeviceCodeResponse deviceCodeResponse = this.requestDeviceCode();
            this.copyUserCode(deviceCodeResponse.userCode());
            loginCallback2.setStatus("Copied code " + deviceCodeResponse.userCode() + ". Open " + deviceCodeResponse.verificationUri());
            this.openVerificationUri(deviceCodeResponse.verificationUri());
            MicrosoftAuthService.OAuthToken oAuthToken = this.pollDeviceToken(deviceCodeResponse, loginCallback2);
            return this.completeLogin(oAuthToken, loginCallback2);
         } catch (Exception error) {
            loginCallback2.onFailed(error);
            throw new MicrosoftAuthService.AuthenticationException(error);
         }
      }, Util.ioPool());
   }

   public CompletableFuture<Alt> refresh(Alt alt, MicrosoftAuthService.LoginCallback loginCallback) {
      MicrosoftAuthService.LoginCallback loginCallback2 = loginCallback == null ? MicrosoftAuthService.LoginCallback.NOOP : loginCallback;
      return CompletableFuture.supplyAsync(() -> {
         try {
            if (alt != null && !alt.getRefreshToken().isBlank()) {
               loginCallback2.setStatus("Refreshing Microsoft token...");
               MicrosoftAuthService.OAuthToken oAuthToken = this.requestRefreshToken(alt.getRefreshToken());
               return this.completeLogin(oAuthToken, loginCallback2);
            } else {
               throw new IOException("Microsoft refresh token is empty");
            }
         } catch (Exception error) {
            loginCallback2.onFailed(error);
            throw new MicrosoftAuthService.AuthenticationException(error);
         }
      }, Util.ioPool());
   }

   public CompletableFuture<Alt> loginMinecraftToken(String text2, MicrosoftAuthService.LoginCallback loginCallback) {
      MicrosoftAuthService.LoginCallback loginCallback2 = loginCallback == null ? MicrosoftAuthService.LoginCallback.NOOP : loginCallback;
      return CompletableFuture.supplyAsync(() -> {
         try {
            String bearerToken = this.normalizeBearerToken(text2);
            if (bearerToken.isBlank()) {
               throw new IOException("Minecraft token is empty");
            }

            loginCallback2.setStatus("Checking Minecraft token...");
            MicrosoftAuthService.MinecraftProfile minecraftProfile = this.fetchMinecraftProfile(bearerToken);
            long issuedAt = this.parseJwtLong(bearerToken, "iat");
            if (issuedAt <= 0L) {
               issuedAt = System.currentTimeMillis() / 1000L;
            }

            String text = this.parseJwtString(bearerToken, "xuid");
            Alt alt = new Alt(minecraftProfile.name(), "", bearerToken, minecraftProfile.id(), issuedAt, text);
            loginCallback2.onSucceed(alt);
            return alt;
         } catch (Exception error) {
            loginCallback2.onFailed(error);
            throw new MicrosoftAuthService.AuthenticationException(error);
         }
      }, Util.ioPool());
   }

   private MicrosoftAuthService.DeviceCodeResponse requestDeviceCode() throws IOException, InterruptedException {
      LinkedHashMap map = new LinkedHashMap();
      map.put("client_id", "c52aed44-3b4d-4215-99c5-824033d2bc0f");
      map.put("scope", "XboxLive.signin offline_access");
      JsonObject json = this.postForm("https://login.microsoftonline.com/consumers/oauth2/v2.0/devicecode", map);
      this.requireNoError(json, "Microsoft device code");
      String text = json.has("verification_uri") ? json.get("verification_uri").getAsString() : this.getString(json, "verification_url");
      return new MicrosoftAuthService.DeviceCodeResponse(
         this.getString(json, "device_code"),
         this.getString(json, "user_code"),
         text,
         json.has("interval") ? json.get("interval").getAsInt() : 5,
         json.has("expires_in") ? json.get("expires_in").getAsInt() : 900
      );
   }

   private MicrosoftAuthService.OAuthToken pollDeviceToken(MicrosoftAuthService.DeviceCodeResponse deviceCodeResponse, MicrosoftAuthService.LoginCallback loginCallback) throws IOException, InterruptedException {
      long now = System.currentTimeMillis() + deviceCodeResponse.expiresIn() * 1000L;
      int pollInterval = Math.max(1, deviceCodeResponse.interval());

      while (System.currentTimeMillis() < now) {
         Thread.sleep(pollInterval * 1000L);
         LinkedHashMap map = new LinkedHashMap();
         map.put("grant_type", "urn:ietf:params:oauth:grant-type:device_code");
         map.put("client_id", "c52aed44-3b4d-4215-99c5-824033d2bc0f");
         map.put("device_code", deviceCodeResponse.deviceCode());
         JsonObject json = this.postForm("https://login.microsoftonline.com/consumers/oauth2/v2.0/token", map);
         if (json.has("access_token")) {
            return this.parseOAuthToken(json, "");
         }

         String text = json.has("error") ? json.get("error").getAsString() : "";
         if ("authorization_pending".equals(text)) {
            loginCallback.setStatus("Waiting for Microsoft login... Copied code: " + deviceCodeResponse.userCode());
         } else if ("slow_down".equals(text)) {
            pollInterval += 5;
         } else {
            this.requireNoError(json, "Microsoft device token");
         }
      }

      throw new IOException("Microsoft login timed out");
   }

   private MicrosoftAuthService.OAuthToken requestRefreshToken(String text) throws IOException, InterruptedException {
      LinkedHashMap map = new LinkedHashMap();
      map.put("client_id", "c52aed44-3b4d-4215-99c5-824033d2bc0f");
      map.put("refresh_token", text);
      map.put("grant_type", "refresh_token");
      map.put("scope", "XboxLive.signin offline_access");
      JsonObject json = this.postForm("https://login.microsoftonline.com/consumers/oauth2/v2.0/token", map);
      this.requireNoError(json, "Microsoft refresh");
      return this.parseOAuthToken(json, text);
   }

   private Alt completeLogin(MicrosoftAuthService.OAuthToken oAuthToken, MicrosoftAuthService.LoginCallback loginCallback) throws IOException, InterruptedException {
      loginCallback.setStatus("Signing in to Xbox Live...");
      MicrosoftAuthService.XboxToken xboxToken = this.authenticateXboxLive(oAuthToken.accessToken());
      loginCallback.setStatus("Authorizing XSTS...");
      MicrosoftAuthService.XboxToken xboxToken2 = this.authorizeXsts(xboxToken.token());
      loginCallback.setStatus("Getting Minecraft token...");
      MicrosoftAuthService.MinecraftToken minecraftToken = this.loginMinecraft(xboxToken2);
      loginCallback.setStatus("Getting Minecraft profile...");
      MicrosoftAuthService.MinecraftProfile minecraftProfile = this.fetchMinecraftProfile(minecraftToken.accessToken());
      Alt alt = new Alt(minecraftProfile.name(), oAuthToken.refreshToken(), minecraftToken.accessToken(), minecraftProfile.id(), System.currentTimeMillis() / 1000L, xboxToken2.uhs());
      loginCallback.onSucceed(alt);
      return alt;
   }

   private MicrosoftAuthService.XboxToken authenticateXboxLive(String text) throws IOException, InterruptedException {
      JsonObject json3 = new JsonObject();
      json3.addProperty("AuthMethod", "RPS");
      json3.addProperty("SiteName", "user.auth.xboxlive.com");
      json3.addProperty("RpsTicket", "d=" + text);
      JsonObject json = new JsonObject();
      json.add("Properties", json3);
      json.addProperty("RelyingParty", "http://auth.xboxlive.com");
      json.addProperty("TokenType", "JWT");
      JsonObject json2 = this.postJson("https://user.auth.xboxlive.com/user/authenticate", json, Map.of());
      this.requireNoError(json2, "Xbox Live");
      return this.parseXboxToken(json2);
   }

   private MicrosoftAuthService.XboxToken authorizeXsts(String text) throws IOException, InterruptedException {
      JsonObject json2 = new JsonObject();
      json2.addProperty("SandboxId", "RETAIL");
      JsonArray array = new JsonArray();
      array.add(text);
      json2.add("UserTokens", array);
      JsonObject json3 = new JsonObject();
      json3.add("Properties", json2);
      json3.addProperty("RelyingParty", "rp://api.minecraftservices.com/");
      json3.addProperty("TokenType", "JWT");
      JsonObject json = this.postJson("https://xsts.auth.xboxlive.com/xsts/authorize", json3, Map.of());
      if (json.has("XErr")) {
         throw new IOException(this.xstsError(json.get("XErr").getAsLong()));
      }

      this.requireNoError(json, "XSTS");
      return this.parseXboxToken(json);
   }

   private MicrosoftAuthService.MinecraftToken loginMinecraft(MicrosoftAuthService.XboxToken xboxToken) throws IOException, InterruptedException {
      JsonObject json2 = new JsonObject();
      json2.addProperty("identityToken", "XBL3.0 x=" + xboxToken.uhs() + ";" + xboxToken.token());
      JsonObject json = this.postJson("https://api.minecraftservices.com/authentication/login_with_xbox", json2, Map.of());
      this.requireNoError(json, "Minecraft Services");
      return new MicrosoftAuthService.MinecraftToken(this.getString(json, "access_token"));
   }

   private MicrosoftAuthService.MinecraftProfile fetchMinecraftProfile(String text) throws IOException, InterruptedException {
      JsonObject json = this.getJson("https://api.minecraftservices.com/minecraft/profile", Map.of("Authorization", "Bearer " + text));
      this.requireNoError(json, "Minecraft profile");
      if (json.has("id") && json.has("name")) {
         return new MicrosoftAuthService.MinecraftProfile(this.getString(json, "id"), this.getString(json, "name"));
      } else {
         throw new IOException("This Microsoft account does not own Minecraft Java Edition");
      }
   }

   private JsonObject postForm(String text, Map<String, String> map) throws IOException, InterruptedException {
      StringBuilder builder = new StringBuilder();

      for (Entry entry : map.entrySet()) {
         if (!builder.isEmpty()) {
            builder.append('&');
         }

         builder.append(URLEncoder.encode((String)entry.getKey(), StandardCharsets.UTF_8));
         builder.append('=');
         builder.append(URLEncoder.encode((String)entry.getValue(), StandardCharsets.UTF_8));
      }

      HttpRequest httpRequest = HttpRequest.newBuilder(URI.create(text))
         .timeout(Duration.ofSeconds(30L))
         .header("Content-Type", "application/x-www-form-urlencoded")
         .header("Accept", "application/json")
         .POST(BodyPublishers.ofString(builder.toString()))
         .build();
      return this.sendJson(httpRequest);
   }

   private JsonObject postJson(String text, JsonObject json2, Map<String, String> map) throws IOException, InterruptedException {
      Builder builder = HttpRequest.newBuilder(URI.create(text))
         .timeout(Duration.ofSeconds(30L))
         .header("Content-Type", "application/json")
         .header("Accept", "application/json")
         .POST(BodyPublishers.ofString(this.gson.toJson(json2)));
      map.forEach(builder::header);
      return this.sendJson(builder.build());
   }

   private JsonObject getJson(String text, Map<String, String> map) throws IOException, InterruptedException {
      Builder builder = HttpRequest.newBuilder(URI.create(text)).timeout(Duration.ofSeconds(30L)).header("Accept", "application/json").GET();
      map.forEach(builder::header);
      return this.sendJson(builder.build());
   }

   private JsonObject sendJson(HttpRequest httpRequest) throws IOException, InterruptedException {
      HttpResponse httpResponse = this.httpClient.send(httpRequest, BodyHandlers.ofString(StandardCharsets.UTF_8));
      String text = httpResponse.body() == null ? "" : (String)httpResponse.body();

      JsonObject json;
      try {
         json = text.isBlank() ? new JsonObject() : JsonParser.parseString(text).getAsJsonObject();
      } catch (RuntimeException error) {
         throw new IOException("Invalid JSON response (HTTP " + httpResponse.statusCode() + ")", error);
      }

      if (httpResponse.statusCode() >= 500) {
         throw new IOException("HTTP " + httpResponse.statusCode() + ": " + text);
      } else {
         return json;
      }
   }

   private String normalizeBearerToken(String text) {
      String text2 = text == null ? "" : text.trim();
      return text2.regionMatches(true, 0, "Bearer ", 0, 7) ? text2.substring(7).trim() : text2;
   }

   private String parseJwtString(String text2, String text) {
      JsonObject json = this.parseJwtPayload(text2);
      return json != null && json.has(text) ? json.get(text).getAsString() : "";
   }

   private long parseJwtLong(String text, String text2) {
      JsonObject json = this.parseJwtPayload(text);
      return json != null && json.has(text2) ? json.get(text2).getAsLong() : 0L;
   }

   private JsonObject parseJwtPayload(String text) {
      try {
         String[] array = text.split("\\.");
         if (array.length < 2) {
            return null;
         }

         String text2 = new String(Base64.getUrlDecoder().decode(array[1]), StandardCharsets.UTF_8);
         return JsonParser.parseString(text2).getAsJsonObject();
      } catch (Exception error) {
         return null;
      }
   }

   private MicrosoftAuthService.OAuthToken parseOAuthToken(JsonObject json, String text) throws IOException {
      String text2 = json.has("refresh_token") ? json.get("refresh_token").getAsString() : text;
      return new MicrosoftAuthService.OAuthToken(this.getString(json, "access_token"), text2);
   }

   private MicrosoftAuthService.XboxToken parseXboxToken(JsonObject json) throws IOException {
      try {
         String text = json.getAsJsonObject("DisplayClaims").getAsJsonArray("xui").get(0).getAsJsonObject().get("uhs").getAsString();
         return new MicrosoftAuthService.XboxToken(this.getString(json, "Token"), text);
      } catch (RuntimeException error) {
         throw new IOException("Invalid Xbox authentication response", error);
      }
   }

   private void requireNoError(JsonObject json, String text2) throws IOException {
      if (json.has("error")) {
         String text = json.get("error").getAsString();
         String text3 = json.has("error_description") ? json.get("error_description").getAsString() : text;
         throw new IOException(text2 + " failed: " + text3);
      }
   }

   private String getString(JsonObject json, String text) throws IOException {
      if (json.has(text) && !json.get(text).isJsonNull()) {
         return json.get(text).getAsString();
      } else {
         throw new IOException("Missing response field: " + text);
      }
   }

   private void openVerificationUri(String text) {
      try {
         Util.getPlatform().openUri(text);
      } catch (Exception error2) {
         try {
            if (Desktop.isDesktopSupported()) {
               Desktop.getDesktop().browse(URI.create(text));
            }
         } catch (Exception error) {
            Setsuna.LOGGER.warn("Unable to open Microsoft login page: {}", text, error2);
         }
      }
   }

   private void copyUserCode(String text) {
      Minecraft client = Minecraft.getInstance();
      if (client != null && text != null && !text.isBlank()) {
         client.execute(() -> client.keyboardHandler.setClipboard(text));
      }
   }

   private String xstsError(long errorCode) {
      if (errorCode == 2148916233L) {
         return "This account does not have an Xbox account";
      } else if (errorCode == 2148916235L) {
         return "Xbox Live is not available for this account region";
      } else if (errorCode == 2148916236L || errorCode == 2148916237L) {
         return "This account needs adult verification";
      } else {
         return errorCode == 2148916238L ? "This child account cannot continue without family approval" : "Unknown XSTS error: " + errorCode;
      }
   }

   private static final class AuthenticationException extends RuntimeException {
      private AuthenticationException(Exception error) {
         super(error);
      }
   }

   private record DeviceCodeResponse(String deviceCode, String userCode, String verificationUri, int interval, int expiresIn) {
   }

   public interface LoginCallback {
      MicrosoftAuthService.LoginCallback NOOP = new MicrosoftAuthService.LoginCallback() {
         @Override
         public void setStatus(String text) {
         }

         @Override
         public void onSucceed(Alt alt) {
         }

         @Override
         public void onFailed(Exception error) {
         }
      };

      void setStatus(String text);

      void onSucceed(Alt alt);

      void onFailed(Exception error);
   }

   private record MinecraftProfile(String id, String name) {
   }

   private record MinecraftToken(String accessToken) {
   }

   private record OAuthToken(String accessToken, String refreshToken) {
   }

   private record XboxToken(String token, String uhs) {
   }
}
