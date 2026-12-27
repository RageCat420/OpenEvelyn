package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.Render3DEvent;
import Evelyn.client.api.utils.combat.TargetPriority;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.EntityPackets;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.player.MovementPackets;
import Evelyn.client.api.utils.player.MovementUtil;
import Evelyn.client.api.utils.render.Render3DUtil;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.core.impl.RotationManager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.client.AntiCheat;
import Evelyn.client.mod.modules.impl.player.AutoPot;
import Evelyn.client.mod.modules.impl.player.SpeedMine;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.enums.SwingSide;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.visual.module.FlowerPortRuntime;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.Plane;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.piston.PistonHeadBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class HoleKick extends Module {
   public static final int ROTATION_PRIORITY = 800;
   public static HoleKick INSTANCE;
   private final EnumSetting<HoleKick.Page> page = this.add(new EnumSetting<>("Page", HoleKick.Page.General));
   public final SliderSetting targetRange = this.add(
      new SliderSetting(
         "TargetRange",
         5.0,
         2.0,
         6.0,
         0.1,
         () -> this.page.is(HoleKick.Page.General)
      )
   );
   public final SliderSetting placeRange = this.add(
      new SliderSetting(
         "PlaceRange",
         5.0,
         2.0,
         6.0,
         0.1,
         () -> this.page.is(HoleKick.Page.General)
      )
   );
   public final SliderSetting delay = this.add(
      new SliderSetting(
            "Delay",
            50.0,
            0.0,
            500.0,
            1.0,
            () -> this.page.is(HoleKick.Page.General)
         )
         .setSuffix("ms")
   );
   public final SliderSetting redstoneDelay = this.add(
      new SliderSetting(
            "RedstoneDelay",
            200.0,
            50.0,
            1000.0,
            10.0,
            () -> this.page.is(HoleKick.Page.General)
         )
         .setSuffix("ms")
   );
   public final BooleanSetting rotate = this.add(new BooleanSetting("Rotate", true, () -> this.page.is(HoleKick.Page.General)));
   public final EnumSetting<HoleKick.RotateMode> rotateMode = this.add(
      new EnumSetting<>("RotateMode", HoleKick.RotateMode.OnTick, () -> this.page.is(HoleKick.Page.General) && this.rotate.getValue())
   );
   public final EnumSetting<HoleKick.SwitchMode> switchMode = this.add(
      new EnumSetting<>("SwitchMode", HoleKick.SwitchMode.Inventory, () -> this.page.is(HoleKick.Page.General))
   );
   public final EnumSetting<HoleKick.SwingMode> swingMode = this.add(
      new EnumSetting<>("Swing", HoleKick.SwingMode.Auto, () -> this.page.is(HoleKick.Page.General))
   );
   public final BooleanSetting pauseOnMove = this.add(new BooleanSetting("PauseOnMove", false, () -> this.page.is(HoleKick.Page.General)));
   public final BooleanSetting pauseOnUse = this.add(new BooleanSetting("PauseOnUse", true, () -> this.page.is(HoleKick.Page.General)));
   public final BooleanSetting eatPause = this.add(new BooleanSetting("EatPause", true, () -> this.page.is(HoleKick.Page.General)));
   public final BooleanSetting containerPause = this.add(new BooleanSetting("ContainerPause", true, () -> this.page.is(HoleKick.Page.General)));
   public final EnumSetting<HoleKick.MoveFixMode> moveFix = this.add(
      new EnumSetting<>("MoveFix", HoleKick.MoveFixMode.SprintPacket, () -> this.page.is(HoleKick.Page.General))
   );
   public final BooleanSetting breakCrystal = this.add(new BooleanSetting("BreakCrystal", true, () -> this.page.is(HoleKick.Page.Break)));
   public final EnumSetting<HoleKick.ExplodeMode> explodeMode = this.add(
      new EnumSetting<>("ExplodeMode", HoleKick.ExplodeMode.Packet, () -> this.page.is(HoleKick.Page.Break) && this.breakCrystal.getValue())
   );
   public final BooleanSetting sidePush = this.add(new BooleanSetting("SidePush", false, () -> this.page.is(HoleKick.Page.Special)));
   public final SliderSetting sidePushDelay = this.add(
      new SliderSetting(
            "SidePushDelay",
            200.0,
            0.0,
            1000.0,
            10.0,
            () -> this.page.is(HoleKick.Page.Special) && this.sidePush.getValue()
         )
         .setSuffix("ms")
   );
   public final SliderSetting sidePushMin = this.add(
      new SliderSetting(
         "MinExposure",
         20.0,
         0.0,
         100.0,
         5.0,
         () -> this.page.is(HoleKick.Page.Special) && this.sidePush.getValue()
      )
   );
   public final SliderSetting sidePushMax = this.add(
      new SliderSetting(
         "MaxExposure",
         85.0,
         0.0,
         100.0,
         5.0,
         () -> this.page.is(HoleKick.Page.Special) && this.sidePush.getValue()
      )
   );
   public final BooleanSetting bedrockPush = this.add(new BooleanSetting("BedrockPush", false, () -> this.page.is(HoleKick.Page.Special)));
   public final SliderSetting bedrockDelay = this.add(
      new SliderSetting(
            "BedrockDelay",
            200.0,
            0.0,
            1000.0,
            10.0,
            () -> this.page.is(HoleKick.Page.Special) && this.bedrockPush.getValue()
         )
         .setSuffix("ms")
   );
   public final BooleanSetting autoMine = this.add(new BooleanSetting("AutoMine", true, () -> this.page.is(HoleKick.Page.Mining)));
   public final EnumSetting<HoleKick.MineTarget> mineTarget = this.add(
      new EnumSetting<>("MineTarget", HoleKick.MineTarget.Redstone, () -> this.page.is(HoleKick.Page.Mining) && this.autoMine.getValue())
   );
   public final SliderSetting mineDelay = this.add(
      new SliderSetting(
            "MineDelay",
            150.0,
            0.0,
            500.0,
            10.0,
            () -> this.page.is(HoleKick.Page.Mining) && this.autoMine.getValue()
         )
         .setSuffix("ms")
   );
   public final BooleanSetting savePiston = this.add(new BooleanSetting("SavePiston", false, () -> this.page.is(HoleKick.Page.Mining)));
   public final SliderSetting tryCount = this.add(
      new SliderSetting("TryCount", 3, 1, 20, () -> this.page.is(HoleKick.Page.Mining) && this.savePiston.getValue())
   );
   public final SliderSetting updateDelay = this.add(
      new SliderSetting("UpdateDelay", 2000, 500, 10000, () -> this.page.is(HoleKick.Page.Mining) && this.savePiston.getValue()).setSuffix("ms")
   );
   public final BooleanSetting forcePush = this.add(new BooleanSetting("ForcePush", true, () -> this.page.is(HoleKick.Page.Mining)));
   public final BooleanSetting render = this.add(new BooleanSetting("Render", true, () -> this.page.is(HoleKick.Page.Render)));
   public final ColorSetting pistonColor = this.add(
      new ColorSetting("PistonColor", new Color(0, 150, 255, 80), () -> this.page.is(HoleKick.Page.Render) && this.render.getValue())
   );
   public final ColorSetting pistonOutline = this.add(
      new ColorSetting("PistonOutline", new Color(0, 150, 255, 180), () -> this.page.is(HoleKick.Page.Render) && this.render.getValue())
   );
   public final ColorSetting redstoneColor = this.add(
      new ColorSetting("RedstoneColor", new Color(255, 50, 50, 80), () -> this.page.is(HoleKick.Page.Render) && this.render.getValue())
   );
   public final ColorSetting redstoneOutline = this.add(
      new ColorSetting("RedstoneOutline", new Color(255, 50, 50, 180), () -> this.page.is(HoleKick.Page.Render) && this.render.getValue())
   );
   public final SliderSetting renderLineWidth = this.add(
      new SliderSetting(
         "LineWidth",
         1.5,
         0.1,
         3.0,
         0.1,
         () -> this.page.is(HoleKick.Page.Render) && this.render.getValue()
      )
   );
   private final Timer timer = new Timer();
   private final Timer pushActionTimer = new Timer();
   private final Timer bedrockTimer = new Timer();
   private final Timer sidePushTimer = new Timer();
   public Player currentTarget;
   private boolean isPushing;
   private BlockPos renderPistonPos;
   private BlockPos renderRedstonePos;
   private final Map<UUID, HoleKick.ActivePlan> targetPlans = new HashMap<>();
   private final Map<UUID, Integer> playerTryCountMap = new HashMap<>();
   private final Map<UUID, Long> playerCooldownMap = new HashMap<>();
   private final Map<BlockPos, Long> poweredPistons = new HashMap<>();
   private boolean wasSprinting = false;
   private UUID pushWaitId;
   private int pushWaitRemain;
   private static final int PUSH_WAIT_TICKS = 3;
   private static final double[] EXPOSURE_SAMPLES = new double[]{
      0.1,
      0.3,
      0.5,
      0.7,
      0.9
   };

   public HoleKick() {
      super("HoleKick", "Violently kicks enemies out of holes using pistons.", Module.Category.Combat);
      this.setChinese("坑位踢出");
      INSTANCE = this;
   }

   public boolean isActive() {
      return this.isOn() && this.isPushing && this.currentTarget != null;
   }

   public boolean isHoleKickTarget(BlockPos pos) {
      if (this.isOn() && this.isPushing && pos != null) {
         BlockPos currentTargetBlock = this.mineTarget.getValue() == HoleKick.MineTarget.Piston ? this.renderPistonPos : this.renderRedstonePos;
         return pos.equals(currentTargetBlock);
      } else {
         return false;
      }
   }

   public static boolean canFinishMining(BlockPos pos) {
      HoleKick module = INSTANCE;
      return module != null && module.isOn() && pos != null
         ? !module.isHoleKickTarget(pos) || module.pushActionTimer.passedMs(module.mineDelay.getValue())
         : true;
   }

   public boolean isPlacingBlock() {
      return this.isActive();
   }

   public boolean isPlacingPiston() {
      return this.isActive();
   }

   @Override
   public void onEnable() {
      this.currentTarget = null;
      this.isPushing = false;
      this.renderPistonPos = null;
      this.renderRedstonePos = null;
      this.targetPlans.clear();
      this.playerTryCountMap.clear();
      this.playerCooldownMap.clear();
      this.poweredPistons.clear();
      this.pushWaitId = null;
      this.pushWaitRemain = 0;
      this.pushActionTimer.reset();
      this.bedrockTimer.reset();
      this.sidePushTimer.reset();
      this.timer.reset();
   }

   @Override
   public void onDisable() {
      this.onEnable();
   }

   @EventListener(priority = 300)
   public void onPreTick(ClientTickEvent event) {
      if (!event.isPost() && !nullCheck()) {
         if (this.timer.passedMs(this.delay.getValueInt())) {
            if (!this.pauseOnMove.getValue() || !MovementUtil.isMoving()) {
               if (!this.pauseOnUse.getValue() || !mc.player.isUsingItem()) {
                  if (this.containerPause.getValue() && mc.screen instanceof AbstractContainerScreen) {
                     this.isPushing = false;
                  } else if (this.shouldEatPause()) {
                     this.isPushing = false;
                  } else {
                     AutoPot autoPot = AutoPot.INSTANCE;
                     if (autoPot == null || !autoPot.isOn() || !autoPot.isActivelyThrowing()) {
                        if (!this.hasItem(Items.PISTON) && !this.hasItem(Items.STICKY_PISTON)) {
                           this.isPushing = false;
                           this.renderPistonPos = null;
                        } else if (!this.hasItem(Items.REDSTONE_BLOCK)) {
                           this.isPushing = false;
                           this.renderRedstonePos = null;
                        } else {
                           this.timer.reset();
                           this.currentTarget = null;
                           this.isPushing = false;
                           List<Player> enemies = this.getEnemies();
                           if (enemies.isEmpty()) {
                              this.renderPistonPos = null;
                              this.renderRedstonePos = null;
                              this.targetPlans.clear();
                           } else {
                              if (this.savePiston.getValue()) {
                                 this.cleanupRecords(enemies);
                              }

                              long now = System.currentTimeMillis();
                              this.targetPlans.entrySet().removeIf(e -> now - e.getValue().lastActiveTime > 2500L);
                              this.poweredPistons.entrySet().removeIf(e -> now - e.getValue() > (long)this.redstoneDelay.getValue() * 2L);

                              for (Player target : enemies) {
                                 UUID id = target.getUUID();
                                 List<BlockPos> burrowBlocks = this.getBurrowBlocks(target);
                                 if (burrowBlocks.isEmpty()) {
                                    this.pushWaitId = null;
                                    this.targetPlans.remove(id);
                                 } else {
                                    int lowerBodyY = Mth.floor(target.getBoundingBox().minY);
                                    boolean isUpperBuried = false;
                                    boolean hasBedrock = false;

                                    for (BlockPos b : burrowBlocks) {
                                       if (b.getY() > lowerBodyY) {
                                          isUpperBuried = true;
                                       }

                                       if (mc.level.getBlockState(b).is(Blocks.BEDROCK)) {
                                          hasBedrock = true;
                                       }
                                    }

                                    HoleKick.ActivePlan existingPlan = this.targetPlans.get(id);
                                    boolean planIntersects = existingPlan != null
                                       && new AABB(existingPlan.burrowOrigin)
                                          .inflate(1.6)
                                          .intersects(target.getBoundingBox());
                                    if (this.isEscaped(target.blockPosition())
                                       && !planIntersects
                                       && (!this.sidePush.getValue() || !this.isSidePushTarget(target))
                                       && !hasBedrock) {
                                       this.targetPlans.remove(id);
                                       if (this.savePiston.getValue()) {
                                          this.clearRecord(target);
                                       }
                                    } else {
                                       if (id.equals(this.pushWaitId)) {
                                          if (this.pushWaitRemain > 0) {
                                             this.pushWaitRemain--;
                                             this.currentTarget = target;
                                             this.isPushing = true;
                                             return;
                                          }

                                          this.pushWaitId = null;
                                       }

                                       if (!this.isOnCooldown(target)) {
                                          if (this.bedrockPush.getValue() && hasBedrock) {
                                             List<BlockPos> bedrockBodyCells = this.getBodyCells(target);
                                             boolean fullyInBedrock = true;

                                             for (BlockPos c : bedrockBodyCells) {
                                                if (!mc.level.getBlockState(c).blocksMotion()) {
                                                   fullyInBedrock = false;
                                                   break;
                                                }
                                             }

                                             if (fullyInBedrock) {
                                                this.targetPlans.remove(id);
                                                if (this.savePiston.getValue()) {
                                                   this.clearRecord(target);
                                                }
                                                continue;
                                             }

                                             if (this.bedrockTimer.passedMs((long)this.bedrockDelay.getValue()) && this.tryBedrockPush(target, burrowBlocks)) {
                                                this.bedrockTimer.reset();
                                                this.currentTarget = target;
                                                this.isPushing = true;
                                                return;
                                             }
                                          }

                                          if (isUpperBuried) {
                                             if (this.sidePush.getValue()
                                                && this.isSidePushTarget(target)
                                                && this.sidePushTimer.passedMs((long)this.sidePushDelay.getValue())
                                                && this.trySidePush(target)) {
                                                this.sidePushTimer.reset();
                                                this.currentTarget = target;
                                                this.isPushing = true;
                                                return;
                                             }
                                          } else {
                                             List<HoleKick.PushCandidate> candidates = this.findViableCandidates(target, burrowBlocks);
                                             if (!candidates.isEmpty() && this.doPushSmart(target, candidates)) {
                                                this.currentTarget = target;
                                                this.isPushing = true;
                                                return;
                                             }
                                          }
                                       }
                                    }
                                 }
                              }

                              if (!this.isPushing) {
                                 this.renderPistonPos = null;
                                 this.renderRedstonePos = null;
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

   private List<HoleKick.PushCandidate> findViableCandidates(Player target, List<BlockPos> burrowBlocks) {
      ArrayList<HoleKick.PushCandidate> candidates = new ArrayList<>();
      HashSet<BlockPos> burrowSet = new HashSet<>(burrowBlocks);
      ArrayList<HoleKick.ValidGapRoute> validGapRoutes = new ArrayList<>();

      for (Direction pushDir : Plane.HORIZONTAL) {
         Direction placeDir = pushDir.getOpposite();

         for (BlockPos bPos : burrowBlocks) {
            BlockPos behind = bPos.relative(placeDir);
            if (!burrowSet.contains(behind)) {
               BlockPos cursor = bPos.relative(pushDir);

               for (int depth = 0; burrowSet.contains(cursor) && depth < 6; depth++) {
                  cursor = cursor.relative(pushDir);
               }

               BlockPos exit = cursor;
               boolean ceilingBlocked = mc.level.getBlockState(bPos.above(2)).blocksMotion();
               BlockPos exitVertical = ceilingBlocked ? exit.below() : exit.above();
               if (!mc.level.getBlockState(exit).blocksMotion() && !mc.level.getBlockState(exitVertical).blocksMotion()) {
                  validGapRoutes.add(new HoleKick.ValidGapRoute(pushDir, placeDir, bPos, exit));
               }
            }
         }
      }

      if (validGapRoutes.isEmpty()) {
         return candidates;
      }

      ArrayList<HoleKick.PushCandidate> directKickouts = new ArrayList<>();

      for (HoleKick.ValidGapRoute route : validGapRoutes) {
         BlockPos pistonPos = route.basePos.relative(route.placeDir).above();
         if (this.isPistonSlotViable(pistonPos, route.placeDir) && this.isEntireBodyClear(target, burrowBlocks, route.pushDir, route.basePos)) {
            directKickouts.add(new HoleKick.PushCandidate(route.pushDir, route.placeDir, route.basePos, route.exitPos, true));
         }
      }

      if (!directKickouts.isEmpty()) {
         return directKickouts;
      }

      for (HoleKick.ValidGapRoute route : validGapRoutes) {
         Direction targetPushDir = route.pushDir;
         Direction perpA = targetPushDir.getClockWise();
         Direction perpB = targetPushDir.getCounterClockWise();

         for (BlockPos bPos : burrowBlocks) {
            if (this.dotPerp(bPos.subtract(route.basePos), perpA) != 0) {
               for (Direction alignDir : new Direction[]{perpA, perpB}) {
                  BlockPos targetLinePos = bPos.relative(alignDir);
                  Direction alignPlaceDir;
                  if (this.dotPerp(targetLinePos.subtract(route.basePos), perpA) == 0
                     && this.isPistonSlotViable(bPos.relative(alignPlaceDir = alignDir.getOpposite()).above(), alignPlaceDir)) {
                     candidates.add(new HoleKick.PushCandidate(alignDir, alignPlaceDir, bPos, targetLinePos, false));
                  }
               }
            }
         }
      }

      return candidates;
   }

   private boolean isEntireBodyClear(Player target, List<BlockPos> burrowBlocks, Direction pushDir, BlockPos lineBase) {
      Direction perp = pushDir.getClockWise();

      for (BlockPos b : burrowBlocks) {
         if (this.dotPerp(b.subtract(lineBase), perp) != 0) {
            BlockPos checkAhead = b.relative(pushDir);

            while (burrowBlocks.contains(checkAhead)) {
               checkAhead = checkAhead.relative(pushDir);
            }

            if (mc.level.getBlockState(checkAhead).blocksMotion()) {
               return false;
            }
         }
      }

      return true;
   }

   private int dotPerp(BlockPos diff, Direction perp) {
      return diff.getX() * perp.getStepX() + diff.getZ() * perp.getStepZ();
   }

   private boolean doPushSmart(Player target, List<HoleKick.PushCandidate> candidates) {
      HoleKick.ActivePlan plan = this.targetPlans.get(target.getUUID());

      for (HoleKick.PushCandidate c2 : candidates) {
         double score = 0.0;
         score = c2.isKickout ? score + 5000.0 : score + 1000.0;
         if (plan != null && c2.placeDir == plan.pushDir) {
            score += 500.0;
         }

         if (plan != null && c2.placeDir == plan.pushDir.getOpposite()) {
            score -= 9999.0;
         }

         int extended = this.openSidesExtended(c2.exitPos, c2.placeDir);
         score += extended * 40;
         if (extended == 0) {
            score -= 150.0;
         }

         BlockPos pistonPos;
         if (this.canPlaceBlockStrict(pistonPos = c2.basePos.relative(c2.placeDir).above())) {
            score += 25.0;
         }

         if (BlockUtil.getPlaceSide(pistonPos, this.placeRange.getValue()) != null) {
            score += 15.0;
         }

         if (mc.level.getBlockState(pistonPos).getBlock() instanceof PistonBaseBlock && this.checkPistonFacing(pistonPos, c2.placeDir)) {
            score += 150.0;
         }

         c2.score = score;
      }

      candidates.sort(Comparator.comparingDouble(c -> -c.score));

      for (HoleKick.PushCandidate best : candidates) {
         BlockPos pistonPos = best.basePos.relative(best.placeDir).above();
         BlockState state = mc.level.getBlockState(pistonPos);
         if (state.getBlock() instanceof PistonBaseBlock) {
            if (this.checkPistonFacing(pistonPos, best.placeDir)) {
               this.renderPistonPos = pistonPos;
               BlockPos powerPos = this.findAdjacentRedstone(pistonPos);
               this.bindPlan(target, best.placeDir, best.basePos);
               if (powerPos != null) {
                  this.renderRedstonePos = powerPos;
                  if (this.autoMine.getValue()) {
                     BlockPos targetToMine = this.mineTarget.getValue() == HoleKick.MineTarget.Piston ? pistonPos : powerPos;
                     this.prepareSpeedMine(targetToMine);
                     if (this.pushActionTimer.passedMs((long)this.mineDelay.getValue())) {
                        this.breakTargetInstant(targetToMine);
                        this.recordTry(target);
                     }
                  }

                  return true;
               }

               if (this.doPower(pistonPos, best.placeDir, best.basePos)) {
                  this.pushActionTimer.reset();
                  this.recordTry(target);
                  return true;
               }

               return true;
            }

            if (this.autoMine.getValue()) {
               this.breakTargetInstant(pistonPos);
            }
         } else if (!this.tooCloseToSelf(pistonPos, target)) {
            this.clearCrystalAt(pistonPos);
            if (this.canPlaceBlockStrict(pistonPos)) {
               if (BlockUtil.getPlaceSide(pistonPos, this.placeRange.getValue()) != null || !this.downPower(pistonPos, best.basePos, best.placeDir)) {
                  this.bindPlan(target, best.placeDir, best.basePos);
                  this.doPiston(best.placeDir, pistonPos, best.basePos);
                  this.pushActionTimer.reset();
                  this.recordTry(target);
                  return true;
               }
               break;
            }
         }
      }

      return false;
   }

   private void bindPlan(Player target, Direction dir, BlockPos origin) {
      HoleKick.ActivePlan plan = this.targetPlans.computeIfAbsent(target.getUUID(), u -> new HoleKick.ActivePlan(dir, origin.immutable()));
      plan.lastActiveTime = System.currentTimeMillis();
   }

   private int openSidesExtended(BlockPos pos, Direction exclude) {
      int open = 0;

      for (Direction d : Plane.HORIZONTAL) {
         BlockPos n;
         if (d != exclude && !mc.level.getBlockState(n = pos.relative(d)).blocksMotion() && !mc.level.getBlockState(n.above()).blocksMotion()) {
            open++;
         }
      }

      return open;
   }

   private int openSides(BlockPos feet) {
      int open = 0;

      for (Direction d : Plane.HORIZONTAL) {
         BlockPos n = feet.relative(d);
         if (!mc.level.getBlockState(n).blocksMotion() && !mc.level.getBlockState(n.above()).blocksMotion()) {
            open++;
         }
      }

      return open;
   }

   private boolean isEscaped(BlockPos feet) {
      return !mc.level.getBlockState(feet).blocksMotion() && this.openSides(feet) >= 3;
   }

   private boolean isIntersectingTarget(BlockPos pos, Player target) {
      if (mc.level != null && pos != null && target != null) {
         if (target.getY() - target.yo > 0.05) {
            return false;
         }

         if (target.getY() >= pos.getY() + 0.5) {
            return false;
         }

         BlockState state = mc.level.getBlockState(pos);
         if (!state.blocksMotion()) {
            return false;
         }

         VoxelShape shape = state.getCollisionShape(mc.level, pos);
         if (shape.isEmpty()) {
            return false;
         }

         VoxelShape worldShape = shape.move(pos.getX(), pos.getY(), pos.getZ());
         AABB box = target.getBoundingBox()
            .deflate(0.04, 0.0, 0.04);
         return Shapes.joinIsNotEmpty(Shapes.create(box), worldShape, BooleanOp.AND);
      } else {
         return false;
      }
   }

   private List<BlockPos> getBurrowBlocks(Player target) {
      ArrayList<BlockPos> list = new ArrayList<>();
      if (mc.level == null) {
         return list;
      }

      AABB box = target.getBoundingBox();
      int minX = Mth.floor(box.minX);
      int maxX = Mth.floor(box.maxX);
      int minY = Mth.floor(box.minY);
      int maxY = Mth.floor(box.maxY);
      int minZ = Mth.floor(box.minZ);
      int maxZ = Mth.floor(box.maxZ);
      MutableBlockPos cursor = new MutableBlockPos();

      for (int x = minX; x <= maxX; x++) {
         for (int y = minY; y <= maxY; y++) {
            for (int z = minZ; z <= maxZ; z++) {
               cursor.set(x, y, z);
               if (this.isIntersectingTarget(cursor, target)) {
                  list.add(cursor.immutable());
               }
            }
         }
      }

      return list;
   }

   private double getExposurePercent(Player target) {
      AABB box = target.getBoundingBox()
         .deflate(0.04, 0.0, 0.04);
      int minY = Mth.floor(box.minY);
      int maxY = Mth.floor(box.maxY);
      int open = 0;
      int total = 0;
      MutableBlockPos cursor = new MutableBlockPos();

      for (int y = minY; y <= maxY; y++) {
         for (double fx : EXPOSURE_SAMPLES) {
            for (double fz : EXPOSURE_SAMPLES) {
               double x = box.minX + (box.maxX - box.minX) * fx;
               double z = box.minZ + (box.maxZ - box.minZ) * fz;
               cursor.set(Mth.floor(x), y, Mth.floor(z));
               total++;
               if (!mc.level.getBlockState(cursor).blocksMotion()) {
                  open++;
               }
            }
         }
      }

      return total == 0 ? 0.0 : 100.0 * open / total;
   }

   private boolean isSidePushTarget(Player target) {
      double exposure = this.getExposurePercent(target);
      return exposure >= this.sidePushMin.getValue() && exposure <= this.sidePushMax.getValue();
   }

   private List<BlockPos> getBodyCells(Player target) {
      ArrayList<BlockPos> list = new ArrayList<>();
      AABB box = target.getBoundingBox()
         .deflate(0.04, 0.0, 0.04);
      int minX = Mth.floor(box.minX);
      int maxX = Mth.floor(box.maxX);
      int minY = Mth.floor(box.minY);
      int maxY = Mth.floor(box.maxY);
      int minZ = Mth.floor(box.minZ);
      int maxZ = Mth.floor(box.maxZ);

      for (int x = minX; x <= maxX; x++) {
         for (int y = minY; y <= maxY; y++) {
            for (int z = minZ; z <= maxZ; z++) {
               if (new AABB(
                     x,
                     y,
                     z,
                     x + 1.0,
                     y + 1.0,
                     z + 1.0
                  )
                  .intersects(box)) {
                  list.add(new BlockPos(x, y, z));
               }
            }
         }
      }

      return list;
   }

   private BlockPos getPrimaryExposedAirCell(Player target) {
      AABB box = target.getBoundingBox()
         .deflate(0.04, 0.0, 0.04);
      int feetY = Mth.floor(target.getY());
      BlockPos footCell = null;
      BlockPos chestCell = null;

      for (BlockPos cell : this.getBodyCells(target)) {
         if (new AABB(cell).intersects(box) && !mc.level.getBlockState(cell).blocksMotion()) {
            if (cell.getY() == feetY) {
               footCell = cell;
            } else if (cell.getY() == feetY + 1) {
               chestCell = cell;
            }
         }
      }

      return footCell != null ? footCell : chestCell;
   }

   private boolean trySidePush(Player target) {
      BlockPos airCell = this.getPrimaryExposedAirCell(target);
      if (airCell == null) {
         return false;
      }

      int feetY = Mth.floor(target.getY());

      for (Direction pushDir : Plane.HORIZONTAL) {
         BlockPos pistonPos;
         if (this.canExtract(target, pushDir)
            && !mc.level.getBlockState(airCell.relative(pushDir)).blocksMotion()
            && (pistonPos = airCell.relative(pushDir.getOpposite())).getY() <= feetY + 1
            && !this.tooCloseToSelf(pistonPos, target)) {
            BlockState pistonState = mc.level.getBlockState(pistonPos);
            if (pistonState.getBlock() instanceof PistonBaseBlock) {
               if (!this.checkPistonFacing(pistonPos, pushDir.getOpposite())) {
                  if (this.autoMine.getValue()) {
                     this.breakTargetInstant(pistonPos);
                  }
               } else {
                  this.bindPlan(target, pushDir.getOpposite(), airCell);
                  if (this.findAdjacentRedstone(pistonPos) != null) {
                     this.recordTry(target);
                     this.startPushWait(target);
                     return true;
                  }

                  if (this.doPower(pistonPos, pushDir.getOpposite(), airCell)) {
                     this.recordTry(target);
                     this.startPushWait(target);
                     return true;
                  }
               }
            } else if (!this.canPlaceBlockStrict(pistonPos)) {
               if (this.isPistonDebris(pistonState) && this.autoMine.getValue()) {
                  this.breakTargetInstant(pistonPos);
               }
            } else if (BlockUtil.getPlaceSide(pistonPos, this.placeRange.getValue()) == null) {
               this.downPower(pistonPos, airCell, pushDir.getOpposite());
            } else {
               this.bindPlan(target, pushDir.getOpposite(), airCell);
               if (this.doPiston(pushDir.getOpposite(), pistonPos, airCell)) {
                  this.recordTry(target);
                  this.startPushWait(target);
                  return true;
               }
            }
         }
      }

      return false;
   }

   private boolean tryBedrockPush(Player target, List<BlockPos> burrowBlocks) {
      List<BlockPos> bodyCells = this.getBodyCells(target);
      int feetY = Mth.floor(target.getY());

      for (BlockPos b : burrowBlocks) {
         if (mc.level.getBlockState(b).is(Blocks.BEDROCK)) {
            for (Direction out : Plane.HORIZONTAL) {
               BlockPos exposed = b.relative(out);
               BlockPos pistonPos;
               if (!mc.level.getBlockState(exposed).blocksMotion()
                  && bodyCells.contains(exposed)
                  && (pistonPos = exposed.relative(out)).getY() <= feetY + 1
                  && !this.tooCloseToSelf(pistonPos, target)) {
                  BlockState pistonState = mc.level.getBlockState(pistonPos);
                  if (pistonState.getBlock() instanceof PistonBaseBlock) {
                     if (this.checkPistonFacing(pistonPos, out)) {
                        this.bindPlan(target, out, b);
                        if (this.findAdjacentRedstone(pistonPos) != null) {
                           this.recordTry(target);
                           this.startPushWait(target);
                           return true;
                        }

                        if (this.doPower(pistonPos, out, b)) {
                           this.recordTry(target);
                           this.startPushWait(target);
                           return true;
                        }
                     }
                  } else if (this.canPlaceBlockStrict(pistonPos) && BlockUtil.getPlaceSide(pistonPos, this.placeRange.getValue()) != null) {
                     this.bindPlan(target, out, b);
                     if (this.doPiston(out, pistonPos, b)) {
                        this.recordTry(target);
                        this.startPushWait(target);
                        return true;
                     }
                  }
               }
            }
         }
      }

      return false;
   }

   private boolean canExtract(Player target, Direction dir) {
      AABB box = target.getBoundingBox()
         .deflate(0.04, 0.0, 0.04);
      Axis axis = dir.getAxis();
      boolean xAxis = axis == Axis.X;
      boolean positive = dir.getAxisDirection().getStep() > 0;
      double lo = xAxis ? box.minX : box.minZ;
      double hi = xAxis ? box.maxX : box.maxZ;
      double bLo = xAxis ? box.minZ : box.minX;
      double bHi = xAxis ? box.maxZ : box.maxX;
      int aMin = Mth.floor(positive ? lo : lo - 1.0);
      int aMax = Mth.floor(positive ? hi + 1.0 : hi);
      int bMin = Mth.floor(bLo);
      int bMax = Mth.floor(bHi);
      int yMin = Mth.floor(box.minY);
      int yMax = Mth.floor(box.maxY);
      double needed = 0.0;
      double available = 1.0;
      MutableBlockPos cursor = new MutableBlockPos();

      for (int a = aMin; a <= aMax; a++) {
         for (int b = bMin; b <= bMax; b++) {
            for (int y = yMin; y <= yMax; y++) {
               if (xAxis) {
                  cursor.set(a, y, b);
               } else {
                  cursor.set(b, y, a);
               }

               BlockState state = mc.level.getBlockState(cursor);
               if (state.blocksMotion()) {
                  double cMin = a;
                  double cMax = a + 1.0;
                  boolean transverse = bHi > b
                     && bLo < b + 1.0
                     && box.maxY > y
                     && box.minY < y + 1.0;
                  if (transverse) {
                     if (cMax > lo && cMin < hi) {
                        needed = Math.max(needed, positive ? cMax - lo : hi - cMin);
                     } else if (positive ? cMin >= hi : cMax <= lo) {
                        available = Math.min(available, Math.max(0.0, positive ? cMin - hi : lo - cMax));
                     }
                  }
               }
            }
         }
      }

      return available >= needed - 1e-06;
   }

   private boolean isPistonDebris(BlockState s) {
      return s.getBlock() instanceof PistonBaseBlock || s.getBlock() instanceof PistonHeadBlock || s.getBlock() == Blocks.MOVING_PISTON;
   }

   private boolean isPistonSlotViable(BlockPos pistonPos, Direction i) {
      BlockState state = mc.level.getBlockState(pistonPos);
      if (state.getBlock() instanceof PistonBaseBlock) {
         return this.checkPistonFacing(pistonPos, i);
      }

      if (this.isPistonDebris(state) && this.autoMine.getValue()) {
         this.breakTargetInstant(pistonPos);
      }

      return state.canBeReplaced();
   }

   private void prepareSpeedMine(BlockPos pos) {
      SpeedMine speedMine = SpeedMine.INSTANCE;
      BlockPos currentMine;
      if (speedMine != null && speedMine.isOn() && ((currentMine = SpeedMine.getBreakPos()) == null || !currentMine.equals(pos))) {
         speedMine.mine(pos);
      }
   }

   private void breakTargetInstant(BlockPos pos) {
      SpeedMine speedMine = SpeedMine.INSTANCE;
      if (speedMine != null && !speedMine.isOff()) {
         BlockPos currentMine = SpeedMine.getBreakPos();
         if (currentMine == null || !currentMine.equals(pos)) {
            speedMine.mine(pos);
         }
      }
   }

   private boolean doPiston(Direction lookDir, BlockPos pos, BlockPos targetPos) {
      Direction side = BlockUtil.getPlaceSide(pos, this.placeRange.getValue());
      if (side == null) {
         return false;
      }

      this.renderPistonPos = pos;
      float pistonYaw = this.dirToYaw(lookDir);
      float pistonPitch = this.calcSafePistonPitch(pos);
      Runnable placeAction = () -> {
         this.beginPlaceFix();
         boolean placed = this.switchAndPlace(pos, side, true);
         if (placed) {
            this.swing(InteractionHand.MAIN_HAND);
         }

         this.endPlaceFix();
         if (placed) {
            if (this.findAdjacentRedstone(pos) != null) {
               this.pushActionTimer.reset();
            } else {
               this.doPower(pos, lookDir, targetPos);
            }
         }
      };
      this.executeWithRotation(pistonYaw, pistonPitch, placeAction);
      return true;
   }

   private boolean doPower(BlockPos pistonPos, Direction pistonDir, BlockPos targetPos) {
      Long lastPowerTime = this.poweredPistons.get(pistonPos);
      if (lastPowerTime != null && System.currentTimeMillis() - lastPowerTime < (long)this.redstoneDelay.getValue()) {
         return true;
      }

      Direction facing = this.getPistonFacing(pistonPos);
      Direction pushDir = pistonDir.getOpposite();
      BlockPos dest = targetPos.relative(pushDir);

      for (Direction d : Direction.values()) {
         BlockPos powerPos;
         if (d != facing && !(powerPos = pistonPos.relative(d)).equals(dest) && !powerPos.equals(dest.above())) {
            this.clearCrystalAt(powerPos);
            if (!this.doPowerAt(powerPos)) {
               this.poweredPistons.put(pistonPos.immutable(), System.currentTimeMillis());
               return true;
            }
         }
      }

      return false;
   }

   private boolean doPowerAt(BlockPos powerPos) {
      if (!this.canPlaceBlockStrict(powerPos)) {
         return true;
      }

      Direction side = BlockUtil.getPlaceSide(powerPos, this.placeRange.getValue());
      if (side == null) {
         return true;
      }

      Vec3 hitVec = this.getPlaceHitVec(powerPos, side);
      float[] rot = RotationManager.getRotation(hitVec);
      Runnable placeAction = () -> {
         this.beginPlaceFix();
         if (this.switchAndPlace(powerPos, side, false)) {
            this.swing(InteractionHand.MAIN_HAND);
         }

         this.endPlaceFix();
      };
      this.renderRedstonePos = powerPos;
      this.executeWithRotation(rot[0], rot[1], placeAction);
      return false;
   }

   private boolean downPower(BlockPos pistonPos, BlockPos targetPos, Direction pistonDir) {
      if (BlockUtil.getPlaceSide(pistonPos, this.placeRange.getValue()) != null) {
         return false;
      }

      BlockPos below = pistonPos.below();
      BlockPos dest;
      if (below.equals(dest = targetPos.relative(pistonDir.getOpposite())) || below.equals(dest.above())) {
         return true;
      }

      if (!this.canPlaceBlockStrict(below)) {
         return true;
      }

      Direction side = BlockUtil.getPlaceSide(below, this.placeRange.getValue());
      if (side == null) {
         return true;
      }

      Vec3 hitVec = this.getPlaceHitVec(below, side);
      float[] rot = RotationManager.getRotation(hitVec);
      Runnable placeAction = () -> {
         this.beginPlaceFix();
         if (this.switchAndPlace(below, side, false)) {
            this.swing(InteractionHand.MAIN_HAND);
         }

         this.endPlaceFix();
      };
      this.renderRedstonePos = below;
      this.executeWithRotation(rot[0], rot[1], placeAction);
      return false;
   }

   private boolean switchAndPlace(BlockPos pos, Direction side, boolean isPiston) {
      int previous = mc.player.getInventory().getSelectedSlot();
      int slot = this.findItemSlot(isPiston);
      if (slot < 0) {
         return false;
      }

      HoleKick.SwitchMode mode = this.switchMode.getValue();
      boolean inventory = mode == HoleKick.SwitchMode.Inventory && slot >= 9;
      boolean changed = false;
      int screenSlot = slot < 9 ? slot + 36 : slot;

      try {
         if (inventory) {
            mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, screenSlot, previous, ContainerInput.SWAP, mc.player);
            mc.player.getInventory().tick();
            changed = true;
         } else if (mode == HoleKick.SwitchMode.Silent) {
            mc.getConnection().send(new ServerboundSetCarriedItemPacket(slot));
            changed = true;
         } else if (slot != previous) {
            InventoryUtil.switchToSlot(slot);
            changed = true;
         }

         Vec3 hitVec = this.getPlaceHitVec(pos, side);
         BlockHitResult hit = new BlockHitResult(hitVec, side.getOpposite(), pos.relative(side), false);
         sendSequencedPacket(id -> new ServerboundUseItemOnPacket(InteractionHand.MAIN_HAND, hit, id));
         BlockUtil.placedPos.add(pos);
         return true;
      } finally {
         if (changed) {
            if (inventory) {
               mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, screenSlot, previous, ContainerInput.SWAP, mc.player);
               mc.player.getInventory().tick();
               EntityUtil.syncInventory();
            } else if (mode != HoleKick.SwitchMode.Silent) {
               InventoryUtil.switchToSlot(previous);
            }

            mc.getConnection().send(new ServerboundSetCarriedItemPacket(previous));
         }
      }
   }

   private int findItemSlot(boolean isPiston) {
      HoleKick.SwitchMode mode = this.switchMode.getValue();
      int limit = mode != HoleKick.SwitchMode.Normal && mode != HoleKick.SwitchMode.Silent ? 36 : 9;

      for (int i = 0; i < limit; i++) {
         ItemStack stack = mc.player.getInventory().getItem(i);
         if (isPiston && (stack.is(Items.PISTON) || stack.is(Items.STICKY_PISTON))) {
            return i;
         }

         if (!isPiston && stack.is(Items.REDSTONE_BLOCK)) {
            return i;
         }
      }

      return -1;
   }

   private BlockPos findAdjacentRedstone(BlockPos pos) {
      for (Direction d : Direction.values()) {
         BlockPos side = pos.relative(d);
         if (mc.level.getBlockState(side).is(Blocks.REDSTONE_BLOCK)) {
            return side;
         }
      }

      return null;
   }

   private boolean canPlaceBlockStrict(BlockPos pos) {
      if (mc.player.getEyePosition().distanceToSqr(pos.getCenter()) > this.placeRange.getValue() * this.placeRange.getValue()) {
         return false;
      }

      if (!mc.level.getBlockState(pos).canBeReplaced()) {
         return false;
      }

      AABB box = new AABB(pos);

      for (Entity entity : mc.level.getEntities((Entity)null, box, Entity::isAlive)) {
         if (!(entity instanceof ItemEntity) && !(entity instanceof ExperienceOrb)) {
            return false;
         }
      }

      return true;
   }

   private void executeWithRotation(float yaw, float pitch, Runnable action) {
      if (this.rotate.getValue() && this.rotateMode.getValue() != HoleKick.RotateMode.None) {
         this.sendRotationPacket(yaw, pitch);

         try {
            action.run();
         } finally {
            this.sendRestoreRotationPacket();
         }
      } else {
         action.run();
      }
   }

   private void sendRotationPacket(float yaw, float pitch) {
      if (mc.getConnection() != null && mc.player != null) {
         mc.getConnection()
            .send(new PosRot(mc.player.getX(), mc.player.getY(), mc.player.getZ(), yaw, pitch, mc.player.onGround(), MovementPackets.horizontalCollision()));
      }
   }

   private void sendRestoreRotationPacket() {
      if (mc.getConnection() != null && mc.player != null) {
         mc.getConnection()
            .send(
               new PosRot(
                  mc.player.getX(),
                  mc.player.getY(),
                  mc.player.getZ(),
                  mc.player.getYRot(),
                  mc.player.getXRot(),
                  mc.player.onGround(),
                  MovementPackets.horizontalCollision()
               )
            );
      }
   }

   private void clearCrystalAt(BlockPos pos) {
      if (this.breakCrystal.getValue() && mc.level != null) {
         for (EndCrystal crystal : mc.level.getEntitiesOfClass(EndCrystal.class, new AABB(pos).inflate(2.0))) {
            if (crystal.distanceToSqr(
                  pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5
               )
               <= 4.0) {
               if (this.explodeMode.getValue() == HoleKick.ExplodeMode.Packet) {
                  mc.getConnection().send(EntityPackets.attack(crystal, mc.player.isShiftKeyDown()));
               } else {
                  mc.gameMode.attack(mc.player, crystal);
               }

               this.swing(InteractionHand.MAIN_HAND);
               return;
            }
         }
      }
   }

   private void swing(InteractionHand hand) {
      if (mc.player != null) {
         switch ((HoleKick.SwingMode)this.swingMode.getValue()) {
            case Auto:
               EntityUtil.swingHand(hand, AntiCheat.INSTANCE.interactSwing.getValue());
               break;
            case Main:
               mc.player.swing(InteractionHand.MAIN_HAND);
               break;
            case Off:
               mc.player.swing(InteractionHand.OFF_HAND);
               break;
            case Packet:
               EntityUtil.swingHand(hand, SwingSide.Server);
            case None:
         }
      }
   }

   private boolean checkPistonFacing(BlockPos pistonPos, Direction i) {
      Direction facing = this.getPistonFacing(pistonPos);
      return facing != null && facing.getOpposite() == i;
   }

   private Direction getPistonFacing(BlockPos pos) {
      BlockState state = mc.level.getBlockState(pos);
      return state.getBlock() instanceof PistonBaseBlock ? (Direction)state.getValue(DirectionalBlock.FACING) : null;
   }

   private float calcSafePistonPitch(BlockPos pistonPos) {
      double dy = pistonPos.getY() + 0.5 - (mc.player.getY() + mc.player.getEyeHeight(mc.player.getPose()));
      double dx = pistonPos.getX() + 0.5 - mc.player.getX();
      double dz = pistonPos.getZ() + 0.5 - mc.player.getZ();
      double horizontalDist = Math.sqrt(dx * dx + dz * dz);
      float pitch = (float)(-Math.toDegrees(Math.atan2(dy, horizontalDist)));
      return (float)Math.max(-30.0, Math.min(30.0, pitch));
   }

   private float dirToYaw(Direction dir) {
      return switch (dir) {
         case EAST -> -90.0F;
         case WEST -> 90.0F;
         case NORTH -> 180.0F;
         case SOUTH -> 0.0F;
         default -> mc.player.getYRot();
      };
   }

   private Vec3 getPlaceHitVec(BlockPos pos, Direction side) {
      return pos.relative(side).getCenter().add(Vec3.atLowerCornerOf(side.getOpposite().getUnitVec3i()).scale(0.5));
   }

   private boolean tooCloseToSelf(BlockPos pos, Player target) {
      double hDiff = mc.player.getY() - target.getY();
      return (hDiff <= -1.0 || hDiff >= 2.0)
         && mc.player.distanceToSqr(pos.getCenter()) < 6.76;
   }

   private boolean shouldEatPause() {
      if (!this.eatPause.getValue()) {
         return false;
      } else {
         return !mc.player.isUsingItem() ? false : mc.player.getUseItem().getItem() instanceof PotionItem || mc.player.getUseItem().has(DataComponents.FOOD);
      }
   }

   private boolean hasItem(Item item) {
      for (int i = 0; i < 36; i++) {
         if (mc.player.getInventory().getItem(i).is(item)) {
            return true;
         }
      }

      return false;
   }

   private List<Player> getEnemies() {
      ArrayList<Player> list = new ArrayList<>();
      double maxDistSq = this.targetRange.getValue() * this.targetRange.getValue();

      for (Player p : mc.level.players()) {
         if (p != mc.player
            && p.isAlive()
            && !p.isSpectator()
            && (FlowerClient.FRIEND == null || !FlowerClient.FRIEND.isFriend(p))
            && mc.player.distanceToSqr(p) <= maxDistSq) {
            list.add(p);
         }
      }

      list.sort(TargetPriority.comparator());
      return list;
   }

   private boolean isOnCooldown(Player target) {
      if (!this.savePiston.getValue()) {
         return false;
      }

      Long end = this.playerCooldownMap.get(target.getUUID());
      if (end != null) {
         if (System.currentTimeMillis() < end) {
            return true;
         }

         this.playerCooldownMap.remove(target.getUUID());
         this.playerTryCountMap.remove(target.getUUID());
      }

      return false;
   }

   private void recordTry(Player target) {
      if (this.savePiston.getValue()) {
         UUID id = target.getUUID();
         int count = this.playerTryCountMap.getOrDefault(id, 0) + 1;
         this.playerTryCountMap.put(id, count);
         if (count >= this.tryCount.getValue()) {
            this.playerCooldownMap.put(id, System.currentTimeMillis() + (long)this.updateDelay.getValue());
            this.playerTryCountMap.remove(id);
         }
      }
   }

   private void clearRecord(Player target) {
      this.playerTryCountMap.remove(target.getUUID());
      this.playerCooldownMap.remove(target.getUUID());
   }

   private void cleanupRecords(List<Player> enemies) {
      HashSet<UUID> alive = new HashSet<>();

      for (Player p : enemies) {
         alive.add(p.getUUID());
      }

      this.playerTryCountMap.keySet().removeIf(u -> !alive.contains(u));
   }

   private void beginPlaceFix() {
      if (this.moveFix.getValue() != HoleKick.MoveFixMode.Off) {
         if (this.moveFix.getValue() == HoleKick.MoveFixMode.SprintPacket) {
            this.wasSprinting = mc.player.isSprinting();
            if (this.wasSprinting) {
               mc.getConnection().send(new ServerboundPlayerCommandPacket(mc.player, Action.STOP_SPRINTING));
            }
         }
      }
   }

   private void endPlaceFix() {
      if (this.moveFix.getValue() != HoleKick.MoveFixMode.Off) {
         if (this.moveFix.getValue() == HoleKick.MoveFixMode.SprintPacket && this.wasSprinting) {
            mc.getConnection().send(new ServerboundPlayerCommandPacket(mc.player, Action.START_SPRINTING));
         }
      }
   }

   private void startPushWait(Player target) {
      this.pushWaitId = target.getUUID();
      this.pushWaitRemain = 3;
   }

   @EventListener
   public void onRender3D(Render3DEvent event) {
      if (!nullCheck() && this.render.getValue()) {
         if (this.renderPistonPos != null) {
            Render3DUtil.drawFill(event.matrixStack, new AABB(this.renderPistonPos), this.pistonColor.getValue());
            Render3DUtil.drawBox(event.matrixStack, new AABB(this.renderPistonPos), this.pistonOutline.getValue(), this.renderLineWidth.getValueFloat());
         }

         if (this.renderRedstonePos != null) {
            Render3DUtil.drawFill(event.matrixStack, new AABB(this.renderRedstonePos), this.redstoneColor.getValue());
            Render3DUtil.drawBox(event.matrixStack, new AABB(this.renderRedstonePos), this.redstoneOutline.getValue(), this.renderLineWidth.getValueFloat());
         }
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "HoleKick";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.page == setting) {
         return "page";
      } else if (this.targetRange == setting) {
         return "targetRange";
      } else if (this.placeRange == setting) {
         return "placeRange";
      } else if (this.delay == setting) {
         return "delay";
      } else if (this.redstoneDelay == setting) {
         return "redstoneDelay";
      } else if (this.rotate == setting) {
         return "rotate";
      } else if (this.rotateMode == setting) {
         return "rotateMode";
      } else if (this.switchMode == setting) {
         return "switchMode";
      } else if (this.swingMode == setting) {
         return "swingMode";
      } else if (this.pauseOnMove == setting) {
         return "pauseOnMove";
      } else if (this.pauseOnUse == setting) {
         return "pauseOnUse";
      } else if (this.eatPause == setting) {
         return "eatPause";
      } else if (this.containerPause == setting) {
         return "containerPause";
      } else if (this.moveFix == setting) {
         return "moveFix";
      } else if (this.breakCrystal == setting) {
         return "breakCrystal";
      } else if (this.explodeMode == setting) {
         return "explodeMode";
      } else if (this.sidePush == setting) {
         return "sidePush";
      } else if (this.sidePushDelay == setting) {
         return "sidePushDelay";
      } else if (this.sidePushMin == setting) {
         return "sidePushMin";
      } else if (this.sidePushMax == setting) {
         return "sidePushMax";
      } else if (this.bedrockPush == setting) {
         return "bedrockPush";
      } else if (this.bedrockDelay == setting) {
         return "bedrockDelay";
      } else if (this.autoMine == setting) {
         return "autoMine";
      } else if (this.mineTarget == setting) {
         return "mineTarget";
      } else if (this.mineDelay == setting) {
         return "mineDelay";
      } else if (this.savePiston == setting) {
         return "savePiston";
      } else if (this.tryCount == setting) {
         return "tryCount";
      } else if (this.updateDelay == setting) {
         return "updateDelay";
      } else if (this.forcePush == setting) {
         return "forcePush";
      } else if (this.render == setting) {
         return "render";
      } else if (this.pistonColor == setting) {
         return "pistonColor";
      } else if (this.pistonOutline == setting) {
         return "pistonOutline";
      } else if (this.redstoneColor == setting) {
         return "redstoneColor";
      } else if (this.redstoneOutline == setting) {
         return "redstoneOutline";
      } else if (this.renderLineWidth == setting) {
         return "renderLineWidth";
      } else if (this.drawn == setting) {
         return "drawn";
      } else {
         return this.getBindSetting() == setting ? "bindSetting" : null;
      }
   }

   @Override
   public LivingEntity evelyn$runtimeTarget() {
      LivingEntity living = FlowerPortRuntime.validTarget(this.currentTarget);
      return living != null ? living : null;
   }

   private static final class ActivePlan {
      final Direction pushDir;
      final BlockPos burrowOrigin;
      long lastActiveTime;

      ActivePlan(Direction pushDir, BlockPos burrowOrigin) {
         this.pushDir = pushDir;
         this.burrowOrigin = burrowOrigin;
         this.lastActiveTime = System.currentTimeMillis();
      }
   }

   public enum ExplodeMode {
      Normal,
      Packet;
   }

   public enum MineTarget {
      Piston,
      Redstone;
   }

   public enum MoveFixMode {
      Off,
      SprintPacket;
   }

   public enum Page {
      General,
      Break,
      Special,
      Mining,
      Render;
   }

   public static class PushCandidate {
      public final Direction pushDir;
      public final Direction placeDir;
      public final BlockPos basePos;
      public final BlockPos exitPos;
      public final boolean isKickout;
      public double score;

      public PushCandidate(Direction pushDir, Direction placeDir, BlockPos basePos, BlockPos exitPos, boolean isKickout) {
         this.pushDir = pushDir;
         this.placeDir = placeDir;
         this.basePos = basePos;
         this.exitPos = exitPos;
         this.isKickout = isKickout;
      }
   }

   public enum RotateMode {
      Default,
      None,
      Normal,
      Smooth,
      OnTick,
      C06;
   }

   public enum SwingMode {
      Auto,
      Main,
      Off,
      Packet,
      None;
   }

   public enum SwitchMode {
      Default,
      None,
      Normal,
      Silent,
      Inventory;
   }

   private static class ValidGapRoute {
      final Direction pushDir;
      final Direction placeDir;
      final BlockPos basePos;
      final BlockPos exitPos;

      ValidGapRoute(Direction pushDir, Direction placeDir, BlockPos basePos, BlockPos exitPos) {
         this.pushDir = pushDir;
         this.placeDir = placeDir;
         this.basePos = basePos;
         this.exitPos = exitPos;
      }
   }
}
