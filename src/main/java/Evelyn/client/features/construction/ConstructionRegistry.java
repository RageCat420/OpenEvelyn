package Evelyn.client.features.construction;

import Evelyn.client.core.impl.ModuleManager;
import Evelyn.client.mod.modules.impl.player.AutoBuilder;
import Evelyn.client.mod.modules.impl.player.BuildClear;

public final class ConstructionRegistry {
   private ConstructionRegistry() {
   }

   public static void install(ModuleManager moduleManager) {
      moduleManager.addModule(new BuildClear());
      moduleManager.addModule(new AutoBuilder());
   }
}
