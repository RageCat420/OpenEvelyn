package Evelyn.visual.config;

import Evelyn.client.FlowerClient;
import Evelyn.visual.Setsuna;
import Evelyn.visual.command.CommandManager;
import Evelyn.visual.manager.FriendManager;
import Evelyn.visual.module.Module;
import Evelyn.visual.module.ModuleManager;
import Evelyn.visual.module.modules.ClickGui;
import Evelyn.visual.setting.Setting;
import Evelyn.visual.ui.hud.EpsilonHudModule;
import Evelyn.visual.ui.hud.HUD;
import Evelyn.visual.ui.hud.LegacyHudModule;
import Evelyn.visual.ui.hud.ModuleListHUD;
import Evelyn.visual.ui.hud.MusicLyricsHUD;
import Evelyn.visual.ui.hud.Notifications;
import Evelyn.visual.ui.hud.TargetHud;
import Evelyn.visual.ui.hud.WatermarkHUD;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.Map.Entry;
import java.util.stream.Stream;

public final class ConfigManager {
   public static final ConfigManager INSTANCE;
   public static final String DEFAULT_PROFILE = "default";
   private static final int SCHEMA_VERSION = 4;
   private static final int MAX_PROFILE_CODE_POINTS = 64;
   private static final String SCHEMA_VERSION_KEY = "schemaVersion";
   private static final String ACTIVE_PROFILE_KEY = "activeProfile";
   private static final String PROFILES_KEY = "profiles";
   private static final String MODULES_KEY = "modules";
   private static final String FRIENDS_KEY = "friends";
   private static final String COMMANDS_KEY = "commands";
   private static final String COMMAND_PREFIX_KEY = "prefix";
   private static final String COMMAND_HINT_COUNT_KEY = "hintCount";
   private static final String HUD_LAYOUT_VERSION_KEY = "hudLayoutVersion";
   private static final String LEGACY_HUD_LAYOUT_VERSION_KEY = "_hud_layout_version";
   private static final int HUD_LAYOUT_VERSION = 1;
   private static final String TEMP_FILE_PREFIX = ".config-";
   private static final String TEMP_FILE_SUFFIX = ".tmp";
   private static final long STALE_TEMP_FILE_AGE_MILLIS = 600000L;
   private static final int FILE_OPERATION_ATTEMPTS = 6;
   private static final long FILE_OPERATION_RETRY_MILLIS = 25L;
   private static final Set<Character> ILLEGAL_NAME_CHARS;
   private final Gson gson = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
   private JsonObject profiles = new JsonObject();
   private String activeProfile = "default";
   private boolean loaded;
   private boolean writesBlocked;

   private ConfigManager() {
   }

   public synchronized void load() {
      if (!this.loaded) {
         this.loadBundle();
      } else {
         this.applyProfile(this.activeProfile, false);
      }
   }

   public synchronized void save() {
      try {
         this.saveChecked();
      } catch (Exception error2) {
         Setsuna.LOGGER.error("Failed to save config to {}", this.profileFile(this.activeProfile), error2);
      }
   }

   public synchronized void saveChecked() throws IOException {
      this.ensureLoaded();
      this.ensureWritable();
      JsonObject json = this.profiles.deepCopy();

      try {
         this.refreshActiveProfile();
         this.writeProfile(this.activeProfile);
         this.writeState();
         if (FlowerClient.CONFIG != null) {
            FlowerClient.CONFIG.save();
         }
      } catch (IOException | RuntimeException error) {
         this.profiles = json;
         throw error;
      }
   }

   public synchronized List<String> listProfiles() {
      this.ensureLoaded();
      return this.profiles.keySet().stream().sorted(String.CASE_INSENSITIVE_ORDER).toList();
   }

   public synchronized String currentProfile() {
      this.ensureLoaded();
      return this.activeProfile;
   }

