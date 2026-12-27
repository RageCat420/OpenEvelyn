package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.EntityVelocityUpdateEvent;
import Evelyn.client.api.events.impl.MoveEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.RotationEvent;
import Evelyn.client.api.events.impl.SendMovementPacketsEvent;
import Evelyn.client.api.events.impl.TravelEvent;
import Evelyn.client.api.events.impl.UpdateRotateEvent;
import Evelyn.client.api.utils.combat.CombatUtil;
import Evelyn.client.api.utils.math.PredictUtil;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.path.PathUtils;
import Evelyn.client.api.utils.path.TPUtils;
import Evelyn.client.api.utils.path.Vec3;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.player.MovementPackets;
import Evelyn.client.api.utils.player.MovementUtil;
import Evelyn.client.api.utils.player.RemoteEntityPosition;
import Evelyn.client.api.utils.render.Render3DUtil;
import Evelyn.client.core.impl.RotationManager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.movement.ElytraFlight;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.client.mod.spearfix.SpearFix;
import Evelyn.visual.module.FlowerPortRuntime;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Iterator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.KineticWeapon;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.lwjgl.glfw.GLFW;

public class TimerSpear extends Module {
   public static TimerSpear INSTANCE;
   private final EnumSetting<TimerSpear.Mode> mode = this.add(new EnumSetting<>("Mode", TimerSpear.Mode.LagBack));
   private final SliderSetting delay = this.add(new SliderSetting("Delay", 500, 0, 10000));
   private final SliderSetting packetFallHeight = this.add(
      new SliderSetting(
         "FallHeight",
         4.0,
         0.5,
         5.0,
         0.1,
         () -> this.mode.is(TimerSpear.Mode.Packet)
      )
   );
   private final SliderSetting packetSegments = this.add(new SliderSetting("Segments", 3, 2, 10, () -> this.mode.is(TimerSpear.Mode.Packet)));
   private final SliderSetting packetResetDistance = this.add(
      new SliderSetting(
         "ResetDistance",
         0.1,
         0.05,
         0.5,
         0.05,
         () -> this.mode.is(TimerSpear.Mode.Packet)
      )
   );
   private final BooleanSetting packetRequireSpear = this.add(new BooleanSetting("RequireSpear", false, () -> this.mode.is(TimerSpear.Mode.Packet)));
   private final BooleanSetting packetCameraLock = this.add(new BooleanSetting("CameraLock", true, () -> this.mode.is(TimerSpear.Mode.Packet)));
   private final BooleanSetting cobwebLagBack = this.add(new BooleanSetting("CobwebLagBack", false, () -> this.mode.is(TimerSpear.Mode.LagBack)));
   private final SliderSetting cobwebRange = this.add(
      new SliderSetting(
            "CobwebRange",
            3.5,
            0.1,
            20.0,
            0.1,
            () -> this.mode.is(TimerSpear.Mode.LagBack) && this.cobwebLagBack.getValue()
         )
         .setSuffix(" blocks")
   );
   private boolean cobwebLagSent;
   private final SliderSetting lagBackRange = this.add(
      new SliderSetting(
         "LagBackRange",
         3.5,
         0.0,
         10.0,
         0.1,
         () -> this.mode.is(TimerSpear.Mode.LagBack)
      )
   );
   private final BooleanSetting doubleAttack = this.add(new BooleanSetting("DoubleAttack", false, () -> this.mode.is(TimerSpear.Mode.LagBack)));
   private final SliderSetting doubleTime = this.add(
      new SliderSetting("DoubleTime", 500, 0, 99999, () -> this.mode.is(TimerSpear.Mode.LagBack) && this.doubleAttack.getValue()).setSuffix(" ms")
   );
   private final BooleanSetting noHitLagBack = this.add(
      new BooleanSetting("NoHitLagBack", false, () -> this.mode.is(TimerSpear.Mode.LagBack) && this.doubleAttack.getValue())
   );
   private final BooleanSetting rearmAfterHit = this.add(
      new BooleanSetting("RearmAfterHit", false, () -> this.mode.is(TimerSpear.Mode.LagBack) && this.doubleAttack.getValue() && this.noHitLagBack.getValue())
   );
   private final SliderSetting rearmHeight = this.add(
      new SliderSetting(
            "RearmHeight",
            3.0,
            1.6,
            8.0,
            0.1,
            () -> this.mode.is(TimerSpear.Mode.LagBack) && this.doubleAttack.getValue() && this.noHitLagBack.getValue() && this.rearmAfterHit.getValue()
         )
         .setSuffix(" blocks")
   );
   private final SliderSetting rearmStep = this.add(
      new SliderSetting(
            "RearmStep",
            0.5,
            0.1,
            1.0,
            0.1,
            () -> this.mode.is(TimerSpear.Mode.LagBack) && this.doubleAttack.getValue() && this.noHitLagBack.getValue() && this.rearmAfterHit.getValue()
         )
         .setSuffix(" blocks")
   );
   private final BooleanSetting timerBoost = this.add(new BooleanSetting("TimerBoost", true, () -> this.mode.is(TimerSpear.Mode.LagBack)));
   private final SliderSetting firstFallTimer = this.add(
      new SliderSetting(
         "FirstFallTimer",
         1.0,
         0.1,
         10.0,
         0.1,
         () -> this.mode.is(TimerSpear.Mode.LagBack) && this.timerBoost.getValue()
      )
   );
   private final SliderSetting normalTimer = this.add(
      new SliderSetting(
         "NormalTimer",
         2.5,
         0.1,
         10.0,
         0.1,
         () -> this.mode.is(TimerSpear.Mode.LagBack) && this.timerBoost.getValue()
      )
   );
   private final BooleanSetting setYMotion0 = this.add(new BooleanSetting("SetYMotion0", false, () -> this.mode.is(TimerSpear.Mode.LagBack)));
   private final BooleanSetting slowFall = this.add(
      new BooleanSetting("SlowFall", false, () -> this.mode.is(TimerSpear.Mode.LagBack) && (this.setYMotion0.getValue() || this.doubleAttack.getValue()))
   );
   private final SliderSetting slowFallSpeed = this.add(
      new SliderSetting(
            "SlowFallSpeed",
            0.03,
            0.01,
            0.9,
            0.01,
            () -> this.mode.is(TimerSpear.Mode.LagBack) && this.slowFall.getValue()
         )
         .setSuffix(" blocks/tick")
   );
   private final BooleanSetting recoverFirstTimer = this.add(new BooleanSetting("RecoverFirstTimer", false, () -> this.mode.is(TimerSpear.Mode.LagBack)));
   private final BooleanSetting walkToTarget = this.add(new BooleanSetting("WalkToTarget", false, () -> this.mode.is(TimerSpear.Mode.LagBack)));
   private final SliderSetting walkSpeed = this.add(
      new SliderSetting(
         "WalkSpeed",
         0.2,
         0.05,
         0.5,
         0.01,
         () -> this.mode.is(TimerSpear.Mode.LagBack) && this.walkToTarget.getValue()
      )
   );
   private final SliderSetting walkTargetRadius = this.add(
      new SliderSetting(
            "WalkTargetRadius",
            6.0,
            1.0,
            20.0,
            0.1,
            () -> this.mode.is(TimerSpear.Mode.LagBack) && this.walkToTarget.getValue()
         )
         .setSuffix(" blocks")
   );
   private final BooleanSetting stopAboveTarget = this.add(
      new BooleanSetting("StopAboveTarget", false, () -> this.mode.is(TimerSpear.Mode.LagBack) && this.walkToTarget.getValue())
   );
   private final SliderSetting airLagMinHeight = this.add(
      new SliderSetting(
            "AirLagMinHeight",
            3.0,
            1.0,
            20.0,
            0.1,
            () -> this.mode.is(TimerSpear.Mode.AirLag)
         )
         .setSuffix(" blocks")
   );
   private final SliderSetting airLagAirHeight = this.add(
      new SliderSetting(
            "AirLagAirHeight",
            1.5,
            0.1,
            5.0,
            0.1,
            () -> this.mode.is(TimerSpear.Mode.AirLag)
         )
         .setSuffix(" blocks")
   );
   private final BooleanSetting elytraChase = this.add(new BooleanSetting("ElytraChase", false));
   private final SliderSetting chaseSpeed = this.add(
      new SliderSetting(
         "ChaseSpeed",
         3.0,
         0.5,
         10.0,
         0.1,
         () -> this.elytraChase.getValue()
      )
   );
   private final SliderSetting chaseRange = this.add(
      new SliderSetting(
         "ChaseRange",
         128.0,
         10.0,
         300.0,
         1.0,
         () -> this.elytraChase.getValue()
      )
   );
   private final BooleanSetting autoStopFly = this.add(new BooleanSetting("AutoStopFly", false, () -> this.elytraChase.getValue()));
   private final SliderSetting reEnableDelay = this.add(
      new SliderSetting("ReEnableDelay", 500, 0, 5000, () -> this.elytraChase.getValue() && this.autoStopFly.getValue())
   );
   private final Timer reEnableTimer = new Timer();
   private boolean pendingReEnable = false;
   private boolean autoReEnabling = false;
   private final SliderSetting minHeight = this.add(new SliderSetting("MinHeight", 20, 10, 200, () -> this.mode.is(TimerSpear.Mode.Firework)));
   private final SliderSetting attackRange = this.add(new SliderSetting("AttackRange", 5, 1, 6, () -> this.mode.is(TimerSpear.Mode.Firework)));
   private final SliderSetting fireworkDelay = this.add(new SliderSetting("FireworkDelay", 3000, 5, 10000, () -> this.mode.is(TimerSpear.Mode.Firework)));
   private final SliderSetting attackDelay = this.add(new SliderSetting("AttackDelay", 1000, 0, 1000, () -> this.mode.is(TimerSpear.Mode.Firework)));
   private final SliderSetting takeOffDelay = this.add(new SliderSetting("TakeOffDelay", 2000, 0, 10000, () -> this.mode.is(TimerSpear.Mode.Firework)));
   private final SliderSetting elytraSpeed = this.add(
      new SliderSetting(
         "ElytraSpeed",
         0.8101144433021545,
         0.01,
         10.0,
         0.1,
         () -> this.mode.is(TimerSpear.Mode.Firework)
      )
   );
   private final SliderSetting targetRange = this.add(new SliderSetting("TargetRange", 100, 10, 200, () -> this.mode.is(TimerSpear.Mode.Firework)));
   private final SliderSetting flySpeed = this.add(
      new SliderSetting(
         "FlySpeed",
         4.0,
         0.0,
         10.0,
         0.1,
         () -> this.mode.is(TimerSpear.Mode.Fly)
      )
   );
   private final SliderSetting trackHeight = this.add(
      new SliderSetting("TrackHeight", 20, 0, 100, () -> this.mode.is(TimerSpear.Mode.Fly) || this.mode.is(TimerSpear.Mode.ElytraBack))
   );
   private final SliderSetting trackRange = this.add(
      new SliderSetting("TrackRange", 5, 0, 10, () -> this.mode.is(TimerSpear.Mode.Fly) || this.mode.is(TimerSpear.Mode.ElytraBack))
   );
   private final SliderSetting predictTicks = this.add(new SliderSetting("PredictTicks", 3, 0, 10, () -> this.mode.is(TimerSpear.Mode.Fly)));
   private final BooleanSetting inventorySwap = this.add(new BooleanSetting("InventorySwap", true));
   private final BooleanSetting disableInteract = this.add(new BooleanSetting("DisableInteract", true));
   private final BooleanSetting autoCharge = this.add(new BooleanSetting("AutoCharge", true));
   private final BooleanSetting fallSilentAim = this.add(new BooleanSetting("FallSilentAim", true));
   private final SliderSetting spearAimRange = this.add(
      new SliderSetting(
         "SpearAimRange",
         6.0,
         1.0,
         12.0,
         0.1,
         this.fallSilentAim::getValue
      )
   );
   private boolean ownsCharge;
   private int chargeSlot = -1;
   private net.minecraft.world.phys.Vec3 spearAim;
   private final Timer delayTimer = new Timer();
   private TimerSpear.FireworkStage fireworkStage = TimerSpear.FireworkStage.PREPARE;
   private final Timer fireworkTimer = new Timer();
   private final Timer attackTimer = new Timer();
   private final Timer takeOffTimer = new Timer();
   private BlockPos startPos = null;
   private LivingEntity target = null;
   private net.minecraft.world.phys.Vec3 directionVec = null;
   boolean prev;
   float prevPitch;
   float prevYaw;
   private ArrayList<Vec3> path = new ArrayList<>();
   private int pathIndex = 0;
   private boolean elytra = false;
   private TimerSpear.WindChargeStage windChargeStage = TimerSpear.WindChargeStage.PEARL;
   private final Timer doubleTimer = new Timer();
   private boolean isDoubleAttack;
   private net.minecraft.world.phys.Vec3 lagBackPos;
   private double fallDistance;
   private boolean lagBackYFrozen;
   private Player lastAttack;
   private boolean pendingRearm;
   private boolean firstLagConsumed;
   private boolean timerActive;
   private boolean interactDisabledByMe = false;
   private TimerSpear.FlyStage flyStage = TimerSpear.FlyStage.TRACK;
   private double packetGroundY;
   private double packetCameraX;
   private double packetCameraY;
   private double packetCameraZ;
   private TimerSpear.AirLagStage airLagStage = TimerSpear.AirLagStage.WAITING;
   private double airLagGroundY;
   private int airLagStartAge;

