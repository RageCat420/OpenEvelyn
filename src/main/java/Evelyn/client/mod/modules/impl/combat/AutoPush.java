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
   private boolean i = false;
   private boolean j = false;
   private float k = 0.0F;
   private float l = 0.0F;
   private int m = 0;
   private float n = 0.0F;
   private float o = 0.0F;
   private boolean p = false;
   private BlockPos pos2 = null;
   private BlockPos pos3 = null;
   private final Map<UUID, Integer> map = new HashMap<>();
   private final Map<UUID, Long> map2 = new HashMap<>();
   private Direction direction = null;
   private boolean v = false;
   private boolean w = false;

   public boolean isActive() {
      return this.isOn() && this.i && this.currentTarget != null;
   }

   public AutoPush() {
      super("AutoPush", Module.Category.Combat);
      INSTANCE = this;
      this.setChinese("自动推人");
   }

   @Override
   public void onEnable() {
      this.currentTarget = null;
      this.i = false;
      this.j = false;
      this.m = 0;
      this.p = false;
      this.pos2 = null;
      this.pos3 = null;
      this.map.clear();
      this.map2.clear();
   }

   @Override
   public void onDisable() {
      this.currentTarget = null;
      this.i = false;
      this.j = false;
      this.m = 0;
      this.p = false;
      this.pos2 = null;
      this.pos3 = null;
      this.map.clear();
      this.map2.clear();
   }

   private boolean a(Player target) {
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

   private void b(Player target) {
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

   private void c(Player target) {
      UUID uuid = target.getUUID();
      this.map.remove(uuid);
      this.map2.remove(uuid);
   }

   private void a(List<Player> currentEnemies) {
      Set<UUID> activeUUIDs = new HashSet<>();

      for (Player p : currentEnemies) {
         if (p != null && p.isAlive()) {
            activeUUIDs.add(p.getUUID());
         }
      }

      this.map.keySet().removeIf(uuid -> !activeUUIDs.contains(uuid));
   }

   private boolean a(ItemStack stack) {
      return stack.has(DataComponents.FOOD) || stack.getItem() instanceof PotionItem || stack.getItem() == Items.MILK_BUCKET;
   }

   private boolean a() {
      if (this.eatPause.getValue() && mc.player != null) {
         if (mc.player.isUsingItem()) {
            ItemStack usingStack = mc.player.getUseItem();
            if (this.a(usingStack)) {
               return true;
            }
         }

         return mc.options.keyUse.isDown() && (this.a(mc.player.getMainHandItem()) || this.a(mc.player.getOffhandItem()));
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

   private float a(BlockPos pistonPos) {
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

   private void a(Direction dir, float pitch) {
      if (this.rotateMode.getValue() != AutoPush.RotateMode.C06) {
         switch (dir) {
            case EAST:
               this.k = -90.0F;
               break;
            case WEST:
               this.k = 90.0F;
               break;
            case NORTH:
               this.k = 180.0F;
               break;
            case SOUTH:
               this.k = 0.0F;
               break;
            default:
               return;
         }

         this.l = pitch;
         this.j = true;
         this.m = (int)this.holdTicks.getValue();
      }
   }

   private void a(Direction dir) {
      this.a(dir, 0.0F);
   }

   public void pistonFacing(Direction facing) {
      this.direction = facing;
   }

   @EventListener(priority = -190)
   public void onRotation(UpdateRotateEvent event) {
      if (mc.player != null) {
         if (this.rotateMode.getValue() != AutoPush.RotateMode.C06) {
            if (this.h()) {
               if (this.j && this.m > 0) {
                  float targetYaw = this.k;
                  float targetPitch = this.l;
                  if (this.p) {
                     targetPitch = this.o;
                     this.p = false;
                  }

                  event.setYaw(targetYaw);
                  event.setPitch(targetPitch);
                  this.m--;
                  if (this.m <= 0) {
                     this.j = false;
                  }
               } else if (this.p) {
                  event.setYaw(this.n);
                  event.setPitch(this.o);
                  this.p = false;
               }
            }
         }
      }
   }

   private void b() {
      if (mc.player != null && this.moveFix.getValue() != AutoPush.MoveFixMode.Off) {
         switch ((AutoPush.MoveFixMode)this.moveFix.getValue()) {
            case SprintPacket:
               this.v = mc.player.isSprinting();
               if (this.v) {
                  mc.player.connection.send(new ServerboundPlayerCommandPacket(mc.player, Action.STOP_SPRINTING));
               }
               break;
            case SneakPacket:
               this.w = mc.player.isShiftKeyDown();
               if (!this.w) {
                  mc.player.connection.send(new ServerboundPlayerInputPacket(PacketInput.withSneak(mc.player.input.keyPresses, true)));
               }
         }
      }
   }

   private void c() {
      if (mc.player != null && this.moveFix.getValue() != AutoPush.MoveFixMode.Off) {
         switch ((AutoPush.MoveFixMode)this.moveFix.getValue()) {
            case SprintPacket:
               if (this.v) {
                  mc.player.connection.send(new ServerboundPlayerCommandPacket(mc.player, Action.START_SPRINTING));
               }
               break;
            case SneakPacket:
               if (!this.w) {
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
                     this.i = false;
                  } else if (this.a()) {
                     this.i = false;
                  } else if (AutoPot.INSTANCE == null || !AutoPot.INSTANCE.isOn() || !AutoPot.INSTANCE.isActivelyThrowing()) {
                     if (this.syncCrystal.getValue() && this.d()) {
                        this.i = false;
                     } else if (this.f() != -1 && this.g() != -1) {
                        this.timer.reset();
                        this.currentTarget = null;
                        this.i = false;
                        List<Player> enemies = CombatUtil.getEnemies(this.targetRange.getValue());
                        if (enemies != null && !enemies.isEmpty()) {
                           if (this.savePiston.getValue()) {
                              this.a(enemies);
                           }

                           for (Player target : enemies) {
                              if (target != null && target.isAlive() && target != mc.player) {
                                 if (!this.d(target)) {
                                    if (this.savePiston.getValue()) {
                                       this.c(target);
                                    }
                                 } else if (!this.a(target)) {
                                    BlockPos targetPos = EntityUtil.getEntityPos(target);
                                    if (this.a(targetPos, target)) {
                                       this.currentTarget = target;
                                       this.i = true;
                                       return;
                                    }
                                 }
                              }
                           }

                           if (!this.i) {
                              this.pos2 = null;
                              this.pos3 = null;
                           }
                        } else {
                           this.pos2 = null;
                           this.pos3 = null;
                        }
                     } else {
                        this.i = false;
                        this.pos2 = null;
                        this.pos3 = null;
                     }
                  }
               }
            }
         }
      }
   }

   private boolean d() {
      try {
         Class<?> bridgeClass = Class.forName("net.Estradiol.client.util.HoPRCBridge");
         Method method = bridgeClass.getMethod("isEstraCrystalReady");
         return (Boolean)method.invoke(null);
      } catch (Throwable e) {
         return false;
      }
   }

   private boolean a(BlockPos targetPos, Player target) {
      boolean ceilingBlocked = mc.level.getBlockState(targetPos.above(2)).blocksMotion();
      return !ceilingBlocked ? this.b(targetPos, target) : this.c(targetPos, target);
   }

   private boolean b(BlockPos targetPos, Player target) {
      for (Direction i : this.d(targetPos, target)) {
         BlockPos pos = targetPos.relative(i).above();
         if (this.d(pos) instanceof PistonBaseBlock && this.d(pos, i) && this.a(targetPos, i)) {
            for (Direction d2 : Direction.values()) {
               if (this.d(pos.relative(d2)) == Blocks.REDSTONE_BLOCK) {
                  if (this.autoMine.getValue()) {
                     SpeedMine.INSTANCE.mine(pos.relative(d2));
                  }

                  if (this.rotate.getValue()) {
                     this.a(i);
                  }

                  this.pos2 = pos;
                  this.pos3 = pos.relative(d2);
                  this.b(target);
                  return true;
               }
            }
         }
      }

      for (Direction i : this.d(targetPos, target)) {
         BlockPos pos = targetPos.relative(i).above();
         if (this.d(pos) instanceof PistonBaseBlock && this.d(pos, i) && this.a(targetPos, i)) {
            this.pos2 = pos;
            if (this.f(pos, i)) {
               this.b(target);
               return true;
            }
         }
      }

      for (Direction i : this.d(targetPos, target)) {
         BlockPos pos = targetPos.relative(i).above();
         if (!this.e(pos, target)) {
            this.e(pos);
            if (this.a(targetPos, i) && BlockUtil.clientCanPlace(pos, false)) {
               if (BlockUtil.getPlaceSide(pos) != null || !this.c(pos)) {
                  if (this.forcePush.getValue() && !this.e(targetPos, i)) {
                     this.b(targetPos, i);
                  }

                  this.a(i, pos, this.autoMine.getValue());
                  this.b(target);
                  return true;
               }
               break;
            }
         }
      }

      if (this.d(targetPos) == Blocks.AIR && !this.forcePush.getValue()) {
         return false;
      }

      for (Direction i : this.d(targetPos, target)) {
         BlockPos pos = targetPos.relative(i).above();

         for (Direction d2 : Direction.values()) {
            if (this.d(pos) instanceof PistonBaseBlock && this.d(pos.relative(d2)) == Blocks.REDSTONE_BLOCK && this.d(pos, i)) {
               if (this.autoMine.getValue()) {
                  SpeedMine.INSTANCE.mine(pos.relative(d2));
               }

               if (this.rotate.getValue()) {
                  this.a(i);
               }

               this.pos2 = pos;
               this.pos3 = pos.relative(d2);
               this.b(target);
               return true;
            }
         }
      }

      for (Direction i : this.d(targetPos, target)) {
         BlockPos pos = targetPos.relative(i).above();
         if (this.d(pos) instanceof PistonBaseBlock && this.d(pos, i)) {
            for (Direction d2 : Direction.values()) {
               if (mc.level.isEmptyBlock(pos.relative(d2))) {
                  this.e(pos.relative(d2));
                  this.pos2 = pos;
                  if (!this.a(pos, d2, i)) {
                     if (this.autoMine.getValue()) {
                        SpeedMine.INSTANCE.mine(pos.relative(d2));
                     }

                     this.b(target);
                     return true;
                  }
               }
            }
         }
      }

      for (Direction i : this.d(targetPos, target)) {
         BlockPos pos = targetPos.relative(i).above();
         if (!this.e(pos, target)) {
            this.e(pos);
            if (BlockUtil.clientCanPlace(pos, false) && (BlockUtil.getPlaceSide(pos) != null || !this.c(pos))) {
               if (this.forcePush.getValue()) {
                  this.b(targetPos, i);
               }

               this.a(i, pos, true);
               this.b(target);
               return true;
            }
         }
      }

      return false;
   }

   private boolean c(BlockPos targetPos, Player target) {
      for (Direction i : this.d(targetPos, target)) {
         BlockPos pos = targetPos.relative(i).above();
         if (this.d(pos) instanceof PistonBaseBlock && this.d(pos, i) && this.a(targetPos, i, target)) {
            for (Direction d2 : Direction.values()) {
               if (this.d(pos.relative(d2)) == Blocks.REDSTONE_BLOCK) {
                  if (this.autoMine.getValue()) {
                     SpeedMine.INSTANCE.mine(pos.relative(d2));
                  }

                  if (this.rotate.getValue()) {
                     this.a(i);
                  }

                  this.pos2 = pos;
                  this.pos3 = pos.relative(d2);
                  this.b(target);
                  return true;
               }
            }
         }
      }

      for (Direction i : this.d(targetPos, target)) {
         BlockPos pos = targetPos.relative(i).above();
         if (this.d(pos) instanceof PistonBaseBlock && this.d(pos, i) && this.a(targetPos, i, target)) {
            this.pos2 = pos;
            if (this.f(pos, i)) {
               this.b(target);
               return true;
            }
         }
      }

      for (Direction i : this.d(targetPos, target)) {
         BlockPos pos = targetPos.relative(i).above();
         if (!this.e(pos, target)) {
            this.e(pos);
            if (this.a(targetPos, i, target)
               && BlockUtil.clientCanPlace(pos, false)
               && !mc.level.getBlockState(targetPos.relative(i, -1).above()).blocksMotion()) {
               if (BlockUtil.getPlaceSide(pos) != null || !this.c(pos)) {
                  if (this.forcePush.getValue() && !this.b(targetPos, i, target)) {
                     this.c(targetPos, i);
                  }

                  this.a(i, pos, this.autoMine.getValue());
                  this.b(target);
                  return true;
               }
               break;
            }
         }
      }

      if (this.forcePush.getValue()) {
         for (Direction i : this.d(targetPos, target)) {
            BlockPos pos = targetPos.relative(i).above();
            if (!this.e(pos, target)) {
               this.e(pos);
               if (BlockUtil.clientCanPlace(pos, false) && (BlockUtil.getPlaceSide(pos) != null || !this.c(pos))) {
                  this.c(targetPos, i);
                  this.a(i, pos, this.autoMine.getValue());
                  this.b(target);
                  return true;
               }
            }
         }
      }

      return false;
   }

   private boolean a(BlockPos targetPos, Direction i) {
      return this.e(targetPos, i) ? true : this.forcePush.getValue();
   }

   private boolean a(BlockPos targetPos, Direction i, Player target) {
      return this.b(targetPos, i, target) ? true : this.forcePush.getValue();
   }

   private void b(BlockPos targetPos, Direction i) {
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

   private void c(BlockPos targetPos, Direction i) {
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

   private boolean d(BlockPos pistonPos, Direction i) {
      Direction facing = (Direction)mc.level.getBlockState(pistonPos).getValue(DirectionalBlock.FACING);
      return facing.getOpposite() == i;
   }

   private boolean e(BlockPos targetPos, Direction i) {
      BlockPos dest = targetPos.relative(i, -1);
      return !mc.level.getBlockState(dest).blocksMotion() && !mc.level.getBlockState(dest.above()).blocksMotion();
   }

   private boolean b(BlockPos targetPos, Direction i, Player target) {
      BlockPos dest = targetPos.relative(i, -1);
      return mc.level.isEmptyBlock(dest) && mc.level.isEmptyBlock(dest.below()) || this.a(targetPos.relative(i, 2), (Entity)target);
   }

   private void a(float yaw, float pitch) {
      mc.getConnection()
         .send(new PosRot(mc.player.getX(), mc.player.getY(), mc.player.getZ(), yaw, pitch, mc.player.onGround(), MovementPackets.horizontalCollision()));
   }

   private void e() {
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
      return a(vec3d);
   }

   private static Vec2 a(Vec3 vec) {
      double xz = Math.hypot(vec.x, vec.z);
      double yaw = a(Math.toDegrees(Math.atan2(vec.z, vec.x)) - 90.0);
      double pitch = a(Math.toDegrees(-Math.atan2(vec.y, xz)));
      return new Vec2((float)yaw, (float)pitch);
   }

   private static double a(double angleIn) {
      double angle = angleIn % 360.0;
      if (angle >= 180.0) {
         angle -= 360.0;
      }

      if (angle < -180.0) {
         angle += 360.0;
      }

      return angle;
   }

   private void a(Direction lookDir, BlockPos pos, boolean mine) {
      if (BlockUtil.canPlace(pos, this.placeRange.getValue())) {
         int piston = this.g();
         if (piston != -1) {
            Direction side = BlockUtil.getPlaceSide(pos);
            if (side != null) {
               this.pistonFacing(lookDir);
               this.pos2 = pos;
               float pistonYaw = this.b(lookDir);
               float pistonPitch = this.a(pos);
               if (this.rotate.getValue()) {
                  if (this.rotateMode.getValue() == AutoPush.RotateMode.C06) {
                     this.a(pistonYaw, pistonPitch);
                  } else {
                     this.a(pistonYaw, pistonPitch);
                     this.a(lookDir, pistonPitch);
                  }
               }

               this.b();
               int oldSlot = mc.player.getInventory().getSelectedSlot();
               this.a(piston);
               BlockUtil.placeBlock(pos, false, true);
               if (this.invSwap.getValue()) {
                  this.a(piston);
                  EntityUtil.syncInventory();
               } else {
                  this.a(oldSlot);
               }

               this.c();
               if (this.rotate.getValue() && this.rotateMode.getValue() == AutoPush.RotateMode.C06) {
                  this.e();
               }

               for (Direction d : Direction.values()) {
                  if (this.d(pos.relative(d)) == Blocks.REDSTONE_BLOCK) {
                     if (mine) {
                        SpeedMine.INSTANCE.mine(pos.relative(d));
                     }

                     this.pos3 = pos.relative(d);
                     return;
                  }
               }

               this.f(pos, lookDir);
            }
         }
      }
   }

   private Direction b(BlockPos pistonPos) {
      if (this.d(pistonPos) instanceof PistonBaseBlock) {
         try {
            return (Direction)mc.level.getBlockState(pistonPos).getValue(DirectionalBlock.FACING);
         } catch (Exception error) {
         }
      }

      return null;
   }

   private boolean f(BlockPos pistonPos, Direction pistonDir) {
      Direction pistonFacing = this.b(pistonPos);
      Direction best = BlockUtil.getBestNeighboring(pistonPos, null);
      if (best != null && best != pistonFacing) {
         this.e(pistonPos.relative(best));
         if (!this.a(pistonPos, best, pistonDir)) {
            return true;
         }
      }

      for (Direction d : Direction.values()) {
         if (d != pistonFacing) {
            this.e(pistonPos.relative(d));
            if (!this.a(pistonPos, d, pistonDir)) {
               return true;
            }
         }
      }

      return false;
   }

   private boolean a(BlockPos pistonPos, Direction dir, Direction pistonDir) {
      BlockPos powerPos = pistonPos.relative(dir);
      if (!BlockUtil.canPlace(powerPos, this.placeRange.getValue())) {
         return true;
      }

      int red = this.f();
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
            this.a(angles[0], angles[1]);
         } else {
            this.a(angles[0], angles[1]);
         }
      }

      this.pos3 = powerPos;
      this.b();
      int oldSlot = mc.player.getInventory().getSelectedSlot();
      this.a(red);
      BlockUtil.placeBlock(powerPos, false, true);
      if (this.invSwap.getValue()) {
         this.a(red);
         EntityUtil.syncInventory();
      } else {
         this.a(oldSlot);
      }

      this.c();
      if (this.rotate.getValue() && this.rotateMode.getValue() == AutoPush.RotateMode.C06) {
         this.e();
      }

      return false;
   }

   private boolean c(BlockPos pistonPos) {
      if (BlockUtil.getPlaceSide(pistonPos) != null) {
         return false;
      }

      boolean noPower = true;

      for (Direction d : Direction.values()) {
         if (this.d(pistonPos.relative(d)) == Blocks.REDSTONE_BLOCK) {
            noPower = false;
            break;
         }
      }

      if (noPower) {
         BlockPos below = pistonPos.below();
         if (!BlockUtil.canPlace(below, this.placeRange.getValue())) {
            return true;
         }

         int red = this.f();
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
               this.a(angles[0], angles[1]);
            } else {
               this.a(angles[0], angles[1]);
            }
         }

         this.pos3 = below;
         this.b();
         int oldSlot = mc.player.getInventory().getSelectedSlot();
         this.a(red);
         BlockUtil.placeBlock(below, false, true);
         if (this.invSwap.getValue()) {
            this.a(red);
            EntityUtil.syncInventory();
         } else {
            this.a(oldSlot);
         }

         this.c();
         if (this.rotate.getValue() && this.rotateMode.getValue() == AutoPush.RotateMode.C06) {
            this.e();
         }
      }

      return false;
   }

   private float b(Direction dir) {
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

   private List<Direction> d(BlockPos targetPos, Player target) {
      List<AutoPush.DirectionScore> scored = new ArrayList<>();

      for (Direction dir : Plane.HORIZONTAL) {
         scored.add(new AutoPush.DirectionScore(dir, this.a(targetPos, target, dir)));
      }

      scored.sort(Comparator.comparingDouble(d -> -d.score));
      List<Direction> result = new ArrayList<>();

      for (AutoPush.DirectionScore ds : scored) {
         result.add(ds.dir);
      }

      return result;
   }

   private double a(BlockPos targetPos, Player target, Direction i) {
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

      if (this.d(pistonPos) instanceof PistonBaseBlock && this.d(pistonPos, i)) {
         score += 100.0;
      }

      return score;
   }

   private boolean d(Player player) {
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
               if (mc.level.isEmptyBlock(sidePos) && mc.level.isEmptyBlock(sidePos.above()) || this.a(sidePos, (Entity)player)) {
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
                  if (this.d(pos.above()) != Blocks.PISTON_HEAD
                     && !mc.level
                        .collidesWithSuffocatingBlock(
                           player, box.move(0.0, 1.0, 0.0)
                        )
                     && !this.a(pos, (Entity)player)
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

   private boolean a(BlockPos pos, Entity target) {
      return new AABB(pos).intersects(target.getBoundingBox());
   }

   private boolean e(BlockPos pos, Player target) {
      if (mc.player == null) {
         return false;
      }

      double hDiff = mc.player.getY() - target.getY();
      return (hDiff <= -1.0 || hDiff >= 2.0)
         && BlockUtil.distanceToXZ(pos.getX() + 0.5, pos.getZ() + 0.5)
            < 2.6;
   }

   private Block d(BlockPos pos) {
      return mc.level.getBlockState(pos).getBlock();
   }

   private void e(BlockPos pos) {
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

   private int f() {
      return this.invSwap.getValue() ? InventoryUtil.findBlockInventorySlot(Blocks.REDSTONE_BLOCK) : InventoryUtil.findBlock(Blocks.REDSTONE_BLOCK);
   }

   private int g() {
      return this.invSwap.getValue() ? InventoryUtil.findClassInventorySlot(PistonBaseBlock.class) : InventoryUtil.findClass(PistonBaseBlock.class);
   }

   private boolean h() {
      if (mc.player == null) {
         return false;
      }

      boolean allowWhileFlying = ElytraFlight.INSTANCE == null || !ElytraFlight.INSTANCE.isOn() || !ElytraFlight.INSTANCE.isFallFlying();
      boolean rotationBlocked = Velocity.INSTANCE != null && Velocity.INSTANCE.noRotation();
      return (!mc.player.isFallFlying() || allowWhileFlying) && !rotationBlocked;
   }

   private void a(int slot) {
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
