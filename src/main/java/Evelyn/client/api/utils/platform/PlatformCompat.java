package Evelyn.client.api.utils.platform;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class PlatformCompat {
   private static final Set<String> CORE_MODULES = Set.of("clickgui", "clientsetting", "colors", "fonts", "anticheat");
   private static final PlatformCompat.Platform CURRENT = detectCurrent();

   private PlatformCompat() {
   }

   public static PlatformCompat.Platform current() {
      return CURRENT;
   }

   public static boolean isMac() {
      return CURRENT == PlatformCompat.Platform.MAC;
   }

   public static boolean isFcl() {
      return CURRENT == PlatformCompat.Platform.FCL;
   }

   public static boolean usesReducedModuleSet() {
      return isMac() || isFcl();
   }

   public static boolean canEnableModule(String category, String moduleName) {
      return canEnableModule(CURRENT, category, moduleName);
   }

   public static boolean canEnableModule(PlatformCompat.Platform platform, String category, String moduleName) {
      if (platform != PlatformCompat.Platform.MAC && platform != PlatformCompat.Platform.FCL) {
         return true;
      }

      String normalizedCategory = normalize(category);
      return !normalizedCategory.equals("combat") && !normalizedCategory.equals("mace") && !normalizedCategory.equals("spear")
         ? CORE_MODULES.contains(normalize(moduleName))
         : true;
   }

   public static PlatformCompat.Platform detect(String osName, Map<String, String> environment, Map<String, String> properties) {
      String envText = joinValues(environment);
      String propertyText = joinValues(properties);
      String all = envText + "\n" + propertyText;
      if (!hasText(environment, "FCL_NATIVEDIR")
         && !hasText(environment, "FCL_HOME")
         && !all.contains("com.tungsten.fcl")
         && !all.contains("foldcraftlauncher")
         && !all.contains("/fcl/")
         && !all.contains("\\fcl\\")
         && (!hasText(environment, "POJAV_RENDERER") || !all.contains("/storage/emulated/"))) {
         String os = normalize(osName);
         if (os.contains("mac") || os.contains("darwin")) {
            return PlatformCompat.Platform.MAC;
         } else {
            return os.contains("win") ? PlatformCompat.Platform.WINDOWS : PlatformCompat.Platform.OTHER;
         }
      } else {
         return PlatformCompat.Platform.FCL;
      }
   }

   private static PlatformCompat.Platform detectCurrent() {
      try {
         return detect(
            System.getProperty("os.name", ""),
            System.getenv(),
            Map.of(
               "java.home",
               System.getProperty("java.home", ""),
               "user.home",
               System.getProperty("user.home", ""),
               "user.dir",
               System.getProperty("user.dir", ""),
               "java.class.path",
               System.getProperty("java.class.path", ""),
               "org.lwjgl.librarypath",
               System.getProperty("org.lwjgl.librarypath", "")
            )
         );
      } catch (Throwable ignored) {
         String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
         return !os.contains("mac") && !os.contains("darwin")
            ? (os.contains("win") ? PlatformCompat.Platform.WINDOWS : PlatformCompat.Platform.OTHER)
            : PlatformCompat.Platform.MAC;
      }
   }

   private static boolean hasText(Map<String, String> values, String key) {
      if (values == null) {
         return false;
      }

      String text = values.get(key);
      return text != null && !text.isBlank();
   }

   private static String joinValues(Map<String, String> values) {
      if (values != null && !values.isEmpty()) {
         StringBuilder joined = new StringBuilder();
         values.forEach((key, entryValue) -> joined.append(normalize(key)).append('=').append(normalize(entryValue)).append('\n'));
         return joined.toString();
      } else {
         return "";
      }
   }

   private static String normalize(String text) {
      return text == null ? "" : text.toLowerCase(Locale.ROOT).trim();
   }

   public enum Platform {
      WINDOWS,
      MAC,
      FCL,
      OTHER;
   }
}
