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
         String aliasValue = line.substring(separator + 1);
         if (name.equals("InventorySwap__baseInventorySwap")) {
            aliases.put(CURRENT_PREFIX + "BaseInventorySwap", aliasValue);
            continue;
         }
         if (name.equals("IDPredictBurst")) {
            aliases.put(CURRENT_PREFIX + "IDPredict", aliasValue);
            continue;
         }
         if (name.equals("PlaceColor") || name.equals("PlaceColorSync") || name.equals("PlaceColorBoolean")) {
            String suffix = name.substring("PlaceColor".length());
            for (String target : List.of("Fill", "Box", "TextColor")) {
               aliases.put(CURRENT_PREFIX + target + suffix, aliasValue);
            }
            continue;
         }
         if (name.equals("Extrapolate")) {
            migratePrediction(aliasValue, aliases);
            continue;
         }
         if (name.equals("PacketBreak") && isExplicitBoolean(aliasValue)) {
            aliases.put(CURRENT_PREFIX + "ExplodeMode", Boolean.parseBoolean(aliasValue.strip()) ? "PACKET" : "NORMAL");
            continue;
         }

         aliases.put(CURRENT_PREFIX + name, aliasValue);
      }

      List<String> result = new ArrayList<>(lines);
      aliases.forEach((key, aliasValue) -> {
         if (!seen.contains(key)) {
            result.add(key + ":" + aliasValue);
         }
      });
      return result;
   }

   private static boolean isExplicitBoolean(String text) {
      String trimmed = text.strip();
      return trimmed.equalsIgnoreCase("true") || trimmed.equalsIgnoreCase("false");
   }

   private static void migratePrediction(String text, Map<String, String> map) {
      try {
         double prediction = Double.parseDouble(text.strip());
         if (!Double.isFinite(prediction)) {
            return;
         }

         int levels = (int)Math.max(0.0, Math.min(6.0, prediction));
         map.put("CrystalAura_Prediction", Boolean.toString(levels > 0));
         map.put("CrystalAura_PredictionPlace", Integer.toString(levels));
         map.put("CrystalAura_PredictionBreak", Integer.toString(levels));
         map.put("CrystalAura_PredictionSelf", Boolean.toString(levels > 0));
      } catch (NumberFormatException ignored) {
      }
   }
}