   public TimerSpear() {
      super("TimerSpear", "拉回矛：拉回移动与自动长矛蓄力突刺。", Module.Category.Spear);
      this.setChinese("拉回矛");
      INSTANCE = this;
      FlowerClient.EVENT_BUS.subscribe(new TimerSpear.ChaseReEnableTick());
   }

   @Override
   public String getInfo() {
      return switch ((TimerSpear.Mode)this.mode.getValue()) {
         case WindChargePearl -> this.windChargeStage.name();
         case Firework -> this.fireworkStage.name();
         case LagBack -> String.valueOf((int)this.fallDistance);
         case AirLag -> this.airLagStage.name();
         default -> null;
         case Fly -> this.flyStage.name();
         case Packet -> this.packetFallHeight.getValueInt() + "x" + this.packetSegments.getValueInt();
      };
   }

   @EventListener
   private void onRotate(UpdateRotateEvent event) {
      if (this.directionVec != null) {
         float[] rotation = RotationManager.getRotation(this.directionVec);
         event.setYaw(rotation[0]);
         event.setPitch(rotation[1]);
      }
   }

   @EventListener
   private void onTravel(TravelEvent event) {
      if (this.directionVec != null) {
         float[] rotation = RotationManager.getRotation(this.directionVec);
         if (event.isPre()) {
            this.prev = true;
            this.prevPitch = mc.player.getXRot();
            this.prevYaw = mc.player.getYRot();
            mc.player.setYRot(rotation[0]);
            mc.player.setXRot(rotation[1]);
         } else if (this.prev) {
            this.prev = false;
            mc.player.setYRot(this.prevYaw);
            mc.player.setXRot(this.prevPitch);
         }
      }
   }

