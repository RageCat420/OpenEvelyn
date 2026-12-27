package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.MoveEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.RotationEvent;
import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InputCompatibility;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.player.MovementUtil;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.core.impl.BreakManager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.exploit.Blink;
import Evelyn.client.mod.modules.impl.movement.ElytraFlight;
import Evelyn.client.mod.modules.impl.movement.Velocity;
import Evelyn.client.mod.modules.impl.player.SpeedMine;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.enums.Timing;
import Evelyn.client.mod.modules.settings.impl.BindSetting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public class SelfTrap extends Module {
   public static SelfTrap INSTANCE;
   private final EnumSetting<SelfTrap.Page> page = this.add(new EnumSetting<>("Page", SelfTrap.Page.General));
   private final BooleanSetting godMode = this.add(new BooleanSetting("GodMode", true, () -> this.page.is(SelfTrap.Page.GodMode)));
   private final SliderSetting breakTime = this.add(
      new SliderSetting(
         "BreakTime",
         2.0,
         0.0,
         3.0,
         () -> this.page.is(SelfTrap.Page.GodMode)
      )
   );
   private final BooleanSetting failedSkip = this.add(new BooleanSetting("FailedSkip", true, () -> this.page.is(SelfTrap.Page.GodMode)));
   private final SliderSetting placeDelay = this.add(new SliderSetting("PlaceDelay", 50, 0, 500, () -> this.page.is(SelfTrap.Page.General)));
   private final BooleanSetting mineDownward = this.add(new BooleanSetting("MineDownward", false, () -> this.page.is(SelfTrap.Page.General)));
   private final BooleanSetting extend = this.add(new BooleanSetting("Extend", true, () -> this.page.is(SelfTrap.Page.General)));
   private final Timer timer2 = new Timer();
   private final SliderSetting blocksPer = this.add(new SliderSetting("BlocksPer", 1, 1, 8, () -> this.page.is(SelfTrap.Page.General)));
   private final EnumSetting<Timing> timing = this.add(new EnumSetting<>("Timing", Timing.All, () -> this.page.is(SelfTrap.Page.General)));
   private final BooleanSetting packetPlace = this.add(new BooleanSetting("PacketPlace", true, () -> this.page.is(SelfTrap.Page.General)));
   private final BooleanSetting breakCrystal = this.add(new BooleanSetting("Break", true, () -> this.page.is(SelfTrap.Page.General)).setParent());
   private final BooleanSetting eatPause = this.add(new BooleanSetting("EatingPause", true, () -> this.page.is(SelfTrap.Page.General) && this.breakCrystal.isOpen()));
   private final BooleanSetting center = this.add(new BooleanSetting("Center", true, () -> this.page.is(SelfTrap.Page.General)));
   private final BooleanSetting inventory = this.add(new BooleanSetting("InventorySwap", true, () -> this.page.is(SelfTrap.Page.General)));
   private final BooleanSetting enderChest = this.add(new BooleanSetting("EnderChest", true, () -> this.page.is(SelfTrap.Page.General)));
   private final BooleanSetting head = this.add(new BooleanSetting("Head", true, () -> this.page.is(SelfTrap.Page.General)));
   private final BooleanSetting feet = this.add(new BooleanSetting("Feet", true, () -> this.page.is(SelfTrap.Page.General)));
   private final BooleanSetting chest = this.add(new BooleanSetting("Chest", true, () -> this.page.is(SelfTrap.Page.General)));
   private final BindSetting headKey = this.add(new BindSetting("HeadKey", -1, () -> this.page.is(SelfTrap.Page.General)));
   private final BooleanSetting inAir = this.add(new BooleanSetting("InAir", true, () -> this.page.is(SelfTrap.Page.Check)));
   private final BooleanSetting detectMining = this.add(new BooleanSetting("DetectMining", false, () -> this.page.is(SelfTrap.Page.Check)));
   private final BooleanSetting usingPause = this.add(new BooleanSetting("UsingPause", true, () -> this.page.is(SelfTrap.Page.Check)));
   private final BooleanSetting noBlockDisable = this.add(new BooleanSetting("NoBlockDisable", true, () -> this.page.is(SelfTrap.Page.Check)));
   private final BooleanSetting moveDisable = this.add(new BooleanSetting("MoveDisable", true, () -> this.page.is(SelfTrap.Page.Check)));
   private final BooleanSetting jumpDisable = this.add(new BooleanSetting("JumpDisable", true, () -> this.page.is(SelfTrap.Page.Check)));
   private final BooleanSetting rotate = this.add(new BooleanSetting("Rotate", true, () -> this.page.getValue() == SelfTrap.Page.Rotate));
   private final BooleanSetting yawStep = this.add(
      new BooleanSetting("YawStep", false, () -> this.rotate.isOpen() && this.page.getValue() == SelfTrap.Page.Rotate).setParent()
   );
   private final BooleanSetting whenElytra = this.add(
      new BooleanSetting("FallFlying", true, () -> this.rotate.isOpen() && this.yawStep.isOpen() && this.page.getValue() == SelfTrap.Page.Rotate)
   );
   private final SliderSetting steps = this.add(
      new SliderSetting(
         "Steps",
         0.05,
         0.0,
         1.0,
         0.01,
         () -> this.page.getValue() == SelfTrap.Page.Rotate && this.yawStep.isOpen()
      )
   );
   private final BooleanSetting checkFov = this.add(
      new BooleanSetting("OnlyLooking", true, () -> this.page.getValue() == SelfTrap.Page.Rotate && this.yawStep.isOpen()).setParent()
   );
   private final SliderSetting fov = this.add(
      new SliderSetting(
         "Fov",
         20.0,
         0.0,
         360.0,
         0.1,
         () -> this.checkFov.isOpen() && this.page.getValue() == SelfTrap.Page.Rotate && this.yawStep.isOpen()
      )
   );
   private final SliderSetting priority = this.add(new SliderSetting("Priority", 10, 0, 100, () -> this.page.getValue() == SelfTrap.Page.Rotate && this.yawStep.isOpen()));
   public Vec3 directionVec;
   double startX;
   double startY;
   double startZ;
   int progress;
   private boolean centerPending;
   public static final List<BlockPos> airList = new ArrayList<>();
   private final BooleanSetting instant = this.add(new BooleanSetting("Instant", true, new GuardReact.Visible(this.page, SelfTrap.Page.General)));
   private boolean reactQueued;
   private long reactSince;

   public SelfTrap() {
      super("SelfTrap", Module.Category.Combat);
      this.directionVec = null;
      this.startX = 0.0;
      this.startY = 0.0;
      this.startZ = 0.0;
      this.progress = 0;
      this.centerPending = true;
      this.setChinese("自我困住");
      INSTANCE = this;
      FlowerClient.EVENT_BUS.subscribe(new SelfTrap.SelfTrapTick());
   }

   public static boolean selfIntersectPos(BlockPos pos) {
      return mc.player.getBoundingBox().intersects(new AABB(pos));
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

   @EventListener
   public void onRotate(RotationEvent event) {
      if (this.directionVec != null && this.rotate.getValue() && this.isYawStepActive()) {
         event.setTarget(this.directionVec, this.steps.getValueFloat(), this.priority.getValueFloat());
      }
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

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!nullCheck()
         && (!this.inventory.getValue() || EntityUtil.inInventory())
         && (!this.timing.is(Timing.Pre) || !event.isPost())
         && (!this.timing.is(Timing.Post) || !event.isPre())
         && this.timer2.passed((long)this.placeDelay.getValue())) {
         this.directionVec = null;
         this.progress = 0;
         if (!MovementUtil.isMoving() && !mc.options.keyJump.isDown()) {
            this.startX = mc.player.getX();
            this.startY = mc.player.getY();
            this.startZ = mc.player.getZ();
         }

         BlockPos pos = EntityUtil.getPlayerPos(true);
         double distanceToStart = Mth.sqrt((float)mc.player.distanceToSqr(this.startX, this.startY, this.startZ));
         if (this.findBlockSlot() == -1) {
            if (this.noBlockDisable.getValue()) {
               this.disable();
            }
         } else if ((!this.moveDisable.getValue() || !(distanceToStart > 1.0))
            && (!this.jumpDisable.getValue() || !InputCompatibility.jumping(mc.player.input))) {
            if ((!Blink.INSTANCE.isOn() || !Blink.INSTANCE.pauseModule.getValue())
               && (!this.usingPause.getValue() || !mc.player.isUsingItem())
               && (this.inAir.getValue() || mc.player.onGround())) {
               if (this.head.getValue()) {
                  Block block = BlockUtil.getBlock(pos.above());
                  if (block != Blocks.OBSIDIAN && block != Blocks.BEDROCK) {
                     this.placeBlock(pos.above(2));
                  } else {
                     this.placeAfterBreak(pos.above(2));
                  }
               }

               if (this.feet.getValue()) {
                  this.placeSurround(pos);
               }

               if (this.chest.getValue()) {
                  this.placeSurround(pos.above());
               }

               airList.clear();
            }
         } else {
            this.disable();
         }
      }
   }

   private boolean isYawStepActive() {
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

   private void placeSurround(BlockPos pos) {
      for (Direction i : Direction.values()) {
         if (i != Direction.UP) {
            BlockPos offsetPos = pos.relative(i);
            if (this.godMode.getValue()) {
               for (BreakManager.BreakData breakData : FlowerClient.BREAK.breakMap.values()) {
                  if (breakData.getEntity() != null && (!this.failedSkip.getValue() || !breakData.failed) && breakData.pos.equals(offsetPos)) {
                     if (breakData.timer.getMs() >= this.breakTime.getValue() * 1000.0) {
                        airList.add(offsetPos);
                     }
                     break;
                  }
               }
            }

            if (BlockUtil.getPlaceSide(offsetPos) != null) {
               this.placeBlock(offsetPos);
            } else if (BlockUtil.canReplace(offsetPos)) {
               this.placeBlock(this.getHelperPos(offsetPos));
            }

            if (selfIntersectPos(offsetPos) && this.extend.getValue()) {
               for (Direction i2 : Direction.values()) {
                  if (i2 != Direction.UP) {
                     BlockPos offsetPos2 = offsetPos.relative(i2);
                     if (this.godMode.getValue()) {
                        for (BreakManager.BreakData breakDatax : FlowerClient.BREAK.breakMap.values()) {
                           if (breakDatax.getEntity() != null && (!this.failedSkip.getValue() || !breakDatax.failed) && breakDatax.pos.equals(offsetPos2)) {
                              if (breakDatax.timer.getMs() >= this.breakTime.getValue() * 1000.0) {
                                 airList.add(offsetPos2);
                              }
                              break;
                           }
                        }
                     }

                     if (selfIntersectPos(offsetPos2)) {
                        for (Direction i3 : Direction.values()) {
                           if (i3 != Direction.UP) {
                              this.placeBlock(offsetPos2);
                              BlockPos offsetPos3 = offsetPos2.relative(i3);
                              this.placeBlock(
                                 BlockUtil.getPlaceSide(offsetPos3) == null && BlockUtil.canReplace(offsetPos3) ? this.getHelperPos(offsetPos3) : offsetPos3
                              );
                           }
                        }
                     }

                     this.placeBlock(BlockUtil.getPlaceSide(offsetPos2) == null && BlockUtil.canReplace(offsetPos2) ? this.getHelperPos(offsetPos2) : offsetPos2);
                  }
               }
            }
         }
      }
   }

   private boolean aimAt(Vec3 directionVec) {
      if (!this.isYawStepActive()) {
         FlowerClient.ROTATION.lookAt(directionVec);
         return true;
      } else {
         this.directionVec = directionVec;
         return FlowerClient.ROTATION.inFov(directionVec, this.fov.getValueFloat()) ? true : !this.checkFov.getValue();
      }
   }

   private void placeAfterBreak(BlockPos pos) {
      int blockSlot;
      if (pos != null && (!this.detectMining.getValue() || !FlowerClient.BREAK.isMining(pos)) && (blockSlot = this.findBlockSlot()) != -1) {
         Direction direction = Direction.DOWN;
         Vec3 vec = new Vec3(pos.getX() + 0.5 + direction.getStepX() * 0.5, pos.getY() + 0.5 + direction.getStepY() * 0.5, pos.getZ() + 0.5 + direction.getStepZ() * 0.5);
         if (BlockUtil.clientCanPlace(pos, true)
            && airList.contains(pos)
            && (!this.breakCrystal.getValue() || !GuardReact.unsafeCrystal(pos))
            && (!this.rotate.getValue() || this.aimAt(vec))) {
            if (this.breakCrystal.getValue()) {
               GuardReact.breakCrystals(pos, this.rotate.getValue(), this.eatPause.getValue());
            } else if (BlockUtil.hasEntity(pos, false)) {
               return;
            }

            int selectedSlot = mc.player.getInventory().getSelectedSlot();
            this.switchSlot(blockSlot);
            BlockUtil.placedPos.add(pos);
            BlockUtil.clickBlock(pos.relative(direction), direction.getOpposite(), false, InteractionHand.MAIN_HAND, this.packetPlace.getValue());
            if (this.inventory.getValue()) {
               this.switchSlot(blockSlot);
               EntityUtil.syncInventory();
            } else {
               this.switchSlot(selectedSlot);
            }

            if (this.rotate.getValue() && !this.isYawStepActive()) {
               FlowerClient.ROTATION.snapBack();
            }

            this.progress++;
            this.timer2.reset();
         }
      }
   }

   private void placeBlock(BlockPos pos3) {
      if (pos3 != null) {
         if (!this.detectMining.getValue() || !FlowerClient.BREAK.isMining(pos3)) {
            BlockPos pos = EntityUtil.getPlayerPos(true);
            BlockPos pos2 = SpeedMine.getBreakPos();
            if (!this.mineDownward.getValue() || !Objects.equals(pos2, pos.below()) || !Objects.equals(pos2, pos3)) {
               if (!(this.progress >= this.blocksPer.getValue())) {
                  int blockSlot = this.findBlockSlot();
                  if (blockSlot != -1) {
                     Direction direction = BlockUtil.getPlaceSide(pos3);
                     if (direction != null) {
                        Vec3 vec = new Vec3(
                           pos3.getX() + 0.5 + direction.getStepX() * 0.5, pos3.getY() + 0.5 + direction.getStepY() * 0.5, pos3.getZ() + 0.5 + direction.getStepZ() * 0.5
                        );
                        if (BlockUtil.canPlace(pos3, 6.0, true)) {
                           if (!this.breakCrystal.getValue() || !GuardReact.unsafeCrystal(pos3)) {
                              if (!this.rotate.getValue() || this.aimAt(vec)) {
                                 if (this.breakCrystal.getValue()) {
                                    GuardReact.breakCrystals(pos3, this.rotate.getValue(), this.eatPause.getValue());
                                 } else if (BlockUtil.hasEntity(pos3, false)) {
                                    return;
                                 }

                                 int selectedSlot = mc.player.getInventory().getSelectedSlot();
                                 this.switchSlot(blockSlot);
                                 BlockUtil.placedPos.add(pos3);
                                 BlockUtil.clickBlock(pos3.relative(direction), direction.getOpposite(), false, InteractionHand.MAIN_HAND, this.packetPlace.getValue());
                                 this.timer2.reset();
                                 if (this.inventory.getValue()) {
                                    this.switchSlot(blockSlot);
                                    EntityUtil.syncInventory();
                                 } else {
                                    this.switchSlot(selectedSlot);
                                 }

                                 if (this.rotate.getValue() && !this.isYawStepActive()) {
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

   private void switchSlot(int slot) {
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
      return "SelfTrap";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.page == setting) {
         return "page";
      } else if (this.godMode == setting) {
         return "godMode";
      } else if (this.breakTime == setting) {
         return "breakTime";
      } else if (this.failedSkip == setting) {
         return "failedSkip";
      } else if (this.placeDelay == setting) {
         return "placeDelay";
      } else if (this.mineDownward == setting) {
         return "mineDownward";
      } else if (this.extend == setting) {
         return "extend";
      } else if (this.blocksPer == setting) {
         return "blocksPer";
      } else if (this.timing == setting) {
         return "timing";
      } else if (this.packetPlace == setting) {
         return "packetPlace";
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
      } else if (this.head == setting) {
         return "head";
      } else if (this.feet == setting) {
         return "feet";
      } else if (this.chest == setting) {
         return "chest";
      } else if (this.headKey == setting) {
         return "headKey";
      } else if (this.inAir == setting) {
         return "inAir";
      } else if (this.detectMining == setting) {
         return "detectMining";
      } else if (this.usingPause == setting) {
         return "usingPause";
      } else if (this.noBlockDisable == setting) {
         return "noBlockDisable";
      } else if (this.moveDisable == setting) {
         return "moveDisable";
      } else if (this.jumpDisable == setting) {
         return "jumpDisable";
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
                  BlockPos pos = EntityUtil.getPlayerPos(true);
                  this.progress = 0;
                  if (this.head.getValue()) {
                     Block block = BlockUtil.getBlock(pos.above());
                     if (block != Blocks.OBSIDIAN && block != Blocks.BEDROCK) {
                        this.placeBlock(pos.above(2));
                     } else {
                        this.placeAfterBreak(pos.above(2));
                     }
                  }

                  if (this.feet.getValue()) {
                     this.placeSurround(pos);
                  }

                  if (this.chest.getValue()) {
                     this.placeSurround(pos.above());
                  }

                  airList.clear();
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
      Check,
      GodMode;
   }

   public class SelfTrapTick {
      boolean pressed = false;

      @EventListener
      public void onTick(ClientTickEvent event) {
         if (!Module.nullCheck() && (!SelfTrap.this.timing.is(Timing.Pre) || !event.isPost()) && (!SelfTrap.this.timing.is(Timing.Post) || !event.isPre())) {
            if (!SelfTrap.this.headKey.isPressed()) {
               this.pressed = false;
            } else if (!this.pressed) {
               this.pressed = true;
               SelfTrap.this.directionVec = null;
               SelfTrap.this.progress = 0;
               BlockPos pos = EntityUtil.getPlayerPos(true);
               if (SelfTrap.this.findBlockSlot() != -1 && (SelfTrap.this.inAir.getValue() || Wrapper.mc.player.onGround())) {
                  Block block = BlockUtil.getBlock(pos.above());
                  if (block != Blocks.OBSIDIAN && block != Blocks.BEDROCK) {
                     SelfTrap.this.placeBlock(pos.above(2));
                  } else {
                     SelfTrap.this.placeAfterBreak(pos.above(2));
                  }
               }
            }
         }
      }
   }
}
