package Evelyn.client.chat;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.atomic.AtomicLong;

public final class OnlineProtocol {
   private static final Set<String> LOOPBACK_HOSTS = Set.of("127.0.0.1", "[::1]", "::1");
   private static final Set<String> CLOUD_TYPES = Set.of("binds", "module", "all");
   private static final int MAX_MESSAGES = 200;
   private static final int MAX_USERS = 2000;
   private static final int MAX_ENTRIES = 10000;
   private static final int MAX_CLOUD_CONTENT_BYTES = 2097152;

   private OnlineProtocol() {
   }

   public static String text(JsonObject json, String key) {
      JsonElement element = json.get(key);
      return element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isString() ? element.getAsString() : "";
   }

   public static boolean flag(JsonObject json, String key, boolean fallback) {
      JsonElement element = json.get(key);
      if (element != null && element.isJsonPrimitive()) {
         JsonPrimitive primitive = element.getAsJsonPrimitive();
         if (primitive.isBoolean()) {
            return primitive.getAsBoolean();
         }
         return primitive.isNumber() ? primitive.getAsDouble() == 1.0 : fallback;
      }
      return fallback;
   }

   private static long number(JsonObject json, String key) {
      try {
         return Math.max(0L, json.get(key).getAsLong());
      } catch (RuntimeException error) {
         return 0L;
      }
   }

   private static int coordinate(JsonObject json, String key) {
      try {
         long coordinateValue = json.get(key).getAsLong();
         return coordinateValue >= -2147483648L && coordinateValue <= 2147483647L ? (int)coordinateValue : 0;
      } catch (RuntimeException error) {
         return 0;
      }
   }

   public static String clean(String text) {
      return text == null ? "" : text.replaceAll("§.", "").replaceAll("[\\p{Cntrl}]", " ").strip();
   }

   public static String key(String text) {
      return text.toLowerCase(Locale.ROOT);
   }

   public static String client(String text) {
      String cleaned = text == null ? "" : text.replaceAll("[^A-Za-z0-9._-]", "");
      return cleaned.isBlank() ? "evelyn" : cleaned.substring(0, Math.min(32, cleaned.length()));
   }

   public static OnlineProtocol.ChatPage chat(JsonObject json) {
      List<OnlineProtocol.Message> messages = new ArrayList<>();
      if (json.has("messages") && json.get("messages").isJsonArray()) {
         for (JsonElement element : json.getAsJsonArray("messages")) {
            if (!element.isJsonObject() || messages.size() >= MAX_MESSAGES) {
               continue;
            }

            JsonObject object = element.getAsJsonObject();
            String id = text(object, "id");
            String name = text(object, "name");
            String message = text(object, "message");
            if (!id.isBlank() && id.length() <= 128 && !name.isBlank() && name.length() <= 256 && message.length() <= 16000) {
               messages.add(new OnlineProtocol.Message(id, name, message, number(object, "timestamp"), flag(object, "admin", false)));
            }
         }
      }

      List<OnlineProtocol.User> users = new ArrayList<>();
      if (json.has("online_users") && json.get("online_users").isJsonArray()) {
         for (JsonElement element : json.getAsJsonArray("online_users")) {
            if (!element.isJsonObject() || users.size() >= MAX_USERS) {
               continue;
            }

            JsonObject object = element.getAsJsonObject();
            String username = clean(text(object, "username"));
            if (username.isBlank() || username.length() > 64) {
               continue;
            }

            users.add(
               new OnlineProtocol.User(
                  username,
                  clean(text(object, "ircname")),
                  flag(object, "admin", false),
                  flag(object, "irc_friend", true),
                  flag(object, "hide_admin", false),
                  client(text(object, "client")),
                  coordinate(object, "x"),
                  coordinate(object, "y"),
                  coordinate(object, "z"),
                  clean(text(object, "dim"))
               )
            );
         }
      }

      return new OnlineProtocol.ChatPage(
         List.copyOf(messages), List.copyOf(users), flag(json, "is_admin", false), clean(text(json, "assigned_ircname"))
      );
   }

   public static OnlineProtocol.Registered registered(JsonObject json) {
      Set<String> names = new HashSet<>();
      Map<String, String> owners = new HashMap<>();
      if (json.has("users") && json.get("users").isJsonArray()) {
         for (JsonElement element : json.getAsJsonArray("users")) {
            if (names.size() >= MAX_ENTRIES) {
               break;
            }
            if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
               String name = clean(element.getAsString());
               if (!name.isBlank() && name.length() <= 64) {
                  names.add(key(name));
               }
            }
         }
      }

      if (json.has("mc_map") && json.get("mc_map").isJsonObject()) {
         for (Entry<String, JsonElement> entry : json.getAsJsonObject("mc_map").entrySet()) {
            if (owners.size() >= MAX_ENTRIES) {
               break;
            }
            if (entry.getValue().isJsonPrimitive() && entry.getValue().getAsJsonPrimitive().isString()) {
               String name = clean(entry.getKey());
               String owner = clean(entry.getValue().getAsString());
               if (!name.isBlank() && name.length() <= 64 && !owner.isBlank() && owner.length() <= 64) {
                  owners.put(key(name), owner);
               }
            }
         }
      }

