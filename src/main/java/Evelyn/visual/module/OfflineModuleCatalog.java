package Evelyn.visual.module;

import Evelyn.visual.Setsuna;
import Evelyn.visual.i18n.TranslationKey;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Names from the legacy registry, shown without constructing or registering legacy modules. */
public final class OfflineModuleCatalog {
   private static final String RESOURCE = "/assets/setsuna/offline-module-catalog.json";
   private static final TranslationKey STATUS = TranslationKey.of("setsuna.gui.module_not_loaded", "Not loaded");
   private static final Map<Category, List<Module>> ENTRIES = load();

   private OfflineModuleCatalog() {
   }

   static List<Module> entriesIn(Category category) {
      return ENTRIES.getOrDefault(category, List.of());
   }

   public static boolean isEntry(Module module) {
      return module instanceof Entry;
   }

   public static String statusLabel() {
      return STATUS.get();
   }

   private static Map<Category, List<Module>> load() {
      try (var stream = OfflineModuleCatalog.class.getResourceAsStream(RESOURCE)) {
         if (stream == null) {
            Setsuna.LOGGER.warn("Missing offline module catalog: {}", RESOURCE);
            return Map.of();
         }

         var catalog = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
         var result = new EnumMap<Category, List<Module>>(Category.class);
         for (var category : catalog.entrySet()) {
            Category type = Category.valueOf(category.getKey());
            List<Module> modules = new ArrayList<>();
            for (var name : category.getValue().getAsJsonArray()) {
               modules.add(new Entry(name.getAsString(), type));
            }
            result.put(type, List.copyOf(modules));
         }
         return Map.copyOf(result);
      } catch (IOException | RuntimeException ex) {
         Setsuna.LOGGER.warn("Could not load the offline module catalog", ex);
         return Map.of();
      }
   }

   private static final class Entry extends Module {
      private Entry(String name, Category category) {
         super(name, category);
         this.setToggleable(false);
         this.bindI18n();
      }
   }
}
