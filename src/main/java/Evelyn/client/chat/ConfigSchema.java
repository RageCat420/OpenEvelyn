package Evelyn.client.chat;

import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

public final class ConfigSchema {
   private static final int MAX_CONTENT_BYTES = 2097152;
   private static final int MAX_STRING_LENGTH = 65536;

   private ConfigSchema() {
   }

   public static ConfigSchema.Rule bool(ConfigSchema.Scope scope) {
      return new ConfigSchema.Rule(scope, text -> {
         String trimmed = text.strip();
         if (!trimmed.equalsIgnoreCase("true") && !trimmed.equalsIgnoreCase("false")) {
            throw new IllegalArgumentException();
         }
         return trimmed.toLowerCase(Locale.ROOT);
      });
   }

   public static ConfigSchema.Rule integer(ConfigSchema.Scope scope, int min, int max) {
      return new ConfigSchema.Rule(scope, text -> {
         int parsed = Integer.parseInt(text.strip());
         if (parsed < min || parsed > max) {
            throw new IllegalArgumentException();
         }
         return Integer.toString(parsed);
      });
   }

   public static ConfigSchema.Rule slider(double min, double max) {
      return new ConfigSchema.Rule(ConfigSchema.Scope.MODULE, text -> {
         double parsed = Double.parseDouble(text.strip());
         if (!Double.isFinite(parsed) || !Float.isFinite((float)parsed) || parsed < min || parsed > max) {
            throw new IllegalArgumentException();
         }
         return Double.toString(parsed);
      });
   }

   public static ConfigSchema.Rule enumeration(Collection<String> items) {
      Set<String> allowed = Set.copyOf(items);
      return new ConfigSchema.Rule(ConfigSchema.Scope.MODULE, text -> {
         String trimmed = text.strip();
         if (!allowed.contains(trimmed)) {
            throw new IllegalArgumentException();
         }
         return trimmed;
      });
   }

   public static ConfigSchema.Rule string() {
      return new ConfigSchema.Rule(ConfigSchema.Scope.MODULE, text -> {
         if (text.length() > MAX_STRING_LENGTH || text.indexOf(0) >= 0) {
            throw new IllegalArgumentException();
         }
         return text;
      });
   }

   public static Map<String, String> validate(String type, String content, Map<String, ConfigSchema.Rule> rules) {
      boolean validType = type.equals("all") || type.equals("module") || type.equals("binds");
      if (!validType || content.isBlank() || content.getBytes(StandardCharsets.UTF_8).length > MAX_CONTENT_BYTES) {
         throw new IllegalArgumentException("云参数格式或类型无效");
      }

      Map<String, String> result = new LinkedHashMap<>();
      Set<String> seen = new HashSet<>();
      for (String line : content.split("\\R", -1)) {
         if (line.isBlank() || line.stripLeading().startsWith("#")) {
            continue;
         }
         if (line.stripLeading().startsWith("//")) {
            continue;
         }

         int separator = line.indexOf(58);
         if (separator < 1) {
            throw new IllegalArgumentException("云参数包含非 CFG 行");
         }

         String key = line.substring(0, separator);
         if (!seen.add(key)) {
            throw new IllegalArgumentException("云参数地址重复：" + key);
         }

         ConfigSchema.Rule rule = rules.get(key);
         if (rule == null) {
            continue;
         }

         String validated;
         try {
            validated = rule.validate.apply(line.substring(separator + 1));
         } catch (RuntimeException error) {
            throw new IllegalArgumentException("云参数值无效：" + key);
         }

         if (type.equals("all")
            || type.equals("binds") && rule.scope == ConfigSchema.Scope.BINDS
            || type.equals("module") && rule.scope == ConfigSchema.Scope.MODULE) {
            result.put(key, validated);
         }
      }

      if (result.isEmpty()) {
         throw new IllegalArgumentException("云参数没有当前类型的有效设置");
      }
      return Collections.unmodifiableMap(result);
   }

   public static String merge(String base, Map<String, String> overrides) {
      StringBuilder builder = new StringBuilder(base.length() + overrides.size() * 32);
      for (String line : base.split("\\R", -1)) {
         int separator = line.indexOf(58);
         if (separator > 0 && overrides.containsKey(line.substring(0, separator))) {
            continue;
         }
         if (!line.isEmpty()) {
            builder.append(line).append('\n');
         }
      }

      overrides.forEach((key, overrideValue) -> builder.append(key).append(':').append(overrideValue).append('\n'));
      return builder.toString();
   }

   public record Rule(ConfigSchema.Scope scope, Function<String, String> validate) {
   }

   public enum Scope {
      BINDS,
      MODULE;
   }
}
