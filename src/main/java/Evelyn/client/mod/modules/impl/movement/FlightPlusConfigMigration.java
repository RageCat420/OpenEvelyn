package Evelyn.client.mod.modules.impl.movement;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class FlightPlusConfigMigration {
   private static final String PREFIX = "ElytraFlight+_";
   private static final Set<String> RETAINED = Set.of("bind", "bind_hold", "drawn", "NoAnimation");

   private FlightPlusConfigMigration() {
   }

   public static List<String> compatible(List<String> lines) {
      boolean legacyMode = lines.stream().anyMatch(line -> line.equals("ElytraFlight+_Mode:Grim") || line.equals("ElytraFlight+_Mode:NCP"));
      if (!legacyMode) {
         return lines;
      }

      List<String> result = new ArrayList<>();
      for (String line : lines) {
         if (!line.startsWith(PREFIX)) {
            result.add(line);
            continue;
         }

         int separator = line.indexOf(58);
         if (separator < 0) {
            result.add(line);
            continue;
         }

         String key = line.substring(PREFIX.length(), separator);
         if (key.equals("Mode")) {
            result.add("ElytraFlight+_Mode:Control");
         } else if (key.equals("state")) {
            String stateValue = line.substring(separator + 1).strip();
            boolean explicitBoolean = stateValue.equalsIgnoreCase("true") || stateValue.equalsIgnoreCase("false");
            result.add(explicitBoolean ? "ElytraFlight+_state:false" : line);
         } else if (RETAINED.contains(key)) {
            result.add(line);
         }
      }

      if (result.stream().noneMatch(line -> line.startsWith("ElytraFlight+_state:"))) {
         result.add("ElytraFlight+_state:false");
      }
      return result;
   }
}
