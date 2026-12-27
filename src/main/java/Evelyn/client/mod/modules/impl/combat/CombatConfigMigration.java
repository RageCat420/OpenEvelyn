package Evelyn.client.mod.modules.impl.combat;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class CombatConfigMigration {
   private static final String LEGACY_PREFIX = "CrystalBot_";
   private static final String CURRENT_PREFIX = "CrystalAura_";

   private CombatConfigMigration() {
   }

   public static List<String> withAliases(List<String> lines) {
      Set<String> seen = new HashSet<>();
      Map<String, String> aliases = new LinkedHashMap<>();

      for (String line : lines) {
         int separator = line.indexOf(58);
         if (separator <= 0) {
            continue;
         }

         String key = line.substring(0, separator);
         seen.add(key);
         if (!key.startsWith(LEGACY_PREFIX)) {
            continue;
         }

         String name = key.substring(LEGACY_PREFIX.length());
         String value = line.substring(separator + 1);
         if (name.equals("InventorySwap__baseInventorySwap")) {
            aliases.put(CURRENT_PREFIX + "BaseInventorySwap", value);
            continue;
         }
         if (name.equals("IDPredictBurst")) {
            aliases.put(CURRENT_PREFIX + "IDPredict", value);
            continue;
         }
         if (name.equals("PlaceColor") || name.equals("PlaceColorSync") || name.equals("PlaceColorBoolean")) {
            String suffix = name.substring("PlaceColor".length());
            for (String target : List.of("Fill", "Box", "TextColor")) {
               aliases.put(CURRENT_PREFIX + target + suffix, value);
            }
            continue;
         }
         if (name.equals("Extrapolate")) {
            migratePrediction(value, aliases);
            continue;
         }
         if (name.equals("PacketBreak") && isExplicitBoolean(value)) {
            aliases.put(CURRENT_PREFIX + "ExplodeMode", Boolean.parseBoolean(value.strip()) ? "PACKET" : "NORMAL");
            continue;
         }

         aliases.put(CURRENT_PREFIX + name, value);
      }

      List<String> result = new ArrayList<>(lines);
      aliases.forEach((key, value) -> {
         if (!seen.contains(key)) {
            result.add(key + ":" + value);
         }
      });
      return result;
   }

   private static boolean isExplicitBoolean(String text) {
      String value = text.strip();
      return value.equalsIgnoreCase("true") || value.equalsIgnoreCase("false");
   }

   private static void migratePrediction(String text, Map<String, String> map) {
      try {
         double value = Double.parseDouble(text.strip());
         if (!Double.isFinite(value)) {
            return;
         }

         int levels = (int)Math.max(0.0, Math.min(6.0, value));
         map.put("CrystalAura_Prediction", Boolean.toString(levels > 0));
         map.put("CrystalAura_PredictionPlace", Integer.toString(levels));
         map.put("CrystalAura_PredictionBreak", Integer.toString(levels));
         map.put("CrystalAura_PredictionSelf", Boolean.toString(levels > 0));
      } catch (NumberFormatException ignored) {
      }
   }
}
