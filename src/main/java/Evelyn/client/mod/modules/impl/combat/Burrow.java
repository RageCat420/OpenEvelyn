package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.MoveEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.utils.combat.CombatUtil;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InputCompatibility;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.player.MovementPackets;
import Evelyn.client.api.utils.player.PacketInput;
import Evelyn.client.api.utils.world.BlockPosX;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.core.impl.CommandManager;
import Evelyn.client.core.impl.RotationManager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.client.AntiCheat;
import Evelyn.client.mod.modules.impl.exploit.Blink;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownExperienceBottle;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class Burrow extends Module {
   public static Burrow INSTANCE;
   private final EnumSetting<Burrow.RotateMode> enumSetting = this.add(new EnumSetting<>("RotateMode", Burrow.RotateMode.Bypass));
   private final EnumSetting<Burrow.LagBackMode> lagMode = this.add(new EnumSetting<>("LagMode", Burrow.LagBackMode.TrollHack));
   private final EnumSetting<Burrow.LagBackMode> aboveLagMode = this.add(new EnumSetting<>("MoveLagMode", Burrow.LagBackMode.Smart));
   private final List<BlockPos> list2 = new ArrayList<>();
   private final Timer timer = new Timer();
   private final Timer timer2 = new Timer();
   private final BooleanSetting disable = this.add(new BooleanSetting("Disable", true));
   private final BooleanSetting jumpDisable = this.add(new BooleanSetting("JumpDisable", true, () -> !this.disable.getValue()));
   private final SliderSetting delay = this.add(new SliderSetting("Delay", 500, 0, 1000, () -> !this.disable.getValue()));
   private final SliderSetting webTime = this.add(new SliderSetting("WebTime", 0, 0, 500));
   private final BooleanSetting enderChest = this.add(new BooleanSetting("EnderChest", true));
   private final SliderSetting cuicanHeight = this.add(
      new SliderSetting(
         "cancuiHeight",
         4.0,
         -10.0,
         10.0,
         0.1
      )
   );
   private final BooleanSetting antiLag = this.add(new BooleanSetting("AntiLag", false));
   private final BooleanSetting single = this.add(new BooleanSetting("SingleBlock", false));
   private final BooleanSetting detectMine = this.add(new BooleanSetting("DetectMining", false));
   private final BooleanSetting headFill = this.add(new BooleanSetting("HeadFill", false));
   private final BooleanSetting usingPause = this.add(new BooleanSetting("UsingPause", false));
   private final BooleanSetting down = this.add(new BooleanSetting("Down", true));
   private final BooleanSetting noSelfPos = this.add(new BooleanSetting("NoSelfPos", false));
   private final BooleanSetting packetPlace = this.add(new BooleanSetting("PacketPlace", true));
   private final BooleanSetting sound = this.add(new BooleanSetting("Sound", true));
   private final SliderSetting blocksPer = this.add(
      new SliderSetting(
         "BlocksPer",
         4.0,
         1.0,
         4.0,
         1.0
      )
   );
   private final BooleanSetting breakCrystal = this.add(new BooleanSetting("Break", true));
   private final BooleanSetting wait = this.add(new BooleanSetting("Wait", true, this.disable::getValue));
   private final BooleanSetting fakeMove = this.add(new BooleanSetting("FakeMove", true).setParent());
   private final BooleanSetting center = this.add(new BooleanSetting("AllowCenter", true, this.fakeMove::isOpen));
   private final SliderSetting preCorrect = this.add(
      new SliderSetting(
         "PreCorrect",
         0.25,
         0.0,
         1.0,
         0.001,
         this.fakeMove::isOpen
      )
   );
   private final SliderSetting sliderSetting = this.add(
      new SliderSetting(
         "MoveDis",
         0.25,
         0.0,
         1.0,
         0.001,
         this.fakeMove::isOpen
      )
   );
   private final SliderSetting moveDis2 = this.add(
      new SliderSetting(
         "MoveDis2",
         0.25,
         0.0,
         1.0,
         0.001,
         this.fakeMove::isOpen
      )
   );
   private final SliderSetting moveCorrect2 = this.add(
      new SliderSetting(
         "Correct",
         0.25,
         0.0,
         1.0,
         0.001,
         this.fakeMove::isOpen
      )
   );
   private final SliderSetting yOffset = this.add(
      new SliderSetting(
         "YOffset",
         0.01,
         0.0,
         1.0,
         0.001,
         this.fakeMove::isOpen
      )
   );
   private final BooleanSetting inventory = this.add(new BooleanSetting("InventorySwap", true));
   private final SliderSetting smartX = this.add(
      new SliderSetting(
         "SmartXZ",
         3.0,
         0.0,
         10.0,
         0.1,
         () -> this.lagMode.getValue() == Burrow.LagBackMode.Smart || this.aboveLagMode.getValue() == Burrow.LagBackMode.Smart
      )
   );
   private final SliderSetting smartUp = this.add(
      new SliderSetting(
         "SmartUp",
         3.0,
         0.0,
         10.0,
         0.1,
         () -> this.lagMode.getValue() == Burrow.LagBackMode.Smart || this.aboveLagMode.getValue() == Burrow.LagBackMode.Smart
      )
   );
   private final SliderSetting smartDown = this.add(
      new SliderSetting(
         "SmartDown",
         3.0,
         0.0,
         10.0,
         0.1,
         () -> this.lagMode.getValue() == Burrow.LagBackMode.Smart || this.aboveLagMode.getValue() == Burrow.LagBackMode.Smart
      )
   );
   private final SliderSetting smartDistance = this.add(
      new SliderSetting(
         "SmartDistance",
         2.0,
         0.0,
         10.0,
         0.1,
         () -> this.lagMode.getValue() == Burrow.LagBackMode.Smart || this.aboveLagMode.getValue() == Burrow.LagBackMode.Smart
      )
   );
   private int placedCount;
   private Vec3 vec2;
   private final EnumSetting<Burrow.FaceMode> face = this.add(new EnumSetting<>("FaceBurrow", Burrow.FaceMode.Off));
   private final BooleanSetting faceChest = this.add(new BooleanSetting("FaceEnderChest", true));
   private final BooleanSetting faceFast = this.add(new BooleanSetting("FaceFast", true));
   private final BurrowFace.Session faceRun = new BurrowFace.Session();

   public Burrow() {
      super("Burrow", Module.Category.Combat);
      this.placedCount = 0;
      this.setChinese("卡黑曜石");
      INSTANCE = this;
   }

   @EventListener
   public void onUpdate(ClientTickEvent event) {
      if ((!this.inventory.getValue() || EntityUtil.inInventory()) && event.isPost()) {
         if (!this.disable.getValue() && this.jumpDisable.getValue() && InputCompatibility.jumping(mc.player.input)) {
            this.disable();
            return;
         }

         if (FlowerClient.PLAYER.isInWeb(mc.player)) {
            this.timer2.reset();
            return;
         }

         if (this.usingPause.getValue() && mc.player.isUsingItem()) {
            return;
         }

         if (!this.timer2.passedMs(this.webTime.getValue())) {
            return;
         }

         if (!this.disable.getValue() && !this.faceRun.active() && !this.timer.passedMs(this.delay.getValue())) {
            return;
         }

         if (!mc.player.onGround()) {
            return;
         }

         if (this.antiLag.getValue() && !BlockUtil.canCollide(mc.player, new AABB(EntityUtil.getPlayerPos(true).below()))) {
            return;
         }

         if (this.face.getValue() != Burrow.FaceMode.Off) {
            if (!Blink.INSTANCE.isOn() || !Blink.INSTANCE.pauseModule.getValue()) {
               this.faceBurrow();
            }

            return;
         }

         if (this.single.getValue() && EntityUtil.isInsideBlock()) {
            if (this.disable.getValue()) {
               this.disable();
            }

            return;
         }

         if (Blink.INSTANCE.isOn() && Blink.INSTANCE.pauseModule.getValue()) {
            return;
         }

         if (this.faceRun.active() || this.fakeMove.getValue() && !this.headFill.getValue() && BurrowFace.cramped(mc.player, this.faceCells())) {
            this.faceBurrow();
            return;
         }

         int selectedSlot = mc.player.getInventory().getSelectedSlot();
         int burrowSlot = this.findBurrowBlockSlot();
         if (burrowSlot == -1) {
            CommandManager.sendMessageId("§4No block found.", this.hashCode() - 1);
            this.disable();
            return;
         }

         this.placedCount = 0;
         this.list2.clear();
         double singleValue = this.single.getValue() ? 0.0 : AntiCheat.getOffset();
         BlockPosX pos6 = new BlockPosX(mc.player.getX() + singleValue, mc.player.getY() + 0.5, mc.player.getZ() + singleValue);
         BlockPosX pos3 = new BlockPosX(mc.player.getX() - singleValue, mc.player.getY() + 0.5, mc.player.getZ() + singleValue);
         BlockPosX pos9 = new BlockPosX(mc.player.getX() + singleValue, mc.player.getY() + 0.5, mc.player.getZ() - singleValue);
         BlockPosX pos4 = new BlockPosX(mc.player.getX() - singleValue, mc.player.getY() + 0.5, mc.player.getZ() - singleValue);
         BlockPosX pos7 = new BlockPosX(mc.player.getX() + singleValue, mc.player.getY() + 1.5, mc.player.getZ() + singleValue);
         BlockPosX pos5 = new BlockPosX(mc.player.getX() - singleValue, mc.player.getY() + 1.5, mc.player.getZ() + singleValue);
         BlockPosX pos2 = new BlockPosX(mc.player.getX() + singleValue, mc.player.getY() + 1.5, mc.player.getZ() - singleValue);
         BlockPosX pos11 = new BlockPosX(mc.player.getX() - singleValue, mc.player.getY() + 1.5, mc.player.getZ() - singleValue);
         BlockPosX pos13 = new BlockPosX(mc.player.getX() + singleValue, mc.player.getY() - 1.0, mc.player.getZ() + singleValue);
         BlockPosX pos10 = new BlockPosX(mc.player.getX() - singleValue, mc.player.getY() - 1.0, mc.player.getZ() + singleValue);
         BlockPosX pos14 = new BlockPosX(mc.player.getX() + singleValue, mc.player.getY() - 1.0, mc.player.getZ() - singleValue);
         BlockPosX pos8 = new BlockPosX(mc.player.getX() - singleValue, mc.player.getY() - 1.0, mc.player.getZ() - singleValue);
         BlockPos pos12 = EntityUtil.getPlayerPos(true);
         boolean headBlocked = false;
         if (!this.canPlaceAt(pos6) && !this.canPlaceAt(pos3) && !this.canPlaceAt(pos9) && !this.canPlaceAt(pos4)) {
            boolean headFill2 = !this.headFill.getValue() || !this.canPlaceAt(pos7) && !this.canPlaceAt(pos5) && !this.canPlaceAt(pos2) && !this.canPlaceAt(pos11);
            boolean down2 = !this.down.getValue() || !this.canPlaceAt(pos13) && !this.canPlaceAt(pos10) && !this.canPlaceAt(pos14) && !this.canPlaceAt(pos8);
            if (headFill2) {
               if (down2) {
                  if (!this.wait.getValue() && this.disable.getValue()) {
                     this.disable();
                  }

                  return;
               }
            } else {
               headBlocked = true;
            }
         }

         boolean fakeMoved = false;
         BlockPos pos = EntityUtil.getPlayerPos(true).above(2);
         boolean enumSetting2 = this.enumSetting.getValue() == Burrow.RotateMode.Normal;
         CombatUtil.attackCrystal(pos6, enumSetting2, false);
         CombatUtil.attackCrystal(pos3, enumSetting2, false);
         CombatUtil.attackCrystal(pos9, enumSetting2, false);
         CombatUtil.attackCrystal(pos4, enumSetting2, false);
         if (!headBlocked
            && !mc.player.isVisuallyCrawling()
            && !this.isHeadSpaceBlocked(pos)
            && !this.isHeadSpaceBlocked(pos.offset(1, 0, 0))
            && !this.isHeadSpaceBlocked(pos.offset(-1, 0, 0))
            && !this.isHeadSpaceBlocked(pos.offset(0, 0, 1))
            && !this.isHeadSpaceBlocked(pos.offset(0, 0, -1))
            && !this.isHeadSpaceBlocked(pos.offset(1, 0, -1))
            && !this.isHeadSpaceBlocked(pos.offset(-1, 0, -1))
            && !this.isHeadSpaceBlocked(pos.offset(1, 0, 1))
            && !this.isHeadSpaceBlocked(pos.offset(-1, 0, 1))) {
            mc.getConnection()
               .send(new Pos(mc.player.getX(), mc.player.getY() + 0.4199999868869781, mc.player.getZ(), false, MovementPackets.horizontalCollision()));
            mc.getConnection()
               .send(new Pos(mc.player.getX(), mc.player.getY() + 0.7531999805212017, mc.player.getZ(), false, MovementPackets.horizontalCollision()));
            mc.getConnection()
               .send(new Pos(mc.player.getX(), mc.player.getY() + 0.9999957640154541, mc.player.getZ(), false, MovementPackets.horizontalCollision()));
            mc.getConnection()
               .send(new Pos(mc.player.getX(), mc.player.getY() + 1.1661092609382138, mc.player.getZ(), false, MovementPackets.horizontalCollision()));
            this.vec2 = new Vec3(mc.player.getX(), mc.player.getY() + 1.1661092609382138, mc.player.getZ());
         } else {
            fakeMoved = true;
            if (!this.fakeMove.getValue()) {
               if (!this.wait.getValue() && this.disable.getValue()) {
                  this.disable();
               }

               return;
            }

            if (!this.tryFakeMoveToOffset()) {
               return;
            }
         }

         this.timer.reset();
         this.selectBlockSlot(burrowSlot, selectedSlot);
         if (this.enumSetting.getValue() == Burrow.RotateMode.Bypass) {
            if (fakeMoved) {
               float[] array = RotationManager.getRotation(this.vec2.add(0.0, mc.player.getEyeHeight(mc.player.getPose()), 0.0), mc.player.position());
               FlowerClient.ROTATION.snapAt(array[0], array[1]);
            } else {
               FlowerClient.ROTATION.snapAt(FlowerClient.ROTATION.rotationYaw, 90.0F);
            }
         }

         this.tryPlaceBlock(pos12, enumSetting2);
         this.tryPlaceBlock(pos6, enumSetting2);
         this.tryPlaceBlock(pos3, enumSetting2);
         this.tryPlaceBlock(pos9, enumSetting2);
         this.tryPlaceBlock(pos4, enumSetting2);
         if (this.down.getValue()) {
            this.tryPlaceBlock(pos13, enumSetting2);
            this.tryPlaceBlock(pos10, enumSetting2);
            this.tryPlaceBlock(pos14, enumSetting2);
            this.tryPlaceBlock(pos8, enumSetting2);
         }

         if (this.headFill.getValue() && fakeMoved) {
            this.tryPlaceBlock(pos7, enumSetting2);
            this.tryPlaceBlock(pos5, enumSetting2);
            this.tryPlaceBlock(pos2, enumSetting2);
            this.tryPlaceBlock(pos11, enumSetting2);
         }

         this.restoreSlot(burrowSlot, selectedSlot);
         if (this.inventory.getValue()) {
            EntityUtil.syncInventory();
         }

         this.lagBack(fakeMoved ? this.aboveLagMode.getValue() : this.lagMode.getValue());
         if (this.disable.getValue()) {
            this.disable();
         }
      }
   }

   private boolean tryFakeMoveToOffset() {
      double[] offsets = new double[]{
         1.0, 0.0, -1.0
      };
      List<BlockPos> offList = new ArrayList<>();
      BlockPos playerPos = mc.player.blockPosition();

      for (double x : offsets) {
         for (double z : offsets) {
            offList.add(new BlockPosX(mc.player.getX() + x, mc.player.getY(), mc.player.getZ() + z));
         }
      }

      for (BlockPos offPos : offList) {
         if (this.intersectsPlayer(offPos) && !BlockUtil.canReplace(offPos) && (!this.headFill.getValue() || !BlockUtil.canReplace(offPos.above()))) {
            this.sendMoveToward(offPos);
            return true;
         }
      }

      List<BlockPos> pos = new ArrayList<>();

      for (BlockPos offPosx : offList) {
         if (!playerPos.equals(offPosx) && this.intersectsPlayer(offPosx) && this.isDoubleEmpty(offPosx)) {
            pos.add(offPosx);
         }
      }

      if (!pos.isEmpty()) {
         double dis = 10.0;
         BlockPos target = null;

         for (BlockPos p : pos) {
            double distance = mc.player
               .position()
               .distanceTo(p.getCenter().add(0.0, -0.5, 0.0));
            if (distance < dis || target == null) {
               target = p;
               dis = distance;
            }
         }

         this.sendMoveToward(target);
         return true;
      } else {
         for (BlockPos offPosxx : offList) {
            if (!playerPos.equals(offPosxx) && this.intersectsPlayer(offPosxx)) {
               pos.add(offPosxx);
            }
         }

         if (!pos.isEmpty()) {
            double dis = 10.0;
            BlockPos target = null;

            for (BlockPos px : pos) {
               double distance = mc.player
                  .position()
                  .distanceTo(px.getCenter().add(0.0, -0.5, 0.0));
               if (distance < dis || target == null) {
                  target = px;
                  dis = distance;
               }
            }

            this.sendMoveToward(target);
            return true;
         } else {
            if (!this.center.getValue()) {
               return false;
            }

            offList.clear();
            offList.add(new BlockPosX(mc.player.getX() + 1.0, mc.player.getY(), mc.player.getZ()));
            offList.add(new BlockPosX(mc.player.getX() - 1.0, mc.player.getY(), mc.player.getZ()));
            offList.add(new BlockPosX(mc.player.getX(), mc.player.getY(), mc.player.getZ() - 1.0));
            offList.add(new BlockPosX(mc.player.getX(), mc.player.getY(), mc.player.getZ() + 1.0));

            for (BlockPos offPosxxx : offList) {
               if (this.isDoubleEmpty(offPosxxx)) {
                  this.sendMoveToward(offPosxxx);
                  return true;
               }
            }

            if (!this.wait.getValue() && this.disable.getValue()) {
               this.disable();
            }

            return false;
         }
      }
   }

   private void tryPlaceBlock(BlockPos pos, boolean rotate) {
      if (this.canPlaceAt(pos) && !this.list2.contains(pos) && this.placedCount < this.blocksPer.getValueInt()) {
         this.list2.add(pos);
         Direction side;
         if ((side = BlockUtil.getPlaceSide(pos)) == null) {
            return;
         }

         this.placedCount++;
         BlockUtil.placedPos.add(pos);
         if (this.sound.getValue()) {
            mc.level.playSound(mc.player, pos, SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 1.0F, 0.8F);
         }

         this.clickBlock(pos.relative(side), side.getOpposite(), rotate, InteractionHand.MAIN_HAND, this.packetPlace.getValue());
      }
   }

   public void clickBlock(BlockPos pos, Direction side, boolean rotate, InteractionHand hand, boolean packet) {
      Vec3 directionVec = new Vec3(
         pos.getX() + 0.5 + side.getStepX() * 0.5,
         pos.getY() + 0.5 + side.getStepY() * 0.5,
         pos.getZ() + 0.5 + side.getStepZ() * 0.5
      );
      if (rotate) {
         float[] angle = RotationManager.getRotation(
            this.vec2.add(0.0, mc.player.getEyeHeight(mc.player.getPose()), 0.0), directionVec
         );
         FlowerClient.ROTATION.snapAt(angle[0], angle[1]);
      }

      EntityUtil.swingHand(hand, AntiCheat.INSTANCE.interactSwing.getValue());
      BlockHitResult result = new BlockHitResult(directionVec, side, pos, false);
      if (packet) {
         Module.sendSequencedPacket(id -> new ServerboundUseItemOnPacket(hand, result, id));
      } else {
         mc.gameMode.useItemOn(mc.player, hand, result);
      }

      if (rotate) {
         FlowerClient.ROTATION.snapBack();
      }
   }

   private void selectBlockSlot(int blockSlot, int baseSlot) {
      if (!this.inventory.getValue()) {
         InventoryUtil.switchToSlot(blockSlot);
      } else if (blockSlot >= 36) {
         InventoryUtil.switchToSlot(blockSlot - 36);
      } else {
         mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, blockSlot, baseSlot, ContainerInput.SWAP, mc.player);
         mc.player.getInventory().tick();
      }
   }

   private void restoreSlot(int blockSlot, int baseSlot) {
      if (this.inventory.getValue() && blockSlot < 36) {
         mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, blockSlot, baseSlot, ContainerInput.SWAP, mc.player);
         mc.player.getInventory().tick();
      } else {
         InventoryUtil.switchToSlot(baseSlot);
      }
   }

   private void sendMoveToward(BlockPos offPos) {
      double targetX = offPos.getX() + 0.5;
      double targetZ = offPos.getZ() + 0.5;
      double x = mc.player.getX();
      double z = mc.player.getZ();
      double y = mc.player.getY() + this.yOffset.getValue();
      double xDiff = Math.abs(x - targetX);
      double zDiff = Math.abs(z - targetZ);
      double moveDis = this.preCorrect.getValue();
      if (moveDis > 0.0) {
         if (xDiff >= moveDis) {
            if (x > targetX) {
               x -= moveDis;
            } else {
               x += moveDis;
            }

            mc.player.connection.send(new Pos(x, y, z, false, MovementPackets.horizontalCollision()));
         }

         if (zDiff >= moveDis) {
            if (z > targetZ) {
               z -= moveDis;
            } else {
               z += moveDis;
            }

            mc.player.connection.send(new Pos(x, y, z, false, MovementPackets.horizontalCollision()));
         }
      }

      xDiff = Math.abs(x - targetX);
      zDiff = Math.abs(z - targetZ);
      moveDis = this.sliderSetting.getValue();
      if (moveDis > 0.0) {
         while (xDiff > moveDis) {
            if (x > targetX) {
               x -= moveDis;
            } else {
               x += moveDis;
            }

            mc.player.connection.send(new Pos(x, y, z, false, MovementPackets.horizontalCollision()));
            xDiff = Math.abs(x - targetX);
         }

         while (zDiff > moveDis) {
            if (z > targetZ) {
               z -= moveDis;
            } else {
               z += moveDis;
            }

            mc.player.connection.send(new Pos(x, y, z, false, MovementPackets.horizontalCollision()));
            zDiff = Math.abs(z - targetZ);
         }
      }

      moveDis = this.moveDis2.getValue();
      if (moveDis > 0.0) {
         while (xDiff > moveDis) {
            if (x > targetX) {
               x -= moveDis;
            } else {
               x += moveDis;
            }

            mc.player.connection.send(new Pos(x, y, z, false, MovementPackets.horizontalCollision()));
            xDiff = Math.abs(x - targetX);
         }

         while (zDiff > moveDis) {
            if (z > targetZ) {
               z -= moveDis;
            } else {
               z += moveDis;
            }

            mc.player.connection.send(new Pos(x, y, z, false, MovementPackets.horizontalCollision()));
            zDiff = Math.abs(z - targetZ);
         }
      }

      moveDis = this.moveCorrect2.getValue();
      if (moveDis > 0.0) {
         if (xDiff >= moveDis) {
            if (x > targetX) {
               x -= moveDis;
            } else {
               x += moveDis;
            }

            mc.player.connection.send(new Pos(x, y, z, false, MovementPackets.horizontalCollision()));
         }

         if (zDiff >= moveDis) {
            if (z > targetZ) {
               z -= moveDis;
            } else {
               z += moveDis;
            }

            mc.player.connection.send(new Pos(x, y, z, false, MovementPackets.horizontalCollision()));
         }
      }

      this.vec2 = new Vec3(x, y, z);
   }

   private boolean isDoubleEmpty(BlockPos pos) {
      return mc.level.isEmptyBlock(pos) && mc.level.isEmptyBlock(pos.above());
   }

   private boolean canPlaceAt(BlockPos pos) {
      if (this.noSelfPos.getValue() && pos.equals(EntityUtil.getPlayerPos(true))) {
         return false;
      } else if (BlockUtil.getPlaceSide(pos) == null) {
         return false;
      } else if (!BlockUtil.canReplace(pos)) {
         return false;
      } else {
         return this.detectMine.getValue() && FlowerClient.BREAK.isMining(pos) ? false : !this.hasBlockingEntity(pos);
      }
   }

   private boolean hasBlockingEntity(BlockPos pos) {
      for (Entity entity : BlockUtil.getEntities(new AABB(pos))) {
         if (entity != mc.player
            && entity.isAlive()
            && !(entity instanceof ItemEntity)
            && !(entity instanceof ExperienceOrb)
            && !(entity instanceof ThrownExperienceBottle)
            && !(entity instanceof Arrow)
            && (!(entity instanceof EndCrystal) || !this.breakCrystal.getValue())) {
            return true;
         }
      }

      return false;
   }

   private boolean intersectsPlayer(BlockPos pos) {
      return mc.player.getBoundingBox().intersects(new AABB(pos));
   }

   private boolean isHeadSpaceBlocked(BlockPos pos) {
      return (BlockUtil.canCollide(mc.player, new AABB(pos)) || BlockUtil.getBlock(pos) == Blocks.COBWEB) && this.intersectsPlayer(pos.below(2));
   }

   private int findBurrowBlockSlot() {
      if (this.inventory.getValue()) {
         return InventoryUtil.findBlockInventorySlot(Blocks.OBSIDIAN) == -1 && this.enderChest.getValue()
            ? InventoryUtil.findBlockInventorySlot(Blocks.ENDER_CHEST)
            : InventoryUtil.findBlockInventorySlot(Blocks.OBSIDIAN);
      } else {
         return InventoryUtil.findBlock(Blocks.OBSIDIAN) == -1 && this.enderChest.getValue()
            ? InventoryUtil.findBlock(Blocks.ENDER_CHEST)
            : InventoryUtil.findBlock(Blocks.OBSIDIAN);
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "Burrow";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.enumSetting == setting) {
         return "rotate";
      } else if (this.lagMode == setting) {
         return "lagMode";
      } else if (this.aboveLagMode == setting) {
         return "aboveLagMode";
      } else if (this.disable == setting) {
         return "disable";
      } else if (this.jumpDisable == setting) {
         return "jumpDisable";
      } else if (this.delay == setting) {
         return "delay";
      } else if (this.webTime == setting) {
         return "webTime";
      } else if (this.enderChest == setting) {
         return "enderChest";
      } else if (this.cuicanHeight == setting) {
         return "cuicanHeight";
      } else if (this.antiLag == setting) {
         return "antiLag";
      } else if (this.single == setting) {
         return "single";
      } else if (this.detectMine == setting) {
         return "detectMine";
      } else if (this.headFill == setting) {
         return "headFill";
      } else if (this.usingPause == setting) {
         return "usingPause";
      } else if (this.down == setting) {
         return "down";
      } else if (this.noSelfPos == setting) {
         return "noSelfPos";
      } else if (this.packetPlace == setting) {
         return "packetPlace";
      } else if (this.sound == setting) {
         return "sound";
      } else if (this.blocksPer == setting) {
         return "blocksPer";
      } else if (this.breakCrystal == setting) {
         return "breakCrystal";
      } else if (this.wait == setting) {
         return "wait";
      } else if (this.fakeMove == setting) {
         return "fakeMove";
      } else if (this.center == setting) {
         return "center";
      } else if (this.preCorrect == setting) {
         return "preCorrect";
      } else if (this.sliderSetting == setting) {
         return "moveDis";
      } else if (this.moveDis2 == setting) {
         return "moveDis2";
      } else if (this.moveCorrect2 == setting) {
         return "moveCorrect2";
      } else if (this.yOffset == setting) {
         return "yOffset";
      } else if (this.inventory == setting) {
         return "inventory";
      } else if (this.smartX == setting) {
         return "smartX";
      } else if (this.smartUp == setting) {
         return "smartUp";
      } else if (this.smartDown == setting) {
         return "smartDown";
      } else if (this.smartDistance == setting) {
         return "smartDistance";
      } else if (this.face == setting) {
         return "face";
      } else if (this.faceChest == setting) {
         return "faceChest";
      } else {
         return this.faceFast == setting ? "faceFast" : super.flowerConfigSettingFieldId(setting);
      }
   }

   private void lagBack(Burrow.LagBackMode lagBackMode) {
      switch (lagBackMode) {
         case Smart:
            ArrayList<BlockPos> list = new ArrayList<>();

            for (double smartXValue2 = mc.player.position().x() - this.smartX.getValue(); smartXValue2 < mc.player.position().x() + this.smartX.getValue(); smartXValue2++) {
               for (double smartXValue = mc.player.position().z() - this.smartX.getValue(); smartXValue < mc.player.position().z() + this.smartX.getValue(); smartXValue++) {
                  for (double smartDownValue = mc.player.position().y() - this.smartDown.getValue(); smartDownValue < mc.player.position().y() + this.smartUp.getValue(); smartDownValue++) {
                     list.add(new BlockPosX(smartXValue2, smartDownValue, smartXValue));
                  }
               }
            }

            double bestDistanceSqr = 0.0;
            BlockPos pos = null;

            for (BlockPos pos2 : list) {
               if (this.isDoubleEmpty(pos2)
                  && !(Mth.sqrt((float)mc.player.distanceToSqr(pos2.getCenter().add(0.0, -0.5, 0.0))) < this.smartDistance.getValue())
                  && (pos == null || mc.player.distanceToSqr(pos2.getCenter()) < bestDistanceSqr)) {
                  pos = pos2;
                  bestDistanceSqr = mc.player.distanceToSqr(pos2.getCenter());
               }
            }

            if (pos != null) {
               mc.getConnection().send(new Pos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, false, MovementPackets.horizontalCollision()));
            }
            break;
         case Invalid:
            for (int index = 0; index < 20; index++) {
               mc.getConnection().send(new Pos(mc.player.getX(), mc.player.getY() + 1337.0, mc.player.getZ(), false, MovementPackets.horizontalCollision()));
            }
            break;
         case TrollHack:
            mc.getConnection()
               .send(new Pos(mc.player.getX(), mc.player.getY() + 2.3400880035762786, mc.player.getZ(), false, MovementPackets.horizontalCollision()));
            break;
         case ToVoid:
            mc.getConnection().send(new Pos(mc.player.getX(), -70.0, mc.player.getZ(), false, MovementPackets.horizontalCollision()));
            break;
         case CuiCan:
            mc.player
               .connection
               .send(new Pos(mc.player.getX(), mc.player.getY() - this.cuicanHeight.getValue(), mc.player.getZ(), false, MovementPackets.horizontalCollision()));
            break;
         case ToVoid2:
            mc.getConnection().send(new Pos(mc.player.getX(), -7.0, mc.player.getZ(), false, MovementPackets.horizontalCollision()));
            break;
         case Normal:
            mc.getConnection().send(new Pos(mc.player.getX(), mc.player.getY() + 1.9, mc.player.getZ(), false, MovementPackets.horizontalCollision()));
            break;
         case Rotation:
            mc.getConnection().send(new Rot(-180.0F, -90.0F, false, MovementPackets.horizontalCollision()));
            mc.getConnection().send(new Rot(180.0F, 90.0F, false, MovementPackets.horizontalCollision()));
            break;
         case Fly:
            mc.getConnection()
               .send(new Pos(mc.player.getX(), mc.player.getY() + 1.16610926093821, mc.player.getZ(), false, MovementPackets.horizontalCollision()));
            mc.getConnection()
               .send(new Pos(mc.player.getX(), mc.player.getY() + 1.170005801788139, mc.player.getZ(), false, MovementPackets.horizontalCollision()));
            mc.getConnection()
               .send(new Pos(mc.player.getX(), mc.player.getY() + 1.2426308013947485, mc.player.getZ(), false, MovementPackets.horizontalCollision()));
            mc.getConnection()
               .send(new Pos(mc.player.getX(), mc.player.getY() + 2.3400880035762786, mc.player.getZ(), false, MovementPackets.horizontalCollision()));
            mc.getConnection()
               .send(new Pos(mc.player.getX(), mc.player.getY() + 2.640088003576279, mc.player.getZ(), false, MovementPackets.horizontalCollision()));
            break;
         case Glide:
            mc.getConnection().send(new Pos(mc.player.getX(), mc.player.getY() + 1.1001, mc.player.getZ(), false, MovementPackets.horizontalCollision()));
            mc.getConnection().send(new Pos(mc.player.getX(), mc.player.getY() + 1.0605, mc.player.getZ(), false, MovementPackets.horizontalCollision()));
            mc.getConnection().send(new Pos(mc.player.getX(), mc.player.getY() + 1.0802, mc.player.getZ(), false, MovementPackets.horizontalCollision()));
            mc.getConnection().send(new Pos(mc.player.getX(), mc.player.getY() + 1.1127, mc.player.getZ(), false, MovementPackets.horizontalCollision()));
      }
   }

   private void faceBurrow() {
      long now = System.currentTimeMillis();
      int faceValue = this.face.getValue() != Burrow.FaceMode.Off && !mc.player.isVisuallyCrawling() ? (this.face.getValue() == Burrow.FaceMode.H1 ? 2 : 3) : 1;
      Vec3 vec = mc.player.position();
      BurrowFace.WorldCells worldCells = this.faceCells();
      AABB box = mc.player.getBoundingBox();
      boolean allLayersPresent = true;

      for (int index = 0; index < faceValue; index++) {
         if (BurrowFace.missing(vec, box, index, worldCells) != 0) {
            allLayersPresent = false;
         }
      }

      int latency = BurrowFace.ping(mc.player);
      int faceRun2 = this.faceRun.poll(worldCells, vec, now, BurrowFace.timeout(latency), allLayersPresent, latency);
      if (faceRun2 != 0) {
         if (faceRun2 == 3) {
            this.endFace("面部卡位：你被移出了原来的位置，已停止", now);
         } else if (faceRun2 == 2) {
            this.endFace(BurrowFace.report(vec, mc.player.getBoundingBox(), faceValue, worldCells, "服务器没有接受放置"), now);
         } else {
            double eyeHeight = mc.player.getEyeHeight();
            int eyeLayerIndex = BurrowFace.eyeLayer(vec, eyeHeight);
            BurrowFace.Steps steps = new BurrowFace.Steps(this.preCorrect.getValue(), this.sliderSetting.getValue(), this.moveDis2.getValue(), this.moveCorrect2.getValue(), this.yOffset.getValue());
            BurrowFace.Plan plan2 = BurrowFace.plan(
               vec,
               mc.player.getBoundingBox(),
               eyeHeight,
               faceValue,
               worldCells,
               steps,
               this.blocksPer.getValueInt(),
               this.faceRun.attempt(),
               this.faceFast.getValue() && this.faceRun.fast(now)
            );
            if (plan2.done()) {
               this.endFace(null, now);
            } else if (plan2.failure() != null) {
               this.endFace(BurrowFace.report(vec, mc.player.getBoundingBox(), faceValue, worldCells, plan2.failure()), now);
            } else {
               int selectedSlot = mc.player.getInventory().getSelectedSlot();
               int burrowBlockSlot = this.findBurrowBlockSlot();
               byte enderChestSlot = -1;
               if (this.faceChest.getValue()) {
                  enderChestSlot = (byte)(this.inventory.getValue() ? InventoryUtil.findBlockInventorySlot(Blocks.ENDER_CHEST) : InventoryUtil.findBlock(Blocks.ENDER_CHEST));
               }

               if (burrowBlockSlot == -1 && enderChestSlot == -1) {
                  this.endFace("§4No block found.", now);
               } else {
                  if (burrowBlockSlot == -1) {
                     burrowBlockSlot = enderChestSlot;
                  }

                  boolean enumSetting2 = this.enumSetting.getValue() == Burrow.RotateMode.Normal;
                  if (this.breakCrystal.getValue()) {
                     for (BurrowFace.Target target : plan2.targets()) {
                        CombatUtil.attackCrystal(target.pos(), enumSetting2, false);
                     }
                  }

                  mc.player.setDeltaMovement(0.0, mc.player.getDeltaMovement().y, 0.0);
                  this.vec2 = vec;
                  this.timer.reset();
                  int currentSlot = -1;
                  int pathIndex = 0;
                  boolean rotationApplied = false;
                  ArrayList list = new ArrayList(4);

                  for (BurrowFace.Target target2 : plan2.targets()) {
                     int count = target2.after() < 0 ? plan2.path().size() : target2.after();
                     if (pathIndex < count) {
                        rotationApplied = false;
                     }

                     while (pathIndex < count) {
                        this.vec2 = plan2.path().get(pathIndex);
                        mc.getConnection().send(new Pos(this.vec2.x, this.vec2.y, this.vec2.z, false, MovementPackets.horizontalCollision()));
                        pathIndex++;
                     }

                     if (!rotationApplied && this.enumSetting.getValue() == Burrow.RotateMode.Bypass) {
                        if (target2.layer() == 0 && this.vec2.x == vec.x && this.vec2.z == vec.z) {
                           FlowerClient.ROTATION.snapAt(FlowerClient.ROTATION.rotationYaw, 90.0F);
                        } else {
                           float[] array = RotationManager.getRotation(this.vec2.add(0.0, eyeHeight, 0.0), target2.hit());
                           FlowerClient.ROTATION.snapAt(array[0], array[1]);
                        }
                     }

                     rotationApplied = true;
                     int targetBlockSlot = enderChestSlot == -1 ? burrowBlockSlot : (target2.layer() == eyeLayerIndex ? enderChestSlot : (target2.layer() != 0 && currentSlot != -1 ? currentSlot : burrowBlockSlot));
                     if (targetBlockSlot != currentSlot) {
                        if (currentSlot != -1) {
                           this.restoreSlot(currentSlot, selectedSlot);
                        }

                        this.selectBlockSlot(targetBlockSlot, selectedSlot);
                        currentSlot = targetBlockSlot;
                     }

                     BlockPos pos2 = target2.pos().relative(target2.side());
                     boolean contains2 = (target2.sneak() || list.contains(pos2)) && !mc.player.isShiftKeyDown();
                     if (targetBlockSlot == enderChestSlot) {
                        list.add(target2.pos());
                     }

                     BlockUtil.placedPos.add(target2.pos());
                     if (this.sound.getValue()) {
                        mc.level.playSound(mc.player, target2.pos(), SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 1.0F, 0.8F);
                     }

                     if (contains2) {
                        mc.getConnection().send(new ServerboundPlayerInputPacket(PacketInput.withSneak(mc.player.input.keyPresses, true)));
                     }

                     this.clickBlock(pos2, target2.side().getOpposite(), enumSetting2, InteractionHand.MAIN_HAND, contains2 || this.packetPlace.getValue());
                     if (contains2) {
                        mc.getConnection().send(new ServerboundPlayerInputPacket(PacketInput.withSneak(mc.player.input.keyPresses, false)));
                     }
                  }

                  this.restoreSlot(currentSlot, selectedSlot);
                  if (this.inventory.getValue()) {
                     EntityUtil.syncInventory();
                  }

                  if (!plan2.path().isEmpty()) {
                     this.lagBack(plan2.jump() ? this.lagMode.getValue() : this.aboveLagMode.getValue());
                  }

                  this.faceRun.sent(plan2.targets(), vec, now);
               }
            }
         }
      }
   }

   private BurrowFace.WorldCells faceCells() {
      return new BurrowFace.WorldCells(mc.player, EntityUtil.getPlayerPos(true), this.breakCrystal.getValue(), this.detectMine.getValue(), this.noSelfPos.getValue());
   }

   private void endFace(String text, long timestamp) {
      boolean wasReleased = this.faceRun.released();
      if (text != null && this.faceRun.say(text, timestamp)) {
         CommandManager.sendMessageId(text, this.hashCode() - 2);
      }

      this.faceRun.reset();
      this.timer.reset();
      if (wasReleased || this.disable.getValue() && (text == null || !this.wait.getValue())) {
         this.disable();
      }
   }

   @EventListener
   public void onCorrection(PacketEvent.MainReceive mainReceive) {
      if (this.faceRun.active() && mainReceive.getPacket() instanceof ClientboundPlayerPositionPacket) {
         this.faceRun.answered(System.currentTimeMillis());
      }
   }

   @EventListener
   public void onMove(MoveEvent event) {
      if (this.faceRun.frozen(System.currentTimeMillis())) {
         event.setX(0.0);
         event.setZ(0.0);
      }
   }

   @Override
   public void onEnable() {
      this.faceRun.reset();
   }

   @Override
   public void toggle() {
      if ((this.face.getValue() != Burrow.FaceMode.Off || this.faceRun.active()) && this.getBindSetting().isHoldEnable() && this.getBindSetting().holding) {
         if (this.faceRun.active() && this.isOn()) {
            this.faceRun.release();
         } else if (this.isOn()) {
            this.disable();
         }
      } else {
         super.toggle();
      }
   }

   private enum FaceMode {
      Off,
      H1,
      H1H2;
   }

   private enum LagBackMode {
      Smart,
      Invalid,
      TrollHack,
      ToVoid,
      CuiCan,
      ToVoid2,
      Normal,
      Rotation,
      Fly,
      Glide;
   }

   private enum RotateMode {
      Bypass,
      Normal,
      None;
   }
}
