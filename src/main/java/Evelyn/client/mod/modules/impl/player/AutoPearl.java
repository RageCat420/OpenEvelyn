package Evelyn.client.mod.modules.impl.player;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.RotationEvent;
import Evelyn.client.api.events.impl.TickEvent;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.exploit.Blink;
import Evelyn.client.mod.modules.impl.movement.ElytraFlight;
import Evelyn.client.mod.modules.impl.movement.Velocity;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.enums.SwingSide;
import Evelyn.client.mod.modules.settings.enums.Timing;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;

public class AutoPearl extends Module {
   public static AutoPearl INSTANCE;
   public static boolean throwing = false;
   public final BooleanSetting inventory = this.add(new BooleanSetting("InventorySwap", true));
   private final EnumSetting<Timing> timing = this.add(new EnumSetting<>("Timing", Timing.All));
   public final EnumSetting<SwingSide> interactSwing = this.add(new EnumSetting<>("Swing", SwingSide.All));
   private final BooleanSetting rotation = this.add(new BooleanSetting("Rotation", true));
   private final BooleanSetting yawStep = this.add(new BooleanSetting("YawStep", false).setParent());
   private final BooleanSetting whenElytra = this.add(new BooleanSetting("FallFlying", true, this.yawStep::isOpen));
   private final SliderSetting steps = this.add(
      new SliderSetting(
         "Steps",
         0.05,
         0.0,
         1.0,
         0.01,
         this.yawStep::isOpen
      )
   );
   private final SliderSetting fov = this.add(
      new SliderSetting(
         "Fov",
         20.0,
         0.0,
         360.0,
         0.1,
         this.yawStep::isOpen
      )
   );
   private final SliderSetting priority = this.add(new SliderSetting("Priority", 100, 0, 100, this.yawStep::isOpen));
   private final BooleanSetting sync = this.add(new BooleanSetting("Sync", true, this.yawStep::isOpen));

   public AutoPearl() {
      super("AutoPearl", Module.Category.Player);
      this.setChinese("扔珍珠");
      INSTANCE = this;
   }

   @Override
   public void onEnable() {
      if (nullCheck()) {
         this.disable();
      } else {
         if (INSTANCE.inventory.getValue()) {
            if (InventoryUtil.findItemInventorySlotFromZero(Items.ENDER_PEARL) == -1) {
               this.disable();
               return;
            }
         } else if (InventoryUtil.findItem(Items.ENDER_PEARL) == -1) {
            this.disable();
            return;
         }

         if (!this.shouldRotate() && (!this.inventory.getValue() || EntityUtil.inInventory()) && (!Blink.INSTANCE.isOn() || !Blink.INSTANCE.pauseModule.getValue())) {
            this.throwPearl(mc.player.getYRot(), mc.player.getXRot());
            this.disable();
         }
      }
   }

