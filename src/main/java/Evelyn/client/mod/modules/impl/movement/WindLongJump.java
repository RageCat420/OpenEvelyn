package Evelyn.client.mod.modules.impl.movement;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.player.MovementUtil;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;

public class WindLongJump extends Module {
   public static WindLongJump INSTANCE;
   private final SliderSetting throwDelay = this.add(
      new SliderSetting(
            "ThrowDelay",
            70.0,
            0.0,
            1000.0,
            10.0
         )
         .setSuffix(" ms")
   );
   private final SliderSetting upSpeed = this.add(
      new SliderSetting(
         "UpSpeed",
         5.0,
         0.1,
         10.0,
         0.1
      )
   );
   private final SliderSetting forwardSpeed = this.add(
      new SliderSetting(
         "ForwardSpeed",
         3.0,
         0.5,
         20.0,
         0.1
      )
   );
   private final SliderSetting maintainTime = this.add(
      new SliderSetting(
            "MaintainTime",
            50.0,
            10.0,
            500.0,
            10.0
         )
         .setSuffix(" ms")
   );
   private final BooleanSetting antiKick = this.add(new BooleanSetting("AntiKick", true));
   private final Timer stopTimer = new Timer();
   private long boostStartTime;
   private boolean thrown;
   private boolean jumped;
   private boolean stopping;

   public WindLongJump() {
      super("HighJump", "Vertical wind charge jump", Module.Category.Movement);
      this.setChinese("高跳");
      INSTANCE = this;
   }

   @Override
   public void onEnable() {
      if (!nullCheck()) {
         this.thrown = false;
         this.jumped = false;
         this.boostStartTime = 0L;
         this.stopping = false;
         if (!this.throwCharge()) {
            this.disable();
         } else {
            this.thrown = true;
            this.boostStartTime = System.currentTimeMillis();
         }
      }
   }

   @Override
   public void onDisable() {
      this.thrown = false;
      this.boostStartTime = 0L;
      this.stopping = false;
      if (mc.player != null) {
         MovementUtil.setMotionX(0.0);
         MovementUtil.setMotionZ(0.0);
      }
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (!nullCheck()) {
         if (this.stopping) {
            if (this.antiKick.getValue() && this.stopTimer.passed(500L)) {
               BlockUtil.clickBlock(mc.player.blockPosition().below(), Direction.UP, false, InteractionHand.MAIN_HAND);
               this.disable();
            } else if (!this.antiKick.getValue()) {
               this.disable();
            }
         } else if (this.thrown && this.boostStartTime != 0L) {
            long now = System.currentTimeMillis() - this.boostStartTime;
            long throwDelayValue = (long)this.throwDelay.getValue();
            long maintainTimeValue = throwDelayValue + (long)this.maintainTime.getValue();
            if (now >= throwDelayValue && now < maintainTimeValue) {
               if (!this.jumped) {
                  if (mc.player.onGround()) {
                     mc.player.jumpFromGround();
                  }

                  MovementUtil.setMotionY(this.upSpeed.getValue());
                  this.jumped = true;
               }

               double yawRadians = Math.toRadians(mc.player.getYRot());
               double forwardSpeedValue = this.forwardSpeed.getValue();
               MovementUtil.setMotionX(-Math.sin(yawRadians) * forwardSpeedValue);
               MovementUtil.setMotionZ(Math.cos(yawRadians) * forwardSpeedValue);
            } else if (now >= maintainTimeValue) {
               MovementUtil.setMotionX(0.0);
               MovementUtil.setMotionZ(0.0);
               this.stopping = true;
               this.stopTimer.reset();
            }
         }
      }
   }

   private boolean throwCharge() {
      int slot = -1;
      boolean inInventory = false;
      if (mc.player.getMainHandItem().getItem() == Items.WIND_CHARGE) {
         slot = mc.player.getInventory().getSelectedSlot();
      } else {
         slot = InventoryUtil.findItem(Items.WIND_CHARGE);
         if (slot == -1 && (slot = InventoryUtil.findItemInventorySlotFromZero(Items.WIND_CHARGE)) != -1) {
            inInventory = true;
         }
      }

      if (slot == -1) {
         return false;
      }

      float yaw = mc.player.getYRot();
      FlowerClient.ROTATION.snapBack();
      FlowerClient.ROTATION.snapAt(yaw, 90.0F);
      if (mc.player.getMainHandItem().getItem() == Items.WIND_CHARGE) {
         sendSequencedPacket(mainHandSequence -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, mainHandSequence, yaw, 90.0F));
         mc.player.swing(InteractionHand.MAIN_HAND);
      } else if (inInventory) {
         InventoryUtil.inventorySwap(slot, mc.player.getInventory().getSelectedSlot());
         sendSequencedPacket(swapSequence -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, swapSequence, yaw, 90.0F));
         mc.player.swing(InteractionHand.MAIN_HAND);
         InventoryUtil.inventorySwap(slot, mc.player.getInventory().getSelectedSlot());
         EntityUtil.syncInventory();
      } else {
         int selectedSlot = mc.player.getInventory().getSelectedSlot();
         InventoryUtil.switchToSlot(slot);
         sendSequencedPacket(slotSequence -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, slotSequence, yaw, 90.0F));
         mc.player.swing(InteractionHand.MAIN_HAND);
         InventoryUtil.switchToSlot(selectedSlot);
      }

      FlowerClient.ROTATION.snapBack();
      return true;
   }

   @Override
   public String flowerConfigClassId() {
      return "WindLongJump";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.throwDelay == setting) {
         return "throwDelay";
      } else if (this.upSpeed == setting) {
         return "upSpeed";
      } else if (this.forwardSpeed == setting) {
         return "forwardSpeed";
      } else if (this.maintainTime == setting) {
         return "maintainTime";
      } else {
         return this.antiKick == setting ? "antiKick" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
