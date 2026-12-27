package Evelyn.visual.module;

import Evelyn.client.FlowerClient;
import Evelyn.client.mod.modules.settings.Setting;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;

public final class FlowerConfigKeys {
   private static final Map<Evelyn.client.mod.modules.Module, String> moduleKeys = new IdentityHashMap<>();
   private static final Map<Evelyn.client.mod.modules.Module, Map<Setting, String>> settingKeys = new IdentityHashMap<>();

   private FlowerConfigKeys() {
   }

   public static synchronized String moduleKey(Evelyn.client.mod.modules.Module module) {
      return moduleKeys.computeIfAbsent(module, keyModule -> {
         Evelyn.client.core.impl.ModuleManager moduleManager = FlowerClient.MODULE;
         if (moduleManager != null) {
            for (Evelyn.client.mod.modules.Module module2 : moduleManager.getModules()) {
               if (module2.getName().equals(keyModule.getName())) {
                  if (module2 != keyModule) {
                     return keyModule.getName() + "__" + legacyClassId(keyModule);
                  }
                  break;
               }
            }
         }

         return keyModule.getName();
      });
   }

   public static String legacyClassId(Evelyn.client.mod.modules.Module module) {
      return identity(module).flowerConfigClassId();
   }

   private static StableConfigIdentity identity(Evelyn.client.mod.modules.Module module) {
      if (module instanceof StableConfigIdentity stableConfigIdentity) {
         return stableConfigIdentity;
      } else {
         throw new IllegalStateException("Module is missing build-generated configuration identities");
      }
   }

   public static synchronized String settingKey(Evelyn.client.mod.modules.Module module, Setting setting) {
      Map<Setting, String> map = settingKeys.computeIfAbsent(module, FlowerConfigKeys::buildSettingKeys);
      return map.getOrDefault(setting, setting.getName());
   }

   private static Map<Setting, String> buildSettingKeys(Evelyn.client.mod.modules.Module module) {
      IdentityHashMap map = new IdentityHashMap();
      HashSet set = new HashSet();
      int index = 0;

      for (Setting setting : module.getSettings()) {
         index++;
         if (!map.containsKey(setting)) {
            String text = setting.getName();
            if (!set.add(text)) {
               text = text + "__" + fieldName(module, setting, index);
               if (!set.add(text)) {
                  throw new IllegalStateException("Duplicate config address: " + moduleKey(module) + "/" + text);
               }
            }

            map.put(setting, text);
         }
      }

      return map;
   }

   private static String fieldName(Evelyn.client.mod.modules.Module module, Setting setting2, int index) {
      String text = identity(module).flowerConfigSettingFieldId(setting2);
      return text == null ? "setting" + index : text;
   }
}
