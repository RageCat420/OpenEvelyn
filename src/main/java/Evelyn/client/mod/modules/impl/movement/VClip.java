package Evelyn.client.mod.modules.impl.movement;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.TickEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.path.TPUtils;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.player.MovementPackets;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.GrowingPlantBodyBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedstoneTorchBlock;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class VClip extends Module {
   private final EnumSetting<VClip.Mode> mode = this.add(new EnumSetting<>("Mode", VClip.Mode.Jump));
   private final SliderSetting sameCommandHeight = this.add(
         new SliderSetting(
            "Height",
            3.0,
            1.0,
            5.0,
            1.0,
            () -> this.mode.getValue() == VClip.Mode.SameCommand
         )
      )
      .setSuffix(" blocks");
   private final BooleanSetting useWindCharge = this.add(new BooleanSetting("UseWindCharge", false));
   private final SliderSetting windChargeDelay = this.add(
         new SliderSetting(
            "WindChargeDelay",
            1.0,
            0.0,
            10.0,
            1.0,
            this.useWindCharge::getValue
         )
      )
      .setSuffix(" ticks");
   private final BooleanSetting auto = this.add(new BooleanSetting("Auto", false));
   private final SliderSetting autoCheckRange = this.add(
      new SliderSetting(
         "CheckRange",
         1.0,
         1.0,
         3.0,
         1.0,
         this.auto::getValue
      )
   );
   private final SliderSetting autoDelay = this.add(
         new SliderSetting(
            "Delay",
            20.0,
            0.0,
            100.0,
            5.0,
            this.auto::getValue
         )
      )
      .setSuffix(" ticks");
   private int g = 0;
   private boolean h = false;
   private boolean i = false;
   private int j = -1;

   public VClip() {
      super("VClip", Module.Category.Movement);
      this.setChinese("纵向穿墙");
   }

   @EventListener
   public void onTick(TickEvent event) {
      if (event.isPre() && mc.player != null) {
         if (this.j > 0) {
            this.j--;
            if (this.j == 0) {
               this.d();
               this.j = -1;
            }
         } else if (this.j == 0) {
            this.d();
            this.j = -1;
         } else {
            if (this.auto.getValue() && this.isOn()) {
               if (this.g++ < this.autoDelay.getValueInt()) {
                  return;
               }

               this.g = 0;
               boolean shouldClip = this.a();
               if (shouldClip && !this.h) {
                  this.b();
               }

               this.h = shouldClip;
            }
         }
      }
   }

   private boolean a() {
      if (mc.level != null && mc.player != null) {
         BlockPos playerPos = new BlockPos((int)Math.floor(mc.player.getX()), (int)Math.floor(mc.player.getY()), (int)Math.floor(mc.player.getZ()));
         int checkRange = (int)this.autoCheckRange.getValue();
         BlockPos firstBlockPos = playerPos.above(2);
         BlockState firstBlockState = mc.level.getBlockState(firstBlockPos);
         if (!this.b(firstBlockState, firstBlockPos)) {
            return false;
         }

         boolean hasBlocksInRange = false;

         for (int i = 1; i <= checkRange; i++) {
            BlockPos checkPos = playerPos.above(i);
            BlockState state = mc.level.getBlockState(checkPos);
            if (this.b(state, checkPos)) {
               hasBlocksInRange = true;
               break;
            }
         }

         if (!hasBlocksInRange) {
            return false;
         }

         for (int i = checkRange + 1; i <= checkRange + 2; i++) {
            BlockPos checkPos = playerPos.above(i);
            BlockState state = mc.level.getBlockState(checkPos);
            if (!this.a(state, checkPos)) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private boolean a(BlockState state, BlockPos pos) {
      if (state.isAir()) {
         return true;
      } else if (state.getBlock() == Blocks.WATER || state.getBlock() == Blocks.LAVA || !state.getFluidState().isEmpty()) {
         return true;
      } else if (state.getBlock() instanceof TransparentBlock
         || state.getBlock() instanceof GrowingPlantBodyBlock
         || state.getBlock() instanceof FlowerBlock
         || state.getBlock() instanceof TorchBlock
         || state.getBlock() instanceof RedstoneTorchBlock
         || state.getBlock() instanceof LeverBlock
         || state.getBlock() instanceof ButtonBlock) {
         return true;
      } else {
         return state.getBlock() != Blocks.GLASS
               && state.getBlock() != Blocks.GLASS_PANE
               && state.getBlock() != Blocks.ICE
               && state.getBlock() != Blocks.PACKED_ICE
               && state.getBlock() != Blocks.BLUE_ICE
               && state.getBlock() != Blocks.BARRIER
            ? !state.blocksMotion()
            : false;
      }
   }

   private boolean b(BlockState state, BlockPos pos) {
      if (state.isAir()) {
         return false;
      } else if (state.getBlock() == Blocks.WATER || state.getBlock() == Blocks.LAVA || !state.getFluidState().isEmpty()) {
         return false;
      } else {
         return state.blocksMotion()
            ? true
            : state.getBlock() == Blocks.GLASS
               || state.getBlock() == Blocks.GLASS_PANE
               || state.getBlock() == Blocks.ICE
               || state.getBlock() == Blocks.PACKED_ICE
               || state.getBlock() == Blocks.BLUE_ICE
               || state.getBlock() == Blocks.BARRIER;
      }
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (mc.player != null && mc.getConnection() != null) {
         if (!this.auto.getValue() && this.isOn() && !this.i) {
            this.i = true;
            this.b();
         }
      }
   }

   private void b() {
      if (this.useWindCharge.getValue() && this.c()) {
         this.j = this.windChargeDelay.getValueInt();
         if (this.j <= 0) {
            this.d();
         }
      } else {
         this.d();
      }
   }

   private boolean c() {
      if (mc.player == null) {
         return false;
      }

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

   private void d() {
      this.e();
      if (!this.auto.getValue()) {
         new Thread(() -> {
            try {
               Thread.sleep(10L);
            } catch (InterruptedException e) {
               e.printStackTrace();
            }

            if (this.isOn() && !this.auto.getValue()) {
               this.disable();
            }
         }).start();
      }
   }

   private void e() {
      if (mc.player != null && mc.getConnection() != null) {
         switch ((VClip.Mode)this.mode.getValue()) {
            case Glitch:
               this.f();
               break;
            case Teleport:
               this.g();
               break;
            case Jump:
               this.h();
               break;
            case SameCommand:
               this.i();
               break;
            case Tne:
               this.j();
         }
      }
   }

   private void f() {
      double posX = mc.player.getX();
      double posY = Math.round(mc.player.getY());
      double posZ = mc.player.getZ();
      boolean onGround = mc.player.onGround();
      mc.getConnection().send(new Pos(posX, posY, posZ, onGround, MovementPackets.horizontalCollision()));
      double halfY = 0.005;
      posY -= halfY;
      mc.player.setPos(posX, posY, posZ);
      mc.getConnection().send(new Pos(posX, posY, posZ, onGround, MovementPackets.horizontalCollision()));
      posY -= halfY * 300.0;
      mc.player.setPos(posX, posY, posZ);
      mc.getConnection().send(new Pos(posX, posY, posZ, onGround, MovementPackets.horizontalCollision()));
   }

   private void g() {
      mc.player.setPos(mc.player.getX(), mc.player.getY() + 3.0, mc.player.getZ());
      mc.getConnection().send(new Pos(mc.player.getX(), mc.player.getY(), mc.player.getZ(), true, MovementPackets.horizontalCollision()));
   }

   private void h() {
      mc.getConnection()
         .send(
            new Pos(
               mc.player.getX(),
               mc.player.getY() + 0.4199999868869781,
               mc.player.getZ(),
               false,
               MovementPackets.horizontalCollision()
            )
         );
      mc.getConnection()
         .send(
            new Pos(
               mc.player.getX(),
               mc.player.getY() + 0.7531999805212017,
               mc.player.getZ(),
               false,
               MovementPackets.horizontalCollision()
            )
         );
      mc.player.setPos(mc.player.getX(), mc.player.getY() + 1.0, mc.player.getZ());
      mc.getConnection().send(new Pos(mc.player.getX(), mc.player.getY(), mc.player.getZ(), true, MovementPackets.horizontalCollision()));
   }

   private void i() {
      double currentX = mc.player.getX();
      double currentY = mc.player.getY();
      double currentZ = mc.player.getZ();
      double height = this.sameCommandHeight.getValue();
      Vec3 targetPos = new Vec3(currentX, currentY + height, currentZ);
      TPUtils.newTeleport(targetPos);
      mc.player.setPos(targetPos.x, targetPos.y, targetPos.z);
   }

   private void j() {
      BlockPos playerPos = mc.player.blockPosition();
      BlockPos headPos = playerPos.above(2);
      List<BlockPos> candidatePositions = new ArrayList<>();

      for (int x = -1; x <= 1; x++) {
         for (int z = -1; z <= 1; z++) {
            if (x != 0 || z != 0) {
               BlockPos checkPos = headPos.offset(x, 0, z);
               if (this.a(checkPos)) {
                  candidatePositions.add(checkPos.above());
               }
            }
         }
      }

      if (this.a(headPos)) {
         candidatePositions.add(headPos.above());
      }

      for (BlockPos pos : candidatePositions) {
         if (!this.a(pos) && !this.a(pos.above()) && !this.a(pos.above(2))) {
            this.b(pos);
            this.disable();
            return;
         }
      }
   }

   private boolean a(BlockPos pos) {
      return !mc.level.isEmptyBlock(pos);
   }

   private void b(BlockPos pos) {
      if (!this.a(pos) && !this.a(pos.above()) && !this.a(pos.above(2))) {
         double x = pos.getX() + 0.5;
         double y = pos.getY();
         double z = pos.getZ() + 0.5;
         mc.player.setPos(x, y, z);
         mc.getConnection().send(new Pos(x, y, z, true, MovementPackets.horizontalCollision()));
      }
   }

   @Override
   public void onEnable() {
      this.g = 0;
      this.h = false;
      this.i = false;
      this.j = -1;
      if (!this.auto.getValue()) {
         ;
      }
   }

   @Override
   public void onDisable() {
      this.h = false;
      this.i = false;
      this.j = -1;
   }

   @Override
   public String getInfo() {
      return this.auto.getValue() ? "Auto" : this.mode.getValue().toString();
   }

   @Override
   public String flowerConfigClassId() {
      return "VClip";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.mode == setting) {
         return "mode";
      } else if (this.sameCommandHeight == setting) {
         return "sameCommandHeight";
      } else if (this.useWindCharge == setting) {
         return "useWindCharge";
      } else if (this.windChargeDelay == setting) {
         return "windChargeDelay";
      } else if (this.auto == setting) {
         return "auto";
      } else if (this.autoCheckRange == setting) {
         return "autoCheckRange";
      } else {
         return this.autoDelay == setting ? "autoDelay" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum Mode {
      Glitch,
      Teleport,
      Jump,
      SameCommand,
      Tne;
   }
}