   @EventListener
   private void onMove(MoveEvent event) {
      if (!nullCheck()) {
         if (this.mode.is(TimerSpear.Mode.LagBack) && this.setYMotion0.getValue() && this.lagBackYFrozen && !mc.player.isFallFlying()) {
            double motionY = this.getHeldMotionY();
            event.setY(motionY);
            MovementUtil.setMotionY(motionY);
         } else if (this.isDoubleAttack) {
            double motionY = this.getHeldMotionY();
            event.setY(motionY);
            MovementUtil.setMotionY(motionY);
         }

         Player target;
         if (this.mode.is(TimerSpear.Mode.LagBack)
            && this.walkToTarget.getValue()
            && !mc.player.isFallFlying()
            && mc.player.getDeltaMovement().y < 0.0
            && (target = this.findBelowTarget(128.0, this.walkTargetRadius.getValue())) != null) {
            net.minecraft.world.phys.Vec3 hitPosition = RemoteEntityPosition.box(target, true).getCenter();
            double dx = hitPosition.x - mc.player.getX();
            double dz = hitPosition.z - mc.player.getZ();
            double dist = Math.sqrt(dx * dx + dz * dz);
            if (this.stopAboveTarget.getValue() && dist < 3.0 || dist < 0.05
               )
             {
               event.setX(0.0);
               event.setZ(0.0);
               return;
            }

            net.minecraft.world.phys.Vec3 dir = new net.minecraft.world.phys.Vec3(dx, 0.0, dz).normalize();
            event.setX(dir.x * this.walkSpeed.getValue());
            event.setZ(dir.z * this.walkSpeed.getValue());
         }
      }
   }

   @EventListener
   private void onChaseTravel(TravelEvent event) {
      if (!event.isPost() && !nullCheck() && this.elytraChase.getValue()) {
         if (ElytraFlight.INSTANCE.isOn() && ElytraFlight.INSTANCE.isFallFlying()) {
            if (!this.mode.is(TimerSpear.Mode.Fly) && !this.mode.is(TimerSpear.Mode.Firework)) {
               Player target = CombatUtil.getClosestEnemy(this.chaseRange.getValue());
               if (target != null) {
                  double dx = RemoteEntityPosition.position(target).x - mc.player.getX();
                  double dz;
                  double dist = Math.sqrt(dx * dx + (dz = RemoteEntityPosition.position(target).z - mc.player.getZ()) * dz);
                  if (!(dist < 0.0001)) {
                     if (this.autoStopFly.getValue() && dist < 3.0) {
                        ElytraFlight.INSTANCE.disable();
                        this.disable();
                        this.reEnableTimer.reset();
                        this.pendingReEnable = true;
                     } else {
                        double speed = this.chaseSpeed.getValue();
                        MovementUtil.setMotionX(dx / dist * speed);
                        MovementUtil.setMotionZ(dz / dist * speed);
                        event.cancel();
                        mc.player.move(MoverType.SELF, mc.player.getDeltaMovement());
                     }
                  }
               }
            }
         }
      }
   }

   @EventListener
   private void onFly(MoveEvent event) {
      if (this.mode.is(TimerSpear.Mode.Fly)) {
         this.target = CombatUtil.getClosestEnemy(128.0);
         net.minecraft.world.phys.Vec3 goal;
         if (this.target == null) {
            this.flyStage = TimerSpear.FlyStage.BYPASS;
            BlockPos highPos = mc.player.blockPosition();

            while (mc.level.getBlockState(highPos).getBlock() != Blocks.AIR && highPos.getY() > mc.level.getMinY()) {
               highPos = highPos.below();
            }

            goal = new net.minecraft.world.phys.Vec3(mc.player.getX(), highPos.getY() + 0.5, mc.player.getZ());
         } else {
            net.minecraft.world.phys.Vec3 predict = PredictUtil.getPos((Player)this.target, this.predictTicks.getValueInt());
            double d1 = Math.abs(RemoteEntityPosition.position(this.target).x - mc.player.getX());
            double d2 = Math.abs(RemoteEntityPosition.position(this.target).z - mc.player.getZ());
            switch (this.flyStage) {
               case TRACK:
                  goal = predict.add(0.0, this.trackHeight.getValue(), 0.0);
                  if (d1 < this.trackRange.getValue()
                     && d2 < this.trackRange.getValue()
                     && mc.player.getY() - RemoteEntityPosition.position(this.target).y >= this.trackHeight.getValue()) {
                     this.flyStage = TimerSpear.FlyStage.ATTACK;
                  }
                  break;
               case ATTACK:
                  goal = predict.add(0.0, -3.0, 0.0);
                  if (d1 > this.trackRange.getValue()
                     || d2 > this.trackRange.getValue()
                     || mc.player.getY() - predict.y() < 1.5) {
                     this.flyStage = TimerSpear.FlyStage.TRACK;
                  }
                  break;
               default:
                  this.flyStage = TimerSpear.FlyStage.TRACK;
                  goal = predict.add(0.0, this.trackHeight.getValue(), 0.0);
            }
         }

         net.minecraft.world.phys.Vec3 motion = goal.subtract(mc.player.position()).normalize().scale(this.flySpeed.getValue());
         event.setX(motion.x());
         event.setY(motion.y());
         event.setZ(motion.z());
      }
   }

   @Override
   public void onRender3D(PoseStack matrixStack) {
      if (this.path != null && !this.path.isEmpty()) {
         Iterator<Vec3> iterator = this.path.iterator();
         Vec3 node = iterator.next();

         while (iterator.hasNext()) {
            Vec3 s = iterator.next();
            Render3DUtil.drawLine(node.mc(), s.mc(), Color.RED);
            node = s;
         }
      }
   }

   @Override
   public void onEnable() {
      this.cobwebLagSent = false;
      if (!nullCheck()) {
         if (this.disableInteract.getValue()
            && Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE != null
            && Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE.isOn()) {
            Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE.disable();
            this.interactDisabledByMe = true;
         }

         this.spearAim = null;
         this.windChargeStage = TimerSpear.WindChargeStage.PEARL;
         this.fireworkStage = TimerSpear.FireworkStage.PREPARE;
         this.flyStage = TimerSpear.FlyStage.BYPASS;
         this.packetGroundY = this.findPacketGroundY();
         this.packetCameraX = mc.player.getX();
         this.packetCameraY = mc.player.getY() + mc.player.getEyeHeight(mc.player.getPose());
         this.packetCameraZ = mc.player.getZ();
         this.fallDistance = 0.0;
         this.isDoubleAttack = false;
         this.lagBackYFrozen = false;
         this.pendingRearm = false;
         this.lagBackPos = mc.player.position();
         this.directionVec = null;
         this.target = null;
         this.path.clear();
         this.pathIndex = 0;
         this.elytra = false;
         this.firstLagConsumed = false;
         this.timerActive = false;
         this.resetAirLag();
         if (this.mode.is(TimerSpear.Mode.LagBack)) {
            if (!this.autoReEnabling) {
               this.doLagBack();
            }

            this.firstLagConsumed = false;
         }
      }
   }