   public synchronized int refreshProfiles() {
      this.ensureLoaded();
      JsonObject oldProfiles = this.profiles;
      JsonObject snapshot = this.snapshotProfile();
      this.profiles = new JsonObject();
      this.loadProfileFiles();
      if (this.findProfileName(this.activeProfile) == null) {
         this.profiles.add(this.activeProfile, snapshot);
      }
      if (this.findProfileName("default") == null) {
         JsonElement bundledDefault = oldProfiles.get("default");
         this.profiles.add("default", (JsonElement)(bundledDefault != null && bundledDefault.isJsonObject() ? bundledDefault.deepCopy() : snapshot.deepCopy()));
      }
      return this.profiles.size();
   }

   public synchronized Path configDirectory() throws IOException {
      Path path = this.configDir();
      Files.createDirectories(path);
      return path;
   }

   public synchronized String saveProfile(String text4) throws IOException {
      this.ensureLoaded();
      this.ensureWritable();
      String text6 = sanitizeProfileName(text4);
      String text = this.findProfileName(text6);
      String text2 = text != null ? text : ("default".equalsIgnoreCase(text6) ? "default" : text6);
      JsonObject json = this.profiles.deepCopy();
      String text5 = this.activeProfile;
      String saved;

      try {
         this.profiles.add(text2, this.snapshotProfile());
         this.activeProfile = text2;
         this.writeProfile(text2);
         this.writeState();
         saved = text2;
      } catch (IOException | RuntimeException error) {
         this.profiles = json;
         this.activeProfile = text5;
         throw error;
      }

      return saved;
   }

   public synchronized boolean loadProfile(String text3) throws IOException {
      this.ensureLoaded();
      this.ensureWritable();
      String text = this.findProfileName(sanitizeProfileName(text3));
      if (text == null) {
         return false;
      }

      JsonElement json2 = this.profiles.get(text);
      if (json2 != null && json2.isJsonObject()) {
         JsonObject json = this.profiles.deepCopy();
         String text2 = this.activeProfile;
         JsonObject json3 = this.snapshotProfile();

         try {
            this.activeProfile = text;
            this.applyProfile(text);
            this.refreshActiveProfile();
            this.writeProfile(this.activeProfile);
            this.writeState();
            return true;
         } catch (IOException | RuntimeException error) {
            this.profiles = json;
            this.activeProfile = text2;
            this.restoreRuntime(json3);
            throw error;
         }
      } else {
         return false;
      }
   }

   public synchronized boolean deleteProfile(String text3) throws IOException {
      this.ensureLoaded();
      this.ensureWritable();
      String text2 = this.findProfileName(sanitizeProfileName(text3));
      if (text2 != null && !"default".equals(text2)) {
         JsonObject json2 = this.profiles.deepCopy();
         String text = this.activeProfile;
         JsonObject json = this.snapshotProfile();

         try {
            this.profiles.remove(text2);
            if (this.activeProfile.equalsIgnoreCase(text2)) {
               this.ensureDefaultProfile();
               this.activeProfile = "default";
               this.applyProfile(this.activeProfile);
               this.refreshActiveProfile();
               this.writeProfile(this.activeProfile);
            }

            this.writeState();
            this.deleteProfileFile(text2);
            return true;
         } catch (IOException | RuntimeException error) {
            this.profiles = json2;
            this.activeProfile = text;
            this.restoreRuntime(json);
            throw error;
         }
      } else {
         return false;
      }
   }

