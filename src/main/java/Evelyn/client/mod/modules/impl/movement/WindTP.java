package Evelyn.client.mod.modules.impl.movement;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.combat.CombatUtil;
import Evelyn.client.api.utils.path.TPUtils;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.player.MovementUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public class WindTP extends Module {
   public static WindTP INSTANCE;
   private final SliderSetting throwDelay = this.add(
      new SliderSetting(
            "ThrowDelay",
            300.0,
            0.0,
            2000.0,
            10.0
         )
         .setSuffix(" ms")
   );
   private final SliderSetting distance = this.add(
      new SliderSetting(
         "Distance",
         5.0,
         1.0,
         30.0,
         1.0
      )
   );
   private final BooleanSetting maceMode = this.add(new BooleanSetting("MaceMode", false));
   private final SliderSetting targetRange = this.add(
      new SliderSetting(
         "TargetRange",
         15.0,
         1.0,
         50.0,
         1.0,
         () -> this.maceMode.getValue()
      )
   );
   private long startTime = 0L;
   private boolean active = false;
   private Player targetPlayer = null;

   public WindTP() {
      super("WindTP", Module.Category.Movement);
      this.setChinese("风弹传送");
      INSTANCE = this;
   }

   @Override
   public String getInfo() {
      return String.valueOf(this.distance.getValueInt());
   }

   @Override
   public void onEnable() {
      if (!nullCheck()) {
         this.active = false;
         this.startTime = 0L;
         this.targetPlayer = null;
         if (this.maceMode.getValue() && mc.player.getMainHandItem().is(Items.MACE)) {
            this.targetPlayer = CombatUtil.getClosestEnemy(this.targetRange.getValue());
         }

         if (!this.throwWindCharge()) {
            this.disable();
         } else {
            this.active = true;
            this.startTime = System.currentTimeMillis();
         }
      }
   }

   @Override
   public void onDisable() {
      this.active = false;
      this.startTime = 0L;
      this.targetPlayer = null;
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (mc.player != null && mc.level != null && this.active && this.startTime != 0L) {
         if (System.currentTimeMillis() - this.startTime >= (long)this.throwDelay.getValue()) {
            if (this.targetPlayer != null) {
               if (!this.teleportNearTarget(this.targetPlayer)) {
                  this.sendMessage("§c[风弹传送] 目标附近没有可站立的完整方块");
               }
            } else {
               this.teleportForward();
            }

            this.disable();
         }
      }
   }

   private void teleportForward() {
      if (mc.player != null && mc.level != null) {
         double dist = this.distance.getValue();
         float yaw = mc.player.getYRot();
         double rad = Math.toRadians(yaw);
         int tx = Mth.floor(mc.player.getX() - Math.sin(rad) * dist);
         int tz = Mth.floor(mc.player.getZ() + Math.cos(rad) * dist);
         BlockPos stand = this.findStandPosition(tx, tz, mc.player.getBlockY() + 3);
         if (stand != null) {
            this.teleportToBlock(stand);
         }
      }
   }

   private boolean teleportNearTarget(Player target) {
      if (mc.player != null && mc.level != null && target != null) {
         int radius = this.distance.getValueInt();
         BlockPos tPos = target.blockPosition();
         int fromY = tPos.getY() + 2;

         for (int r = 1; r <= radius; r++) {
            for (int dx = -r; dx <= r; dx++) {
               for (int dz = -r; dz <= r; dz++) {
                  if (Math.max(Math.abs(dx), Math.abs(dz)) == r) {
                     BlockPos stand = this.findStandPosition(tPos.getX() + dx, tPos.getZ() + dz, fromY);
                     if (stand != null) {
                        this.teleportToBlock(stand);
                        return true;
                     }
                  }
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private BlockPos findStandPosition(int x, int z, int fromY) {
      for (int y = fromY; y >= mc.level.getMinY(); y--) {
         BlockPos block = new BlockPos(x, y, z);
         if (mc.level.getBlockState(block).isCollisionShapeFullBlock(mc.level, block) && mc.level.getBlockState(block.above()).canBeReplaced()) {
            return block;
         }
      }

      return null;
   }

   private void teleportToBlock(BlockPos block) {
      Vec3 dest = new Vec3(
         block.getX() + 0.5, block.getY() + 1, block.getZ() + 0.5
      );
      TPUtils.newTeleport(dest);
      mc.player.setPos(dest.x, dest.y, dest.z);
      MovementUtil.setMotionX(0.0);
      MovementUtil.setMotionY(0.0);
      MovementUtil.setMotionZ(0.0);
   }

   private boolean throwWindCharge() {
      int windChargeSlot = -1;
      boolean fromInventory = false;
      if (mc.player.getMainHandItem().getItem() == Items.WIND_CHARGE) {
         windChargeSlot = mc.player.getInventory().getSelectedSlot();
      } else if ((windChargeSlot = InventoryUtil.findItem(Items.WIND_CHARGE)) == -1
         && (windChargeSlot = InventoryUtil.findItemInventorySlotFromZero(Items.WIND_CHARGE)) != -1) {
         fromInventory = true;
      }

      if (windChargeSlot == -1) {
         return false;
      }

      float yaw = mc.player.getYRot();
      float pitch = 90.0F;
      FlowerClient.ROTATION.snapAt(yaw, pitch);
      if (mc.player.getMainHandItem().getItem() == Items.WIND_CHARGE) {
         sendSequencedPacket(id -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, id, yaw, pitch));
         mc.player.swing(InteractionHand.MAIN_HAND);
      } else if (fromInventory) {
         InventoryUtil.inventorySwap(windChargeSlot, mc.player.getInventory().getSelectedSlot());
         sendSequencedPacket(id -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, id, yaw, pitch));
         mc.player.swing(InteractionHand.MAIN_HAND);
         InventoryUtil.inventorySwap(windChargeSlot, mc.player.getInventory().getSelectedSlot());
         EntityUtil.syncInventory();
      } else {
         int oldSlot = mc.player.getInventory().getSelectedSlot();
         InventoryUtil.switchToSlot(windChargeSlot);
         sendSequencedPacket(id -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, id, yaw, pitch));
         mc.player.swing(InteractionHand.MAIN_HAND);
         InventoryUtil.switchToSlot(oldSlot);
      }

      FlowerClient.ROTATION.snapBack();
      return true;
   }

   @Override
   public String flowerConfigClassId() {
      return "WindTP";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.throwDelay == setting) {
         return "throwDelay";
      } else if (this.distance == setting) {
         return "distance";
      } else if (this.maceMode == setting) {
         return "maceMode";
      } else {
         return this.targetRange == setting ? "targetRange" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
