package Evelyn.client.core;

import Evelyn.client.mod.modules.impl.combat.CombatConfigMigration;
import Evelyn.client.mod.modules.impl.movement.FlightPlusConfigMigration;
import java.util.ArrayList;
import java.util.List;

public final class ConfigMigration {

   private ConfigMigration() {
   }

   public static List<String> compatible(List<String> list2) {
      ArrayList list = new ArrayList<>(FlightPlusConfigMigration.compatible(CombatConfigMigration.withAliases(list2)));
      if (list2.stream().noneMatch(var0x -> var0x.startsWith("MaceGodPlus_BandLayout:"))) {
         boolean var2 = list2.stream().anyMatch(var0x -> var0x.matches("MaceGodPlus_(?:NoTurtle|Turtle)HP(?:Over30|25To30|20To25|15To20|10To15|5To10|UpTo5):.*"));
         boolean var3 = list2.stream().anyMatch(var0x -> var0x.matches("MaceGodPlus_(?:NoTurtle|Turtle)HP(?:31_36|26_31|21_26|16_21|11_16|6_11|1_6|0_1):.*"));
         if (var2 || var3) {
            list.add("MaceGodPlus_BandLayout:" + (var2 ? "Legacy7" : "Flower8"));
         }
      }

      return list;
   }



   
}