   private void loadBundle() {
      cleanupStaleTemporaryFiles(this.configDir());
      cleanupStaleTemporaryFiles(this.profilesDir());
      Path path = this.stateFile();
      boolean changed = false;
      this.profiles = new JsonObject();

      try {
         if (Files.isRegularFile(path)) {
            JsonObject state = readObject(path);
            if (state.has("profiles") && state.get("profiles").isJsonObject()) {
               this.importBundled(state);
               changed = true;
            } else {
               this.importState(state);
            }
         } else {
            this.activeProfile = "default";
            FriendManager.INSTANCE.clear();
            loadCommandSettings(null);
         }

         this.loadProfileFiles();
         this.ensureDefaultProfile();
         String active = this.findProfileName(this.activeProfile);
         if (active == null) {
            this.activeProfile = "default";
            changed = true;
         } else {
            this.activeProfile = active;
         }

         this.loaded = true;
         this.applyProfile(this.activeProfile, false);
         changed |= this.refreshActiveProfile();
         if (changed) {
            try {
               this.writeAllProfiles();
               this.writeState();
            } catch (IOException error) {
               Setsuna.LOGGER.error("Loaded config but could not persist it to {}", this.profilesDir(), error);
            }
         }
      } catch (Exception error) {
         this.profiles = new JsonObject();
         this.activeProfile = "default";
         this.loaded = true;
         this.writesBlocked = Files.isRegularFile(path);
         FriendManager.INSTANCE.clear();
         loadCommandSettings(null);
         this.ensureDefaultProfile();
         Setsuna.LOGGER.error("Failed to load config from {}", path, error);
      }
   }

   private void importState(JsonObject json) throws IOException {
      int readInt2 = readInt(json, "schemaVersion", 4);
      if (readInt2 > 4) {
         throw new IOException("Unsupported config schema " + readInt2 + " (maximum 4)");
      }

      this.activeProfile = safeSanitize(readString(json, "activeProfile", "default"));
      loadGlobalFriends(json.get("friends"));
      loadCommandSettings(json.get("commands"));
   }

   private void importBundled(JsonObject root) {
      JsonObject bundled = root.getAsJsonObject("profiles");

      for (Entry<String, JsonElement> entry : bundled.entrySet()) {
         if (entry.getKey().isBlank() || !entry.getValue().isJsonObject()) {
            continue;
         }

         String name;
         try {
            name = sanitizeProfileName(entry.getKey());
         } catch (RuntimeException error) {
            Setsuna.LOGGER.warn("Skipping bundled profile with invalid name {}", entry.getKey());
            continue;
         }

         if (this.findProfileName(name) != null) {
            name = this.uniqueProfileName(name + " legacy");
         }

         this.profiles.add(name, this.normalizeProfile(entry.getValue().getAsJsonObject()));
      }

      this.activeProfile = safeSanitize(readString(root, "activeProfile", "default"));
      loadGlobalFriends(root.get("friends"));
      loadCommandSettings(root.get("commands"));
   }