   @Override
   public void onDisable() {
      this.cobwebLagSent = false;
      this.releaseSpearCharge();
      this.spearAim = null;
      if (this.interactDisabledByMe && Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE != null && !Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE.isOn()) {
         Evelyn.client.mod.modules.impl.player.InteractTweaks.INSTANCE.enable();
         this.interactDisabledByMe = false;
      }

      this.directionVec = null;
      this.target = null;
      this.isDoubleAttack = false;
      this.lagBackYFrozen = false;
      this.pendingRearm = false;
      this.resetTimer();
      this.resetAirLag();
      this.firstLagConsumed = false;
   }

   @EventListener
   private void onTick(ClientTickEvent event) {
      if (!event.isPost()) {
         if (nullCheck()) {
            this.spearAim = null;
            this.releaseSpearCharge();
            this.resetTimer();
         } else {
            if (!this.mode.is(TimerSpear.Mode.LagBack)) {
               this.resetTimer();
               this.lagBackYFrozen = false;
            }

            if (!this.mode.is(TimerSpear.Mode.AirLag)) {
               this.resetAirLag();
            }

            if (this.pendingRearm) {
               this.pendingRearm = false;
               if (this.mode.is(TimerSpear.Mode.LagBack)
                  && this.doubleAttack.getValue()
                  && this.noHitLagBack.getValue()
                  && this.rearmAfterHit.getValue()
                  && (this.isDoubleAttack || this.lagBackYFrozen)) {
                  this.rearmFallDistance();
               }
            }

            switch ((TimerSpear.Mode)this.mode.getValue()) {
               case WindChargePearl:
                  this.doWindChargeMode();
                  break;
               case Firework:
                  this.doFireworkMode();
                  break;
               case LagBack:
                  this.doLagBackMode();
               case AirLag:
               default:
                  break;
               case ElytraBack:
                  this.doElytraBackMode();
                  break;
               case TP:
                  this.doTpMode();
            }

            if (this.isOn()) {
               this.updateSpear();
            }
         }
      }
   }

   @EventListener(priority = 250)
   private void onAirLagPacket(PacketEvent.Send event) {
      Packet<?> packet;
      if (this.mode.is(TimerSpear.Mode.AirLag) && !nullCheck() && (packet = event.getPacket()) instanceof ServerboundMovePlayerPacket) {
         ServerboundMovePlayerPacket packet2 = (ServerboundMovePlayerPacket)packet;
         boolean realGround = packet2.isOnGround() || mc.player.onGround();
         boolean falling = mc.player.getDeltaMovement().y < 0.0 && !realGround;
         double packetY = packet2.getY(mc.player.getY());
         if (this.airLagStage == TimerSpear.AirLagStage.WAITING) {
            if (falling) {
               double landingY = this.findLandingY();
               if (!(packetY - landingY < this.airLagMinHeight.getValue())) {
                  this.airLagGroundY = landingY;
                  this.airLagStartAge = mc.player.tickCount;
                  this.airLagStage = TimerSpear.AirLagStage.SKY_SENT;
               }
            }
         } else if (mc.player.tickCount - this.airLagStartAge <= 40 && (falling || realGround)) {
            if (this.airLagStage == TimerSpear.AirLagStage.SKY_SENT) {
               if (realGround) {
                  this.resetAirLag();
               } else if (packetY <= this.airLagGroundY + this.airLagAirHeight.getValue()) {
                  this.airLagStage = TimerSpear.AirLagStage.AIR_SENT;
               } else {
                  event.cancel();
               }
            } else {
               if (realGround) {
                  this.resetAirLag();
               } else {
                  event.cancel();
               }
            }
         } else {
            this.resetAirLag();
         }
      }
   }

   private void resetAirLag() {
      this.airLagStage = TimerSpear.AirLagStage.WAITING;
      this.airLagGroundY = 0.0;
      this.airLagStartAge = 0;
   }

   @EventListener
   private void onPacketModeTick(ClientTickEvent event) {
      if (this.mode.is(TimerSpear.Mode.Packet) && !nullCheck() && event.isPre()) {
         if (!this.packetRequireSpear.getValue() || SpearFix.isSpear(mc.player.getMainHandItem())) {
            if (mc.player.getY() <= this.packetGroundY + this.packetResetDistance.getValue()) {
               this.teleportPacketUpInSegments();
               mc.player.setDeltaMovement(mc.player.getDeltaMovement().x, 0.0, mc.player.getDeltaMovement().z);
            }
         }
      }
   }

   @EventListener
   private void onAttack(PacketEvent.Sent event) {
      if (!nullCheck() && event.getPacket() instanceof ServerboundAttackPacket packet && Criticals.getEntity(packet) instanceof Player player) {
         this.lastAttack = player;
      }
   }

   @EventListener
   private void onHurt(PacketEvent.Receive event) {
      ClientboundEntityEventPacket packet;
      Packet<?> packet2;
      if (!nullCheck()
         && this.lastAttack != null
         && (packet2 = event.getPacket()) instanceof ClientboundEntityEventPacket
         && (packet = (ClientboundEntityEventPacket)packet2).getEventId() == 4
         && packet.getEntity(mc.level) == this.lastAttack) {
         this.lastAttack = null;
         if (this.mode.is(TimerSpear.Mode.LagBack)) {
            if (this.doubleAttack.getValue() && this.noHitLagBack.getValue()) {
               this.pendingRearm = this.rearmAfterHit.getValue();
            } else {
               this.doLagBack();
            }
         }
      }
   }

   private void doTpMode() {
      Player target = CombatUtil.getClosestEnemy(10000.0);
      if (target != null) {
         if (!(mc.player.getY() < RemoteEntityPosition.position(target).y + 1.5)) {
            if (this.delayTimer.passedMs(this.delay.getValue())) {
               this.delayTimer.reset();
               net.minecraft.world.phys.Vec3 newPos = RemoteEntityPosition.position(target);
               TPUtils.newTeleport(newPos);
               mc.player.setDeltaMovement(mc.player.getDeltaMovement().x(), 0.0, mc.player.getDeltaMovement().z());
               mc.player.setPos(newPos.x(), newPos.y(), newPos.z());
            }
         }
      }
   }

   private void teleportPacketUpInSegments() {
      double x = mc.player.getX();
      double startY = mc.player.getY();
      double z = mc.player.getZ();
      double segmentHeight = this.packetFallHeight.getValue();
      int segmentCount = this.packetSegments.getValueInt();
      double targetY = startY + segmentHeight * segmentCount;

      for (int step = 1; step <= segmentCount; step++) {
         double packetY = startY + segmentHeight * step;
         mc.getConnection().send(new Pos(x, packetY, z, false, MovementPackets.horizontalCollision()));
      }

      mc.player.setPos(x, targetY, z);
   }

   private double findPacketGroundY() {
      BlockPos pos = mc.player.blockPosition();
      int worldBottom = mc.level.getMinY();

      while (pos.getY() > worldBottom) {
         BlockPos below = pos.below();
         if (mc.level.getBlockState(below).blocksMotion()) {
            return below.getY() + 1.0;
         }

         pos = below;
      }

      return mc.player.getY();
   }

