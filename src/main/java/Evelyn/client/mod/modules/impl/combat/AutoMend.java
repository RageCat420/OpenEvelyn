package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.events.impl.UpdateRotateEvent;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.player.InventoryView;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.enums.SwingSide;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

public class AutoMend extends Module {
   public static AutoMend INSTANCE;
   public final BooleanSetting rotation = this.add(new BooleanSetting("Rotation", true).setParent());
   private final BooleanSetting instant = this.add(new BooleanSetting("Instant", false, this.rotation::isOpen));
   public final BooleanSetting onlyBroken = this.add(new BooleanSetting("OnlyBroken", true));
   private final SliderSetting delay = this.add(new SliderSetting("Delay", 3, 0, 5));
   private final BooleanSetting inventory = this.add(new BooleanSetting("InventorySwap", true));
   public final EnumSetting<SwingSide> interactSwing = this.add(new EnumSetting<>("InteractSwing", SwingSide.All));
   private final BooleanSetting usingPause = this.add(new BooleanSetting("UsingPause", true));
   private final BooleanSetting onlyGround = this.add(new BooleanSetting("OnlyGround", true));
   public final BooleanSetting autoDisable = this.add(new BooleanSetting("AutoDisable", true));
   private final Timer timer = new Timer();
   boolean lookDown = false;
   int exp = 0;
   private boolean throwReady = false;

   public AutoMend() {
      super("AutoMend", Module.Category.Combat);
      this.setChinese("自动修甲");
      INSTANCE = this;
   }

   @Override
   public void onDisable() {
      this.throwReady = false;
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      this.throwReady = this.checkThrow();
      if (!this.inventory.getValue() || EntityUtil.inInventory()) {
         if (this.lookDown && this.isThrow() && this.timer.passed(this.delay.getValueInt() * 20L) && (!this.onlyGround.getValue() || mc.player.onGround())) {
            this.exp = InventoryUtil.getItemCount(Items.EXPERIENCE_BOTTLE) - 1;
            if (this.rotation.getValue() && this.instant.getValue()) {
               FlowerClient.ROTATION.snapAt(FlowerClient.ROTATION.rotationYaw, 88.0F);
            }

            this.throwExp();
            if (this.rotation.getValue() && this.instant.getValue()) {
               FlowerClient.ROTATION.snapBack();
            }
         }

         if (this.autoDisable.getValue() && !this.isThrow()) {
            this.disable();
         }
      }
   }

   @Override
   public void onEnable() {
      this.lookDown = !this.rotation.getValue() || this.instant.getValue();
      if (nullCheck()) {
         this.disable();
      } else {
         this.exp = InventoryUtil.getItemCount(Items.EXPERIENCE_BOTTLE);
      }
   }

   @Override
   public String getInfo() {
      return String.valueOf(this.exp);
   }

   public void throwExp() {
      int oldSlot = mc.player.getInventory().getSelectedSlot();
      int newSlot;
      if (this.inventory.getValue() && (newSlot = InventoryUtil.findItemInventorySlotFromZero(Items.EXPERIENCE_BOTTLE)) != -1) {
         InventoryUtil.inventorySwap(newSlot, mc.player.getInventory().getSelectedSlot());
         sendSequencedPacket(
            id -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, id, FlowerClient.ROTATION.getLastYaw(), FlowerClient.ROTATION.getLastPitch())
         );
         EntityUtil.swingHand(InteractionHand.MAIN_HAND, this.interactSwing.getValue());
         InventoryUtil.inventorySwap(newSlot, mc.player.getInventory().getSelectedSlot());
         EntityUtil.syncInventory();
         this.timer.reset();
      } else if ((newSlot = InventoryUtil.findItem(Items.EXPERIENCE_BOTTLE)) != -1) {
         InventoryUtil.switchToSlot(newSlot);
         sendSequencedPacket(
            id -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, id, FlowerClient.ROTATION.getLastYaw(), FlowerClient.ROTATION.getLastPitch())
         );
         EntityUtil.swingHand(InteractionHand.MAIN_HAND, this.interactSwing.getValue());
         InventoryUtil.switchToSlot(oldSlot);
         this.timer.reset();
      }
   }

   @EventListener(priority = -200)
   public void RotateEvent(UpdateRotateEvent event) {
      if (this.rotation.getValue() && !this.instant.getValue() && this.isThrow()) {
         event.setPitch(88.0F);
         this.lookDown = true;
      }
   }

   public boolean isThrow() {
      return this.throwReady;
   }

   public boolean checkThrow() {
      if (this.isOff()) {
         return false;
      }

      if (mc.screen != null) {
         return false;
      }

      if (this.usingPause.getValue() && mc.player.isUsingItem()) {
         return false;
      }

      if (InventoryUtil.findItem(Items.EXPERIENCE_BOTTLE) != -1
         || this.inventory.getValue() && InventoryUtil.findItemInventorySlotFromZero(Items.EXPERIENCE_BOTTLE) != -1) {
         if (this.onlyBroken.getValue()) {
            for (ItemStack armor : InventoryView.armor(mc.player.getInventory())) {
               if (!armor.isEmpty() && EntityUtil.getDamagePercent(armor) < 100) {
                  ItemEnchantments enchants = EnchantmentHelper.getEnchantmentsForCrafting(armor);
                  return enchants.keySet()
                     .contains(mc.level.registryAccess().lookupOrThrow(Enchantments.MENDING.registryKey()).get(Enchantments.MENDING).get());
               }
            }

            return false;
         } else {
            return true;
         }
      } else {
         return false;
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "AutoMend";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.rotation == setting) {
         return "rotation";
      } else if (this.instant == setting) {
         return "instant";
      } else if (this.onlyBroken == setting) {
         return "onlyBroken";
      } else if (this.delay == setting) {
         return "delay";
      } else if (this.inventory == setting) {
         return "inventory";
      } else if (this.interactSwing == setting) {
         return "interactSwing";
      } else if (this.usingPause == setting) {
         return "usingPause";
      } else if (this.onlyGround == setting) {
         return "onlyGround";
      } else {
         return this.autoDisable == setting ? "autoDisable" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
