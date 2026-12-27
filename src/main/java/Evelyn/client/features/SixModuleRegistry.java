package Evelyn.client.features;

import Evelyn.client.core.impl.ModuleManager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.exploit.PacketShield;
import Evelyn.client.mod.modules.impl.misc.AutoSignIn;
import Evelyn.client.mod.modules.impl.misc.JoinKill;
import Evelyn.client.mod.modules.impl.player.DimensionalSupply;
import Evelyn.client.mod.modules.impl.render.CrystalChams;
import Evelyn.client.mod.modules.impl.render.RiftEffect;
import java.util.function.Supplier;

public final class SixModuleRegistry {
   private SixModuleRegistry() {
   }

   public static void install(ModuleManager moduleManager) {
      add(moduleManager, "AutoSignIn", AutoSignIn::new);
      add(moduleManager, "JoinKill", JoinKill::new);
      add(moduleManager, "PacketShield", PacketShield::new);
      add(moduleManager, "DimensionalSupply", DimensionalSupply::new);
      add(moduleManager, "CrystalChams", CrystalChams::new);
      add(moduleManager, "RiftEffect", RiftEffect::new);
   }

   private static void add(ModuleManager moduleManager, String text, Supplier<Module> supplier) {
      if (moduleManager.getModules().stream().noneMatch(module -> module.getName().equals(text))) {
         moduleManager.addModule((Module)supplier.get());
      }
   }
}
