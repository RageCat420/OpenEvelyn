package Evelyn.visual.module.modules.movement;

import Evelyn.client.FlowerClient;
import Evelyn.client.core.impl.ModuleManager;
import Evelyn.visual.module.Category;
import Evelyn.visual.module.Module;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

public final class Scaffold extends Module {
   public static final Scaffold INSTANCE = new Scaffold();
   private boolean active;
   private int initialCount;
   private long session;

   private Scaffold() {
      super("Scaffold", Category.MOVEMENT);
   }

   @Override
   public boolean isEnabled() {
      ModuleManager moduleManager = FlowerClient.MODULE;
      Evelyn.client.mod.modules.Module module = moduleManager == null ? null : moduleManager.getModuleByName("Scaffold");
      boolean var3 = module != null && module.isOn();
      if (var3 && !this.active) {
         this.initialCount = this.getBlockCount();
         this.session++;
      }

      this.active = var3;
      return var3;
   }

   public int getBlockCount() {
      if (this.mc.player == null) {
         return 0;
      }

      int var1 = 0;

      for (int index = 0; index < 36; index++) {
         ItemStack stack = this.mc.player.getInventory().getItem(index);
         if (stack.getItem() instanceof BlockItem) {
            var1 += stack.getCount();
         }
      }

      return var1;
   }

   public int getInitialBlockCount() {
      return this.initialCount;
   }

   public long getBlockCountSession() {
      return this.session;
   }

   public ItemStack getPlacementStack() {
      if (this.mc.player == null) {
         return ItemStack.EMPTY;
      }

      ItemStack stack = this.mc.player.getMainHandItem();
      if (stack.getItem() instanceof BlockItem) {
         return stack;
      }

      for (int index = 0; index < 36; index++) {
         ItemStack stack2 = this.mc.player.getInventory().getItem(index);
         if (stack2.getItem() instanceof BlockItem) {
            return stack2;
         }
      }

      return ItemStack.EMPTY;
   }
}
