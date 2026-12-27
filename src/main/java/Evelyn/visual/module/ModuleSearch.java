package Evelyn.visual.module;

import java.util.Locale;

public final class ModuleSearch {
   private ModuleSearch() {
   }

   public static String normalize(String query) {
      return query.strip().toLowerCase(Locale.ROOT);
   }

   public static boolean matches(String query, String name, String displayName) {
      return name.toLowerCase(Locale.ROOT).contains(query) || displayName.toLowerCase(Locale.ROOT).contains(query);
   }
}