   public boolean shouldLockPacketCamera() {
      return this.isOn()
         && this.mode.is(TimerSpear.Mode.Packet)
         && this.packetCameraLock.getValue()
         && !nullCheck()
         && mc.options.getCameraType().isFirstPerson();
   }

   public double getPacketCameraY() {
      return this.packetCameraY;
   }

   public double getPacketCameraX() {
      return this.packetCameraX;
   }

   public double getPacketCameraZ() {
      return this.packetCameraZ;
   }

   public boolean canPacketAttackFromLockedCamera(Entity target) {
      return !SpearFix.isSpear(mc.player.getMainHandItem())
         ? true
         : mc.player.getDeltaMovement().y < 0.0
            && mc.player.fallDistance > 1.5
            && mc.player.distanceToSqr(target) < 36.0;
   }

   public void updatePacketGround() {
      this.packetGroundY = this.findPacketGroundY();
   }

   private void doElytraBackMode() {
      Player target = CombatUtil.getClosestEnemy(10000.0);
      if (target != null) {
         if (!(Math.abs(RemoteEntityPosition.position(target).x - mc.player.getX()) > this.trackRange.getValue())
            && !(Math.abs(RemoteEntityPosition.position(target).z - mc.player.getZ()) > this.trackRange.getValue())) {
            if (!(mc.player.getY() - RemoteEntityPosition.position(target).y < this.trackHeight.getValue())) {
               if (this.delayTimer.passedMs(this.delay.getValue())) {
                  this.delayTimer.reset();
                  net.minecraft.world.phys.Vec3 to = new net.minecraft.world.phys.Vec3(
                     mc.player.getX(), RemoteEntityPosition.position(target).y + 3.5, mc.player.getZ()
                  );
                  mc.player.setDeltaMovement(mc.player.getDeltaMovement().x, -0.2, mc.player.getDeltaMovement().z);
                  if (mc.player.fallDistance > 0.3 && !mc.player.isFallFlying()) {
                     mc.getConnection().send(new ServerboundPlayerCommandPacket(mc.player, Action.START_FALL_FLYING));
                     mc.player.startFallFlying();
                  }

                  TPUtils.newTeleport(to);
                  mc.player.setPos(to.x, to.y, to.z);
               }
            }
         }
      }
   }

   private void doLagBackMode() {
      this.handleLagBackTimer();
      boolean webBelow = this.cobwebLagBack.getValue()
         && !mc.player.onGround()
         && !mc.player.isFallFlying()
         && !ElytraFlight.INSTANCE.isOn()
         && this.hasCobwebBelow();
      if (webBelow) {
         if (!this.cobwebLagSent) {
            this.cobwebLagSent = true;
            this.isDoubleAttack = false;
            this.lagBackYFrozen = false;
            this.pendingRearm = false;
            this.doubleTimer.reset();
            this.doLagBack();
         }
      } else {
         this.cobwebLagSent = false;
         double groundY = this.findLandingY();
         this.fallDistance = this.lagBackPos.y() - groundY + 0.5;
         if (ElytraFlight.INSTANCE.isOn() || this.fallDistance < this.lagBackRange.getValue()) {
            this.isDoubleAttack = false;
            this.lagBackYFrozen = false;
            this.lagBackPos = mc.player.position();
         } else if (mc.player.getY() - groundY > this.lagBackRange.getValue()) {
            this.isDoubleAttack = false;
            this.lagBackYFrozen = false;
            this.doubleTimer.reset();
         } else {
            boolean bl2 = this.lagBackYFrozen = this.setYMotion0.getValue() && !mc.player.isFallFlying();
            if (this.doubleAttack.getValue() && !this.doubleTimer.passedMs(this.doubleTime.getValue())) {
               this.isDoubleAttack = true;
            } else {
               this.doLagBack();
            }
         }
      }
   }

   private boolean hasCobwebBelow() {
      double feet = mc.player.getY();
      double limit = feet - this.cobwebRange.getValue();
      int x = Mth.floor(mc.player.getX());
      int z = Mth.floor(mc.player.getZ());
      int lowest = Math.max(mc.level.getMinY(), Mth.floor(limit));

      for (int y = Mth.floor(feet - 1e-05); y >= lowest; y--) {
         BlockPos pos = new BlockPos(x, y, z);
         BlockState state = mc.level.getBlockState(pos);
         if (state.is(Blocks.COBWEB)) {
            return true;
         }

         if (!state.getCollisionShape(mc.level, pos).isEmpty()) {
            return false;
         }
      }

      return false;
   }

   private double findLandingY() {
      net.minecraft.world.phys.Vec3 pos = mc.player.position();
      double feetY = pos.y;
      double minY = feetY - 4.0;
      double h = 0.29;
      double best = Double.NEGATIVE_INFINITY;

      for (net.minecraft.world.phys.Vec3 s : new net.minecraft.world.phys.Vec3[]{
         new net.minecraft.world.phys.Vec3(pos.x, feetY, pos.z),
         new net.minecraft.world.phys.Vec3(pos.x + h, feetY, pos.z + h),
         new net.minecraft.world.phys.Vec3(pos.x - h, feetY, pos.z - h),
         new net.minecraft.world.phys.Vec3(pos.x + h, feetY, pos.z - h),
         new net.minecraft.world.phys.Vec3(pos.x - h, feetY, pos.z + h)
      }) {
         BlockHitResult hit = mc.level.clip(new ClipContext(s, new net.minecraft.world.phys.Vec3(s.x, minY, s.z), Block.COLLIDER, Fluid.NONE, mc.player));
         if (hit != null && hit.getType() == Type.BLOCK) {
            best = Math.max(best, hit.getLocation().y());
         }
      }

      if (best != Double.NEGATIVE_INFINITY) {
         return best;
      }

      BlockPos playerPos = mc.player.blockPosition();

      BlockPos checkPos;
      for (int i = 0; i < 256 && (checkPos = playerPos.below(i)).getY() >= mc.level.getMinY(); i++) {
         BlockState state = mc.level.getBlockState(checkPos);
         VoxelShape shape = state.getCollisionShape(mc.level, checkPos);
         if (!shape.isEmpty()) {
            return checkPos.getY() + shape.max(Axis.Y);
         }

         if (!state.getFluidState().isEmpty()) {
            return checkPos.getY() + state.getFluidState().getHeight(mc.level, checkPos);
         }
      }

      return feetY - 1.0;
   }

   @EventListener
   private void onEntityVelocityUpdate(EntityVelocityUpdateEvent event) {
      if (this.mode.is(TimerSpear.Mode.LagBack) && event.getEntity() == mc.player && event.getY() > 0.0) {
         if (this.doubleAttack.getValue() && this.noHitLagBack.getValue()) {
            if (this.isDoubleAttack || this.lagBackYFrozen) {
               double motionY = this.getHeldMotionY();
               event.setY(motionY);
               MovementUtil.setMotionY(motionY);
            }

            return;
         }

         if (this.recoverFirstTimer.getValue() && this.fallDistance < this.lagBackRange.getValue()) {
            this.firstLagConsumed = false;
            return;
         }

         this.doLagBack();
      }
   }

   private void doLagBack() {
      mc.getConnection()
         .send(new Pos(mc.player.getX(), 10000.0, mc.player.getZ(), false, MovementPackets.horizontalCollision()));
      this.firstLagConsumed = true;
   }