   @EventListener
   public void onUpdate(TickEvent event) {
      if (!nullCheck()
         && (!this.timing.is(Timing.Pre) || !event.isPost())
         && (!this.timing.is(Timing.Post) || !event.isPre())
         && (!Blink.INSTANCE.isOn() || !Blink.INSTANCE.pauseModule.getValue())) {
         if (!this.shouldRotate()) {
            this.throwPearl(mc.player.getYRot(), mc.player.getXRot());
            this.disable();
         } else if (FlowerClient.ROTATION.inFov(mc.player.getYRot(), mc.player.getXRot(), this.fov.getValueFloat())) {
            if (this.sync.getValue()) {
               this.throwPearl(mc.player.getYRot(), mc.player.getXRot());
            } else {
               throwing = true;
               if (mc.player.getMainHandItem().getItem() == Items.ENDER_PEARL) {
                  sendSequencedPacket(
                     id -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, id, FlowerClient.ROTATION.getLastYaw(), FlowerClient.ROTATION.getLastPitch())
                  );
                  EntityUtil.swingHand(InteractionHand.MAIN_HAND, this.interactSwing.getValue());
               } else {
                  int pearl;
                  if (this.inventory.getValue() && (pearl = InventoryUtil.findItemInventorySlotFromZero(Items.ENDER_PEARL)) != -1) {
                     InventoryUtil.inventorySwap(pearl, mc.player.getInventory().getSelectedSlot());
                     sendSequencedPacket(
                        id -> new ServerboundUseItemPacket(
                           InteractionHand.MAIN_HAND, id, FlowerClient.ROTATION.getLastYaw(), FlowerClient.ROTATION.getLastPitch()
                        )
                     );
                     EntityUtil.swingHand(InteractionHand.MAIN_HAND, this.interactSwing.getValue());
                     InventoryUtil.inventorySwap(pearl, mc.player.getInventory().getSelectedSlot());
                     EntityUtil.syncInventory();
                  } else if ((pearl = InventoryUtil.findItem(Items.ENDER_PEARL)) != -1) {
                     int old = mc.player.getInventory().getSelectedSlot();
                     InventoryUtil.switchToSlot(pearl);
                     sendSequencedPacket(
                        id -> new ServerboundUseItemPacket(
                           InteractionHand.MAIN_HAND, id, FlowerClient.ROTATION.getLastYaw(), FlowerClient.ROTATION.getLastPitch()
                        )
                     );
                     EntityUtil.swingHand(InteractionHand.MAIN_HAND, this.interactSwing.getValue());
                     InventoryUtil.switchToSlot(old);
                  }
               }

               throwing = false;
            }

            this.disable();
         }
      }
   }

   @EventListener
   public void onRotate(RotationEvent event) {
      if (this.shouldRotate()) {
         event.setRotation(mc.player.getYRot(), mc.player.getXRot(), this.steps.getValueFloat(), this.priority.getValueFloat());
      }
   }

   private boolean shouldRotate() {
      return this.whenElytra.getValue() || !mc.player.isFallFlying() && (!ElytraFlight.INSTANCE.isOn() || !ElytraFlight.INSTANCE.isFallFlying())
         ? this.yawStep.getValue() && !Velocity.INSTANCE.noRotation()
         : false;
   }

   public void throwPearl(float yaw, float pitch) {
      throwing = true;
      if (mc.player.getMainHandItem().getItem() == Items.ENDER_PEARL) {
         if (this.rotation.getValue()) {
            FlowerClient.ROTATION.snapAt(yaw, pitch);
         }

         sendSequencedPacket(id -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, id, yaw, pitch));
         EntityUtil.swingHand(InteractionHand.MAIN_HAND, this.interactSwing.getValue());
         if (this.rotation.getValue()) {
            FlowerClient.ROTATION.snapBack();
         }
      } else {
         int pearl;
         if (this.inventory.getValue() && (pearl = InventoryUtil.findItemInventorySlotFromZero(Items.ENDER_PEARL)) != -1) {
            InventoryUtil.inventorySwap(pearl, mc.player.getInventory().getSelectedSlot());
            if (this.rotation.getValue()) {
               FlowerClient.ROTATION.snapAt(yaw, pitch);
            }

            sendSequencedPacket(id -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, id, yaw, pitch));
            EntityUtil.swingHand(InteractionHand.MAIN_HAND, this.interactSwing.getValue());
            InventoryUtil.inventorySwap(pearl, mc.player.getInventory().getSelectedSlot());
            EntityUtil.syncInventory();
            if (this.rotation.getValue()) {
               FlowerClient.ROTATION.snapBack();
            }
         } else if ((pearl = InventoryUtil.findItem(Items.ENDER_PEARL)) != -1) {
            int old = mc.player.getInventory().getSelectedSlot();
            InventoryUtil.switchToSlot(pearl);
            if (this.rotation.getValue()) {
               FlowerClient.ROTATION.snapAt(yaw, pitch);
            }

            sendSequencedPacket(id -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, id, yaw, pitch));
            EntityUtil.swingHand(InteractionHand.MAIN_HAND, this.interactSwing.getValue());
            InventoryUtil.switchToSlot(old);
            if (this.rotation.getValue()) {
               FlowerClient.ROTATION.snapBack();
            }
         }
      }

      throwing = false;
   }

   @Override
   public String flowerConfigClassId() {
      return "AutoPearl";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.inventory == setting) {
         return "inventory";
      } else if (this.timing == setting) {
         return "timing";
      } else if (this.interactSwing == setting) {
         return "interactSwing";
      } else if (this.rotation == setting) {
         return "rotation";
      } else if (this.yawStep == setting) {
         return "yawStep";
      } else if (this.whenElytra == setting) {
         return "whenElytra";
      } else if (this.steps == setting) {
         return "steps";
      } else if (this.fov == setting) {
         return "fov";
      } else if (this.priority == setting) {
         return "priority";
      } else {
         return this.sync == setting ? "sync" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