      return new OnlineProtocol.Registered(Set.copyOf(names), Map.copyOf(owners));
   }

   public static List<OnlineProtocol.CloudEntry> clouds(JsonObject json) {
      if (!json.has("configs") || !json.get("configs").isJsonArray()) {
         throw new IllegalArgumentException("云列表格式无效");
      }

      List<OnlineProtocol.CloudEntry> entries = new ArrayList<>();
      for (JsonElement element : json.getAsJsonArray("configs")) {
         if (!element.isJsonObject() || entries.size() >= MAX_ENTRIES) {
            continue;
         }

         JsonObject object = element.getAsJsonObject();
         String type = key(text(object, "type"));
         String name = text(object, "name");
         if (CLOUD_TYPES.contains(type) && !name.isBlank() && name.length() <= 256) {
            entries.add(
               new OnlineProtocol.CloudEntry(type, name, text(object, "uploader"), text(object, "remark"), text(object, "createdAt"))
            );
         }
      }
      return List.copyOf(entries);
   }

   public static String cloudContent(JsonObject json) {
      String content = text(json, "content");
      if (!content.isBlank() && content.contains(":") && content.getBytes(StandardCharsets.UTF_8).length <= MAX_CLOUD_CONTENT_BYTES) {
         return content;
      }
      throw new IllegalArgumentException("云参数内容无效或超过 2 MB");
   }

   private static String encode(String text) {
      return URLEncoder.encode(text, StandardCharsets.UTF_8);
   }

   public static URI endpoint(URI base, String route, Map<String, String> query) {
      if (!trustedOrigin(base) || !route.startsWith("/") || route.indexOf(13) >= 0 || route.indexOf(10) >= 0) {
         throw new IllegalArgumentException("服务地址无效");
      }

      StringBuilder builder = new StringBuilder(base.resolve("/api/index.php").toString()).append("?route=").append(encode(route));
      query.forEach((key, queryValue) -> builder.append('&').append(encode(key)).append('=').append(encode(queryValue)));
      return URI.create(builder.toString());
   }

   public static boolean trustedOrigin(URI uri) {
      if (uri.getUserInfo() != null || uri.getFragment() != null || uri.getHost() == null) {
         return false;
      }
      return "https".equalsIgnoreCase(uri.getScheme())
         || "http".equalsIgnoreCase(uri.getScheme()) && LOOPBACK_HOSTS.contains(uri.getHost());
   }

   public static JsonObject request(URI base, URI target, JsonObject body, int maxBytes, int timeoutMs) throws IOException {
      boolean sameOrigin = trustedOrigin(base)
         && Objects.equals(base.getScheme(), target.getScheme())
         && Objects.equals(base.getHost(), target.getHost())
         && base.getPort() == target.getPort()
         && target.getUserInfo() == null;
      if (!sameOrigin) {
         throw new IOException("拒绝跨站请求");
      }

      HttpURLConnection connection = (HttpURLConnection)target.toURL().openConnection();
      connection.setInstanceFollowRedirects(false);
      connection.setConnectTimeout(timeoutMs);
      connection.setReadTimeout(timeoutMs);
      connection.setRequestMethod(body == null ? "GET" : "POST");
      connection.setRequestProperty("Accept", "application/json");

      try {
         if (body != null) {
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            byte[] payload = body.toString().getBytes(StandardCharsets.UTF_8);
            connection.setFixedLengthStreamingMode(payload.length);
            try (OutputStream output = connection.getOutputStream()) {
               output.write(payload);
            }
         }

         int status = connection.getResponseCode();
         if (status < 200 || status >= 300) {
            throw new IOException("HTTP " + status);
         }

         try (InputStream input = connection.getInputStream()) {
            byte[] response = input.readNBytes(maxBytes + 1);
            if (response.length > maxBytes) {
               throw new IOException("响应超过大小限制");
            }
            JsonElement parsed = JsonParser.parseString(new String(response, StandardCharsets.UTF_8));
            if (!parsed.isJsonObject() || !flag(parsed.getAsJsonObject(), "ok", false)) {
               throw new IOException("服务端拒绝请求或响应无效");
            }
            return parsed.getAsJsonObject();
         }
      } catch (JsonParseException | IllegalStateException error) {
         throw new IOException("响应格式无效");
      } catch (IOException error) {
         String message = error.getMessage();
         boolean detail = message != null
            && (message.matches("HTTP [0-9]{3}")
               || Set.of("响应超过大小限制", "服务端拒绝请求或响应无效", "响应格式无效").contains(message));
         throw detail ? error : new IOException("网络连接失败");
      } finally {
         connection.disconnect();
      }
   }

   public record ChatPage(List<OnlineProtocol.Message> messages, List<OnlineProtocol.User> users, boolean admin, String assignedName) {
   }

   public record CloudEntry(String type, String name, String uploader, String remark, String createdAt) {
   }

   public static final class Generation {
      private final AtomicLong value = new AtomicLong();

      public long next() {
         return this.value.incrementAndGet();
      }

      public long current() {
         return this.value.get();
      }

      public boolean matches(long generation) {
         return this.value.get() == generation;
      }
   }

   public record Message(String id, String name, String text, long timestamp, boolean admin) {
   }

   public record Registered(Set<String> names, Map<String, String> owners) {
   }

   public record User(String minecraftName, String name, boolean admin, boolean friend, boolean hidden, String client, int x, int y, int z, String dimension) {
   }
}
