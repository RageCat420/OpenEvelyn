package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.MoveEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.RotationEvent;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InputCompatibility;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.player.MovementUtil;
import Evelyn.client.api.utils.world.BlockPosX;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.core.impl.CommandManager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.exploit.Blink;
import Evelyn.client.mod.modules.impl.movement.ElytraFlight;
import Evelyn.client.mod.modules.impl.movement.Velocity;
import Evelyn.client.mod.modules.impl.player.SpeedMine;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.enums.Timing;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.util.Objects;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public class Surround extends Module {
   public static Surround INSTANCE;
   public final EnumSetting<Surround.Page> page = this.add(new EnumSetting<>("Page", Surround.Page.General));
   public final SliderSetting placeDelay = this.add(new SliderSetting("PlaceDelay", 50, 0, 500, () -> this.page.is(Surround.Page.General)));
   private final BooleanSetting mineDownward = this.add(new BooleanSetting("MineDownward", false, () -> this.page.is(Surround.Page.General)));
   public final BooleanSetting extend = this.add(new BooleanSetting("Extend", true, () -> this.page.is(Surround.Page.General))).setParent();
   public final BooleanSetting onlySelf = this.add(new BooleanSetting("OnlySelf", false, () -> this.page.is(Surround.Page.General) && this.extend.isOpen()));
   public final BooleanSetting inAir = this.add(new BooleanSetting("InAir", true, () -> this.page.is(Surround.Page.Check)));
   private final Timer timer = new Timer();
   private final SliderSetting blocksPer = this.add(new SliderSetting("BlocksPer", 1, 1, 8, () -> this.page.is(Surround.Page.General)));
   private final BooleanSetting packetPlace = this.add(new BooleanSetting("PacketPlace", true, () -> this.page.is(Surround.Page.General)));
   private final EnumSetting<Timing> timing = this.add(new EnumSetting<>("Timing", Timing.All, () -> this.page.is(Surround.Page.General)));
   private final BooleanSetting breakCrystal = this.add(new BooleanSetting("Break", true, () -> this.page.is(Surround.Page.General)).setParent());
   private final BooleanSetting eatPause = this.add(new BooleanSetting("EatingPause", true, () -> this.page.is(Surround.Page.General) && this.breakCrystal.isOpen()));
   private final BooleanSetting center = this.add(new BooleanSetting("Center", true, () -> this.page.is(Surround.Page.General)));
   private final BooleanSetting inventory = this.add(new BooleanSetting("InventorySwap", true, () -> this.page.is(Surround.Page.General)));
   private final BooleanSetting enderChest = this.add(new BooleanSetting("EnderChest", true, () -> this.page.is(Surround.Page.General)));
   private final BooleanSetting rotate = this.add(new BooleanSetting("Rotate", true, () -> this.page.getValue() == Surround.Page.Rotate));
   private final BooleanSetting yawStep = this.add(
      new BooleanSetting("YawStep", false, () -> this.rotate.isOpen() && this.page.getValue() == Surround.Page.Rotate).setParent()
   );
   private final BooleanSetting whenElytra = this.add(
      new BooleanSetting("FallFlying", true, () -> this.rotate.isOpen() && this.yawStep.isOpen() && this.page.getValue() == Surround.Page.Rotate)
   );
   private final SliderSetting steps = this.add(
      new SliderSetting(
         "Steps",
         0.05,
         0.0,
         1.0,
         0.01,
         () -> this.page.getValue() == Surround.Page.Rotate && this.yawStep.isOpen()
      )
   );
   private final BooleanSetting checkFov = this.add(
      new BooleanSetting("OnlyLooking", true, () -> this.page.getValue() == Surround.Page.Rotate && this.yawStep.isOpen()).setParent()
   );
   private final SliderSetting fov = this.add(
      new SliderSetting(
         "Fov",
         20.0,
         0.0,
         360.0,
         0.1,
         () -> this.checkFov.isOpen() && this.page.getValue() == Surround.Page.Rotate && this.yawStep.isOpen()
      )
   );
   private final SliderSetting priority = this.add(new SliderSetting("Priority", 10, 0, 100, () -> this.page.getValue() == Surround.Page.Rotate && this.yawStep.isOpen()));
   private final BooleanSetting detectMining = this.add(new BooleanSetting("DetectMining", false, () -> this.page.is(Surround.Page.Check)));
   private final BooleanSetting usingPause = this.add(new BooleanSetting("UsingPause", true, () -> this.page.is(Surround.Page.Check)));
   private final BooleanSetting moveDisable = this.add(new BooleanSetting("MoveDisable", true, () -> this.page.is(Surround.Page.Check)));
   private final BooleanSetting jumpDisable = this.add(new BooleanSetting("JumpDisable", true, () -> this.page.is(Surround.Page.Check)));
   public Vec3 directionVec;
   double startX;
   double startY;
   double startZ;
   int progress;
   private boolean centerPending;
   private final BooleanSetting instant = this.add(new BooleanSetting("Instant", true, new GuardReact.Visible(this.page, Surround.Page.General)));
   private boolean reactQueued;
   private long reactSince;

   public Surround() {
      super("Surround", "Surrounds you with Obsidian", Module.Category.Combat);
      this.directionVec = null;
      this.startX = 0.0;
      this.startY = 0.0;
      this.startZ = 0.0;
      this.progress = 0;
      this.centerPending = true;
      this.setChinese("围脚");
      INSTANCE = this;
   }

   public static boolean selfIntersectPos(BlockPos pos) {
      return mc.player.getBoundingBox().intersects(new AABB(pos));
   }

   public static boolean otherIntersectPos(BlockPos pos) {
      for (AbstractClientPlayer player : FlowerClient.THREAD.getPlayers()) {
         if (player.getBoundingBox().intersects(new AABB(pos))) {
            return true;
         }
      }

      return false;
   }

   public static Vec2 getRotationTo(Vec3 posFrom, Vec3 posTo) {
      Vec3 vec3d = posTo.subtract(posFrom);
      return computeRotation(vec3d);
   }

   private static Vec2 computeRotation(Vec3 vec) {
      double d = vec.x;
      double d2 = vec.z;
      double xz = Math.hypot(d, d2);
      d2 = vec.z;
      double d3 = vec.x;
      double yaw = wrapAngle(Math.toDegrees(Math.atan2(d2, d3)) - 90.0);
      double pitch = wrapAngle(Math.toDegrees(-Math.atan2(vec.y, xz)));
      return new Vec2((float)yaw, (float)pitch);
   }

   private static double wrapAngle(double angleIn) {
      double angle;
      if ((angle = angleIn % 360.0) >= 180.0) {
         angle -= 360.0;
      }

      if (angle < -180.0) {
         angle += 360.0;
      }

      return angle;
   }

   @EventListener
   public void onRotate(RotationEvent event) {
      if (this.directionVec != null && this.rotate.getValue() && this.shouldUseYawStep()) {
         event.setTarget(this.directionVec, this.steps.getValueFloat(), this.priority.getValueFloat());
      }
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!nullCheck()
         && (!this.inventory.getValue() || EntityUtil.inInventory())
         && (!this.timing.is(Timing.Pre) || !event.isPost())
         && (!this.timing.is(Timing.Post) || !event.isPre())
         && this.timer.passed((long)this.placeDelay.getValue())) {
         this.directionVec = null;
         this.progress = 0;
         if (!MovementUtil.isMoving() && !mc.options.keyJump.isDown()) {
            this.startX = mc.player.getX();
            this.startY = mc.player.getY();
            this.startZ = mc.player.getZ();
         }

         double distanceToStart = Mth.sqrt((float)mc.player.distanceToSqr(this.startX, this.startY, this.startZ));
         if (this.findBlockSlot() == -1) {
            CommandManager.sendMessageId("§4No block found", this.hashCode() - 1);
            this.disable();
         } else if ((!this.moveDisable.getValue() || !(distanceToStart > 1.0))
            && (!this.jumpDisable.getValue() || !InputCompatibility.jumping(mc.player.input))) {
            if ((!Blink.INSTANCE.isOn() || !Blink.INSTANCE.pauseModule.getValue())
               && (!this.usingPause.getValue() || !mc.player.isUsingItem())
               && (this.inAir.getValue() || mc.player.onGround())) {
               this.doSurround(new BlockPosX(mc.player.getX(), mc.player.getY(), mc.player.getZ()));
               this.doSurround(new BlockPosX(mc.player.getX(), mc.player.getY() + 0.8, mc.player.getZ()));
            }
         } else {
            this.disable();
         }
      }
   }

   public void doSurround(BlockPos pos) {
      for (Direction i : Direction.values()) {
         if (i != Direction.UP) {
            BlockPos offsetPos = pos.relative(i);
            if (BlockUtil.getPlaceSide(offsetPos) != null) {
               this.tryPlaceBlock(offsetPos);
            } else if (BlockUtil.canReplace(offsetPos)) {
               this.tryPlaceBlock(this.getHelperPos(offsetPos));
            }

            if ((selfIntersectPos(offsetPos) || !this.onlySelf.getValue() && otherIntersectPos(offsetPos)) && this.extend.getValue()) {
               for (Direction i2 : Direction.values()) {
                  if (i2 != Direction.UP) {
                     BlockPos offsetPos2 = offsetPos.relative(i2);
                     if (selfIntersectPos(offsetPos2) || !this.onlySelf.getValue() && otherIntersectPos(offsetPos2)) {
                        for (Direction i3 : Direction.values()) {
                           if (i3 != Direction.UP) {
                              this.tryPlaceBlock(offsetPos2);
                              BlockPos offsetPos3 = offsetPos2.relative(i3);
                              this.tryPlaceBlock(
                                 BlockUtil.getPlaceSide(offsetPos3) == null && BlockUtil.canReplace(offsetPos3) ? this.getHelperPos(offsetPos3) : offsetPos3
                              );
                           }
                        }
                     }

                     this.tryPlaceBlock(BlockUtil.getPlaceSide(offsetPos2) == null && BlockUtil.canReplace(offsetPos2) ? this.getHelperPos(offsetPos2) : offsetPos2);
                  }
               }
            }
         }
      }
   }

   @Override
   public void onEnable() {
      if (!nullCheck()) {
         this.startX = mc.player.getX();
         this.startY = mc.player.getY();
         this.startZ = mc.player.getZ();
         this.centerPending = true;
      } else if (this.moveDisable.getValue() || this.jumpDisable.getValue()) {
         this.disable();
      }
   }

   private boolean shouldUseYawStep() {
      return this.whenElytra.getValue() || !mc.player.isFallFlying() && (!ElytraFlight.INSTANCE.isOn() || !ElytraFlight.INSTANCE.isFallFlying())
         ? this.yawStep.getValue() && !Velocity.INSTANCE.noRotation()
         : false;
   }

   @EventListener(priority = -1)
   public void onMove(MoveEvent event) {
      if (!nullCheck() && this.center.getValue() && !mc.player.isFallFlying()) {
         BlockPos blockPos = EntityUtil.getPlayerPos(true);
         if (mc.player.getX() - blockPos.getX() - 0.5 <= 0.2
            && mc.player.getX() - blockPos.getX() - 0.5 >= -0.2
            && mc.player.getZ() - blockPos.getZ() - 0.5 <= 0.2
            && mc.player.getZ() - 0.5 - blockPos.getZ() >= -0.2) {
            if (this.centerPending && (mc.player.onGround() || MovementUtil.isMoving())) {
               event.setX(0.0);
               event.setZ(0.0);
               this.centerPending = false;
            }
         } else if (this.centerPending) {
            Vec3 centerPos = EntityUtil.getPlayerPos(true).getCenter();
            float rotation = getRotationTo(mc.player.position(), centerPos).x;
            float yawRad = rotation / 180.0F * 3.1415927F;
            double dist = mc.player.position().distanceTo(new Vec3(centerPos.x, mc.player.getY(), centerPos.z));
            double cappedSpeed = Math.min(0.2873, dist);
            double x = -((float)Math.sin(yawRad)) * cappedSpeed;
            double z = (float)Math.cos(yawRad) * cappedSpeed;
            event.setX(x);
            event.setZ(z);
         }
      }
   }

   private void tryPlaceBlock(BlockPos pos3) {
      if (pos3 != null) {
         if (!this.detectMining.getValue() || !FlowerClient.BREAK.isMining(pos3)) {
            if (!(this.progress >= this.blocksPer.getValue())) {
               BlockPos pos = EntityUtil.getPlayerPos(true);
               BlockPos pos2 = SpeedMine.getBreakPos();
               if (!this.mineDownward.getValue() || !Objects.equals(pos2, pos.below()) || !Objects.equals(pos2, pos3)) {
                  int blockSlot = this.findBlockSlot();
                  if (blockSlot != -1) {
                     Direction direction = BlockUtil.getPlaceSide(pos3);
                     if (direction != null) {
                        Vec3 vec = new Vec3(
                           pos3.getX() + 0.5 + direction.getStepX() * 0.5, pos3.getY() + 0.5 + direction.getStepY() * 0.5, pos3.getZ() + 0.5 + direction.getStepZ() * 0.5
                        );
                        if (BlockUtil.canPlace(pos3, 6.0, true)) {
                           if (!this.breakCrystal.getValue() || !GuardReact.unsafeCrystal(pos3)) {
                              if (!this.rotate.getValue() || this.tryAimAt(vec)) {
                                 if (this.breakCrystal.getValue()) {
                                    GuardReact.breakCrystals(pos3, this.rotate.getValue(), this.eatPause.getValue());
                                 } else if (BlockUtil.hasEntity(pos3, false)) {
                                    return;
                                 }

                                 int selectedSlot = mc.player.getInventory().getSelectedSlot();
                                 this.selectSlot(blockSlot);
                                 BlockUtil.placedPos.add(pos3);
                                 BlockUtil.clickBlock(pos3.relative(direction), direction.getOpposite(), false, InteractionHand.MAIN_HAND, this.packetPlace.getValue());
                                 this.timer.reset();
                                 if (this.inventory.getValue()) {
                                    this.selectSlot(blockSlot);
                                    EntityUtil.syncInventory();
                                 } else {
                                    this.selectSlot(selectedSlot);
                                 }

                                 if (this.rotate.getValue() && !this.shouldUseYawStep()) {
                                    FlowerClient.ROTATION.snapBack();
                                 }

                                 this.progress++;
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private boolean tryAimAt(Vec3 directionVec) {
      if (!this.shouldUseYawStep()) {
         FlowerClient.ROTATION.lookAt(directionVec);
         return true;
      } else {
         this.directionVec = directionVec;
         return FlowerClient.ROTATION.inFov(directionVec, this.fov.getValueFloat()) ? true : !this.checkFov.getValue();
      }
   }

   private void selectSlot(int slot) {
      if (this.inventory.getValue()) {
         InventoryUtil.inventorySwap(slot, mc.player.getInventory().getSelectedSlot());
      } else {
         InventoryUtil.switchToSlot(slot);
      }
   }

   private int findBlockSlot() {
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

   public BlockPos getHelperPos(BlockPos pos) {
      for (Direction i : Direction.values()) {
         if ((!this.detectMining.getValue() || !FlowerClient.BREAK.isMining(pos.relative(i)))
            && BlockUtil.isStrictDirection(pos.relative(i), i.getOpposite())
            && BlockUtil.canPlace(pos.relative(i))) {
            return pos.relative(i);
         }
      }

      return null;
   }

   @Override
   public String flowerConfigClassId() {
      return "Surround";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.page == setting) {
         return "page";
      } else if (this.placeDelay == setting) {
         return "placeDelay";
      } else if (this.mineDownward == setting) {
         return "mineDownward";
      } else if (this.extend == setting) {
         return "extend";
      } else if (this.onlySelf == setting) {
         return "onlySelf";
      } else if (this.inAir == setting) {
         return "inAir";
      } else if (this.blocksPer == setting) {
         return "blocksPer";
      } else if (this.packetPlace == setting) {
         return "packetPlace";
      } else if (this.timing == setting) {
         return "timing";
      } else if (this.breakCrystal == setting) {
         return "breakCrystal";
      } else if (this.eatPause == setting) {
         return "eatPause";
      } else if (this.center == setting) {
         return "center";
      } else if (this.inventory == setting) {
         return "inventory";
      } else if (this.enderChest == setting) {
         return "enderChest";
      } else if (this.rotate == setting) {
         return "rotate";
      } else if (this.yawStep == setting) {
         return "yawStep";
      } else if (this.whenElytra == setting) {
         return "whenElytra";
      } else if (this.steps == setting) {
         return "steps";
      } else if (this.checkFov == setting) {
         return "checkFov";
      } else if (this.fov == setting) {
         return "fov";
      } else if (this.priority == setting) {
         return "priority";
      } else if (this.detectMining == setting) {
         return "detectMining";
      } else if (this.usingPause == setting) {
         return "usingPause";
      } else if (this.moveDisable == setting) {
         return "moveDisable";
      } else if (this.jumpDisable == setting) {
         return "jumpDisable";
      } else {
         return this.instant == setting ? "instant" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public void instantReact() {
      this.reactQueued = false;
      if (!nullCheck() && this.isOn() && this.instant.getValue()) {
         if ((!this.inventory.getValue() || EntityUtil.inInventory()) && this.findBlockSlot() != -1) {
            double distance = Mth.sqrt((float)mc.player.distanceToSqr(this.startX, this.startY, this.startZ));
            if ((!this.moveDisable.getValue() || !(distance > 1.0)) && (!this.jumpDisable.getValue() || !InputCompatibility.jumping(mc.player.input))) {
               if ((!Blink.INSTANCE.isOn() || !Blink.INSTANCE.pauseModule.getValue())
                  && (!this.usingPause.getValue() || !mc.player.isUsingItem())
                  && (this.inAir.getValue() || mc.player.onGround())) {
                  this.progress = 0;
                  this.doSurround(new BlockPosX(mc.player.getX(), mc.player.getY(), mc.player.getZ()));
                  this.doSurround(new BlockPosX(mc.player.getX(), mc.player.getY() + 0.8, mc.player.getZ()));
               }
            }
         }
      }
   }

   @EventListener
   public void onPacketReceive(PacketEvent.MainReceive mainReceive) {
      if ((!this.reactQueued || System.currentTimeMillis() - this.reactSince >= 1000L)
         && this.instant.getValue()
         && !nullCheck()
         && GuardReact.touches(mainReceive.getPacket(), mc.player)) {
         this.reactQueued = true;
         this.reactSince = System.currentTimeMillis();
         mc.schedule(new GuardReact(this));
      }
   }

   public enum Page {
      General,
      Rotate,
      Check;
   }
}