   private void loadProfileFiles() {
      Path directory = this.profilesDir();
      if (!Files.isDirectory(directory)) {
         return;
      }

      try (Stream<Path> stream = Files.list(directory)) {
         for (Path file : stream.filter(path -> Files.isRegularFile(path))
            .filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".json"))
            .sorted(Comparator.comparing(path -> path.getFileName().toString().toLowerCase(Locale.ROOT)))
            .toList()) {
            String fileName = file.getFileName().toString();
            String rawName = fileName.substring(0, fileName.length() - 5);
            String name;
            try {
               name = sanitizeProfileName(rawName);
            } catch (RuntimeException error) {
               Setsuna.LOGGER.warn("Skipping profile file with invalid name {}", file);
               continue;
            }

            if (this.findProfileName(name) == null) {
               try {
                  this.profiles.add(name, this.normalizeProfile(readObject(file)));
               } catch (IOException error) {
                  Setsuna.LOGGER.warn("Skipping invalid profile file {}", file, error);
               }
            }
         }
      } catch (IOException error) {
         Setsuna.LOGGER.warn("Failed to inspect profiles directory {}", directory, error);
      }
   }

   private void applyProfile(String text) {
      this.applyProfile(text, true);
   }

   private void applyProfile(String text, boolean restoreFlowerConfig) {
      // Offline delegates have no second configuration manager to restore their state.
      boolean restoreFlowerSettings = restoreFlowerConfig || FlowerClient.CONFIG == null;
      ModuleManager.INSTANCE.clearInputOwnership();
      JsonElement json3 = this.profiles.get(text);
      if (json3 != null && json3.isJsonObject()) {
         JsonObject json = this.normalizeProfile(json3.getAsJsonObject());
         this.profiles.add(text, json);
         JsonObject json4 = json.getAsJsonObject("modules");

         for (Module module2 : ModuleManager.INSTANCE.modules()) {
            module2.resetConfig(restoreFlowerSettings);
         }

         migrateLegacyHud(json4);
         migrateClickGuiMode(json4);
         migrateHealthDetection(json4);

         for (Module module3 : ModuleManager.INSTANCE.modules()) {
            JsonElement json2 = moduleConfig(json4, module3.id());
            if (json2 != null && json2.isJsonObject()) {
               try {
                  module3.fromJson(json2.getAsJsonObject(), restoreFlowerSettings);
               } catch (RuntimeException error) {
                  Setsuna.LOGGER.warn("Ignoring invalid config for module {} in profile {}", module3.id(), text, error);
               }
            }
         }

         reconcileHudController(json4);
         migrateHudLayout(json, json4);
      }
   }

   private JsonObject snapshotProfile() {
      JsonObject json2 = new JsonObject();
      JsonObject json = new JsonObject();
      JsonElement json5 = this.profiles.get(this.activeProfile);
      if (json5 != null && json5.isJsonObject()) {
         JsonObject json4 = this.normalizeProfile(json5.getAsJsonObject());
         json = json4.deepCopy();
         json2 = json4.getAsJsonObject("modules").deepCopy();
      }

      json2.remove("_hud_layout_version");
      json2.remove("client_hud");
      removeLegacyModuleKeys(json2);

      for (Module module : ModuleManager.INSTANCE.modules()) {
         JsonObject json3 = module.toJson();
         JsonElement json6 = json2.get(module.id());
         json2.add(module.id(), json6 != null && json6.isJsonObject() ? mergeObjects(json6.getAsJsonObject(), json3) : json3);
      }

      json.addProperty("hudLayoutVersion", 1);
      json.add("modules", json2);
      json.remove("friends");
      return json;
   }

   private boolean refreshActiveProfile() {
      JsonObject json2 = this.snapshotProfile();
      JsonElement json = this.profiles.get(this.activeProfile);
      boolean matches = json == null || !json2.equals(json);
      this.profiles.add(this.activeProfile, json2);
      return matches;
   }

   private void restoreRuntime(JsonObject json) {
      JsonObject json3 = this.profiles;
      JsonObject json2 = this.profiles.deepCopy();
      json2.add(this.activeProfile, json.deepCopy());
      this.profiles = json2;

      try {
         this.applyProfile(this.activeProfile);
      } finally {
         this.profiles = json3;
      }
   }

   private static JsonObject mergeObjects(JsonObject json4, JsonObject json) {
      JsonObject json5 = json4.deepCopy();

      for (Entry entry : json.entrySet()) {
         JsonElement json2 = json5.get((String)entry.getKey());
         JsonElement json3 = (JsonElement)entry.getValue();
         if (json2 != null && json2.isJsonObject() && json3.isJsonObject()) {
            json5.add((String)entry.getKey(), mergeObjects(json2.getAsJsonObject(), json3.getAsJsonObject()));
         } else {
            json5.add((String)entry.getKey(), json3.deepCopy());
         }
      }

      return json5;
   }

   private JsonObject normalizeProfile(JsonObject json3) {
      JsonElement json = json3.get("modules");
      if (json != null && json.isJsonObject()) {
         JsonObject json2 = json3.deepCopy();
         if (!json2.has("hudLayoutVersion")) {
            json2.addProperty("hudLayoutVersion", readInt(json.getAsJsonObject(), "_hud_layout_version", 0));
         }

         return json2;
      } else {
         return this.legacyProfile(json3);
      }
   }

   private static JsonElement moduleConfig(JsonObject json2, String text) {
      JsonElement json = json2.get(text);
      if (json != null && json.isJsonObject()) {
         return json;
      }

      String text2 = legacyModuleKey(text);
      return text2 == null ? json : json2.get(text2);
   }

   private static String legacyModuleKey(String text) {
      return switch (text) {
         case "cheststealer" -> "stealer";
         default -> null;
      };
   }

   private static void removeLegacyModuleKeys(JsonObject json) {
      json.remove("stealer");
   }

   private JsonObject legacyProfile(JsonObject json) {
      JsonObject json2 = new JsonObject();
      json2.addProperty("hudLayoutVersion", readInt(json, "_hud_layout_version", 0));
      json2.add("modules", json.deepCopy());
      return json2;
   }

   private void writeState() throws IOException {
      this.ensureWritable();
      JsonObject json2 = new JsonObject();
      json2.addProperty("schemaVersion", 4);
      json2.addProperty("activeProfile", this.activeProfile);
      JsonArray array = new JsonArray();
      FriendManager.INSTANCE.entries().stream().sorted(Comparator.comparing(FriendManager.Friend::name, String.CASE_INSENSITIVE_ORDER)).forEach(friend -> {
         JsonObject friendJson = new JsonObject();
         friendJson.addProperty("name", friend.name());
         if (friend.alias() != null && !friend.alias().isBlank()) {
            friendJson.addProperty("alias", friend.alias());
         }

         array.add(friendJson);
      });
      json2.add("friends", array);
      JsonObject json = new JsonObject();
      json.addProperty("prefix", CommandManager.INSTANCE.prefix());
      json.addProperty("hintCount", CommandManager.INSTANCE.hintCount());
      json2.add("commands", json);
      writeAtomically(this.stateFile(), this.gson.toJson(json2));
   }

   private void writeProfile(String text) throws IOException {
      this.ensureWritable();
      JsonElement json = this.profiles.get(text);
      if (json != null && json.isJsonObject()) {
         writeAtomically(this.profileFile(text), this.gson.toJson(json));
      }
   }

   private void writeAllProfiles() throws IOException {
      for (String name : this.profiles.keySet()) {
         this.writeProfile(name);
      }
   }

   private void deleteProfileFile(String text) {
      try {
         Files.deleteIfExists(this.profileFile(text));
      } catch (IOException error) {
         Setsuna.LOGGER.warn("Removed profile {} from memory but could not delete its file", text, error);
      }
   }

   private static JsonObject readObject(Path path) throws IOException {
      JsonElement json;
      try {
         json = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8));
      } catch (RuntimeException error) {
         throw new IOException("Invalid JSON in " + path, error);
      }

      if (!json.isJsonObject()) {
         throw new IOException("Config root must be a JSON object: " + path);
      } else {
         return json.getAsJsonObject();
      }
   }

   private static void writeAtomically(Path target, String text) throws IOException {
      Files.createDirectories(target.getParent());
      Path temp = Files.createTempFile(target.getParent(), ".config-", ".tmp");
      try {
         ByteBuffer buffer = StandardCharsets.UTF_8.encode(text);
         try (FileChannel channel = FileChannel.open(temp, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
            while (buffer.hasRemaining()) {
               channel.write(buffer);
            }
            channel.force(true);
         }
         moveReplacingWithRetry(temp, target);
      } finally {
         try {
            deleteWithRetry(temp);
         } catch (IOException error) {
            Setsuna.LOGGER.warn("Could not remove temporary config file {}", temp, error);
         }
      }
   }

   private static void moveReplacingWithRetry(Path path, Path path2) throws IOException {
      IOException error = null;

      for (int index = 0; index < 6; index++) {
         try {
            try {
               Files.move(path, path2, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException error3) {
               Files.move(path, path2, StandardCopyOption.REPLACE_EXISTING);
            }

            return;
         } catch (IOException error2) {
            error = error2;
            pauseBeforeRetry(index);
         }
      }

      throw error;
   }

   private static void deleteWithRetry(Path path) throws IOException {
      IOException error2 = null;

      for (int index = 0; index < 6; index++) {
         try {
            Files.deleteIfExists(path);
            return;
         } catch (IOException error) {
            error2 = error;
            pauseBeforeRetry(index);
         }
      }

      throw error2;
   }

   private static void pauseBeforeRetry(int attempt) throws IOException {
      if (attempt + 1 < 6) {
         try {
            Thread.sleep(25L);
         } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while retrying a config file operation", error);
         }
      }
   }

   private static void cleanupStaleTemporaryFiles(Path path2) {
      if (Files.isDirectory(path2)) {
         long now = System.currentTimeMillis() - 600000L;

         try (Stream<Path> stream = Files.list(path2)) {
            stream.filter(candidatePath -> Files.isRegularFile(candidatePath)).filter(tempPath -> {
               String fileName = tempPath.getFileName().toString();
               return fileName.startsWith(".config-") && fileName.endsWith(".tmp");
            }).forEach(path -> {
               try {
                  if (Files.getLastModifiedTime(path).toMillis() < now) {
                     Files.deleteIfExists(path);
                  }
               } catch (IOException error) {
                  Setsuna.LOGGER.debug("Could not remove stale temporary config file {}", path, error);
               }
            });
         } catch (IOException error2) {
            Setsuna.LOGGER.debug("Could not inspect temporary config files in {}", path2, error2);
         }
      }
   }

   private void ensureLoaded() {
      if (!this.loaded) {
         this.loadBundle();
      }
   }

   private void ensureWritable() throws IOException {
      if (this.writesBlocked) {
         throw new IOException("Refusing to overwrite an unreadable or newer config file");
      }
   }

   private void ensureDefaultProfile() {
      String text = this.findProfileName("default");
      if (text == null) {
         this.profiles.add("default", this.snapshotProfile());
      } else if (!"default".equals(text)) {
         JsonElement json = this.profiles.remove(text);
         this.profiles.add("default", json);
      }
   }

   private String findProfileName(String text2) {
      if (text2 == null) {
         return null;
      }

      for (String text : this.profiles.keySet()) {
         if (text.equalsIgnoreCase(text2) && this.profiles.get(text).isJsonObject()) {
            return text;
         }
      }

      return null;
   }

   private String uniqueProfileName(String text) {
      if (this.findProfileName(text) == null) {
         return text;
      }

      int suffix = 2;

      while (true) {
         String text2 = text + " " + suffix;
         if (this.findProfileName(text2) == null) {
            return text2;
         }

         suffix++;
      }
   }

   private Path configDir() {
      return Setsuna.mc().gameDirectory.toPath().resolve("Evelyncfg/visual");
   }

   private Path stateFile() {
      return this.configDir().resolve("config.json");
   }

   private Path profilesDir() {
      return this.configDir().resolve("profiles");
   }

   private Path profileFile(String text) {
      return this.profilesDir().resolve(text + ".json");
   }

   private static String safeSanitize(String text) {
      try {
         return sanitizeProfileName(text);
      } catch (RuntimeException error) {
         return "default";
      }
   }

   private static String sanitizeProfileName(String text) {
      if (text == null) {
         throw new IllegalArgumentException("Config name cannot be null");
      }

      String normalized = Normalizer.normalize(text, Form.NFKC).trim();
      if (normalized.toLowerCase(Locale.ROOT).endsWith(".json")) {
         normalized = normalized.substring(0, normalized.length() - 5).trim();
      }

      StringBuilder builder = new StringBuilder();
      int accepted = 0;
      int index = 0;
      while (index < normalized.length() && accepted < 64) {
         int codePoint = normalized.codePointAt(index);
         index += Character.charCount(codePoint);
         if (Character.isISOControl(codePoint) || codePoint <= 65535 && ILLEGAL_NAME_CHARS.contains((char)codePoint)) {
            continue;
         }
         builder.appendCodePoint(codePoint);
         accepted++;
      }

      int end = builder.length();
      while (end > 0 && (builder.charAt(end - 1) == '.' || builder.charAt(end - 1) == ' ')) {
         end--;
      }

      String name = builder.substring(0, end).trim();
      if (name.isEmpty()) {
         throw new IllegalArgumentException("Config name cannot be empty");
      }
      if (isReservedDeviceName(name)) {
         name = name + "_";
      }
      return name;
   }

   private static boolean isReservedDeviceName(String text2) {
      String text3 = text2.toUpperCase(Locale.ROOT);
      int dotIndex = text3.indexOf(46);
      String text = dotIndex >= 0 ? text3.substring(0, dotIndex) : text3;
      return !text.equals("CON") && !text.equals("PRN") && !text.equals("AUX") && !text.equals("NUL")
         ? (text.startsWith("COM") || text.startsWith("LPT")) && text.length() == 4 && text.charAt(3) >= '1' && text.charAt(3) <= '9'
         : true;
   }

   private static String readString(JsonObject json2, String text2, String text3) {
      JsonElement json = json2.get(text2);
      if (json != null && json.isJsonPrimitive() && json.getAsJsonPrimitive().isString()) {
         String text = json.getAsString();
         return text.isBlank() ? text3 : text;
      } else {
         return text3;
      }
   }

   private static int readInt(JsonObject json, String text, int defaultValue) {
      JsonElement json2 = json.get(text);
      if (json2 != null && json2.isJsonPrimitive() && json2.getAsJsonPrimitive().isNumber()) {
         try {
            return json2.getAsInt();
         } catch (RuntimeException error) {
            return defaultValue;
         }
      } else {
         return defaultValue;
      }
   }

   private static boolean loadGlobalFriends(JsonElement element) {
      FriendManager.INSTANCE.clear();
      if (element == null || !element.isJsonArray()) {
         return false;
      }

      for (JsonElement entry : element.getAsJsonArray()) {
         if (entry.isJsonPrimitive() && entry.getAsJsonPrimitive().isString()) {
            FriendManager.INSTANCE.add(entry.getAsString());
            continue;
         }
         if (!entry.isJsonObject()) {
            continue;
         }

         JsonObject object = entry.getAsJsonObject();
         String name = readString(object, "name", "");
         if (!FriendManager.INSTANCE.add(name)) {
            continue;
         }
         String alias = readString(object, "alias", "");
         if (!alias.isBlank()) {
            FriendManager.INSTANCE.setAlias(name, alias);
         }
      }
      return true;
   }

   private static void loadCommandSettings(JsonElement json) {
      CommandManager commandManager = CommandManager.INSTANCE;
      commandManager.setPrefix(";");
      commandManager.setHintCount(5);
      if (json != null && json.isJsonObject()) {
         JsonObject json2 = json.getAsJsonObject();
         String text = readString(json2, "prefix", ";");

         try {
            commandManager.setPrefix(text);
         } catch (IllegalArgumentException error) {
            Setsuna.LOGGER.warn("Ignoring invalid command prefix in config", error);
         }

         commandManager.setHintCount(readInt(json2, "hintCount", 5));
      }
   }

   private static void migrateLegacyHud(JsonObject json3) {
      JsonElement json4 = json3.get("client_hud");
      if (json4 != null && json4.isJsonObject()) {
         JsonObject json = json4.getAsJsonObject();
         JsonObject json2 = json.has("settings") && json.get("settings").isJsonObject() ? json.getAsJsonObject("settings") : new JsonObject();
         boolean hudEnabled = readBoolean(json, "enabled", true);
         if (!json3.has(WatermarkHUD.INSTANCE.id())) {
            applyLegacy(json2, "Watermark X", WatermarkHUD.INSTANCE.xPosition);
            applyLegacy(json2, "Watermark Y", WatermarkHUD.INSTANCE.yPosition);
            WatermarkHUD.INSTANCE.setEnabled(hudEnabled && legacyBoolean(json2, "Watermark", true));
         }

         if (!json3.has(ModuleListHUD.INSTANCE.id())) {
            applyLegacy(json2, "Array List X", ModuleListHUD.INSTANCE.xPosition);
            applyLegacy(json2, "Array List Y", ModuleListHUD.INSTANCE.yPosition);
            ModuleListHUD.INSTANCE.setEnabled(hudEnabled && legacyBoolean(json2, "Array List", true));
         }

         if (!json3.has(MusicLyricsHUD.INSTANCE.id())) {
            applyLegacy(json2, "Music X", MusicLyricsHUD.INSTANCE.xPosition);
            applyLegacy(json2, "Music Y", MusicLyricsHUD.INSTANCE.yPosition);
         }
      }
   }

   private static void migrateHealthDetection(JsonObject root) {
      JsonElement legacy = moduleConfig(root, ClickGui.INSTANCE.id());
      if (legacy == null || !legacy.isJsonObject()) {
         return;
      }
      JsonObject legacyModule = legacy.getAsJsonObject();
      if (!legacyModule.has("settings") || !legacyModule.get("settings").isJsonObject()) {
         return;
      }

      String key = TargetHud.INSTANCE.healthDetection.name();
      JsonElement legacySetting = legacyModule.getAsJsonObject("settings").remove(key);
      if (legacySetting == null) {
         return;
      }

      JsonElement current = moduleConfig(root, TargetHud.INSTANCE.id());
      JsonObject currentModule;
      if (current != null && current.isJsonObject()) {
         currentModule = current.getAsJsonObject();
      } else {
         currentModule = new JsonObject();
         root.add(TargetHud.INSTANCE.id(), currentModule);
      }

      JsonObject settings;
      if (currentModule.has("settings") && currentModule.get("settings").isJsonObject()) {
         settings = currentModule.getAsJsonObject("settings");
      } else {
         settings = new JsonObject();
         currentModule.add("settings", settings);
      }

      if (!settings.has(key)) {
         settings.add(key, legacySetting.deepCopy());
      }
   }

   private static void migrateClickGuiMode(JsonObject json4) {
      JsonElement json2 = moduleConfig(json4, ClickGui.INSTANCE.id());
      if (json2 != null && json2.isJsonObject()) {
         JsonObject json3 = json2.getAsJsonObject();
         if (json3.has("settings") && json3.get("settings").isJsonObject()) {
            JsonObject json5 = json3.getAsJsonObject("settings");
            JsonElement json = json5.get("Mode");
            if (json != null
               && json.isJsonPrimitive()
               && (
                  "Modern".equalsIgnoreCase(json.getAsString())
                     || "Panel".equalsIgnoreCase(json.getAsString())
                     || "Flux".equalsIgnoreCase(json.getAsString())
               )) {
               json5.addProperty("Mode", "Pop");
            }
         }
      }
   }

   private static void reconcileHudController(JsonObject json2) {
      JsonElement json = json2.get(HUD.INSTANCE.id());
      HUD.INSTANCE.reconcileAfterConfigLoad(json != null && json.isJsonObject());
   }

   private static void migrateHudLayout(JsonObject json2, JsonObject json) {
      int readInt2 = readInt(json2, "hudLayoutVersion", readInt(json, "_hud_layout_version", 0));
      if (readInt2 < 1) {
         for (Module module : ModuleManager.INSTANCE.modules()) {
            if (module instanceof EpsilonHudModule epsilonHudModule && !(epsilonHudModule instanceof LegacyHudModule)) {
               epsilonHudModule.resetPosition();
            }
         }

         Notifications.INSTANCE.position.reset();
         json2.addProperty("hudLayoutVersion", 1);
      }
   }

   private static void applyLegacy(JsonObject json2, String text, Setting<?> setting) {
      JsonElement json = json2.get(text);
      if (json != null) {
         try {
            setting.fromJson(json);
         } catch (RuntimeException error) {
         }
      }
   }

   private static boolean legacyBoolean(JsonObject json, String text, boolean fallback) {
      return readBoolean(json, text, fallback);
   }

   private static boolean readBoolean(JsonObject json, String text, boolean defaultValue) {
      JsonElement json2 = json.get(text);
      if (json2 != null && json2.isJsonPrimitive() && json2.getAsJsonPrimitive().isBoolean()) {
         try {
            return json2.getAsBoolean();
         } catch (RuntimeException error) {
            return defaultValue;
         }
      } else {
         return defaultValue;
      }
   }



   
   static {
      INSTANCE = new ConfigManager();
      ILLEGAL_NAME_CHARS = Set.of('<', '>', ':', '"', '/', '\\', '|', '?', '*');
   }
}
