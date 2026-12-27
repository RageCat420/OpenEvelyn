package Evelyn.client.mod.modules.impl.player;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;

public class Replenish extends Module {
   private final EnumSetting<Replenish.Mode> mode = this.add(new EnumSetting<>("Mode", Replenish.Mode.QuickMove));
   private final SliderSetting delay = this.add(
      new SliderSetting(
            "Delay",
            2.0,
            0.0,
            5.0,
            0.01
         )
         .setSuffix("s")
   );
   private final SliderSetting min = this.add(new SliderSetting("Min", 50, 1, 100)).setSuffix("%");
   private final SliderSetting forceDelay = this.add(
      new SliderSetting(
            "ForceDelay",
            0.2,
            0.0,
            4.0,
            0.01
         )
         .setSuffix("s")
   );
   private final SliderSetting forceMin = this.add(new SliderSetting("ForceMin", 16, 1, 100)).setSuffix("%");
   private final Timer timer = new Timer();

   public Replenish() {
      super("Replenish", Module.Category.Player);
      this.setChinese("物品栏补充");
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (nullCheck() || mc.gameMode == null || mc.player.containerMenu != mc.player.inventoryMenu
         || !mc.player.inventoryMenu.getCarried().isEmpty()) {
         return;
      }
      for (int i = 0; i < 9; i++) {
         if (this.replenishSlot(i)) {
            this.timer.reset();
            return;
         }
      }
   }

   private boolean replenishSlot(int slot) {
      ItemStack stack = mc.player.getInventory().getItem(slot);
      if (stack.isEmpty()) {
         return false;
      }

      if (!stack.isStackable()) {
         return false;
      }

      int percent = (int)((double)stack.getCount() / stack.getMaxStackSize() * 100.0);
      if (percent > this.min.getValue()) {
         return false;
      }

      for (int i = 9; i < 36; i++) {
         ItemStack item = mc.player.getInventory().getItem(i);
         if (!item.isEmpty() && Sorter.canMerge(stack, item)) {
            if (percent > this.forceMin.getValueFloat()) {
               if (!this.timer.passedS(this.delay.getValue())) {
                  return false;
               }
            } else if (!this.timer.passedS(this.forceDelay.getValue())) {
               return false;
            }

            switch ((Replenish.Mode)this.mode.getValue()) {
               case QuickMove:
                  mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, i, 0, ContainerInput.QUICK_MOVE, mc.player);
                  break;
               case ClickSlot:
                  mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, i, 0, ContainerInput.PICKUP, mc.player);
                  mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, slot + 36, 0, ContainerInput.PICKUP, mc.player);
                  mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, i, 0, ContainerInput.PICKUP, mc.player);
            }

            return true;
         }
      }

      return false;
   }

   @Override
   public String flowerConfigClassId() {
      return "Replenish";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.mode == setting) {
         return "mode";
      } else if (this.delay == setting) {
         return "delay";
      } else if (this.min == setting) {
         return "min";
      } else if (this.forceDelay == setting) {
         return "forceDelay";
      } else {
         return this.forceMin == setting ? "forceMin" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum Mode {
      QuickMove,
      ClickSlot;
   }
}
