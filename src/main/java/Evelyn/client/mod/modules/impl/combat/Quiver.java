package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.events.impl.UpdateRotateEvent;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BindSetting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Items;

public class Quiver extends Module {
   private final BooleanSetting instant = this.add(new BooleanSetting("InstantRotate", true));
   private final SliderSetting time = this.add(
      new SliderSetting(
         "Time",
         0.10999999940395355,
         0.0,
         1.0,
         0.01
      )
   );
   private final BooleanSetting onlyPress = this.add(new BooleanSetting("OnlyPress", false));
   private final BindSetting key = this.add(new BindSetting("ActiveKey", -1));
   boolean bow = false;
   boolean pressed = false;
   boolean switching = false;
   int startSlot;

   public Quiver() {
      super("Quiver", Module.Category.Combat);
      this.setChinese("头顶射箭");
   }

   @Override
   public void onEnable() {
      this.bow = false;
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (this.key.isPressed()) {
         if (!this.pressed && !this.switching) {
            int bow = InventoryUtil.findItem(Items.BOW);
            if (bow != -1) {
               this.startSlot = mc.player.getInventory().getSelectedSlot();
               InventoryUtil.switchToSlot(bow);
               mc.options.keyUse.setDown(true);
               this.switching = true;
               this.pressed = true;
            }
         }
      } else {
         this.pressed = false;
      }

      if (this.switching && (!mc.options.keyUse.isDown() || mc.player.isUsingItem() && mc.player.getUseItem().getItem() != Items.BOW)) {
         InventoryUtil.switchToSlot(this.startSlot);
         this.switching = false;
      }

      this.bow = mc.player.isUsingItem()
         && (mc.player.getUsedItemHand() == InteractionHand.MAIN_HAND ? mc.player.getMainHandItem() : mc.player.getOffhandItem()).getItem() instanceof BowItem;
      if (this.bow && (!this.onlyPress.getValue() || this.switching) && BowItem.getPowerForTime(mc.player.getTicksUsingItem()) >= this.time.getValue()) {
         if (this.instant.getValue()) {
            FlowerClient.ROTATION.snapAt(FlowerClient.ROTATION.rotationYaw, -90.0F);
         }

         mc.options.keyUse.setDown(false);
         mc.gameMode.releaseUsingItem(mc.player);
         if (this.instant.getValue()) {
            FlowerClient.ROTATION.snapBack();
         }
      }
   }

   @EventListener
   public void onRotate(UpdateRotateEvent event) {
      if (this.bow && !this.instant.getValue()) {
         event.setPitch(-90.0F);
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "Quiver";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.instant == setting) {
         return "instant";
      } else if (this.time == setting) {
         return "time";
      } else if (this.onlyPress == setting) {
         return "onlyPress";
      } else {
         return this.key == setting ? "key" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