   private double getHeldMotionY() {
      return this.slowFall.getValue() ? -this.slowFallSpeed.getValue() : 0.0;
   }

   private void rearmFallDistance() {
      double x = mc.player.getX();
      double startY = mc.player.getY();
      double z = mc.player.getZ();
      double clearance = Math.max(0.0, startY - this.findLandingY() - 0.1);
      double height = Math.min(this.rearmHeight.getValue(), clearance);
      if (!(height < 1.6)) {
         double step = Math.min(this.rearmStep.getValue(), height);
         double bottomY = startY - height;
         double packetY = startY;

         while (packetY > bottomY) {
            packetY = Math.max(bottomY, packetY - step);
            mc.getConnection().send(new Pos(x, packetY, z, false, MovementPackets.horizontalCollision()));
         }

         while (packetY < startY) {
            packetY = Math.min(startY, packetY + step);
            mc.getConnection().send(new Pos(x, packetY, z, false, MovementPackets.horizontalCollision()));
         }

         mc.player.fallDistance = Math.max(mc.player.fallDistance, (float)height);
      }
   }

   private void handleLagBackTimer() {
      if (this.timerBoost.getValue() && !ElytraFlight.INSTANCE.isOn() && !mc.player.isFallFlying()) {
         FlowerClient.TIMER.set(this.getTimerValue());
         this.timerActive = true;
      } else {
         this.resetTimer();
      }
   }

   private void resetTimer() {
      if (this.timerActive) {
         FlowerClient.TIMER.reset();
         this.timerActive = false;
      }
   }

   private float getTimerValue() {
      return !this.firstLagConsumed ? this.firstFallTimer.getValueFloat() : this.normalTimer.getValueFloat();
   }

   private void doWindChargeMode() {
      if (this.delayTimer.passedMs(this.delay.getValue())) {
         this.delayTimer.reset();
         switch (this.windChargeStage) {
            case PEARL:
               this.doPearl();
               break;
            case WINDBRUST:
               this.doWindCharge(Direction.UP);
               break;
            case STOP:
               this.disable();
         }
      }
   }

   public void doPearl() {
      int pearl = this.inventorySwap.getValue() ? InventoryUtil.findItemInventorySlot(Items.ENDER_PEARL) : InventoryUtil.findItem(Items.ENDER_PEARL);
      if (pearl == -1) {
         this.sendMessage("§cNo pearls");
         this.disable();
      } else {
         FlowerClient.ROTATION.snapAt(FlowerClient.ROTATION.lastYaw, -90.0F);
         int select = mc.player.getInventory().getSelectedSlot();
         if (this.inventorySwap.getValue()) {
            InventoryUtil.inventorySwap(pearl, select);
            sendSequencedPacket(
               id -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, id, FlowerClient.ROTATION.lastYaw, -90.0F)
            );
            InventoryUtil.inventorySwap(pearl, select);
         } else {
            InventoryUtil.switchToSlot(pearl);
            sendSequencedPacket(
               id -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, id, FlowerClient.ROTATION.lastYaw, -90.0F)
            );
            InventoryUtil.switchToSlot(select);
         }

