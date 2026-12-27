package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.RotationEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.combat.CombatUtil;
import Evelyn.client.api.utils.math.PredictUtil;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.player.InventoryView;
import Evelyn.client.api.utils.world.BlockPosX;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.exploit.Blink;
import Evelyn.client.mod.modules.impl.movement.ElytraFlight;
import Evelyn.client.mod.modules.impl.movement.Velocity;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.visual.module.FlowerPortRuntime;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ConcretePowderBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class AutoTrap extends Module {
   public static AutoTrap INSTANCE;
   public final SliderSetting delay = this.add(new SliderSetting("Delay", 100, 0, 500).setSuffix("ms"));
   private final EnumSetting<AutoTrap.TargetMode> targetMod = this.add(new EnumSetting<>("TargetMode", AutoTrap.TargetMode.Single));
   private final EnumSetting<AutoTrap.Mode> headMode = this.add(new EnumSetting<>("BlockForHead", AutoTrap.Mode.Anchor));
   final ArrayList<BlockPos> trapList = new ArrayList<>();
   final ArrayList<BlockPos> placeList = new ArrayList<>();
   private final Timer timer = new Timer();
   private final SliderSetting placeRange = this.add(
      new SliderSetting(
            "PlaceRange",
            4.0,
            1.0,
            6.0
         )
         .setSuffix("m")
   );
   private final SliderSetting blocksPer = this.add(new SliderSetting("BlocksPer", 1, 1, 8));
   public final SliderSetting predictTicks = this.add(
      new SliderSetting(
         "PredictTicks",
         2.0,
         0.0,
         50.0,
         1.0
      )
   );
   private final BooleanSetting rotate = this.add(new BooleanSetting("Rotate", true));
   private final BooleanSetting yawStep = this.add(new BooleanSetting("YawStep", true, () -> this.rotate.getValue()).setParent());
   private final BooleanSetting whenElytra = this.add(new BooleanSetting("FallFlying", true, () -> this.rotate.getValue() && this.yawStep.isOpen()));
   private final SliderSetting steps = this.add(
      new SliderSetting(
         "Steps",
         0.05,
         0.0,
         1.0,
         0.01,
         () -> this.rotate.getValue() && this.yawStep.isOpen()
      )
   );
   private final BooleanSetting checkFov = this.add(new BooleanSetting("OnlyLooking", true, () -> this.rotate.getValue() && this.yawStep.isOpen()).setParent());
   private final SliderSetting fov = this.add(
      new SliderSetting(
         "Fov",
         20.0,
         0.0,
         360.0,
         0.1,
         () -> this.rotate.getValue() && this.yawStep.isOpen() && this.checkFov.getValue()
      )
   );
   private final SliderSetting priority = this.add(new SliderSetting("Priority", 10, 0, 100, () -> this.rotate.getValue() && this.yawStep.isOpen()));
   private final BooleanSetting autoDisable = this.add(new BooleanSetting("AutoDisable", true));
   private final SliderSetting range = this.add(
      new SliderSetting(
            "Range",
            5.0,
            1.0,
            8.0
         )
         .setSuffix("m")
   );
   private final BooleanSetting checkMine = this.add(new BooleanSetting("DetectMining", false));
   private final BooleanSetting helper = this.add(new BooleanSetting("Helper", true));
   private final BooleanSetting inventory = this.add(new BooleanSetting("InventorySwap", true));
   private final BooleanSetting onlyCrawling = this.add(new BooleanSetting("OnlyCrawling", false));
   private final BooleanSetting checkElytra = this.add(new BooleanSetting("CheckElytra", false));
   private final BooleanSetting extend = this.add(new BooleanSetting("Extend", true));
   private final BooleanSetting antiStep = this.add(new BooleanSetting("AntiStep", false));
   private final BooleanSetting onlyBreak = this.add(new BooleanSetting("OnlyBreak", false, this.antiStep::getValue));
   private final BooleanSetting antiVClip = this.add(new BooleanSetting("AntiVClip", false));
   private final SliderSetting vclipHeight = this.add(
      new SliderSetting(
         "VClipHeight",
         5.0,
         3.0,
         10.0,
         1.0,
         this.antiVClip::getValue
      )
   );
   private final BooleanSetting head = this.add(new BooleanSetting("Head", true));
   private final BooleanSetting headExtend = this.add(new BooleanSetting("HeadExtend", true));
   private final BooleanSetting chestUp = this.add(new BooleanSetting("ChestUp", true));
   private final BooleanSetting onlyBreaking = this.add(new BooleanSetting("OnlyBreaking", false, this.chestUp::getValue));
   private final BooleanSetting chest = this.add(new BooleanSetting("Chest", true));
   private final BooleanSetting onlyGround = this.add(new BooleanSetting("OnlyGround", false, this.chest::getValue));
   private final BooleanSetting ignoreCrawling = this.add(new BooleanSetting("IgnoreCrawling", false, this.chest::getValue));
   private final BooleanSetting legs = this.add(new BooleanSetting("Legs", false));
   private final BooleanSetting legAnchor = this.add(new BooleanSetting("LegAnchor", true));
   private final BooleanSetting down = this.add(new BooleanSetting("Down", false));
   private final BooleanSetting onlyHole = this.add(new BooleanSetting("OnlyHole", false));
   private final BooleanSetting skipBedrockHole = this.add(new BooleanSetting("SkipBedrockHole", true));
   private final BooleanSetting breakCrystal = this.add(new BooleanSetting("Break", true));
   private final BooleanSetting usingPause = this.add(new BooleanSetting("UsingPause", true));
   private final BooleanSetting selfGround = this.add(new BooleanSetting("SelfGround", true));
   public Player target;
   public Vec3 directionVec = null;
   int progress = 0;

   public AutoTrap() {
      super("AutoTrap", Module.Category.Combat);
      this.setChinese("自动困住");
      INSTANCE = this;
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      this.trapList.clear();
      this.placeList.clear();
      this.progress = 0;
      this.target = null;
      this.directionVec = null;
      if (!this.selfGround.getValue() || mc.player.onGround()) {
         if (!this.inventory.getValue() || EntityUtil.inInventory()) {
            if (!Blink.INSTANCE.isOn() || !Blink.INSTANCE.pauseModule.getValue()) {
               if (!this.usingPause.getValue() || !mc.player.isUsingItem()) {
                  if (this.timer.passed((long)this.delay.getValue())) {
                     if (this.targetMod.getValue() == AutoTrap.TargetMode.Single) {
                        this.target = CombatUtil.getClosestEnemy(this.range.getValue());
                        if (this.target == null) {
                           if (this.autoDisable.getValue()) {
                              this.disable();
                           }

                           return;
                        }

                        this.trapPlayer(this.target);
                     } else if (this.targetMod.getValue() == AutoTrap.TargetMode.Multi) {
                        boolean found = false;

                        for (Player player : CombatUtil.getEnemies(this.range.getValue())) {
                           found = true;
                           this.target = player;
                           this.trapPlayer(this.target);
                        }

                        if (!found) {
                           if (this.autoDisable.getValue()) {
                              this.disable();
                           }

                           this.target = null;
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @EventListener
   public void onRotate(RotationEvent event) {
      if (this.rotate.getValue() && this.directionVec != null && this.canUseYawStep()) {
         event.setTarget(this.directionVec, this.steps.getValueFloat(), this.priority.getValueFloat());
      }
   }

   private void trapPlayer(Player target) {
      if (!this.onlyHole.getValue() || FlowerClient.HOLE.isHole(EntityUtil.getEntityPos(target))) {
         if (!this.skipBedrockHole.getValue() || !this.isBedrockHole(target)) {
            if (!this.onlyCrawling.getValue()
               || target.isVisuallyCrawling()
               || this.checkElytra.getValue()
                  && InventoryView.armor(target.getInventory()).get(2).getItem() == Items.ELYTRA
                  && (!(mc.player.getY() < target.getY() + 1.0) || target.isFallFlying())) {
               Vec3 playerPos = this.predictTicks.getValue() > 0.0
                  ? PredictUtil.getPos(target, this.predictTicks.getValueInt())
                  : target.position();
               this.planTrapAround(target, new BlockPosX(playerPos.x(), playerPos.y(), playerPos.z()));
            }
         }
      }
   }

   private void planTrapAround(Player player, BlockPos pos) {
      if (pos != null) {
         if (!this.trapList.contains(pos)) {
            this.trapList.add(pos);
            int headOffset = player.isVisuallyCrawling() ? 1 : 2;
            int chestOffset = player.isVisuallyCrawling() ? 0 : 1;
            if (this.legs.getValue()) {
               for (Direction i : Direction.values()) {
                  if (i != Direction.DOWN && i != Direction.UP) {
                     BlockPos legPos = pos.relative(i);
                     this.tryPlaceTrapBlock(legPos, this.legAnchor.getValue(), false, false);
                     if (BlockUtil.getPlaceSide(legPos) == null && BlockUtil.clientCanPlace(legPos, this.breakCrystal.getValue()) && this.getHelper(legPos) != null) {
                        this.tryPlaceBlock(this.getHelper(legPos));
                     }
                  }
               }
            }

            if (this.headExtend.getValue()) {
               int[] xOffsets = new int[]{1, 0, -1};

               for (int x : xOffsets) {
                  for (int z : xOffsets) {
                     BlockPos offsetPos = pos.offset(z, 0, x);
                     if (this.intersectsOtherPlayer(new BlockPos(offsetPos))) {
                        this.tryPlaceTrapBlock(
                           offsetPos.above(headOffset),
                           this.headMode.getValue() == AutoTrap.Mode.Anchor,
                           this.headMode.getValue() == AutoTrap.Mode.Concrete,
                           this.headMode.getValue() == AutoTrap.Mode.Web
                        );
                     }
                  }
               }
            }

            if (this.head.getValue() && BlockUtil.clientCanPlace(pos.above(headOffset), this.breakCrystal.getValue())) {
               if (BlockUtil.getPlaceSide(pos.above(headOffset)) == null) {
                  boolean trapChest = this.helper.getValue();
                  if (this.getHelper(pos.above(headOffset)) != null) {
                     this.tryPlaceBlock(this.getHelper(pos.above(headOffset)));
                     trapChest = false;
                  }

                  if (trapChest) {
                     for (Direction i : Direction.values()) {
                        if (i != Direction.DOWN && i != Direction.UP) {
                           BlockPos offsetPos3 = pos.relative(i).above(chestOffset);
                           if (BlockUtil.isStrictDirection(pos.relative(i).above(), i.getOpposite())
                              && BlockUtil.clientCanPlace(offsetPos3.above(chestOffset), this.breakCrystal.getValue())
                              && BlockUtil.canPlace(offsetPos3, this.placeRange.getValue(), this.breakCrystal.getValue())) {
                              this.tryPlaceBlock(offsetPos3);
                              trapChest = false;
                              break;
                           }
                        }
                     }

                     if (trapChest) {
                        for (Direction i : Direction.values()) {
                           if (i != Direction.DOWN && i != Direction.UP) {
                              BlockPos offsetPos4 = pos.relative(i).above(chestOffset);
                              if (BlockUtil.isStrictDirection(pos.relative(i).above(), i.getOpposite())
                                 && BlockUtil.clientCanPlace(offsetPos4.above(chestOffset), this.breakCrystal.getValue())
                                 && BlockUtil.getPlaceSide(offsetPos4) == null
                                 && BlockUtil.clientCanPlace(offsetPos4, this.breakCrystal.getValue())
                                 && this.getHelper(offsetPos4) != null) {
                                 this.tryPlaceBlock(this.getHelper(offsetPos4));
                                 trapChest = false;
                                 break;
                              }
                           }
                        }

                        if (trapChest) {
                           for (Direction i : Direction.values()) {
                              if (i != Direction.DOWN && i != Direction.UP) {
                                 BlockPos offsetPos5 = pos.relative(i).above(chestOffset);
                                 if (BlockUtil.isStrictDirection(pos.relative(i).above(), i.getOpposite())
                                    && BlockUtil.clientCanPlace(offsetPos5.above(chestOffset), this.breakCrystal.getValue())
                                    && BlockUtil.getPlaceSide(offsetPos5) == null
                                    && BlockUtil.clientCanPlace(offsetPos5, this.breakCrystal.getValue())
                                    && this.getHelper(offsetPos5) != null
                                    && BlockUtil.getPlaceSide(offsetPos5.below()) == null
                                    && BlockUtil.clientCanPlace(offsetPos5.below(), this.breakCrystal.getValue())
                                    && this.getHelper(offsetPos5.below()) != null) {
                                    this.tryPlaceBlock(this.getHelper(offsetPos5.below()));
                                    break;
                                 }
                              }
                           }
                        }
                     }
                  }
               }

               this.tryPlaceTrapBlock(
                  pos.above(headOffset),
                  this.headMode.getValue() == AutoTrap.Mode.Anchor,
                  this.headMode.getValue() == AutoTrap.Mode.Concrete,
                  this.headMode.getValue() == AutoTrap.Mode.Web
               );
            }

            if (this.antiStep.getValue() && (FlowerClient.BREAK.isMining(pos.above(headOffset)) || !this.onlyBreak.getValue())) {
               if (BlockUtil.getPlaceSide(pos.above(3)) == null
                  && BlockUtil.clientCanPlace(pos.above(3), this.breakCrystal.getValue())
                  && this.getHelper(pos.above(3), Direction.DOWN) != null) {
                  this.tryPlaceBlock(this.getHelper(pos.above(3)));
               }

               this.tryPlaceBlock(pos.above(3));
            }

            if (this.antiVClip.getValue()) {
               int maxHeight = this.vclipHeight.getValueInt();

               for (int i = headOffset + 1; i <= maxHeight; i++) {
                  BlockPos vclipPos = pos.above(i);
                  if (!BlockUtil.clientCanPlace(vclipPos, this.breakCrystal.getValue())) {
                     break;
                  }

                  if (BlockUtil.getPlaceSide(vclipPos) == null) {
                     BlockPos helperPos = this.getHelper(vclipPos, Direction.DOWN);
                     if (helperPos != null) {
                        this.tryPlaceBlock(helperPos);
                     }
                  }

                  this.tryPlaceBlock(vclipPos);
               }
            }

            if (this.down.getValue()) {
               BlockPos offsetPos6 = pos.below();
               this.tryPlaceBlock(offsetPos6);
               if (BlockUtil.getPlaceSide(offsetPos6) == null && BlockUtil.clientCanPlace(offsetPos6, this.breakCrystal.getValue()) && this.getHelper(offsetPos6) != null) {
                  this.tryPlaceBlock(this.getHelper(offsetPos6));
               }
            }

            if (this.chestUp.getValue()) {
               for (Direction i : Direction.values()) {
                  if (i != Direction.DOWN && i != Direction.UP) {
                     BlockPos chestUpPos = pos.relative(i).above(headOffset);
                     if (!this.onlyBreaking.getValue() || FlowerClient.BREAK.isMining(pos.above(headOffset))) {
                        this.tryPlaceBlock(chestUpPos);
                        if (BlockUtil.getPlaceSide(chestUpPos) == null && BlockUtil.clientCanPlace(chestUpPos, this.breakCrystal.getValue())) {
                           if (this.getHelper(chestUpPos) != null) {
                              this.tryPlaceBlock(this.getHelper(chestUpPos));
                           } else if (BlockUtil.getPlaceSide(chestUpPos.below()) == null
                              && BlockUtil.clientCanPlace(chestUpPos.below(), this.breakCrystal.getValue())
                              && this.getHelper(chestUpPos.below()) != null) {
                              this.tryPlaceBlock(this.getHelper(chestUpPos.below()));
                           }
                        }
                     }
                  }
               }
            }

            if (this.chest.getValue() && (!this.onlyGround.getValue() || this.target.onGround()) && (!this.ignoreCrawling.getValue() || !this.target.isVisuallyCrawling())) {
               for (Direction i : Direction.values()) {
                  if (i != Direction.DOWN && i != Direction.UP) {
                     BlockPos chestPos = pos.relative(i).above(chestOffset);
                     this.tryPlaceBlock(chestPos);
                     if (BlockUtil.getPlaceSide(chestPos) == null && BlockUtil.clientCanPlace(chestPos, this.breakCrystal.getValue())) {
                        if (this.getHelper(chestPos) != null) {
                           this.tryPlaceBlock(this.getHelper(chestPos));
                        } else if (BlockUtil.getPlaceSide(chestPos.below()) == null
                           && BlockUtil.clientCanPlace(chestPos.below(), this.breakCrystal.getValue())
                           && this.getHelper(chestPos.below()) != null) {
                           this.tryPlaceBlock(this.getHelper(chestPos.below()));
                        }
                     }
                  }
               }
            }

            if (this.extend.getValue()) {
               for (int x : new int[]{1, 0, -1}) {
                  for (int z : new int[]{1, 0, -1}) {
                     BlockPos offsetPos = pos.offset(x, 0, z);
                     if (this.intersectsOtherPlayer(new BlockPos(offsetPos))) {
                        this.planTrapAround(player, offsetPos);
                     }
                  }
               }
            }
         }
      }
   }

   @Override
   public String getInfo() {
      return this.target != null ? this.target.getName().getString() : null;
   }

   public BlockPos getHelper(BlockPos pos) {
      if (!this.helper.getValue()) {
         return null;
      }

      for (Direction i : Direction.values()) {
         if ((!this.checkMine.getValue() || !FlowerClient.BREAK.isMining(pos.relative(i)))
            && BlockUtil.isStrictDirection(pos.relative(i), i.getOpposite())
            && BlockUtil.canPlace(pos.relative(i), this.placeRange.getValue(), this.breakCrystal.getValue())) {
            return pos.relative(i);
         }
      }

      return null;
   }

   public BlockPos getHelper(BlockPos pos, Direction ignore) {
      if (!this.helper.getValue()) {
         return null;
      }

      for (Direction i : Direction.values()) {
         if (i != ignore
            && (!this.checkMine.getValue() || !FlowerClient.BREAK.isMining(pos.relative(i)))
            && BlockUtil.isStrictDirection(pos.relative(i), i.getOpposite())
            && BlockUtil.canPlace(pos.relative(i), this.placeRange.getValue(), this.breakCrystal.getValue())) {
            return pos.relative(i);
         }
      }

      return null;
   }

   private boolean intersectsOtherPlayer(BlockPos pos) {
      if (mc.player.getBoundingBox().intersects(new AABB(pos))) {
         return false;
      }

      for (Entity entity : FlowerClient.THREAD.getPlayers()) {
         if (entity.getBoundingBox().intersects(new AABB(pos)) && entity.isAlive()) {
            return true;
         }
      }

      return false;
   }

   private boolean isBedrockHole(Player player) {
      BlockPos pos = EntityUtil.getEntityPos(player);
      if (!this.isBedrock(pos.below())) {
         return false;
      }

      int bedrockCount = 0;

      for (Direction direction : Direction.values()) {
         if (direction != Direction.UP && direction != Direction.DOWN && this.isBedrock(pos.relative(direction))) {
            bedrockCount++;
         }
      }

      return bedrockCount == 4;
   }

   private boolean isBedrock(BlockPos pos) {
      return mc.level.getBlockState(pos).getBlock() == Blocks.BEDROCK;
   }

   private void tryPlaceTrapBlock(BlockPos pos, boolean anchor, boolean sand, boolean web) {
      if (!this.placeList.contains(pos)) {
         if (!FlowerClient.BREAK.isMining(pos)) {
            if (BlockUtil.canPlace(pos, 6.0, this.breakCrystal.getValue())) {
               if (this.progress < this.blocksPer.getValue()) {
                  if (!(Mth.sqrt((float)mc.player.getEyePosition().distanceToSqr(pos.getCenter())) > this.placeRange.getValue())) {
                     int old = mc.player.getInventory().getSelectedSlot();
                     int block;
                     if (sand) {
                        block = this.findConcreteSlot();
                     } else if (web) {
                        block = this.findCobwebSlot() != -1 ? this.findCobwebSlot() : this.findObsidianSlot();
                     } else {
                        block = anchor && this.findAnchorSlot() != -1 ? this.findAnchorSlot() : this.findObsidianSlot();
                     }

                     if (block != -1) {
                        this.placeList.add(pos);
                        Vec3 rotationVec = this.getClickVec(pos);
                        if (!this.rotate.getValue() || this.rotateTo(rotationVec)) {
                           CombatUtil.attackCrystal(pos, false, this.usingPause.getValue());
                           this.switchToBlockSlot(block);
                           BlockUtil.placeBlock(pos, false);
                           if (this.inventory.getValue()) {
                              this.switchToBlockSlot(block);
                              EntityUtil.syncInventory();
                           } else {
                              this.switchToBlockSlot(old);
                           }

                           this.timer.reset();
                           this.progress++;
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void tryPlaceBlock(BlockPos pos) {
      if (pos != null) {
         if (!this.placeList.contains(pos)) {
            if (!FlowerClient.BREAK.isMining(pos)) {
               if (BlockUtil.canPlace(pos, 6.0, this.breakCrystal.getValue())) {
                  if (this.progress < this.blocksPer.getValue()) {
                     if (!(Mth.sqrt((float)mc.player.getEyePosition().distanceToSqr(pos.getCenter())) > this.placeRange.getValue())) {
                        int old = mc.player.getInventory().getSelectedSlot();
                        int block = this.findObsidianSlot();
                        if (block != -1) {
                           BlockUtil.placedPos.add(pos);
                           this.placeList.add(pos);
                           Vec3 rotationVec = this.getClickVec(pos);
                           if (!this.rotate.getValue() || this.rotateTo(rotationVec)) {
                              CombatUtil.attackCrystal(pos, false, this.usingPause.getValue());
                              this.switchToBlockSlot(block);
                              BlockUtil.placeBlock(pos, false);
                              if (this.inventory.getValue()) {
                                 this.switchToBlockSlot(block);
                                 EntityUtil.syncInventory();
                              } else {
                                 this.switchToBlockSlot(old);
                              }

                              this.timer.reset();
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

   private void switchToBlockSlot(int slot) {
      if (this.inventory.getValue()) {
         InventoryUtil.inventorySwap(slot, mc.player.getInventory().getSelectedSlot());
      } else {
         InventoryUtil.switchToSlot(slot);
      }
   }

   private int findObsidianSlot() {
      return this.inventory.getValue() ? InventoryUtil.findBlockInventorySlot(Blocks.OBSIDIAN) : InventoryUtil.findBlock(Blocks.OBSIDIAN);
   }

   private int findConcreteSlot() {
      return this.inventory.getValue() ? InventoryUtil.findClassInventorySlot(ConcretePowderBlock.class) : InventoryUtil.findClass(ConcretePowderBlock.class);
   }

   private int findCobwebSlot() {
      return this.inventory.getValue() ? InventoryUtil.findBlockInventorySlot(Blocks.COBWEB) : InventoryUtil.findBlock(Blocks.COBWEB);
   }

   private int findAnchorSlot() {
      return this.inventory.getValue() ? InventoryUtil.findBlockInventorySlot(Blocks.RESPAWN_ANCHOR) : InventoryUtil.findBlock(Blocks.RESPAWN_ANCHOR);
   }

   private boolean canUseYawStep() {
      if (mc.player == null) {
         return false;
      }

      boolean allowWhileFlying = ElytraFlight.INSTANCE == null || !ElytraFlight.INSTANCE.isOn() || !ElytraFlight.INSTANCE.isFallFlying();
      boolean rotationBlocked = Velocity.INSTANCE != null && Velocity.INSTANCE.noRotation();
      return (this.whenElytra.getValue() || !mc.player.isFallFlying() && allowWhileFlying) && this.yawStep.getValue() && !rotationBlocked;
   }

   private boolean rotateTo(Vec3 directionVec) {
      if (!this.canUseYawStep()) {
         FlowerClient.ROTATION.lookAt(directionVec);
         return true;
      } else {
         this.directionVec = directionVec;
         return !this.checkFov.getValue() || FlowerClient.ROTATION.inFov(directionVec, this.fov.getValueFloat());
      }
   }

   private Vec3 getClickVec(BlockPos pos) {
      Direction side = BlockUtil.getClickSide(pos);
      return side == null
         ? pos.getCenter()
         : pos.getCenter()
            .add(
               side.getStepX() * 0.5,
               side.getStepY() * 0.5,
               side.getStepZ() * 0.5
            );
   }

   @Override
   public String flowerConfigClassId() {
      return "AutoTrap";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.delay == setting) {
         return "delay";
      } else if (this.targetMod == setting) {
         return "targetMod";
      } else if (this.headMode == setting) {
         return "headMode";
      } else if (this.placeRange == setting) {
         return "placeRange";
      } else if (this.blocksPer == setting) {
         return "blocksPer";
      } else if (this.predictTicks == setting) {
         return "predictTicks";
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
      } else if (this.autoDisable == setting) {
         return "autoDisable";
      } else if (this.range == setting) {
         return "range";
      } else if (this.checkMine == setting) {
         return "checkMine";
      } else if (this.helper == setting) {
         return "helper";
      } else if (this.inventory == setting) {
         return "inventory";
      } else if (this.onlyCrawling == setting) {
         return "onlyCrawling";
      } else if (this.checkElytra == setting) {
         return "checkElytra";
      } else if (this.extend == setting) {
         return "extend";
      } else if (this.antiStep == setting) {
         return "antiStep";
      } else if (this.onlyBreak == setting) {
         return "onlyBreak";
      } else if (this.antiVClip == setting) {
         return "antiVClip";
      } else if (this.vclipHeight == setting) {
         return "vclipHeight";
      } else if (this.head == setting) {
         return "head";
      } else if (this.headExtend == setting) {
         return "headExtend";
      } else if (this.chestUp == setting) {
         return "chestUp";
      } else if (this.onlyBreaking == setting) {
         return "onlyBreaking";
      } else if (this.chest == setting) {
         return "chest";
      } else if (this.onlyGround == setting) {
         return "onlyGround";
      } else if (this.ignoreCrawling == setting) {
         return "ignoreCrawling";
      } else if (this.legs == setting) {
         return "legs";
      } else if (this.legAnchor == setting) {
         return "legAnchor";
      } else if (this.down == setting) {
         return "down";
      } else if (this.onlyHole == setting) {
         return "onlyHole";
      } else if (this.skipBedrockHole == setting) {
         return "skipBedrockHole";
      } else if (this.breakCrystal == setting) {
         return "breakCrystal";
      } else if (this.usingPause == setting) {
         return "usingPause";
      } else {
         return this.selfGround == setting ? "selfGround" : super.flowerConfigSettingFieldId(setting);
      }
   }

   @Override
   public LivingEntity evelyn$runtimeTarget() {
      LivingEntity target2 = FlowerPortRuntime.validTarget(this.target);
      return target2 != null ? target2 : super.evelyn$runtimeTarget();
   }

   private enum Mode {
      Obsidian,
      Anchor,
      Web,
      Concrete;
   }

   public enum TargetMode {
      Single,
      Multi;
   }
}
