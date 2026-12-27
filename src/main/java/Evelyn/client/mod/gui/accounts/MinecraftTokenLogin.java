package Evelyn.client.mod.gui.accounts;

import Evelyn.asm.accessors.ITokenSession;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.minecraft.MinecraftSessionService;
import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.authlib.minecraft.UserApiService.UserProperties;
import com.mojang.authlib.yggdrasil.ProfileResult;
import com.mojang.authlib.yggdrasil.YggdrasilAuthenticationService;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.social.PlayerSocialManager;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import net.minecraft.client.multiplayer.chat.report.ReportEnvironment;
import net.minecraft.client.multiplayer.chat.report.ReportingContext;
import net.minecraft.client.telemetry.ClientTelemetryManager;

public final class MinecraftTokenLogin {
   private static final URI PROFILE_URI = URI.create("https://api.minecraftservices.com/minecraft/profile");
   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(7L)).followRedirects(Redirect.NEVER).build();

   private MinecraftTokenLogin() {
   }

   public static MinecraftTokenLogin.Profile validate(String token) throws Exception {
      if (token != null && !token.isBlank() && token.length() <= 8192 && token.indexOf(13) < 0 && token.indexOf(10) < 0) {
         HttpRequest request = HttpRequest.newBuilder(PROFILE_URI)
            .timeout(Duration.ofSeconds(10L))
            .header("Authorization", "Bearer " + token)
            .header("Accept", "application/json")
            .GET()
            .build();
         HttpResponse<String> response = HTTP.send(request, BodyHandlers.ofString());
         if (response.statusCode() == 401 || response.statusCode() == 403) {
            throw new MinecraftTokenLogin.InvalidTokenException();
         }

         if (response.statusCode() != 200) {
            throw new IllegalStateException("Minecraft profile service unavailable");
         }

         if (response.body().length() > 32768) {
            throw new IllegalStateException("Unexpected profile response");
         }

         try {
            JsonObject object = JsonParser.parseString(response.body()).getAsJsonObject();
            String rawId = object.get("id").getAsString();
            String name = object.get("name").getAsString();
            if (rawId.matches("[0-9a-fA-F]{32}") && name.matches("[A-Za-z0-9_]{3,16}")) {
               String dashed = rawId.substring(0, 8)
                  + "-"
                  + rawId.substring(8, 12)
                  + "-"
                  + rawId.substring(12, 16)
                  + "-"
                  + rawId.substring(16, 20)
                  + "-"
                  + rawId.substring(20);
               return new MinecraftTokenLogin.Profile(name, UUID.fromString(dashed));
            } else {
               throw new MinecraftTokenLogin.InvalidTokenException();
            }
         } catch (RuntimeException exception) {
            throw new MinecraftTokenLogin.InvalidTokenException();
         }
      } else {
         throw new MinecraftTokenLogin.InvalidTokenException();
      }
   }

   public static CompletableFuture<Void> switchSession(Minecraft client, Screen expectedScreen, MinecraftTokenLogin.Profile profile, String token) {
      return atTitleScreen(client) && client.screen == expectedScreen ? CompletableFuture.<MinecraftTokenLogin.PreparedSession>supplyAsync(() -> {
         try {
            return prepare(client, profile, token);
         } catch (Exception exception) {
            throw new CompletionException(exception);
         }
      }).thenAcceptAsync(prepared -> {
         if (atTitleScreen(client) && client.screen == expectedScreen) {
            ITokenSession accessor = (ITokenSession)client;
            client.getTelemetryManager().close();
            accessor.flowerUser(prepared.session);
            accessor.flowerProfile(prepared.profileFuture);
            accessor.flowerApi(prepared.userApiService);
            accessor.flowerProperties(prepared.propertiesFuture);
            accessor.flowerSocial(prepared.socialManager);
            accessor.flowerTelemetry(prepared.telemetryManager);
            accessor.flowerKeys(prepared.profileKeys);
            accessor.flowerReports(prepared.reportContext);
            client.updateTitle();
         } else {
            throw new IllegalStateException("Account switch cancelled");
         }
      }, client::execute) : CompletableFuture.failedFuture(new IllegalStateException("Leave the world before switching accounts"));
   }

   private static boolean atTitleScreen(Minecraft client) {
      return client.player == null && client.level == null && client.getConnection() == null;
   }

   private static MinecraftTokenLogin.PreparedSession prepare(Minecraft client, MinecraftTokenLogin.Profile profile, String token) {
      User session = new User(profile.name, profile.uuid, token, Optional.empty(), Optional.empty());
      MinecraftSessionService sessionService = client.services().sessionService();

      ProfileResult profileResult;
      try {
         profileResult = sessionService.fetchProfile(profile.uuid, true);
      } catch (Exception ignored) {
         profileResult = null;
      }

      YggdrasilAuthenticationService authenticationService = new YggdrasilAuthenticationService(client.getProxy());
      UserApiService userApiService = authenticationService.createUserApiService(token);

      UserProperties properties;
      try {
         properties = userApiService.fetchProperties();
      } catch (Exception ignored) {
         properties = UserApiService.OFFLINE_PROPERTIES;
      }

      Path gameDirectory = client.gameDirectory.toPath();
      return new MinecraftTokenLogin.PreparedSession(
         session,
         CompletableFuture.completedFuture(profileResult),
         userApiService,
         CompletableFuture.completedFuture(properties),
         new PlayerSocialManager(client, userApiService),
         new ClientTelemetryManager(client, userApiService, session),
         ProfileKeyPairManager.create(userApiService, session, gameDirectory),
         ReportingContext.create(ReportEnvironment.local(), userApiService)
      );
   }

   public static final class InvalidTokenException extends Exception {
      public InvalidTokenException() {
         super("Minecraft token is invalid or expired");
      }
   }

   private record PreparedSession(
      User session,
      CompletableFuture<ProfileResult> profileFuture,
      UserApiService userApiService,
      CompletableFuture<UserProperties> propertiesFuture,
      PlayerSocialManager socialManager,
      ClientTelemetryManager telemetryManager,
      ProfileKeyPairManager profileKeys,
      ReportingContext reportContext
   ) {
   }

   public record Profile(String name, UUID uuid) {
   }
}