         this.windChargeStage = TimerSpear.WindChargeStage.WINDBRUST;
      }
   }

   public void doWindCharge(Direction direction) {
      int windCharge = this.inventorySwap.getValue() ? InventoryUtil.findItemInventorySlot(Items.WIND_CHARGE) : InventoryUtil.findItem(Items.WIND_CHARGE);
      if (windCharge == -1) {
         this.sendMessage("§cNo wind charges");
         this.disable();
      } else {
         float pitch = switch (direction) {
            case UP -> -90.0F;
            case DOWN -> 90.0F;
            default -> 0.0F;
         };
         FlowerClient.ROTATION.snapAt(FlowerClient.ROTATION.lastYaw, pitch);
         int select = mc.player.getInventory().getSelectedSlot();
         if (this.inventorySwap.getValue()) {
            InventoryUtil.inventorySwap(windCharge, select);
            sendSequencedPacket(id -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, id, FlowerClient.ROTATION.lastYaw, pitch));
            InventoryUtil.inventorySwap(windCharge, select);
         } else {
            InventoryUtil.switchToSlot(windCharge);
            sendSequencedPacket(id -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, id, FlowerClient.ROTATION.lastYaw, pitch));
            InventoryUtil.switchToSlot(select);
         }

         this.windChargeStage = TimerSpear.WindChargeStage.STOP;
      }
   }

   private void doFireworkMode() {
      switch (this.fireworkStage) {
         case PREPARE:
            this.doPrepare();
            break;
         case TAKEOFF:
            this.doTakeoff();
            break;
         case TRACKING:
            this.doTracking();
            break;
         case ATTACK:
            this.doAttack();
      }
   }

   private void doPrepare() {
      int maceSlot = this.findSpearSlot();
      if (maceSlot == -1) {
         this.sendMessage("§cNo Spear");
         this.disable();
      } else {
         int firework = InventoryUtil.findItem(Items.FIREWORK_ROCKET);
         if (firework == -1) {
            this.sendMessage("§cNo Firework Rockets");
            this.disable();
         } else {
            this.startPos = mc.player.blockPosition();
            this.fireworkStage = TimerSpear.FireworkStage.TAKEOFF;
            this.takeOffTimer.reset();
         }
      }
   }

   private void doTakeoff() {
      this.swapElytra();
      if (mc.player.isFallFlying() && this.takeOffTimer.passedMs(this.takeOffDelay.getValue())) {
         if (mc.player.getY() >= this.startPos.getY() + this.minHeight.getValue()) {
            this.fireworkStage = TimerSpear.FireworkStage.TRACKING;
            this.directionVec = null;
         } else {
            this.directionVec = new net.minecraft.world.phys.Vec3(
               mc.player.getX(), mc.player.getY() + 100.0, mc.player.getZ()
            );
            if (this.fireworkTimer.passedMs(this.fireworkDelay.getValue())) {
               this.useFirework();
               this.fireworkTimer.reset();
            }
         }
      } else {
         this.directionVec = null;
         this.startFallFlying();
      }
   }

   private void doTracking() {
      if (this.target == null || this.target.isDeadOrDying() || !this.target.isAlive()) {
         this.target = CombatUtil.getClosestEnemy(this.targetRange.getValue());
         if (this.target == null) {
            return;
         }
      }

      if (mc.player.position().distanceTo(RemoteEntityPosition.position(this.target)) <= this.attackRange.getValue()) {
         this.attackTimer.reset();
         this.fireworkStage = TimerSpear.FireworkStage.ATTACK;
      } else {
         if (this.path.isEmpty() || this.pathIndex >= this.path.size()) {
            this.path = this.calculatePathToTarget();
            this.pathIndex = 0;
         }

         if (!this.path.isEmpty()) {
            Vec3 targetPos = this.path.get(this.pathIndex);
            double distToPoint = mc.player.position().distanceTo(new net.minecraft.world.phys.Vec3(targetPos.x(), targetPos.y(), targetPos.z()));
            if (distToPoint < 2.0) {
               this.pathIndex++;
            }

            this.directionVec = targetPos.mc();
            if (mc.player.isFallFlying() && this.fireworkTimer.passedMs(this.fireworkDelay.getValue())) {
               this.useFirework();
               this.fireworkTimer.reset();
            }
         }

         if (!mc.player.isFallFlying()) {
            this.startFallFlying();
         }
      }
   }

   private void doAttack() {
      this.swapChestplate();
      if (this.attackTimer.passedMs(this.attackDelay.getValue())) {
         int maceSlot = this.findSpearSlot();
         if (maceSlot != -1) {
            InventoryUtil.switchToSlot(maceSlot);
            if (this.target != null && this.target.isAlive()) {
               this.directionVec = RemoteEntityPosition.box(this.target, true).getCenter();
               this.updateSpear();
            }
         }

         this.fireworkStage = TimerSpear.FireworkStage.PREPARE;
         this.target = null;
         this.path.clear();
         this.pathIndex = 0;
      }
   }

   private void swapElytra() {
      this.elytra = true;
   }

   private void swapChestplate() {
      this.elytra = false;
   }

   public boolean shouldElytra() {
      return this.isOn() && this.elytra;
   }

   private void startFallFlying() {
      if (mc.player.fallDistance > 0.3) {
         mc.getConnection().send(new ServerboundPlayerCommandPacket(mc.player, Action.START_FALL_FLYING));
         mc.player.startFallFlying();
      }
   }

   private void useFirework() {
      int firework = InventoryUtil.findItem(Items.FIREWORK_ROCKET);
      if (firework != -1) {
         int oldSlot = mc.player.getInventory().getSelectedSlot();
         InventoryUtil.switchToSlot(firework);
         sendSequencedPacket(id -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, id, mc.player.getYRot(), mc.player.getXRot()));
         InventoryUtil.switchToSlot(oldSlot);
      }
   }

   private ArrayList<Vec3> calculatePathToTarget() {
      if (this.target == null) {
         return new ArrayList<>();
      }

      Vec3 start = new Vec3(mc.player.getX(), mc.player.getY(), mc.player.getZ());
      Vec3 end = new Vec3(
         RemoteEntityPosition.position(this.target).x, RemoteEntityPosition.position(this.target).y, RemoteEntityPosition.position(this.target).z
      );
      return PathUtils.computePath(start, end);
   }

   private int findSpearSlot() {
      if (SpearFix.isSpear(mc.player.getMainHandItem())) {
         return mc.player.getInventory().getSelectedSlot();
      }

      for (int slot = 0; slot < 9; slot++) {
         if (SpearFix.isSpear(mc.player.getInventory().getItem(slot))) {
            return slot;
         }
      }

      return -1;
   }

   private Player findBelowTarget(double range, double horizontalRadius) {
      return this.findBelowTarget(range, horizontalRadius, true);
   }

   private Player findBelowTarget(double range, double horizontalRadius, boolean cone) {
      Player nearest = null;
      double nearestDistance = range * range;

      for (Player candidate : mc.level.players()) {
         if (CombatUtil.isValid(candidate) && !candidate.isRemoved()) {
            net.minecraft.world.phys.Vec3 serverPosition = RemoteEntityPosition.position(candidate);
            net.minecraft.world.phys.Vec3 hitPosition = RemoteEntityPosition.box(candidate, true).getCenter();
            double drop = mc.player.getY() - serverPosition.y;
            double distance;
            double dz;
            double dx;
            double horizontalSquared;
            if (!(drop <= 0.0)
               && !(
                  (horizontalSquared = (dx = hitPosition.x - mc.player.getX()) * dx + (dz = hitPosition.z - mc.player.getZ()) * dz)
                     > horizontalRadius * horizontalRadius
               )
               && (!cone || !(horizontalSquared > drop * drop))
               && (distance = mc.player.position().distanceToSqr(serverPosition)) < nearestDistance) {
               nearest = candidate;
               nearestDistance = distance;
            }
         }
      }

      return nearest;
   }

   private void updateSpear() {
      this.spearAim = null;
      if (nullCheck() || mc.gameMode == null || mc.screen != null) {
         this.releaseSpearCharge();
      } else if (!this.mode.is(TimerSpear.Mode.WindChargePearl)
         && (
            !this.mode.is(TimerSpear.Mode.Firework)
               || this.fireworkStage != TimerSpear.FireworkStage.PREPARE && this.fireworkStage != TimerSpear.FireworkStage.TAKEOFF
         )) {
         Player enemy = this.refreshSpearAim();
         if (!this.autoCharge.getValue() && enemy == null) {
            this.releaseSpearCharge();
         } else {
            int slot = this.findSpearSlot();
            if (slot < 0) {
               this.releaseSpearCharge();
            } else {
               if (this.ownsCharge && (mc.player.getInventory().getSelectedSlot() != this.chargeSlot || !SpearFix.isSpear(mc.player.getMainHandItem()))) {
                  this.releaseSpearCharge();
               }

               if (!mc.player.isUsingItem() || SpearFix.isSpear(mc.player.getUseItem()) && mc.player.getUsedItemHand() == InteractionHand.MAIN_HAND) {
                  InventoryUtil.switchToSlot(slot);
                  if (enemy != null) {
                     float[] angle = RotationManager.getRotation(this.spearAim);
                     mc.getConnection().send(new Rot(angle[0], angle[1], mc.player.onGround(), MovementPackets.horizontalCollision()));
                  }

                  KineticWeapon weapon;
                  int maxCharge = (weapon = (KineticWeapon)mc.player.getMainHandItem().get(DataComponents.KINETIC_WEAPON)) != null
                        && !weapon.damageConditions().isEmpty()
                     ? Math.max(1, weapon.computeDamageUseDuration())
                     : 250;
                  if (this.ownsCharge && mc.player.getTicksUsingItem() > maxCharge) {
                     this.releaseSpearCharge();
                  }

                  if (!mc.player.isUsingItem()) {
                     mc.options.keyUse.setDown(true);
                     this.withSpearRotation(() -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND));
                     this.ownsCharge = mc.player.isUsingItem()
                        && mc.player.getUsedItemHand() == InteractionHand.MAIN_HAND
                        && SpearFix.isSpear(mc.player.getUseItem());
                     int chargeSlot2 = this.chargeSlot = this.ownsCharge ? slot : -1;
                  }

                  if (this.ownsCharge) {
                     mc.options.keyUse.setDown(true);
                  }
               }
            }
         }
      } else {
         this.releaseSpearCharge();
      }
   }

   private boolean isSpearDescent() {
      return !nullCheck()
         && !mc.player.onGround()
         && (mc.player.getDeltaMovement().y < 0.0 || this.lagBackYFrozen || this.isDoubleAttack);
   }

   private Player refreshSpearAim() {
      this.spearAim = null;
      if (this.fallSilentAim.getValue() && this.isSpearDescent() && mc.screen == null) {
         Player enemy = this.findBelowTarget(
            this.spearAimRange.getValue(), this.walkToTarget.getValue() ? this.walkTargetRadius.getValue() : this.spearAimRange.getValue(), false
         );
         if (enemy != null) {
            this.spearAim = RemoteEntityPosition.box(enemy, true).getCenter();
         }

         return enemy;
      } else {
         return null;
      }
   }

   @EventListener
   private void onSpearRotation(RotationEvent event) {
      if (this.refreshSpearAim() != null && SpearFix.isSpear(mc.player.getMainHandItem())) {
         float[] angle = RotationManager.getRotation(this.spearAim);
         event.setStableRotation(angle[0], angle[1], 1.0F, 1000.0F);
      }
   }

   @EventListener(priority = -10000)
   private void onSpearMovementRotation(SendMovementPacketsEvent event) {
      if (this.refreshSpearAim() != null && SpearFix.isSpear(mc.player.getMainHandItem())) {
         float[] angle = RotationManager.getRotation(this.spearAim);
         event.setYaw(angle[0]);
         event.setPitch(angle[1]);
      }
   }

   private void withSpearRotation(Runnable action) {
      float yaw = mc.player.getYRot();
      float pitch = mc.player.getXRot();

      try {
         if (this.spearAim != null) {
            float[] angle = RotationManager.getRotation(this.spearAim);
            mc.player.setYRot(angle[0]);
            mc.player.setXRot(angle[1]);
         }

         action.run();
      } finally {
         mc.player.setYRot(yaw);
         mc.player.setXRot(pitch);
      }
   }

   private void releaseSpearCharge() {
      if (this.ownsCharge) {
         mc.options.keyUse.setDown(this.isUseKeyPhysicallyDown());
         if (mc.player != null
            && mc.gameMode != null
            && mc.player.isUsingItem()
            && mc.player.getUsedItemHand() == InteractionHand.MAIN_HAND
            && SpearFix.isSpear(mc.player.getUseItem())) {
            mc.gameMode.releaseUsingItem(mc.player);
         }

         this.ownsCharge = false;
         this.chargeSlot = -1;
      }
   }

   private boolean isUseKeyPhysicallyDown() {
      if (mc.getWindow() == null) {
         return false;
      } else {
         Key key = InputConstants.getKey(mc.options.keyUse.saveString());
         if (key != InputConstants.UNKNOWN && key.getValue() >= 0) {
            return key.getType() == com.mojang.blaze3d.platform.InputConstants.Type.MOUSE
               ? GLFW.glfwGetMouseButton(mc.getWindow().handle(), key.getValue()) == 1
               : key.getType() == com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM && InputConstants.isKeyDown(mc.getWindow(), key.getValue());
         } else {
            return false;
         }
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "TimerSpear";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.mode == setting) {
         return "mode";
      } else if (this.delay == setting) {
         return "delay";
      } else if (this.packetFallHeight == setting) {
         return "packetFallHeight";
      } else if (this.packetSegments == setting) {
         return "packetSegments";
      } else if (this.packetResetDistance == setting) {
         return "packetResetDistance";
      } else if (this.packetRequireSpear == setting) {
         return "packetRequireSpear";
      } else if (this.packetCameraLock == setting) {
         return "packetCameraLock";
      } else if (this.cobwebLagBack == setting) {
         return "cobwebLagBack";
      } else if (this.cobwebRange == setting) {
         return "cobwebRange";
      } else if (this.lagBackRange == setting) {
         return "lagBackRange";
      } else if (this.doubleAttack == setting) {
         return "doubleAttack";
      } else if (this.doubleTime == setting) {
         return "doubleTime";
      } else if (this.noHitLagBack == setting) {
         return "noHitLagBack";
      } else if (this.rearmAfterHit == setting) {
         return "rearmAfterHit";
      } else if (this.rearmHeight == setting) {
         return "rearmHeight";
      } else if (this.rearmStep == setting) {
         return "rearmStep";
      } else if (this.timerBoost == setting) {
         return "timerBoost";
      } else if (this.firstFallTimer == setting) {
         return "firstFallTimer";
      } else if (this.normalTimer == setting) {
         return "normalTimer";
      } else if (this.setYMotion0 == setting) {
         return "setYMotion0";
      } else if (this.slowFall == setting) {
         return "slowFall";
      } else if (this.slowFallSpeed == setting) {
         return "slowFallSpeed";
      } else if (this.recoverFirstTimer == setting) {
         return "recoverFirstTimer";
      } else if (this.walkToTarget == setting) {
         return "walkToTarget";
      } else if (this.walkSpeed == setting) {
         return "walkSpeed";
      } else if (this.walkTargetRadius == setting) {
         return "walkTargetRadius";
      } else if (this.stopAboveTarget == setting) {
         return "stopAboveTarget";
      } else if (this.airLagMinHeight == setting) {
         return "airLagMinHeight";
      } else if (this.airLagAirHeight == setting) {
         return "airLagAirHeight";
      } else if (this.elytraChase == setting) {
         return "elytraChase";
      } else if (this.chaseSpeed == setting) {
         return "chaseSpeed";
      } else if (this.chaseRange == setting) {
         return "chaseRange";
      } else if (this.autoStopFly == setting) {
         return "autoStopFly";
      } else if (this.reEnableDelay == setting) {
         return "reEnableDelay";
      } else if (this.minHeight == setting) {
         return "minHeight";
      } else if (this.attackRange == setting) {
         return "attackRange";
      } else if (this.fireworkDelay == setting) {
         return "fireworkDelay";
      } else if (this.attackDelay == setting) {
         return "attackDelay";
      } else if (this.takeOffDelay == setting) {
         return "takeOffDelay";
      } else if (this.elytraSpeed == setting) {
         return "elytraSpeed";
      } else if (this.targetRange == setting) {
         return "targetRange";
      } else if (this.flySpeed == setting) {
         return "flySpeed";
      } else if (this.trackHeight == setting) {
         return "trackHeight";
      } else if (this.trackRange == setting) {
         return "trackRange";
      } else if (this.predictTicks == setting) {
         return "predictTicks";
      } else if (this.inventorySwap == setting) {
         return "inventorySwap";
      } else if (this.disableInteract == setting) {
         return "disableInteract";
      } else if (this.autoCharge == setting) {
         return "autoCharge";
      } else if (this.fallSilentAim == setting) {
         return "fallSilentAim";
      } else if (this.spearAimRange == setting) {
         return "spearAimRange";
      } else if (this.drawn == setting) {
         return "drawn";
      } else {
         return this.getBindSetting() == setting ? "bindSetting" : null;
      }
   }

   @Override
   public LivingEntity evelyn$runtimeTarget() {
      LivingEntity living = FlowerPortRuntime.validTarget(this.target);
      return living != null ? living : null;
   }

   enum AirLagStage {
      WAITING,
      SKY_SENT,
      AIR_SENT;
   }

   private class ChaseReEnableTick {
      @EventListener
      private void onTick(ClientTickEvent event) {
         if (!event.isPost() && TimerSpear.this.pendingReEnable) {
            if (!TimerSpear.this.getBindSetting().isPressed()) {
               TimerSpear.this.pendingReEnable = false;
               if (TimerSpear.this.isOn()) {
                  TimerSpear.this.disable();
               }
            } else {
               if (TimerSpear.this.reEnableTimer.passedMs(TimerSpear.this.reEnableDelay.getValue())) {
                  TimerSpear.this.pendingReEnable = false;
                  TimerSpear.this.autoReEnabling = true;
                  TimerSpear.this.enable();
                  TimerSpear.this.autoReEnabling = false;
               }
            }
         }
      }
   }

   enum FireworkStage {
      PREPARE,
      TAKEOFF,
      TRACKING,
      ATTACK;
   }

   enum FlyStage {
      TRACK,
      ATTACK,
      BYPASS;
   }

   enum Mode {
      WindChargePearl,
      Firework,
      LagBack,
      AirLag,
      ElytraBack,
      TP,
      Fly,
      Packet;
   }

   enum WindChargeStage {
      PEARL,
      WINDBRUST,
      STOP;
   }
}
