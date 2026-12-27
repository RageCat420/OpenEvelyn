package Evelyn.visual.manager;

import Evelyn.visual.Setsuna;
import Evelyn.visual.accessor.MinecraftSessionAccessor;
import Evelyn.visual.util.alt.Alt;
import Evelyn.visual.util.alt.MicrosoftAuthService;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;

public final class AltManager {
   public static final AltManager INSTANCE = new AltManager();
   private final Gson gson = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
   private final MicrosoftAuthService microsoftAuthService = new MicrosoftAuthService();
   private final List<Alt> alts = new ArrayList<>();
   private Alt lastAlt;
   private boolean loaded;

   private AltManager() {
   }

   public synchronized void load() {
      if (!this.loaded) {
         this.loaded = true;
         this.alts.clear();
         Path path = this.altFile();
         if (Files.exists(path)) {
            try {
               JsonElement json2 = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8));

               for (JsonElement json : json2.isJsonArray() ? json2.getAsJsonArray() : new JsonArray()) {
                  Alt.CODEC.parse(JsonOps.INSTANCE, json).result().filter(alt -> !alt.getUsername().isBlank()).ifPresent(this::addLoadedAlt);
               }
            } catch (Exception error2) {
               Setsuna.LOGGER.error("Failed to load alternate accounts from {}", path, error2);
            }
         }
      }
   }

   public synchronized List<Alt> getAlts() {
      this.load();
      return List.copyOf(this.alts);
   }

   public synchronized Optional<Alt> getLastAlt() {
      return Optional.ofNullable(this.lastAlt);
   }

   public synchronized boolean addOfflineAlt(String text2) {
      this.load();
      String text = normalizeName(text2);
      if (text.isBlank()) {
         return false;
      }

      if (this.alts.stream().anyMatch(existingAlt -> existingAlt.getUsername().equalsIgnoreCase(text))) {
         return false;
      }

      this.alts.add(new Alt(text));
      this.sortAlts();
      this.save();
      return true;
   }

   public synchronized void removeAlt(Alt alt) {
      this.load();
      if (alt != null) {
         this.alts.removeIf(existingAlt -> existingAlt.getUsername().equalsIgnoreCase(alt.getUsername()));
         if (this.lastAlt != null && this.lastAlt.getUsername().equalsIgnoreCase(alt.getUsername())) {
            this.lastAlt = null;
         }

         this.save();
      }
   }

   public void loginWithRefresh(Alt alt, MicrosoftAuthService.LoginCallback loginCallback) {
      this.loginWithRefresh(alt, loginCallback, true);
   }

   public void loginWithRefresh(Alt alt, MicrosoftAuthService.LoginCallback loginCallback2, final boolean loginNow) {
      final MicrosoftAuthService.LoginCallback loginCallback = loginCallback2 == null ? MicrosoftAuthService.LoginCallback.NOOP : loginCallback2;
      if (alt == null) {
         loginCallback.onFailed(new IOException("Account is missing"));
      } else if (!alt.canRefresh() || !alt.isExpired() && !alt.getAccessToken().isBlank()) {
         if (alt.isMicrosoft() && alt.isExpired()) {
            loginCallback.onFailed(new IOException("Minecraft token expired. Add a fresh token."));
         } else {
            if (loginNow) {
               this.login(alt);
            }

            loginCallback.onSucceed(alt);
         }
      } else {
         this.microsoftAuthService.refresh(alt, new MicrosoftAuthService.LoginCallback() {
            @Override
            public void setStatus(String text) {
               loginCallback.setStatus(text);
            }

            @Override
            public void onSucceed(Alt alt) {
               AltManager.this.saveMicrosoftAlt(alt);
               if (loginNow) {
                  AltManager.this.login(alt);
               }

               loginCallback.onSucceed(alt);
            }

            @Override
            public void onFailed(Exception error) {
               loginCallback.onFailed(error);
            }
         });
      }
   }

   public void startMicrosoftDeviceLogin(MicrosoftAuthService.LoginCallback loginCallback) {
      this.startMicrosoftDeviceLogin(loginCallback, true);
   }

   public void startMicrosoftDeviceLogin(MicrosoftAuthService.LoginCallback loginCallback2, final boolean loginNow) {
      final MicrosoftAuthService.LoginCallback loginCallback = loginCallback2 == null ? MicrosoftAuthService.LoginCallback.NOOP : loginCallback2;
      this.microsoftAuthService.loginDeviceCode(new MicrosoftAuthService.LoginCallback() {
         @Override
         public void setStatus(String text) {
            loginCallback.setStatus(text);
         }

         @Override
         public void onSucceed(Alt alt) {
            AltManager.this.saveMicrosoftAlt(alt);
            if (loginNow) {
               AltManager.this.login(alt);
            }

            loginCallback.onSucceed(alt);
         }

         @Override
         public void onFailed(Exception error) {
            loginCallback.onFailed(error);
         }
      });
   }

   public void loginWithMinecraftToken(String text, MicrosoftAuthService.LoginCallback loginCallback) {
      this.loginWithMinecraftToken(text, loginCallback, true);
   }

   public void loginWithMinecraftToken(String text, MicrosoftAuthService.LoginCallback loginCallback2, final boolean loginNow) {
      final MicrosoftAuthService.LoginCallback loginCallback = loginCallback2 == null ? MicrosoftAuthService.LoginCallback.NOOP : loginCallback2;
      this.microsoftAuthService.loginMinecraftToken(text, new MicrosoftAuthService.LoginCallback() {
         @Override
         public void setStatus(String text) {
            loginCallback.setStatus(text);
         }

         @Override
         public void onSucceed(Alt alt) {
            AltManager.this.saveMicrosoftAlt(alt);
            if (loginNow) {
               AltManager.this.login(alt);
            }

            loginCallback.onSucceed(alt);
         }

         @Override
         public void onFailed(Exception error) {
            loginCallback.onFailed(error);
         }
      });
   }

   public synchronized void login(Alt alt) {
      if (alt != null && !alt.getUsername().isBlank()) {
         Minecraft client = Minecraft.getInstance();
         Optional optional = alt.getXuid().isBlank() ? Optional.empty() : Optional.of(alt.getXuid());
         User user = new User(alt.getUsername(), alt.getProfileId(), alt.getAccessToken(), optional, Optional.empty());
         ((MinecraftSessionAccessor)client).setsuna$setUser(user);
         this.lastAlt = alt;
         this.save();
      }
   }

   public synchronized String getCurrentUsername() {
      return Minecraft.getInstance().getUser().getName();
   }

   private void addLoadedAlt(Alt alt) {
      if (this.alts.stream().noneMatch(existingAlt -> existingAlt.getUsername().equalsIgnoreCase(alt.getUsername()))) {
         this.alts.add(alt);
      }

      this.sortAlts();
   }

   private synchronized void saveMicrosoftAlt(Alt alt) {
      this.load();
      this.alts
         .removeIf(
            existingAlt -> existingAlt.getUsername().equalsIgnoreCase(alt.getUsername())
               || !existingAlt.getUserUUID().isBlank() && existingAlt.getUserUUID().equalsIgnoreCase(alt.getUserUUID())
         );
      this.alts.add(alt);
      this.sortAlts();
      this.lastAlt = alt;
      this.save();
   }

   private void sortAlts() {
      this.alts.sort(Comparator.comparing(Alt::getUsername, String.CASE_INSENSITIVE_ORDER));
   }

   private void save() {
      Path path = this.altFile();

      try {
         Files.createDirectories(path.getParent());
         JsonArray array = new JsonArray();

         for (Alt alt : this.alts) {
            Alt.CODEC.encodeStart(JsonOps.INSTANCE, alt).result().ifPresent(array::add);
         }

         Files.writeString(
            path, this.gson.toJson(array), StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE
         );
      } catch (IOException error2) {
         Setsuna.LOGGER.error("Failed to save alternate accounts to {}", path, error2);
      }
   }

   private Path altFile() {
      return Setsuna.mc().gameDirectory.toPath().resolve("Evelyncfg/visual").resolve("alts.json");
   }

   private static String normalizeName(String text) {
      String text2 = text == null ? "" : text.trim();
      if (text2.length() > 16) {
         text2 = text2.substring(0, 16);
      }

      return text2.replaceAll("[^A-Za-z0-9_]", "");
   }
}
