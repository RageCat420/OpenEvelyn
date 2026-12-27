package Evelyn.visual.module;

public final class FlowerModuleAdapter extends Module {
   public FlowerModuleAdapter(Evelyn.client.mod.modules.Module module) {
      super(module.getName(), category(module));
      this.attachFlower(module);
   }

   static Category category(Evelyn.client.mod.modules.Module module) {
      return switch (module.getCategory().name()) {
         case "Combat" -> Category.COMBAT;
         case "Movement" -> Category.MOVEMENT;
         case "Player" -> Category.PLAYER;
         case "Render" -> Category.RENDER;
         case "Client" -> Category.CLIENT;
         case "HUD" -> Category.RENDER;
         default -> Category.MISC;
      };
   }
}
