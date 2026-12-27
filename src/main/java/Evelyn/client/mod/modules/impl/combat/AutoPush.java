package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.Render3DEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.events.impl.UpdateRotateEvent;
import Evelyn.client.api.utils.combat.CombatUtil;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.player.MovementPackets;
import Evelyn.client.api.utils.player.MovementUtil;
import Evelyn.client.api.utils.player.PacketInput;
import Evelyn.client.api.utils.render.Render3DUtil;
import Evelyn.client.api.utils.world.BlockPosX;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.core.impl.RotationManager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.movement.ElytraFlight;
import Evelyn.client.mod.modules.impl.movement.Velocity;
import Evelyn.client.mod.modules.impl.player.AutoPot;
import Evelyn.client.mod.modules.impl.player.SpeedMine;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.visual.module.FlowerPortRuntime;
import java.awt.Color;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public class AutoPush extends Module {
   public static AutoPush INSTANCE;
   public final SliderSetting targetRange = this.add(
      new SliderSetting(
         "Range", 5.0, 2.0, 6.0
      )
   );
   public final SliderSetting placeRange = this.add(
      new SliderSetting(
         "PlaceRange",
         5.0,
         2.0,
         6.0
      )
   );
   public final SliderSetting delay = this.add(new SliderSetting("Delay", 50, 0, 500));
   public final BooleanSetting rotate = this.add(new BooleanSetting("Rotate", true));
   public final EnumSetting<AutoPush.RotateMode> rotateMode = this.add(
      new EnumSetting<>("RotateMode", AutoPush.RotateMode.Normal, () -> this.rotate.getValue())
   );
   public final BooleanSetting breakCrystal = this.add(new BooleanSetting("BreakCrystal", true));
   public final BooleanSetting invSwap = this.add(new BooleanSetting("InvSwap", false));
   public final BooleanSetting pauseOnMove = this.add(new BooleanSetting("PauseOnMove", false));
   public final BooleanSetting pauseOnUse = this.add(new BooleanSetting("PauseOnUse", true));
   public final BooleanSetting eatPause = this.add(new BooleanSetting("EatPause", true));
   public final BooleanSetting syncCrystal = this.add(new BooleanSetting("SyncCrystal", false));
   public final BooleanSetting containerPause = this.add(new BooleanSetting("ContainerPause", true));
   public final BooleanSetting autoMine = this.add(new BooleanSetting("AutoMine", true));
   public final EnumSetting<AutoPush.MoveFixMode> moveFix = this.add(new EnumSetting<>("MoveFix", AutoPush.MoveFixMode.SprintPacket));
   public final SliderSetting holdTicks = this.add(new SliderSetting("HoldTicks", 5, 1, 20));
   public final BooleanSetting savePiston = this.add(new BooleanSetting("SavePiston", false));
   public final SliderSetting tryCount = this.add(new SliderSetting("TryCount", 3, 1, 20, () -> this.savePiston.getValue()));
   public final SliderSetting updateDelay = this.add(new SliderSetting("UpdateDelay", 2000, 500, 10000, () -> this.savePiston.getValue()));
   public final BooleanSetting forcePush = this.add(new BooleanSetting("ForcePush", true));
   private final BooleanSetting renderSettings = this.add(new BooleanSetting("Render", true)).setParent();
   private final BooleanSetting renderPlace = this.add(new BooleanSetting("RenderPlace", true, () -> this.renderSettings.isOpen()));
   private final ColorSetting pistonColor = this.add(new ColorSetting("PistonColor", new Color(0, 150, 255, 80), () -> this.renderSettings.isOpen() && this.renderPlace.getValue()));
   private final ColorSetting pistonOutline = this.add(new ColorSetting("PistonOutline", new Color(0, 150, 255, 180), () -> this.renderSettings.isOpen() && this.renderPlace.getValue()));
   private final ColorSetting redstoneColor = this.add(new ColorSetting("RedstoneColor", new Color(255, 50, 50, 80), () -> this.renderSettings.isOpen() && this.renderPlace.getValue()));
   private final ColorSetting redstoneOutline = this.add(new ColorSetting("RedstoneOutline", new Color(255, 50, 50, 180), () -> this.renderSettings.isOpen() && this.renderPlace.getValue()));
   private final SliderSetting renderLineWidth = this.add(
      new SliderSetting(
         "LineWidth",
         1.5,
         0.1,
         3.0,
         0.1,
         () -> this.renderSettings.isOpen() && this.renderPlace.getValue()
      )
   );
   private final Timer timer = new Timer();
   public Player currentTarget = null;
   private boolean active = false;
   private boolean rotating = false;
   private float targetYaw = 0.0F;
   private float targetPitch = 0.0F;
   private int holdTicksLeft = 0;
   private float restoreYaw = 0.0F;
   private float restorePitch = 0.0F;
   private boolean restoreRotation = false;
   private BlockPos pos2 = null;
   private BlockPos pos3 = null;
   private final Map<UUID, Integer> map = new HashMap<>();
   private final Map<UUID, Long> map2 = new HashMap<>();
   private Direction direction = null;
   private boolean wasSprinting = false;
   private boolean wasSneaking = false;

   public boolean isActive() {
      return this.isOn() && this.active && this.currentTarget != null;
   }

   public AutoPush() {
      super("AutoPush", Module.Category.Combat);
      INSTANCE = this;
      this.setChinese("自动推人");
   }

   @Override
   public void onEnable() {
      this.currentTarget = null;
      this.active = false;
      this.rotating = false;
      this.holdTicksLeft = 0;
      this.restoreRotation = false;
      this.pos2 = null;
      this.pos3 = null;
      this.map.clear();
      this.map2.clear();
   }

   @Override
   public void onDisable() {
      this.currentTarget = null;
      this.active = false;
      this.rotating = false;
      this.holdTicksLeft = 0;
      this.restoreRotation = false;
      this.pos2 = null;
      this.pos3 = null;
      this.map.clear();
      this.map2.clear();
   }

   private boolean isOnCooldown(Player target) {
      if (!this.savePiston.getValue()) {
         return false;
      }

      UUID uuid = target.getUUID();
      Long cooldownEnd = this.map2.get(uuid);
      if (cooldownEnd != null) {
         if (System.currentTimeMillis() < cooldownEnd) {
            return true;
         }

         this.map2.remove(uuid);
         this.map.remove(uuid);
      }

      return false;
   }

   private void recordPistonUse(Player target) {
      if (this.savePiston.getValue()) {
         UUID uuid = target.getUUID();
         int count = this.map.getOrDefault(uuid, 0) + 1;
         this.map.put(uuid, count);
         if (count >= this.tryCount.getValueInt()) {
            long cooldownEnd = System.currentTimeMillis() + this.updateDelay.getValueInt();
            this.map2.put(uuid, cooldownEnd);
            this.map.remove(uuid);
         }
      }
   }

   private void clearCooldown(Player target) {
      UUID uuid = target.getUUID();
      this.map.remove(uuid);
      this.map2.remove(uuid);
   }

   private void pruneTrackedPlayers(List<Player> currentEnemies) {
      Set<UUID> activeUUIDs = new HashSet<>();

      for (Player p : currentEnemies) {
         if (p != null && p.isAlive()) {
            activeUUIDs.add(p.getUUID());
         }
      }

      this.map.keySet().removeIf(uuid -> !activeUUIDs.contains(uuid));
   }

   private boolean isConsumable(ItemStack stack) {
      return stack.has(DataComponents.FOOD) || stack.getItem() instanceof PotionItem || stack.getItem() == Items.MILK_BUCKET;
   }

   private boolean isEating() {
      if (this.eatPause.getValue() && mc.player != null) {
         if (mc.player.isUsingItem()) {
            ItemStack usingStack = mc.player.getUseItem();
            if (this.isConsumable(usingStack)) {
               return true;
            }
         }

         return mc.options.keyUse.isDown() && (this.isConsumable(mc.player.getMainHandItem()) || this.isConsumable(mc.player.getOffhandItem()));
      } else {
         return false;
      }
   }

   @EventListener
   public void onRender3D(Render3DEvent event) {
      if (this.renderSettings.getValue() && this.renderPlace.getValue()) {
         if (mc.player != null && mc.level != null) {
            if (this.pos2 != null) {
               AABB pistonBox = new AABB(this.pos2);
               Render3DUtil.draw3DBox(event.matrixStack, pistonBox, this.pistonColor.getValue(), this.pistonOutline.getValue(), true, true);
            }

            if (this.pos3 != null) {
               AABB redstoneBox = new AABB(this.pos3);
               Render3DUtil.draw3DBox(event.matrixStack, redstoneBox, this.redstoneColor.getValue(), this.redstoneOutline.getValue(), true, true);
            }
         }
      }
   }

   private float computePistonPitch(BlockPos pistonPos) {
      if (mc.player == null) {
         return 0.0F;
      }

      double dy = pistonPos.getY() + 0.5 - (mc.player.getY() + mc.player.getEyeHeight(mc.player.getPose()));
      double dx = pistonPos.getX() + 0.5 - mc.player.getX();
      double dz = pistonPos.getZ() + 0.5 - mc.player.getZ();
      double horizontalDist = Math.sqrt(dx * dx + dz * dz);
      float naturalPitch = (float)(-Math.toDegrees(Math.atan2(dy, horizontalDist)));
      return Mth.clamp(naturalPitch, -30.0F, 30.0F);
   }

   private void queueRotation(Direction dir, float pitch) {
      if (this.rotateMode.getValue() != AutoPush.RotateMode.C06) {
         switch (dir) {
            case EAST:
               this.targetYaw = -90.0F;
               break;
            case WEST:
               this.targetYaw = 90.0F;
               break;
            case NORTH:
               this.targetYaw = 180.0F;
               break;
            case SOUTH:
               this.targetYaw = 0.0F;
               break;
            default:
               return;
         }

         this.targetPitch = pitch;
         this.rotating = true;
         this.holdTicksLeft = (int)this.holdTicks.getValue();
      }
   }

   private void queueDirectionRotation(Direction dir) {
      this.queueRotation(dir, 0.0F);
   }

   public void pistonFacing(Direction facing) {
      this.direction = facing;
   }

   @EventListener(priority = -190)
   public void onRotation(UpdateRotateEvent event) {
      if (mc.player != null) {
         if (this.rotateMode.getValue() != AutoPush.RotateMode.C06) {
            if (this.canRotate()) {
               if (this.rotating && this.holdTicksLeft > 0) {
                  float targetYaw = this.targetYaw;
                  float targetPitch = this.targetPitch;
                  if (this.restoreRotation) {
                     targetPitch = this.restorePitch;
                     this.restoreRotation = false;
                  }

                  event.setYaw(targetYaw);
                  event.setPitch(targetPitch);
                  this.holdTicksLeft--;
                  if (this.holdTicksLeft <= 0) {
                     this.rotating = false;
                  }
               } else if (this.restoreRotation) {
                  event.setYaw(this.restoreYaw);
                  event.setPitch(this.restorePitch);
                  this.restoreRotation = false;
               }
            }
         }
      }
   }

   private void beginMoveFix() {
      if (mc.player != null && this.moveFix.getValue() != AutoPush.MoveFixMode.Off) {
         switch ((AutoPush.MoveFixMode)this.moveFix.getValue()) {
            case SprintPacket:
               this.wasSprinting = mc.player.isSprinting();
               if (this.wasSprinting) {
                  mc.player.connection.send(new ServerboundPlayerCommandPacket(mc.player, Action.STOP_SPRINTING));
               }
               break;
            case SneakPacket:
               this.wasSneaking = mc.player.isShiftKeyDown();
               if (!this.wasSneaking) {
                  mc.player.connection.send(new ServerboundPlayerInputPacket(PacketInput.withSneak(mc.player.input.keyPresses, true)));
               }
         }
      }
   }

   private void endMoveFix() {
      if (mc.player != null && this.moveFix.getValue() != AutoPush.MoveFixMode.Off) {
         switch ((AutoPush.MoveFixMode)this.moveFix.getValue()) {
            case SprintPacket:
               if (this.wasSprinting) {
                  mc.player.connection.send(new ServerboundPlayerCommandPacket(mc.player, Action.START_SPRINTING));
               }
               break;
            case SneakPacket:
               if (!this.wasSneaking) {
                  mc.player.connection.send(new ServerboundPlayerInputPacket(PacketInput.withSneak(mc.player.input.keyPresses, false)));
               }
         }
      }
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (mc.player != null && mc.level != null) {
         if (this.timer.passedMs(this.delay.getValue())) {
            if (!this.pauseOnMove.getValue() || !MovementUtil.isMoving()) {
               if (!this.pauseOnUse.getValue() || !mc.player.isUsingItem()) {
                  if (this.containerPause.getValue() && mc.screen instanceof AbstractContainerScreen) {
                     this.active = false;
                  } else if (this.isEating()) {
                     this.active = false;
                  } else if (AutoPot.INSTANCE == null || !AutoPot.INSTANCE.isOn() || !AutoPot.INSTANCE.isActivelyThrowing()) {
                     if (this.syncCrystal.getValue() && this.isSyncCrystalReady()) {
                        this.active = false;
                     } else if (this.findRedstoneSlot() != -1 && this.findPistonSlot() != -1) {
                        this.timer.reset();
                        this.currentTarget = null;
                        this.active = false;
                        List<Player> enemies = CombatUtil.getEnemies(this.targetRange.getValue());
                        if (enemies != null && !enemies.isEmpty()) {
                           if (this.savePiston.getValue()) {
                              this.pruneTrackedPlayers(enemies);
                           }

                           for (Player target : enemies) {
                              if (target != null && target.isAlive() && target != mc.player) {
                                 if (!this.isPushable(target)) {
                                    if (this.savePiston.getValue()) {
                                       this.clearCooldown(target);
                                    }
                                 } else if (!this.isOnCooldown(target)) {
                                    BlockPos targetPos = EntityUtil.getEntityPos(target);
                                    if (this.tryPushTarget(targetPos, target)) {
                                       this.currentTarget = target;
                                       this.active = true;
                                       return;
                                    }
                                 }
                              }
                           }

                           if (!this.active) {
                              this.pos2 = null;
                              this.pos3 = null;
                           }
                        } else {
                           this.pos2 = null;
                           this.pos3 = null;
                        }
                     } else {
                        this.active = false;
                        this.pos2 = null;
                        this.pos3 = null;
                     }
                  }
               }
            }
         }
      }
   }

   private boolean isSyncCrystalReady() {
      try {
         Class<?> bridgeClass = Class.forName("net.Estradiol.client.util.HoPRCBridge");
         Method method = bridgeClass.getMethod("isEstraCrystalReady");
         return (Boolean)method.invoke(null);
      } catch (Throwable e) {
         return false;
      }
   }

   private boolean tryPushTarget(BlockPos targetPos, Player target) {
      boolean ceilingBlocked = mc.level.getBlockState(targetPos.above(2)).blocksMotion();
      return !ceilingBlocked ? this.tryPushOpenAir(targetPos, target) : this.tryPushEnclosed(targetPos, target);
   }

   private boolean tryPushOpenAir(BlockPos targetPos, Player target) {
      for (Direction i : this.getSortedDirections(targetPos, target)) {
         BlockPos pos = targetPos.relative(i).above();
         if (this.getBlock(pos) instanceof PistonBaseBlock && this.isPistonFacing(pos, i) && this.canPushDirection(targetPos, i)) {
            for (Direction d2 : Direction.values()) {
               if (this.getBlock(pos.relative(d2)) == Blocks.REDSTONE_BLOCK) {
                  if (this.autoMine.getValue()) {
                     SpeedMine.INSTANCE.mine(pos.relative(d2));
                  }

                  if (this.rotate.getValue()) {
                     this.queueDirectionRotation(i);
                  }

                  this.pos2 = pos;
                  this.pos3 = pos.relative(d2);
                  this.recordPistonUse(target);
                  return true;
               }
            }
         }
      }

      for (Direction i : this.getSortedDirections(targetPos, target)) {
         BlockPos pos = targetPos.relative(i).above();
         if (this.getBlock(pos) instanceof PistonBaseBlock && this.isPistonFacing(pos, i) && this.canPushDirection(targetPos, i)) {
            this.pos2 = pos;
            if (this.placeRedstonePower(pos, i)) {
               this.recordPistonUse(target);
               return true;
            }
         }
      }

      for (Direction i : this.getSortedDirections(targetPos, target)) {
         BlockPos pos = targetPos.relative(i).above();
         if (!this.isTargetOffsetVertically(pos, target)) {
            this.breakCrystalNear(pos);
            if (this.canPushDirection(targetPos, i) && BlockUtil.clientCanPlace(pos, false)) {
               if (BlockUtil.getPlaceSide(pos) != null || !this.tryPlaceRedstoneBelow(pos)) {
                  if (this.forcePush.getValue() && !this.isPushSpaceOpen(targetPos, i)) {
                     this.mineUpperObstructions(targetPos, i);
                  }

                  this.placePiston(i, pos, this.autoMine.getValue());
                  this.recordPistonUse(target);
                  return true;
               }
               break;
            }
         }
      }

      if (this.getBlock(targetPos) == Blocks.AIR && !this.forcePush.getValue()) {
         return false;
      }

      for (Direction i : this.getSortedDirections(targetPos, target)) {
         BlockPos pos = targetPos.relative(i).above();

         for (Direction d2 : Direction.values()) {
            if (this.getBlock(pos) instanceof PistonBaseBlock && this.getBlock(pos.relative(d2)) == Blocks.REDSTONE_BLOCK && this.isPistonFacing(pos, i)) {
               if (this.autoMine.getValue()) {
                  SpeedMine.INSTANCE.mine(pos.relative(d2));
               }

               if (this.rotate.getValue()) {
                  this.queueDirectionRotation(i);
               }

               this.pos2 = pos;
               this.pos3 = pos.relative(d2);
               this.recordPistonUse(target);
               return true;
            }
         }
      }

      for (Direction i : this.getSortedDirections(targetPos, target)) {
         BlockPos pos = targetPos.relative(i).above();
         if (this.getBlock(pos) instanceof PistonBaseBlock && this.isPistonFacing(pos, i)) {
            for (Direction d2 : Direction.values()) {
               if (mc.level.isEmptyBlock(pos.relative(d2))) {
                  this.breakCrystalNear(pos.relative(d2));
                  this.pos2 = pos;
                  if (!this.tryPlaceRedstone(pos, d2, i)) {
                     if (this.autoMine.getValue()) {
                        SpeedMine.INSTANCE.mine(pos.relative(d2));
                     }

                     this.recordPistonUse(target);
                     return true;
                  }
               }
            }
         }
      }

      for (Direction i : this.getSortedDirections(targetPos, target)) {
         BlockPos pos = targetPos.relative(i).above();
         if (!this.isTargetOffsetVertically(pos, target)) {
            this.breakCrystalNear(pos);
            if (BlockUtil.clientCanPlace(pos, false) && (BlockUtil.getPlaceSide(pos) != null || !this.tryPlaceRedstoneBelow(pos))) {
               if (this.forcePush.getValue()) {
                  this.mineUpperObstructions(targetPos, i);
               }

               this.placePiston(i, pos, true);
               this.recordPistonUse(target);
               return true;
            }
         }
      }

      return false;
   }

   private boolean tryPushEnclosed(BlockPos targetPos, Player target) {
      for (Direction i : this.getSortedDirections(targetPos, target)) {
         BlockPos pos = targetPos.relative(i).above();
         if (this.getBlock(pos) instanceof PistonBaseBlock && this.isPistonFacing(pos, i) && this.canPushDirectionForTarget(targetPos, i, target)) {
            for (Direction d2 : Direction.values()) {
               if (this.getBlock(pos.relative(d2)) == Blocks.REDSTONE_BLOCK) {
                  if (this.autoMine.getValue()) {
                     SpeedMine.INSTANCE.mine(pos.relative(d2));
                  }

                  if (this.rotate.getValue()) {
                     this.queueDirectionRotation(i);
                  }

                  this.pos2 = pos;
                  this.pos3 = pos.relative(d2);
                  this.recordPistonUse(target);
                  return true;
               }
            }
         }
      }

      for (Direction i : this.getSortedDirections(targetPos, target)) {
         BlockPos pos = targetPos.relative(i).above();
         if (this.getBlock(pos) instanceof PistonBaseBlock && this.isPistonFacing(pos, i) && this.canPushDirectionForTarget(targetPos, i, target)) {
            this.pos2 = pos;
            if (this.placeRedstonePower(pos, i)) {
               this.recordPistonUse(target);
               return true;
            }
         }
      }

      for (Direction i : this.getSortedDirections(targetPos, target)) {
         BlockPos pos = targetPos.relative(i).above();
         if (!this.isTargetOffsetVertically(pos, target)) {
            this.breakCrystalNear(pos);
            if (this.canPushDirectionForTarget(targetPos, i, target)
               && BlockUtil.clientCanPlace(pos, false)
               && !mc.level.getBlockState(targetPos.relative(i, -1).above()).blocksMotion()) {
               if (BlockUtil.getPlaceSide(pos) != null || !this.tryPlaceRedstoneBelow(pos)) {
                  if (this.forcePush.getValue() && !this.isPushSpaceOpenForTarget(targetPos, i, target)) {
                     this.mineLowerObstructions(targetPos, i);
                  }

                  this.placePiston(i, pos, this.autoMine.getValue());
                  this.recordPistonUse(target);
                  return true;
               }
               break;
            }
         }
      }

      if (this.forcePush.getValue()) {
         for (Direction i : this.getSortedDirections(targetPos, target)) {
            BlockPos pos = targetPos.relative(i).above();
            if (!this.isTargetOffsetVertically(pos, target)) {
               this.breakCrystalNear(pos);
               if (BlockUtil.clientCanPlace(pos, false) && (BlockUtil.getPlaceSide(pos) != null || !this.tryPlaceRedstoneBelow(pos))) {
                  this.mineLowerObstructions(targetPos, i);
                  this.placePiston(i, pos, this.autoMine.getValue());
                  this.recordPistonUse(target);
                  return true;
               }
            }
         }
      }

      return false;
   }

   private boolean canPushDirection(BlockPos targetPos, Direction i) {
      return this.isPushSpaceOpen(targetPos, i) ? true : this.forcePush.getValue();
   }

   private boolean canPushDirectionForTarget(BlockPos targetPos, Direction i, Player target) {
      return this.isPushSpaceOpenForTarget(targetPos, i, target) ? true : this.forcePush.getValue();
   }

   private void mineUpperObstructions(BlockPos targetPos, Direction i) {
      Direction pushDir = i.getOpposite();
      BlockPos dest = targetPos.relative(pushDir);
      BlockPos destUp = dest.above();
      if (mc.level.getBlockState(dest).blocksMotion()) {
         SpeedMine.INSTANCE.mine(dest);
      }

      if (mc.level.getBlockState(destUp).blocksMotion()) {
         SpeedMine.INSTANCE.mine(destUp);
      }
   }

   private void mineLowerObstructions(BlockPos targetPos, Direction i) {
      Direction pushDir = i.getOpposite();
      BlockPos dest = targetPos.relative(pushDir);
      BlockPos destDown = dest.below();
      if (mc.level.getBlockState(dest).blocksMotion()) {
         SpeedMine.INSTANCE.mine(dest);
      }

      if (mc.level.getBlockState(destDown).blocksMotion()) {
         SpeedMine.INSTANCE.mine(destDown);
      }
   }

   private boolean isPistonFacing(BlockPos pistonPos, Direction i) {
      Direction facing = (Direction)mc.level.getBlockState(pistonPos).getValue(DirectionalBlock.FACING);
      return facing.getOpposite() == i;
   }

   private boolean isPushSpaceOpen(BlockPos targetPos, Direction i) {
      BlockPos dest = targetPos.relative(i, -1);
      return !mc.level.getBlockState(dest).blocksMotion() && !mc.level.getBlockState(dest.above()).blocksMotion();
   }

   private boolean isPushSpaceOpenForTarget(BlockPos targetPos, Direction i, Player target) {
      BlockPos dest = targetPos.relative(i, -1);
      return mc.level.isEmptyBlock(dest) && mc.level.isEmptyBlock(dest.below()) || this.intersectsEntity(targetPos.relative(i, 2), (Entity)target);
   }

   private void sendRotationPacket(float yaw, float pitch) {
      mc.getConnection()
         .send(new PosRot(mc.player.getX(), mc.player.getY(), mc.player.getZ(), yaw, pitch, mc.player.onGround(), MovementPackets.horizontalCollision()));
   }

   private void sendCurrentRotation() {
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

   public static Vec2 getRotationTo(Vec3 posFrom, Vec3 posTo) {
      Vec3 vec3d = posTo.subtract(posFrom);
      return rotationFromVec(vec3d);
   }

   private static Vec2 rotationFromVec(Vec3 vec) {
      double xz = Math.hypot(vec.x, vec.z);
      double yaw = wrapAngle(Math.toDegrees(Math.atan2(vec.z, vec.x)) - 90.0);
      double pitch = wrapAngle(Math.toDegrees(-Math.atan2(vec.y, xz)));
      return new Vec2((float)yaw, (float)pitch);
   }

   private static double wrapAngle(double angleIn) {
      double angle = angleIn % 360.0;
      if (angle >= 180.0) {
         angle -= 360.0;
      }

      if (angle < -180.0) {
         angle += 360.0;
      }

      return angle;
   }

   private void placePiston(Direction lookDir, BlockPos pos, boolean mine) {
      if (BlockUtil.canPlace(pos, this.placeRange.getValue())) {
         int piston = this.findPistonSlot();
         if (piston != -1) {
            Direction side = BlockUtil.getPlaceSide(pos);
            if (side != null) {
               this.pistonFacing(lookDir);
               this.pos2 = pos;
               float pistonYaw = this.getDirectionYaw(lookDir);
               float pistonPitch = this.computePistonPitch(pos);
               if (this.rotate.getValue()) {
                  if (this.rotateMode.getValue() == AutoPush.RotateMode.C06) {
                     this.sendRotationPacket(pistonYaw, pistonPitch);
                  } else {
                     this.sendRotationPacket(pistonYaw, pistonPitch);
                     this.queueRotation(lookDir, pistonPitch);
                  }
               }

               this.beginMoveFix();
               int oldSlot = mc.player.getInventory().getSelectedSlot();
               this.switchToSlot(piston);
               BlockUtil.placeBlock(pos, false, true);
               if (this.invSwap.getValue()) {
                  this.switchToSlot(piston);
                  EntityUtil.syncInventory();
               } else {
                  this.switchToSlot(oldSlot);
               }

               this.endMoveFix();
               if (this.rotate.getValue() && this.rotateMode.getValue() == AutoPush.RotateMode.C06) {
                  this.sendCurrentRotation();
               }

               for (Direction d : Direction.values()) {
                  if (this.getBlock(pos.relative(d)) == Blocks.REDSTONE_BLOCK) {
                     if (mine) {
                        SpeedMine.INSTANCE.mine(pos.relative(d));
                     }

                     this.pos3 = pos.relative(d);
                     return;
                  }
               }

               this.placeRedstonePower(pos, lookDir);
            }
         }
      }
   }

   private Direction getPistonFacing(BlockPos pistonPos) {
      if (this.getBlock(pistonPos) instanceof PistonBaseBlock) {
         try {
            return (Direction)mc.level.getBlockState(pistonPos).getValue(DirectionalBlock.FACING);
         } catch (Exception error) {
         }
      }

      return null;
   }

   private boolean placeRedstonePower(BlockPos pistonPos, Direction pistonDir) {
      Direction pistonFacing = this.getPistonFacing(pistonPos);
      Direction best = BlockUtil.getBestNeighboring(pistonPos, null);
      if (best != null && best != pistonFacing) {
         this.breakCrystalNear(pistonPos.relative(best));
         if (!this.tryPlaceRedstone(pistonPos, best, pistonDir)) {
            return true;
         }
      }

      for (Direction d : Direction.values()) {
         if (d != pistonFacing) {
            this.breakCrystalNear(pistonPos.relative(d));
            if (!this.tryPlaceRedstone(pistonPos, d, pistonDir)) {
               return true;
            }
         }
      }

      return false;
   }

   private boolean tryPlaceRedstone(BlockPos pistonPos, Direction dir, Direction pistonDir) {
      BlockPos powerPos = pistonPos.relative(dir);
      if (!BlockUtil.canPlace(powerPos, this.placeRange.getValue())) {
         return true;
      }

      int red = this.findRedstoneSlot();
      if (red == -1) {
         return true;
      }

      Direction side = BlockUtil.getPlaceSide(powerPos);
      if (side == null) {
         return true;
      }

      Vec3 hitVec = powerPos.relative(side)
         .getCenter()
         .add(
            side.getOpposite().getStepX() * 0.5,
            side.getOpposite().getStepY() * 0.5,
            side.getOpposite().getStepZ() * 0.5
         );
      if (this.rotate.getValue()) {
         float[] angles = RotationManager.getRotation(hitVec);
         if (this.rotateMode.getValue() == AutoPush.RotateMode.C06) {
            this.sendRotationPacket(angles[0], angles[1]);
         } else {
            this.sendRotationPacket(angles[0], angles[1]);
         }
      }

      this.pos3 = powerPos;
      this.beginMoveFix();
      int oldSlot = mc.player.getInventory().getSelectedSlot();
      this.switchToSlot(red);
      BlockUtil.placeBlock(powerPos, false, true);
      if (this.invSwap.getValue()) {
         this.switchToSlot(red);
         EntityUtil.syncInventory();
      } else {
         this.switchToSlot(oldSlot);
      }

      this.endMoveFix();
      if (this.rotate.getValue() && this.rotateMode.getValue() == AutoPush.RotateMode.C06) {
         this.sendCurrentRotation();
      }

      return false;
   }

   private boolean tryPlaceRedstoneBelow(BlockPos pistonPos) {
      if (BlockUtil.getPlaceSide(pistonPos) != null) {
         return false;
      }

      boolean noPower = true;

      for (Direction d : Direction.values()) {
         if (this.getBlock(pistonPos.relative(d)) == Blocks.REDSTONE_BLOCK) {
            noPower = false;
            break;
         }
      }

      if (noPower) {
         BlockPos below = pistonPos.below();
         if (!BlockUtil.canPlace(below, this.placeRange.getValue())) {
            return true;
         }

         int red = this.findRedstoneSlot();
         if (red == -1) {
            return true;
         }

         Direction side = BlockUtil.getPlaceSide(below);
         if (side == null) {
            return true;
         }

         Vec3 hitVec = below.relative(side)
            .getCenter()
            .add(
               side.getOpposite().getStepX() * 0.5,
               side.getOpposite().getStepY() * 0.5,
               side.getOpposite().getStepZ() * 0.5
            );
         if (this.rotate.getValue()) {
            float[] angles = RotationManager.getRotation(hitVec);
            if (this.rotateMode.getValue() == AutoPush.RotateMode.C06) {
               this.sendRotationPacket(angles[0], angles[1]);
            } else {
               this.sendRotationPacket(angles[0], angles[1]);
            }
         }

         this.pos3 = below;
         this.beginMoveFix();
         int oldSlot = mc.player.getInventory().getSelectedSlot();
         this.switchToSlot(red);
         BlockUtil.placeBlock(below, false, true);
         if (this.invSwap.getValue()) {
            this.switchToSlot(red);
            EntityUtil.syncInventory();
         } else {
            this.switchToSlot(oldSlot);
         }

         this.endMoveFix();
         if (this.rotate.getValue() && this.rotateMode.getValue() == AutoPush.RotateMode.C06) {
            this.sendCurrentRotation();
         }
      }

      return false;
   }

   private float getDirectionYaw(Direction dir) {
      switch (dir) {
         case EAST:
            return -90.0F;
         case WEST:
            return 90.0F;
         case NORTH:
            return 180.0F;
         case SOUTH:
            return 0.0F;
         default:
            return 0.0F;
      }
   }

   private List<Direction> getSortedDirections(BlockPos targetPos, Player target) {
      List<AutoPush.DirectionScore> scored = new ArrayList<>();

      for (Direction dir : Plane.HORIZONTAL) {
         scored.add(new AutoPush.DirectionScore(dir, this.scoreDirection(targetPos, target, dir)));
      }

      scored.sort(Comparator.comparingDouble(d -> -d.score));
      List<Direction> result = new ArrayList<>();

      for (AutoPush.DirectionScore ds : scored) {
         result.add(ds.dir);
      }

      return result;
   }

   private double scoreDirection(BlockPos targetPos, Player target, Direction i) {
      Direction pushOut = i.getOpposite();
      BlockPos destPos = targetPos.relative(pushOut);
      double score = 0.0;
      int destSolid = 0;

      for (Direction d : Plane.HORIZONTAL) {
         if (mc.level.getBlockState(destPos.relative(d)).blocksMotion()) {
            destSolid++;
         }
      }

      if (destSolid < 3) {
         score += 25.0;
      }

      int open = 0;

      for (Direction d : Plane.HORIZONTAL) {
         if (!mc.level.getBlockState(destPos.relative(d)).blocksMotion() && !mc.level.getBlockState(destPos.relative(d).above()).blocksMotion()) {
            open++;
         }
      }

      score += open * 8;
      if (!mc.level.getBlockState(destPos.below()).blocksMotion()) {
         score += 20.0;
      }

      if (!mc.level.getBlockState(destPos).blocksMotion() && !mc.level.getBlockState(destPos.above()).blocksMotion()) {
         score += 50.0;
      }

      if (mc.player != null && mc.player.distanceTo(target) > 3.0) {
         Vec3 toSelf = mc.player.position().subtract(target.position()).normalize();
         Vec3 pushVec = new Vec3(pushOut.getStepX(), 0.0, pushOut.getStepZ());
         if (toSelf.dot(pushVec) > 0.3) {
            score += 15.0;
         }
      }

      BlockPos pistonPos = targetPos.relative(i).above();
      if (BlockUtil.clientCanPlace(pistonPos, false)) {
         score += 40.0;
      }

      if (BlockUtil.getPlaceSide(pistonPos) != null) {
         score += 20.0;
      }

      if (this.getBlock(pistonPos) instanceof PistonBaseBlock && this.isPistonFacing(pistonPos, i)) {
         score += 100.0;
      }

      return score;
   }

   private boolean isPushable(Player player) {
      if (player != null && mc.level != null) {
         double px = player.getX();
         double py = player.getY();
         double pz = player.getZ();
         int progress = 0;
         if (!mc.level.isEmptyBlock(new BlockPosX(px + 1.0, py + 0.5, pz))) {
            progress++;
         }

         if (!mc.level.isEmptyBlock(new BlockPosX(px - 1.0, py + 0.5, pz))) {
            progress++;
         }

         if (!mc.level.isEmptyBlock(new BlockPosX(px, py + 0.5, pz + 1.0))) {
            progress++;
         }

         if (!mc.level.isEmptyBlock(new BlockPosX(px, py + 0.5, pz - 1.0))) {
            progress++;
         }

         if (!mc.level.isEmptyBlock(new BlockPosX(px, py + 2.5, pz))) {
            BlockPos feetPos = EntityUtil.getEntityPos(player);

            for (Direction dir : Plane.HORIZONTAL) {
               BlockPos sidePos = feetPos.relative(dir);
               if (mc.level.isEmptyBlock(sidePos) && mc.level.isEmptyBlock(sidePos.above()) || this.intersectsEntity(sidePos, (Entity)player)) {
                  return !mc.level.isEmptyBlock(new BlockPosX(px, py + 0.5, pz)) ? true : progress >= 2;
               }
            }

            return false;
         } else {
            if (!mc.level.collidesWithSuffocatingBlock(player, new AABB(new BlockPosX(px, py + 2.5, pz)))) {
               BlockPos feetPos = EntityUtil.getEntityPos(player);

               for (Direction dir : Plane.HORIZONTAL) {
                  BlockPos pos = feetPos.relative(dir);
                  AABB box = player.getBoundingBox().move(dir.getStepX(), dir.getStepY(), dir.getStepZ());
                  if (this.getBlock(pos.above()) != Blocks.PISTON_HEAD
                     && !mc.level
                        .collidesWithSuffocatingBlock(
                           player, box.move(0.0, 1.0, 0.0)
                        )
                     && !this.intersectsEntity(pos, (Entity)player)
                     && mc.level.collidesWithSuffocatingBlock(player, new AABB(new BlockPosX(px, py + 0.5, pz)))) {
                     return true;
                  }
               }
            }

            return progress >= 2 || CombatUtil.isHard(new BlockPosX(px, py + 0.5, pz));
         }
      } else {
         return false;
      }
   }

   private boolean intersectsEntity(BlockPos pos, Entity target) {
      return new AABB(pos).intersects(target.getBoundingBox());
   }

   private boolean isTargetOffsetVertically(BlockPos pos, Player target) {
      if (mc.player == null) {
         return false;
      }

      double hDiff = mc.player.getY() - target.getY();
      return (hDiff <= -1.0 || hDiff >= 2.0)
         && BlockUtil.distanceToXZ(pos.getX() + 0.5, pos.getZ() + 0.5)
            < 2.6;
   }

   private Block getBlock(BlockPos pos) {
      return mc.level.getBlockState(pos).getBlock();
   }

   private void breakCrystalNear(BlockPos pos) {
      if (this.breakCrystal.getValue() && mc.level != null && pos != null) {
         for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof EndCrystal
               && entity.distanceToSqr(
                     pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5
                  )
                  <= 4.0) {
               CombatUtil.attackCrystal(entity, this.rotate.getValue(), false);
               return;
            }
         }
      }
   }

   private int findRedstoneSlot() {
      return this.invSwap.getValue() ? InventoryUtil.findBlockInventorySlot(Blocks.REDSTONE_BLOCK) : InventoryUtil.findBlock(Blocks.REDSTONE_BLOCK);
   }

   private int findPistonSlot() {
      return this.invSwap.getValue() ? InventoryUtil.findClassInventorySlot(PistonBaseBlock.class) : InventoryUtil.findClass(PistonBaseBlock.class);
   }

   private boolean canRotate() {
      if (mc.player == null) {
         return false;
      }

      boolean allowWhileFlying = ElytraFlight.INSTANCE == null || !ElytraFlight.INSTANCE.isOn() || !ElytraFlight.INSTANCE.isFallFlying();
      boolean rotationBlocked = Velocity.INSTANCE != null && Velocity.INSTANCE.noRotation();
      return (!mc.player.isFallFlying() || allowWhileFlying) && !rotationBlocked;
   }

   private void switchToSlot(int slot) {
      if (this.invSwap.getValue()) {
         if (mc.player != null) {
            InventoryUtil.inventorySwap(slot, mc.player.getInventory().getSelectedSlot());
         }
      } else {
         InventoryUtil.switchToSlot(slot);
      }
   }

   @Override
   public String getInfo() {
      if (this.currentTarget == null) {
         return null;
      }

      String info = this.currentTarget.getName().getString();
      if (this.savePiston.getValue()) {
         UUID uuid = this.currentTarget.getUUID();
         int count = this.map.getOrDefault(uuid, 0);
         Long cooldownEnd = this.map2.get(uuid);
         if (cooldownEnd != null) {
            long remaining = cooldownEnd - System.currentTimeMillis();
            if (remaining > 0L) {
               info = info + " §c[CD:" + remaining / 1000L + "s]";
            }
         } else {
            info = info + " §e[" + count + "/" + this.tryCount.getValueInt() + "]";
         }
      }

      return info;
   }

   @Override
   public String flowerConfigClassId() {
      return "AutoPush";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.targetRange == setting) {
         return "targetRange";
      } else if (this.placeRange == setting) {
         return "placeRange";
      } else if (this.delay == setting) {
         return "delay";
      } else if (this.rotate == setting) {
         return "rotate";
      } else if (this.rotateMode == setting) {
         return "rotateMode";
      } else if (this.breakCrystal == setting) {
         return "breakCrystal";
      } else if (this.invSwap == setting) {
         return "invSwap";
      } else if (this.pauseOnMove == setting) {
         return "pauseOnMove";
      } else if (this.pauseOnUse == setting) {
         return "pauseOnUse";
      } else if (this.eatPause == setting) {
         return "eatPause";
      } else if (this.syncCrystal == setting) {
         return "syncCrystal";
      } else if (this.containerPause == setting) {
         return "containerPause";
      } else if (this.autoMine == setting) {
         return "autoMine";
      } else if (this.moveFix == setting) {
         return "moveFix";
      } else if (this.holdTicks == setting) {
         return "holdTicks";
      } else if (this.savePiston == setting) {
         return "savePiston";
      } else if (this.tryCount == setting) {
         return "tryCount";
      } else if (this.updateDelay == setting) {
         return "updateDelay";
      } else if (this.forcePush == setting) {
         return "forcePush";
      } else if (this.renderSettings == setting) {
         return "renderSettings";
      } else if (this.renderPlace == setting) {
         return "renderPlace";
      } else if (this.pistonColor == setting) {
         return "pistonColor";
      } else if (this.pistonOutline == setting) {
         return "pistonOutline";
      } else if (this.redstoneColor == setting) {
         return "redstoneColor";
      } else if (this.redstoneOutline == setting) {
         return "redstoneOutline";
      } else {
         return this.renderLineWidth == setting ? "renderLineWidth" : super.flowerConfigSettingFieldId(setting);
      }
   }

   @Override
   public LivingEntity evelyn$runtimeTarget() {
      LivingEntity target = FlowerPortRuntime.validTarget(this.currentTarget);
      return target != null ? target : super.evelyn$runtimeTarget();
   }

   private static class DirectionScore {
      final Direction dir;
      final double score;

      DirectionScore(Direction dir, double score) {
         this.dir = dir;
         this.score = score;
      }
   }

   public enum MoveFixMode {
      Off,
      SprintPacket,
      SneakPacket;
   }

   public enum RotateMode {
      Normal,
      C06;
   }
}
