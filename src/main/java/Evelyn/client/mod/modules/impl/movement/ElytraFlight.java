package Evelyn.client.mod.modules.impl.movement;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.asm.accessors.IFireworkRocketEntity;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.FireworkShooterRotationEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.TravelEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.events.impl.UpdateRotateEvent;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.path.BaritoneUtil;
import Evelyn.client.api.utils.player.ClientMessage;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.FlightObstacleScanner;
import Evelyn.client.api.utils.player.FlightProximityController;
import Evelyn.client.api.utils.player.InputCompatibility;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.player.InventoryView;
import Evelyn.client.api.utils.player.MovementUtil;
import Evelyn.client.api.utils.player.PacketMotion;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.combat.Follower;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BindSetting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.client.navigation.FlightHooks;
import Evelyn.client.navigation.NcpFlightAccess;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.phys.Vec3;

public class ElytraFlight extends Module implements NcpFlightAccess {
   public static ElytraFlight INSTANCE;
   public final EnumSetting<ElytraFlight.Mode> mode = this.add(new EnumSetting<>("Mode", ElytraFlight.Mode.Grim));
   private final SliderSetting fireWorkDelay = this.add(
      new SliderSetting(
            "FireWorkDelay",
            1500.0,
            200.0,
            10000.0,
            50.0,
            () -> this.mode.is(ElytraFlight.Mode.Grim)
         )
         .setSuffix("ms")
   );
   private final SliderSetting packetDelay = this.add(
      new SliderSetting(
         "PacketDelay",
         0.0,
         0.0,
         20.0,
         1.0,
         () -> this.mode.is(ElytraFlight.Mode.Grim)
      )
   );
   private final BooleanSetting noAnimation = this.add(new BooleanSetting("NoAnimation", false, () -> this.mode.is(ElytraFlight.Mode.Grim)));
   private final BooleanSetting setFlag = this.add(new BooleanSetting("SetFlag", false, () -> this.mode.is(ElytraFlight.Mode.Grim)));
   private final SliderSetting defaultPitch = this.add(
      new SliderSetting(
            "DefaultPitch",
            -10.0,
            -90.0,
            90.0,
            1.0,
            () -> this.mode.is(ElytraFlight.Mode.Grim)
         )
         .setSuffix("°")
   );
   private final SliderSetting upPitch = this.add(
      new SliderSetting(
            "UpPitch",
            -45.0,
            -90.0,
            90.0,
            1.0,
            () -> this.mode.is(ElytraFlight.Mode.Grim)
         )
         .setSuffix("°")
   );
   private final SliderSetting downPitch = this.add(
      new SliderSetting(
            "DownPitch",
            45.0,
            -90.0,
            90.0,
            1.0,
            () -> this.mode.is(ElytraFlight.Mode.Grim)
         )
         .setSuffix("°")
   );
   private final BooleanSetting controlRotation = this.add(new BooleanSetting("ControlRotation", false, () -> this.mode.is(ElytraFlight.Mode.Grim)));
   private final BooleanSetting airStop = this.add(new BooleanSetting("AirStop", false, () -> this.mode.is(ElytraFlight.Mode.Grim)));
   private final SliderSetting ncpFireWorkDelay = this.add(
      new SliderSetting(
            "FireWorkDelay",
            1500.0,
            200.0,
            10000.0,
            50.0,
            () -> this.mode.is(ElytraFlight.Mode.NCP)
         )
         .setSuffix("ms")
   );
   private final BooleanSetting ncpFirework = this.add(new BooleanSetting("Firework", true, () -> this.mode.is(ElytraFlight.Mode.NCP)));
   private final SliderSetting upFactor = this.add(
      new SliderSetting(
         "UpFactor",
         1.0,
         0.0,
         10.0,
         () -> this.mode.is(ElytraFlight.Mode.NCP)
      )
   );
   private final SliderSetting downFactor = this.add(
      new SliderSetting(
         "FallSpeed",
         1.0,
         0.0,
         10.0,
         () -> this.mode.is(ElytraFlight.Mode.NCP)
      )
   );
   private final SliderSetting speed = this.add(
      new SliderSetting(
         "Speed",
         1.0,
         0.1,
         10.0,
         0.01,
         () -> this.mode.is(ElytraFlight.Mode.NCP)
      )
   );
   private final SliderSetting cruiseSpeed = this.add(
      new SliderSetting(
         "CruiseSpeed",
         1.0,
         0.1,
         10.0,
         0.01,
         () -> this.mode.is(ElytraFlight.Mode.NCP)
      )
   );
   private final BooleanSetting cruiseSpeedRamp = this.add(new BooleanSetting("CruiseSpeedRamp", false, () -> this.mode.is(ElytraFlight.Mode.NCP)).setParent());
   private final SliderSetting cruiseSpeedMax = this.add(
      new SliderSetting(
         "CruiseSpeedMax",
         2.0,
         0.1,
         10.0,
         0.01,
         this.cruiseSpeedRamp::isOpen
      )
   );
   private final SliderSetting cruiseSpeedRampTime = this.add(
      new SliderSetting(
            "CruiseRampTime",
            3.0,
            0.1,
            10.0,
            0.1,
            this.cruiseSpeedRamp::isOpen
         )
         .setSuffix("s")
   );
   private final BooleanSetting resumeStartSpeed = this.add(new BooleanSetting("ResumeStartSpeed", false, this.cruiseSpeedRamp::isOpen).setParent());
   private final SliderSetting resumeSpeed = this.add(
      new SliderSetting(
         "ResumeSpeed",
         1.0,
         0.1,
         10.0,
         0.01,
         this.resumeStartSpeed::isOpen
      )
   );
   private final BooleanSetting cruiseOscillate = this.add(new BooleanSetting("CruiseOscillate", false, this.cruiseSpeedRamp::isOpen).setParent());
   private final SliderSetting cruiseDropSpeed = this.add(
      new SliderSetting(
         "DropSpeed",
         1.5,
         0.1,
         10.0,
         0.01,
         this.cruiseOscillate::isOpen
      )
   );
   private final BooleanSetting cruiseTimer = this.add(new BooleanSetting("CruiseTimer", false, () -> this.mode.is(ElytraFlight.Mode.NCP)).setParent());
   private final SliderSetting cruiseTimerValue = this.add(
      new SliderSetting(
         "CruiseTimerSpeed",
         1.0,
         0.1,
         10.0,
         0.01,
         this.cruiseTimer::isOpen
      )
   );
   private final BooleanSetting slownessModifier = this.add(
      new BooleanSetting("SlownessModifier", false, () -> this.mode.is(ElytraFlight.Mode.NCP)).setParent()
   );
   private final SliderSetting slownessSpeed = this.add(
      new SliderSetting(
         "SlownessSpeed",
         1.0,
         0.1,
         10.0,
         0.01,
         this.slownessModifier::isOpen
      )
   );
   private final SliderSetting slownessRampStartSpeed = this.add(
      new SliderSetting(
         "StartSpeed",
         0.7,
         0.1,
         5.0,
         0.01,
         this.slownessModifier::isOpen
      )
   );
   private final SliderSetting bypassRate = this.add(
      new SliderSetting(
         "BypassRate",
         0.05,
         0.01,
         0.2,
         0.01,
         this.slownessModifier::isOpen
      )
   );
   private final SliderSetting rateTime = this.add(
      new SliderSetting(
            "RateTime",
            100.0,
            10.0,
            1000.0,
            10.0,
            this.slownessModifier::isOpen
         )
         .setSuffix("ms")
   );
   private final BindSetting boostBind = this.add(new BindSetting("BoostBind", -1, () -> this.mode.is(ElytraFlight.Mode.NCP)));
   private final BooleanSetting slownessTimer = this.add(new BooleanSetting("SlownessTimer", false, this.slownessModifier::isOpen).setParent());
   private final SliderSetting slownessTimerValue = this.add(
      new SliderSetting(
         "TimerSpeed",
         1.5,
         0.1,
         10.0,
         0.01,
         this.slownessTimer::isOpen
      )
   );
   private final BooleanSetting slownessDebug = this.add(new BooleanSetting("Debug", false, this.slownessModifier::isOpen));
   private final BooleanSetting slownessLagReset = this.add(new BooleanSetting("LagReset", false, this.slownessModifier::isOpen).setParent());
   private final SliderSetting slownessLagThreshold = this.add(
      new SliderSetting(
         "LagThreshold",
         3.0,
         1.0,
         20.0,
         1.0,
         this.slownessLagReset::getValue
      )
   );
   private final SliderSetting slownessLagWindow = this.add(
      new SliderSetting(
            "LagWindow",
            1.0,
            0.01,
            10.0,
            0.01,
            this.slownessLagReset::getValue
         )
         .setSuffix("s")
   );
   private final SliderSetting slownessLagDuration = this.add(
      new SliderSetting(
            "LagDuration",
            5.0,
            1.0,
            30.0,
            0.5,
            this.slownessLagReset::getValue
         )
         .setSuffix("s")
   );
   private final BooleanSetting lagReset = this.add(
      new BooleanSetting("LagReset", false, () -> this.mode.is(ElytraFlight.Mode.NCP) && (this.slownessModifier.getValue() || this.cruiseSpeedRamp.getValue()))
         .setParent()
   );
   private final SliderSetting lagThreshold = this.add(
      new SliderSetting(
         "LagThreshold",
         3.0,
         1.0,
         20.0,
         1.0,
         this.lagReset::isOpen
      )
   );
   private final SliderSetting lagWindow = this.add(
      new SliderSetting(
            "LagWindow",
            1.0,
            0.01,
            10.0,
            0.01,
            this.lagReset::isOpen
         )
         .setSuffix("s")
   );
   private final SliderSetting resetDuration = this.add(
      new SliderSetting(
            "ResetDuration",
            1.0,
            0.01,
            10.0,
            0.01,
            this.lagReset::isOpen
         )
         .setSuffix("s")
   );
   private final BooleanSetting speedLimit = this.add(new BooleanSetting("SpeedLimit", true, () -> this.mode.is(ElytraFlight.Mode.NCP)));
   private final SliderSetting maxSpeed = this.add(
      new SliderSetting(
         "MaxSpeed",
         2.5,
         0.1,
         10.0,
         () -> this.mode.is(ElytraFlight.Mode.NCP) && this.speedLimit.getValue()
      )
   );
   private final BooleanSetting noDrag = this.add(new BooleanSetting("NoDrag", false, () -> this.mode.is(ElytraFlight.Mode.NCP)));
   private final SliderSetting sneakDownSpeed = this.add(
      new SliderSetting(
         "DownSpeed",
         1.0,
         0.1,
         10.0,
         () -> this.mode.is(ElytraFlight.Mode.NCP)
      )
   );
   private final BooleanSetting autoMend = this.add(new BooleanSetting("AutoMend", false).setParent());
   private final SliderSetting mendThreshold = this.add(
      new SliderSetting(
            "MendThreshold",
            30.0,
            10.0,
            90.0,
            this.autoMend::isOpen
         )
         .setSuffix("%")
   );
   private final SliderSetting mendDelay = this.add(
      new SliderSetting(
            "MendDelay",
            3.0,
            0.0,
            10.0,
            this.autoMend::isOpen
         )
         .setSuffix(" ticks")
   );
   private final Timer fireworkTimer = new Timer();
   private boolean hasElytra = false;
   private int packetDelayCounter = 0;
   private float controlYaw = 0.0F;
   private float controlPitch = 0.0F;
   private boolean overridePitch = false;
   private boolean overrideYaw = false;
   private boolean ncpHasElytra = false;
   private BlockPos gotoTarget = null;
   private boolean isGotoActive = false;
   private boolean isBaritoneWalking = false;
   private final Timer decisionTimer = new Timer();
   private float autoPilotYaw = 0.0F;
   private float autoPilotPitch = 0.0F;
   private boolean isMending = false;
   private final Timer mendTimer = new Timer();
   private double currentBypassSpeed;
   private boolean boostBindHeld;
   private final Timer speedIncrementTimer = new Timer();
   private final Timer cruiseRampTimer = new Timer();
   private boolean cruiseRampActive = false;
   private double cruiseCurrentSpeed;
   private ElytraFlight.CruisePhase cruisePhase = ElytraFlight.CruisePhase.UP;
   private double cruiseSegStart;
   private boolean cruiseFirstStartConsumed;
   private boolean cruiseResumePending;
   private final Object lagResetLock = new Object();
   private long lagWindowStart;
   private int lagEventCount;
   private volatile long lastLagTriggerMs;
   private boolean slownessLagActive;
   private int slownessLagCounter;
   private long slownessLagLastUnlockMs;
   private final Timer slownessLagWindowTimer = new Timer();
   private final Timer slownessLagTimer = new Timer();
   private int debugTick;
   private final BooleanSetting flower$autoPath;
   private final BooleanSetting fireworkRotation = this.add(new BooleanSetting("FireworkRotation", true));
   private final BooleanSetting fireworkRotationOnlyUp = this.add(new BooleanSetting("FireworkRotationOnlyUp", true, this.fireworkRotation::getValue));
   private final BooleanSetting fireworkOnlyUp = this.add(new BooleanSetting("FireworkOnlyUp", true));
   private final FlightProximityController proximity = new FlightProximityController();
   private ClientLevel obstacleLevel;
   private LocalPlayer obstaclePlayer;
   private int lastObstacleTick = Integer.MIN_VALUE;
   private boolean obstacleNearby;
   private final BooleanSetting obstacleSlowdown = this.add(new BooleanSetting("ObstacleSlowdown", true, () -> this.mode.is(ElytraFlight.Mode.NCP)).setParent());
   private final SliderSetting obstacleRadius = this.add(
      new SliderSetting(
            "ObstacleRadius",
            16.0,
            1.0,
            32.0,
            0.5,
            () -> this.mode.is(ElytraFlight.Mode.NCP) && this.obstacleSlowdown.isOpen()
         )
         .setSuffix(" blocks")
   );
   private final SliderSetting obstacleSlowTime = this.add(
      new SliderSetting(
            "ObstacleSlowTime",
            0.15,
            0.05,
            3.0,
            0.05,
            () -> this.mode.is(ElytraFlight.Mode.NCP) && this.obstacleSlowdown.isOpen()
         )
         .setSuffix("s")
   );
   private final BooleanSetting followTarget = this.add(new BooleanSetting("FollowTarget", true, () -> this.mode.is(ElytraFlight.Mode.NCP)));
   private final SliderSetting followVerticalSpeed = this.add(
      new SliderSetting(
         "FollowVerticalSpeed",
         0.5,
         0.05,
         3.0,
         0.05,
         () -> this.followTarget.getValue()
      )
   );
   private float fireworkYaw;
   private float fireworkPitch;

   public ElytraFlight() {
      super("ElytraFlight", Module.Category.Movement);
      this.setChinese("鞘翅飞行");
      INSTANCE = this;
      this.flower$autoPath = this.add(new BooleanSetting("AutoPath", true));
   }

   public void startGoto(BlockPos pos) {
      if (!FlightHooks.startGoto(pos)) {
         this.gotoTarget = pos;
         this.isGotoActive = true;
         this.isBaritoneWalking = false;
         this.isMending = false;
         BaritoneUtil.gotoPos(pos);
         this.enable();
      }
   }

   public void stopGoto() {
      FlightHooks.stopGoto();
      if (this.isGotoActive) {
         this.isGotoActive = false;
         this.gotoTarget = null;
         this.isMending = false;
         if (this.isBaritoneWalking) {
            BaritoneUtil.cancelEverything();
            this.isBaritoneWalking = false;
         }
      }
   }

   @Override
   public String getInfo() {
      if (this.isMending) {
         return "Mending";
      } else if (this.isSlownessLagActive()) {
         return "LagPause";
      } else if (this.slownessDebug.getValue() && this.slownessModifier.getValue() && this.hasSlownessEffect()) {
         return String.format("%.2f->%.2f|mv=%s|%d", this.currentBypassSpeed, this.speed.getValue(), FlightHooks.moving(), this.boostBindHeld ? 1 : 0);
      } else {
         return this.isGotoActive ? "AutoPilot" : this.mode.getValue().name();
      }
   }

   @Override
   public void onEnable() {
      this.resetFlightProtection();
      if (!nullCheck()) {
         this.fireworkYaw = mc.player.getYRot();
         this.fireworkPitch = mc.player.getXRot();
      }

      if (!nullCheck()) {
         this.hasElytra = false;
         this.ncpHasElytra = false;
         this.packetDelayCounter = 0;
         this.fireworkTimer.setMs(99999999L);
         this.overridePitch = false;
         this.overrideYaw = false;
         this.resetBypassState();
         this.resetLagState();
         this.resetSlownessLagState();
         this.cruiseRampActive = false;
         this.cruisePhase = ElytraFlight.CruisePhase.UP;
         this.cruiseFirstStartConsumed = false;
         this.cruiseResumePending = false;
      }
   }

   @Override
   public void onDisable() {
      this.resetFlightProtection();
      if (!nullCheck()) {
         this.stopGoto();
         this.hasElytra = false;
         this.ncpHasElytra = false;
         this.overridePitch = false;
         this.overrideYaw = false;
         this.resetBypassState();
         this.resetLagState();
         this.resetSlownessLagState();
         this.cruiseRampActive = false;
         this.cruisePhase = ElytraFlight.CruisePhase.UP;
         this.cruiseFirstStartConsumed = false;
         this.cruiseResumePending = false;
         FlowerClient.TIMER.reset();
      }
   }

   private boolean isElytraEquipped() {
      for (ItemStack stack : InventoryView.armor(mc.player)) {
         if (stack.getItem() == Items.ELYTRA) {
            return true;
         }
      }

      return false;
   }

   private double getEffectiveNcpSpeed() {
      if (this.slownessModifier.getValue() && this.hasSlownessEffect()) {
         this.updateSlownessBypass();
         return FlightHooks.fixedSpeed(Math.min(this.currentBypassSpeed, this.speed.getValue()));
      } else if (mc.options.keyJump.isDown()) {
         return FlightHooks.fixedSpeed(this.speed.getValue());
      } else {
         return this.isLagSpeedResetActive() ? FlightHooks.fixedSpeed(this.cruiseSpeed.getValue()) : FlightHooks.fixedSpeed(this.getCruiseSpeed());
      }
   }

   private double getCruiseSpeed() {
      if (FlightHooks.suppressAcceleration()) {
         this.cruiseRampActive = false;
         return Math.min(this.cruiseSpeed.getValue(), this.speed.getValue());
      }

      double cruiseSpeedValue = this.cruiseSpeed.getValue();
      if (this.isLagSpeedResetActive()) {
         return cruiseSpeedValue;
      }

      if (!this.cruiseSpeedRamp.getValue()) {
         return cruiseSpeedValue;
      }

      double cruiseSpeedMaxValue = Math.max(cruiseSpeedValue, this.cruiseSpeedMax.getValue());
      if (!this.cruiseRampActive) {
         this.startCruiseRamp(cruiseSpeedValue, cruiseSpeedMaxValue);
         return this.cruiseCurrentSpeed;
      }

      double cruiseSpeedRampTimeValue = Math.max(1.0, this.cruiseSpeedRampTime.getValue() * 1000.0);
      double var7 = this.cruiseRampTimer.getMs();
      double var9 = Math.min(1.0, var7 / cruiseSpeedRampTimeValue);
      if (this.cruiseOscillate.getValue() && !(cruiseSpeedMaxValue <= cruiseSpeedValue)) {
         double cruiseDropSpeedValue = Math.min(this.cruiseDropSpeed.getValue(), cruiseSpeedMaxValue);
         if (cruiseDropSpeedValue <= cruiseSpeedValue) {
            if (var7 >= cruiseSpeedRampTimeValue) {
               this.cruiseCurrentSpeed = cruiseSpeedMaxValue;
               return cruiseSpeedMaxValue;
            } else {
               this.cruiseCurrentSpeed = this.cruiseSegStart + (cruiseSpeedMaxValue - this.cruiseSegStart) * var9;
               return this.cruiseCurrentSpeed;
            }
         } else if (this.cruisePhase == ElytraFlight.CruisePhase.UP) {
            if (var7 >= cruiseSpeedRampTimeValue) {
               this.cruiseCurrentSpeed = cruiseSpeedMaxValue;
               this.cruisePhase = ElytraFlight.CruisePhase.DOWN;
               this.cruiseSegStart = cruiseSpeedMaxValue;
               this.cruiseRampTimer.reset();
               return cruiseSpeedMaxValue;
            } else {
               this.cruiseCurrentSpeed = this.cruiseSegStart + (cruiseSpeedMaxValue - this.cruiseSegStart) * var9;
               return this.cruiseCurrentSpeed;
            }
         } else if (var7 >= cruiseSpeedRampTimeValue) {
            this.cruiseCurrentSpeed = cruiseDropSpeedValue;
            this.cruisePhase = ElytraFlight.CruisePhase.UP;
            this.cruiseSegStart = cruiseDropSpeedValue;
            this.cruiseRampTimer.reset();
            return cruiseDropSpeedValue;
         } else {
            this.cruiseCurrentSpeed = cruiseSpeedMaxValue + (cruiseDropSpeedValue - cruiseSpeedMaxValue) * var9;
            return this.cruiseCurrentSpeed;
         }
      } else if (var7 >= cruiseSpeedRampTimeValue) {
         this.cruiseCurrentSpeed = cruiseSpeedMaxValue;
         return cruiseSpeedMaxValue;
      } else {
         this.cruiseCurrentSpeed = this.cruiseSegStart + (cruiseSpeedMaxValue - this.cruiseSegStart) * var9;
         return this.cruiseCurrentSpeed;
      }
   }

   private void startCruiseRamp(double var1, double var3) {
      boolean resumeStartSpeed2 = this.resumeStartSpeed.getValue() && this.cruiseFirstStartConsumed && this.cruiseResumePending;
      double resumeSpeedValue = resumeStartSpeed2 ? Math.min(this.resumeSpeed.getValue(), var3) : var1;
      this.cruiseRampActive = true;
      this.cruisePhase = ElytraFlight.CruisePhase.UP;
      this.cruiseSegStart = resumeSpeedValue;
      this.cruiseCurrentSpeed = resumeSpeedValue;
      this.cruiseRampTimer.reset();
      this.cruiseFirstStartConsumed = true;
      this.cruiseResumePending = false;
   }

   private boolean isLagSpeedResetActive() {
      long var1 = this.lastLagTriggerMs;
      if (var1 <= 0L) {
         return false;
      }

      long var3 = System.currentTimeMillis();
      return var3 - var1 < Math.max(1L, Math.round(this.resetDuration.getValue() * 1000.0));
   }

   private void resetLagState() {
      synchronized (this.lagResetLock) {
         this.lagWindowStart = 0L;
         this.lagEventCount = 0;
         this.lastLagTriggerMs = 0L;
      }
   }

   @EventListener
   public void onReceivePacket(PacketEvent.Receive receive) {
      if (this.isOn() && this.mode.is(ElytraFlight.Mode.NCP) && mc.player != null && mc.level != null) {
         if (receive.getPacket() instanceof ClientboundPlayerPositionPacket clientboundPlayerPositionPacket
            && this.slownessLagReset.getValue()
            && this.slownessModifier.getValue()
            && mc.player != null) {
            Vec3 vec = PacketMotion.correctionOffset(mc.player.position(), clientboundPlayerPositionPacket);
            double var4 = vec.x;
            double var6 = vec.y;
            double var8 = vec.z;
            if (Math.sqrt(var4 * var4 + var6 * var6 + var8 * var8) > 0.5) {
               this.handleSlownessLagDetection();
            }
         }

         if (receive.getPacket() instanceof ClientboundPlayerPositionPacket) {
            boolean lagReset2 = this.lagReset.getValue() && this.slownessModifier.getValue();
            boolean lagReset3 = this.lagReset.getValue() && this.cruiseSpeedRamp.getValue();
            if (!lagReset2 && !lagReset3) {
               return;
            }

            long var15 = System.currentTimeMillis();
            long lagWindowValue = Math.max(1L, Math.round(this.lagWindow.getValue() * 1000.0));
            synchronized (this.lagResetLock) {
               if (this.lagWindowStart == 0L || var15 - this.lagWindowStart > lagWindowValue) {
                  this.lagWindowStart = var15;
                  this.lagEventCount = 0;
               }

               this.lagEventCount++;
               if (this.lagEventCount >= this.lagThreshold.getValueInt()) {
                  this.lastLagTriggerMs = var15;
                  this.lagWindowStart = 0L;
                  this.lagEventCount = 0;
               }
            }
         }
      }
   }

   private boolean hasSlownessEffect() {
      return mc.player != null && mc.player.getEffect(MobEffects.SLOWNESS) != null;
   }

   private void resetSlownessLagState() {
      this.slownessLagActive = false;
      this.slownessLagCounter = 0;
      this.slownessLagLastUnlockMs = 0L;
      this.slownessLagWindowTimer.reset();
      this.slownessLagTimer.reset();
   }

   private void handleSlownessLagDetection() {
      if (!this.slownessLagActive
         && (
            this.slownessLagLastUnlockMs <= 0L
               || System.currentTimeMillis() - this.slownessLagLastUnlockMs
                  >= (long)(this.slownessLagDuration.getValue() * 1000.0)
         )) {
         long slownessLagWindowValue = Math.max(1L, Math.round(this.slownessLagWindow.getValue() * 1000.0));
         if (!this.slownessLagWindowTimer.passedMs(slownessLagWindowValue)) {
            this.slownessLagCounter++;
         } else {
            this.slownessLagCounter = 1;
            this.slownessLagWindowTimer.reset();
         }

         if (this.slownessLagCounter >= this.slownessLagThreshold.getValueInt()) {
            this.slownessLagActive = true;
            this.slownessLagTimer.reset();
            this.slownessLagCounter = 0;
            this.currentBypassSpeed = this.getBypassStartSpeed();
            this.speedIncrementTimer.reset();
         }
      }
   }

   private boolean isSlownessLagActive() {
      return this.slownessLagReset.getValue() && this.slownessLagActive;
   }

   private void resetBypassState() {
      this.currentBypassSpeed = this.getBypassStartSpeed();
      this.boostBindHeld = false;
      this.speedIncrementTimer.reset();
   }

   private double getBypassStartSpeed() {
      return Math.min(this.slownessRampStartSpeed.getValue(), this.speed.getValue());
   }

   private void updateSlownessBypass() {
      boolean slownessDebug2 = this.slownessDebug.getValue();
      if (this.mode.is(ElytraFlight.Mode.NCP) && this.slownessModifier.getValue() && this.hasSlownessEffect()) {
         if (this.isSlownessLagActive()) {
            if (slownessDebug2 && this.debugTick++ % 20 == 0) {
               this.sendMessage("§6[SLOW] lag lock, spd=" + String.format("%.2f", this.currentBypassSpeed));
            }

            this.currentBypassSpeed = this.getBypassStartSpeed();
         } else if (!FlightHooks.moving()) {
            if (slownessDebug2 && this.debugTick++ % 20 == 0) {
               this.sendMessage("§7[SLOW] idle, spd=" + String.format("%.2f", this.currentBypassSpeed));
            }

            this.resetBypassState();
         } else {
            double var2 = this.getBypassStartSpeed();
            double speedValue = this.speed.getValue();
            if (!this.boostBindHeld) {
               this.boostBindHeld = true;
               this.speedIncrementTimer.reset();
               this.currentBypassSpeed = var2;
               if (slownessDebug2) {
                  this.sendMessage("§a[SLOW] START ramp: " + String.format("%.2f", var2) + " -> " + String.format("%.2f", speedValue));
               }
            } else if (!(this.currentBypassSpeed >= speedValue) && !(speedValue <= var2)) {
               double bypassRateValue = (speedValue - var2) / Math.max(0.001, this.bypassRate.getValue());
               double rateTimeValue = bypassRateValue * this.rateTime.getValue();
               double var10 = this.speedIncrementTimer.getMs();
               double var12 = Math.min(1.0, var10 / Math.max(1.0, rateTimeValue));
               this.currentBypassSpeed = var2 + (speedValue - var2) * var12;
               if (slownessDebug2 && this.debugTick++ % 10 == 0) {
                  this.sendMessage(
                     "§b[SLOW] ramp: "
                        + String.format("%.2f", this.currentBypassSpeed)
                        + " | prog="
                        + String.format("%.0f%%", var12 * 100.0)
                        + " | "
                        + String.format("%.0f", var10)
                        + "/"
                        + String.format("%.0f", rateTimeValue)
                        + "ms"
                  );
               }
            } else {
               this.currentBypassSpeed = speedValue;
            }
         }
      } else {
         if (slownessDebug2 && this.debugTick++ % 20 == 0) {
            this.sendMessage(
               "§c[SLOW] cond fail: ncp="
                  + this.mode.is(ElytraFlight.Mode.NCP)
                  + " mod="
                  + this.slownessModifier.getValue()
                  + " hasEff="
                  + this.hasSlownessEffect()
            );
         }

         this.resetBypassState();
      }
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      this.updateFlightProtection();
      if (!nullCheck() && this.shouldApplyFireworkRotation()) {
         this.updateFireworkRotation();
      }

      if (!nullCheck() && mc.player != null && mc.level != null) {
         boolean var2 = this.isElytraEquipped();
         boolean var3 = !var2;
         if (this.autoMend.getValue() && var2) {
            ItemStack stack = mc.player.getItemBySlot(EquipmentSlot.CHEST);
            double var5 = (double)(stack.getMaxDamage() - stack.getDamageValue()) / stack.getMaxDamage() * 100.0;
            int var7 = InventoryUtil.getItemCount(Items.EXPERIENCE_BOTTLE);
            boolean var8 = false;

            try {
               ItemEnchantments itemEnchantments = EnchantmentHelper.getEnchantmentsForCrafting(stack);
               var8 = itemEnchantments.keySet().contains(mc.level.registryAccess().lookupOrThrow(Enchantments.MENDING.registryKey()).get(Enchantments.MENDING).get());
            } catch (Exception error) {
            }

            if (var5 < this.mendThreshold.getValue() && var7 > 0 && var8 && !this.isMending) {
               this.isMending = true;
               ClientMessage.display(Component.literal("§6[AutoPilot] Elytra durability is low (" + (int)var5 + "%). Landing for repairs."), false);
            }

            if (this.isMending) {
               var3 = true;
               if (mc.player.onGround()) {
                  mc.player.setDeltaMovement(0.0, mc.player.getDeltaMovement().y, 0.0);
                  if (!(var5 >= 99.0) && var7 != 0 && var8) {
                     if (this.mendTimer.passed((long)(this.mendDelay.getValue() * 50.0))) {
                        this.throwExp();
                        this.mendTimer.reset();
                     }
                  } else {
                     this.isMending = false;
                     ClientMessage.display(Component.literal("§a[AutoPilot] Repair complete. Durability: " + (int)var5 + "%. Resuming flight."), false);
                  }
               } else if (this.isGotoActive && !this.isBaritoneWalking) {
                  this.isBaritoneWalking = true;
                  BaritoneUtil.gotoPos(this.gotoTarget);
               }
            }
         }

         if (this.isGotoActive && this.gotoTarget != null && this.mode.is(ElytraFlight.Mode.NCP) && !this.isMending) {
            Vec3 vec2 = mc.player.position();
            double var18 = vec2.distanceTo(this.gotoTarget.getCenter());
            if (var18 < 2.0) {
               this.stopGoto();
               ClientMessage.display(Component.literal("§a[AutoPilot] Destination reached."), false);
               return;
            }

            if (!BaritoneUtil.isActive()) {
               BaritoneUtil.gotoPos(this.gotoTarget);
            }

            Vec3 vec = this.gotoTarget.getCenter();
            double var20 = vec.x - vec2.x;
            double var10 = vec.y - vec2.y;
            double var12 = vec.z - vec2.z;
            double var14 = Math.sqrt(var20 * var20 + var12 * var12);
            this.autoPilotYaw = (float)Math.toDegrees(Math.atan2(var12, var20)) - 90.0F;
            this.autoPilotPitch = (float)(-Math.toDegrees(Math.atan2(var10, var14)));
            if (this.decisionTimer.passed(150L)) {
               if (var3) {
                  if (!this.isBaritoneWalking) {
                     this.isBaritoneWalking = true;
                     if (mc.player.isFallFlying()) {
                        mc.getConnection().send(new ServerboundPlayerCommandPacket(mc.player, Action.START_FALL_FLYING));
                     }

                     BaritoneUtil.gotoPos(this.gotoTarget);
                  }
               } else if (this.isBaritoneWalking) {
                  BaritoneUtil.cancelEverything();
                  this.isBaritoneWalking = false;
               }

               this.decisionTimer.reset();
            }

            if (!this.isBaritoneWalking && !var3 && !mc.player.isFallFlying() && var2 && !this.isMending) {
               if (mc.player.onGround()) {
                  mc.player.jumpFromGround();
               } else {
                  mc.getConnection().send(new ServerboundPlayerCommandPacket(mc.player, Action.START_FALL_FLYING));
                  mc.player.startFallFlying();
               }
            }

            if (!this.isBaritoneWalking && mc.player.isFallFlying()) {
               InputCompatibility.setForward(mc.player.input, 0.0F);
               InputCompatibility.setStrafe(mc.player.input, 0.0F);
               InputCompatibility.setForwardKey(mc.player.input, false);
               InputCompatibility.setBackwardKey(mc.player.input, false);
               InputCompatibility.setLeftKey(mc.player.input, false);
               InputCompatibility.setRightKey(mc.player.input, false);
            }
         }

         if (this.mode.is(ElytraFlight.Mode.Grim)) {
            this.handleGrimMode();
         } else if (this.mode.is(ElytraFlight.Mode.NCP)) {
            this.handleNCPMode();
         }
      }
   }

   @EventListener(priority = -9999)
   public void onRotation(UpdateRotateEvent event) {
      FlightHooks.rotation(event);
      if (!FlightHooks.suppressAcceleration()) {
         if (!nullCheck()) {
            if (this.isGotoActive && !this.isBaritoneWalking && this.isFallFlying() && this.mode.is(ElytraFlight.Mode.NCP)) {
               event.setYaw(this.autoPilotYaw);
               event.setPitch(this.autoPilotPitch);
            } else if (this.isMending && mc.player.onGround()) {
               event.setPitch(88.0F);
            } else if (this.fireworkRotation.getValue() && this.isFallFlying()) {
               if (this.shouldApplyFireworkRotation()) {
                  this.updateFireworkRotation();
                  event.setYaw(this.fireworkYaw);
                  event.setPitch(this.fireworkPitch);
               }
            } else if (this.mode.is(ElytraFlight.Mode.Grim) && this.controlRotation.getValue() && this.isFallFlying()) {
               if (this.overrideYaw) {
                  event.setYaw(this.controlYaw);
               }

               if (this.overridePitch) {
                  event.setPitch(this.controlPitch);
               }
            }
         }
      }
   }

   @EventListener
   public void onNCPTravel(TravelEvent event) {
      FlightHooks.beginTravel(event, this.noDrag.getValue() ^ true, this.upFactor.getValue(), this.sneakDownSpeed.getValue(), this.getEffectiveNcpSpeed());
      if (!nullCheck() && this.mode.is(ElytraFlight.Mode.NCP) && this.isElytraEquipped() && this.isFallFlying() && !event.isPost() && !this.isMending) {
         this.updateFlightProtection();
         double var2 = mc.player.getDeltaMovement().horizontalDistance();
         boolean var4 = false;
         boolean var5 = FlightHooks.jumping(InputCompatibility.jumping(mc.player.input));
         boolean var6 = FlightHooks.sneaking(InputCompatibility.sneaking(mc.player.input));
         if (this.isGotoActive && !this.isBaritoneWalking) {
            var5 = false;
            var6 = false;
            this.setY(0.0);
         } else if (!mc.player.onGround() && mc.player.getDeltaMovement().y < -0.05) {
            this.setY(0.0);
         }

         if (this.ncpFirework.getValue()) {
            if (!this.isGotoActive || this.isBaritoneWalking) {
               if (var6 && var5) {
                  this.setY(0.0);
               } else if (var6) {
                  this.setY(-FlightHooks.down(this.sneakDownSpeed.getValue()));
               } else if (var5) {
                  this.setY(this.upFactor.getValue());
               } else {
                  this.setY(-3e-11 * this.downFactor.getValue());
               }
            }

            if (!var4) {
               if (this.isGotoActive && !this.isBaritoneWalking) {
                  this.setX(-Math.sin(Math.toRadians(this.autoPilotYaw)) * this.getEffectiveNcpSpeed());
                  this.setZ(Math.cos(Math.toRadians(this.autoPilotYaw)) * this.getEffectiveNcpSpeed());
               } else {
                  double[] array3 = this.getNcpDirectionSpeed(this.getEffectiveNcpSpeed());
                  this.setX(array3[0]);
                  this.setZ(array3[1]);
               }
            }
         } else {
            Vec3 vec = this.isGotoActive && !this.isBaritoneWalking
               ? this.getRotationVecFromAngles(this.autoPilotPitch, this.autoPilotYaw)
               : FlightHooks.look(this.getRotationVec(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)));
            double var8 = Math.sqrt(vec.x * vec.x + vec.z * vec.z);
            double var10 = Math.sqrt(this.getX() * this.getX() + this.getZ() * this.getZ());
            if (!this.isGotoActive || this.isBaritoneWalking) {
               if (var6) {
                  this.setY(-FlightHooks.down(this.sneakDownSpeed.getValue()));
               } else if (!var5) {
                  this.setY(-3e-11 * this.downFactor.getValue());
               }
            }

            if (var5 && (!this.isGotoActive || this.isBaritoneWalking)) {
               if (var10 > this.upFactor.getValue() / this.upFactor.getMax()) {
                  double var12 = var10 * 0.01325;
                  this.setY(this.getY() + var12 * 3.2);
                  if (!var4) {
                     this.setX(this.getX() - vec.x * var12 / var8);
                     this.setZ(this.getZ() - vec.z * var12 / var8);
                  }
               } else if (!var4) {
                  double[] array = this.getNcpDirectionSpeed(this.getEffectiveNcpSpeed());
                  this.setX(array[0]);
                  this.setZ(array[1]);
               }
            }

            if (!var4) {
               if (var8 > 0.0) {
                  this.setX(this.getX() + (vec.x / var8 * var10 - this.getX()) * 0.1);
                  this.setZ(this.getZ() + (vec.z / var8 * var10 - this.getZ()) * 0.1);
               }

               if (!var5) {
                  if (this.isGotoActive && !this.isBaritoneWalking) {
                     this.setX(-Math.sin(Math.toRadians(this.autoPilotYaw)) * this.getEffectiveNcpSpeed());
                     this.setZ(Math.cos(Math.toRadians(this.autoPilotYaw)) * this.getEffectiveNcpSpeed());
                  } else {
                     double[] array2 = this.getNcpDirectionSpeed(this.getEffectiveNcpSpeed());
                     this.setX(array2[0]);
                     this.setZ(array2[1]);
                  }
               }
            }
         }

         if (!this.noDrag.getValue()) {
            this.setY(this.getY() * 0.9900000095367432);
            if (!var4) {
               this.setX(this.getX() * 0.9800000190734863);
               this.setZ(this.getZ() * 0.9900000095367432);
            }
         }

         if (!var4) {
            double var15 = Math.sqrt(this.getX() * this.getX() + this.getZ() * this.getZ());
            if (this.speedLimit.getValue() && var15 > this.maxSpeed.getValue()) {
               this.setX(this.getX() * this.maxSpeed.getValue() / var15);
               this.setZ(this.getZ() * this.maxSpeed.getValue() / var15);
            }
         }

         Double double2 = this.getFollowerVerticalMotion();
         if (double2 == null && Follower.INSTANCE != null) {
            double2 = Follower.INSTANCE.getFlightFollowY();
         }

         if (double2 != null) {
            this.setY(double2);
         }

         this.applyObstacleSlowdown(var2);
         FlightHooks.beforeMove(this.noDrag.getValue() ^ true, this.upFactor.getValue(), this.sneakDownSpeed.getValue());
         event.cancel();
         mc.player.move(MoverType.SELF, mc.player.getDeltaMovement());
      }
   }

   private void resetFlightProtection() {
      this.proximity.reset();
      this.obstacleLevel = null;
      this.obstaclePlayer = null;
      this.lastObstacleTick = Integer.MIN_VALUE;
      this.obstacleNearby = false;
   }

   private void updateFlightProtection() {
      if (!nullCheck()
         && !FlightHooks.suppressAcceleration()
         && this.mode.is(ElytraFlight.Mode.NCP)
         && this.obstacleSlowdown.getValue()
         && this.isElytraEquipped()
         && mc.player.isFallFlying()
         && !this.isMending) {
         if (this.obstacleLevel != mc.level || this.obstaclePlayer != mc.player) {
            this.resetFlightProtection();
            this.obstacleLevel = mc.level;
            this.obstaclePlayer = mc.player;
         }

         this.proximity.updateFlight(true, System.nanoTime());
      } else {
         this.resetFlightProtection();
      }
   }

   private boolean hasTurtleForFlight() {
      MobEffectInstance effect = mc.player.getEffect(MobEffects.RESISTANCE);
      MobEffectInstance effect2 = mc.player.getEffect(MobEffects.SLOWNESS);
      return effect != null
         && effect2 != null
         && (effect.isInfiniteDuration() || effect.getDuration() > 0)
         && (effect2.isInfiniteDuration() || effect2.getDuration() > 0)
         && effect.getAmplifier() >= 2
         && effect2.getAmplifier() >= 3;
   }

   private void applyObstacleSlowdown(double var1) {
      if (FlightHooks.suppressAcceleration()) {
         this.resetFlightProtection();
      } else {
         if (this.obstacleSlowdown.getValue()) {
            if (this.hasTurtleForFlight()) {
               this.proximity.clearLimit();
               this.obstacleNearby = false;
               this.lastObstacleTick = Integer.MIN_VALUE;
            } else {
               long var3 = System.nanoTime();
               if (this.proximity.shouldScan(var3)) {
                  if (this.lastObstacleTick != mc.player.tickCount) {
                     this.lastObstacleTick = mc.player.tickCount;
                     this.obstacleNearby = FlightObstacleScanner.hasObstacle(mc.level, mc.player, this.obstacleRadius.getValue());
                  }

                  double var5 = mc.player.getDeltaMovement().horizontalDistance();
                  double slownessModifierValue = this.slownessModifier.getValue() && this.hasSlownessEffect() ? this.getBypassStartSpeed() : this.cruiseSpeed.getValue();
                  double obstacleSlowTimeValue = this.proximity
                     .limit(var5, var1, slownessModifierValue, this.obstacleNearby, var3, this.obstacleSlowTime.getValue(), this.cruiseSpeedRampTime.getValue());
                  if (var5 > 1e-08 && obstacleSlowTimeValue < var5) {
                     double var11 = obstacleSlowTimeValue / var5;
                     this.setX(this.getX() * var11);
                     this.setZ(this.getZ() * var11);
                  }
               }
            }
         }
      }
   }

   private void handleNCPMode() {
      if (this.isElytraEquipped()) {
         boolean var1 = mc.options.keyShift.isDown();
         if (!this.isFallFlying()
            && !mc.player.onGround()
            && mc.player.getDeltaMovement().y() < -0.1
            && mc.player.fallDistance > 0.20000000298023224
            && !this.isBaritoneWalking
            && !this.isGotoActive
            && !var1) {
            mc.getConnection().send(new ServerboundPlayerCommandPacket(mc.player, Action.START_FALL_FLYING));
            mc.player.startFallFlying();
         }

         if (this.slownessLagActive
            && this.slownessLagTimer.passedMs((long)(this.slownessLagDuration.getValue() * 1000.0))) {
            this.slownessLagActive = false;
            this.slownessLagCounter = 0;
            this.slownessLagWindowTimer.reset();
            this.slownessLagLastUnlockMs = System.currentTimeMillis();
            this.boostBindHeld = false;
         }

         if (this.slownessModifier.getValue() && !this.hasSlownessEffect()) {
            this.resetBypassState();
         }

         if (!this.isFallFlying()) {
            this.cruiseRampActive = false;
         } else if (mc.options.keyJump.isDown()) {
            this.cruiseRampActive = false;
         } else if (!FlightHooks.moving()) {
            this.cruiseRampActive = false;
            if (this.cruiseFirstStartConsumed) {
               this.cruiseResumePending = true;
            }
         } else if (this.isLagSpeedResetActive()) {
            this.cruiseRampActive = false;
         } else if (!this.cruiseRampActive) {
            double cruiseSpeedValue = this.cruiseSpeed.getValue();
            this.startCruiseRamp(cruiseSpeedValue, Math.max(cruiseSpeedValue, this.cruiseSpeedMax.getValue()));
         }

         if (this.isFallFlying()) {
            boolean slownessModifier2 = this.slownessModifier.getValue() && this.hasSlownessEffect();
            if (slownessModifier2 && this.slownessTimer.getValue()) {
               FlowerClient.TIMER.set(this.slownessTimerValue.getValueFloat());
            } else if (!slownessModifier2 && this.cruiseTimer.getValue() && !mc.options.keyJump.isDown()) {
               FlowerClient.TIMER.set(this.cruiseTimerValue.getValueFloat());
            } else {
               FlowerClient.TIMER.reset();
            }
         }

         if (this.isFallFlying() && this.ncpFireworkRequested() && !this.isGotoActive) {
            this.handleNCPFirework();
         }
      }
   }

   private void handleGrimMode() {
      if (mc.player.onGround()) {
         this.packetDelayCounter = 0;
      } else {
         this.hasElytra = InventoryUtil.findItemInventorySlot(Items.ELYTRA) != -1;
         if (this.hasElytra) {
            this.packetDelayCounter++;
            if (this.packetDelayCounter > (int)this.packetDelay.getValue()) {
               this.packetDelayCounter = 0;
               int var1 = InventoryUtil.findItem(Items.ELYTRA);
               if (var1 != -1) {
                  mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, 6, var1, ContainerInput.SWAP, mc.player);
                  this.sendStartFlyingPacket();
                  if (this.shouldUseFirework()) {
                     this.handleGrimFirework();
                  }

                  mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, 6, var1, ContainerInput.SWAP, mc.player);
               } else {
                  int var2 = InventoryUtil.findItemInventorySlot(Items.ELYTRA);
                  if (var2 == -1) {
                     return;
                  }

                  mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, var2, 0, ContainerInput.PICKUP, mc.player);
                  mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, 6, 0, ContainerInput.PICKUP, mc.player);
                  this.sendStartFlyingPacket();
                  if (this.shouldUseFirework()) {
                     this.handleGrimFirework();
                  }

                  mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, 6, 0, ContainerInput.PICKUP, mc.player);
                  mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, var2, 0, ContainerInput.PICKUP, mc.player);
               }

               if (this.controlRotation.getValue() && this.isFallFlying()) {
                  this.updateGrimRotation();
               } else {
                  this.overridePitch = false;
                  this.overrideYaw = false;
               }
            }
         }
      }
   }

   private void sendStartFlyingPacket() {
      mc.getConnection().send(new ServerboundPlayerCommandPacket(mc.player, Action.START_FALL_FLYING));
      if (this.setFlag.getValue()) {
         mc.player.startFallFlying();
      }
   }

   private void updateGrimRotation() {
      boolean var1 = mc.options.keyUp.isDown();
      boolean var2 = mc.options.keyDown.isDown();
      boolean var3 = mc.options.keyLeft.isDown();
      boolean var4 = mc.options.keyRight.isDown();
      boolean var5 = mc.options.keyJump.isDown();
      boolean var6 = mc.options.keyShift.isDown();
      boolean var7 = var1 || var2 || var3 || var4;
      boolean var8 = var5 || var6;
      if (var7) {
         this.overrideYaw = true;
         this.controlYaw = getSprintYaw(mc.player.getYRot());
      } else {
         this.overrideYaw = false;
      }

      this.overridePitch = true;
      if (var8) {
         if (var7) {
            if (var5 && !var6) {
               this.controlPitch = (float)this.upPitch.getValue();
            } else if (var6 && !var5) {
               this.controlPitch = (float)this.downPitch.getValue();
            } else {
               this.controlPitch = (float)this.defaultPitch.getValue();
            }
         } else if (var5 && !var6) {
            this.controlPitch = -90.0F;
         } else if (var6 && !var5) {
            this.controlPitch = 90.0F;
         } else {
            this.controlPitch = (float)this.defaultPitch.getValue();
         }
      } else {
         this.controlPitch = (float)this.defaultPitch.getValue();
      }
   }

   private static float getSprintYaw(float var0) {
      if (mc.options.keyUp.isDown() && !mc.options.keyDown.isDown()) {
         if (mc.options.keyLeft.isDown() && !mc.options.keyRight.isDown()) {
            var0 -= 45.0F;
         } else if (mc.options.keyRight.isDown() && !mc.options.keyLeft.isDown()) {
            var0 += 45.0F;
         }
      } else if (mc.options.keyDown.isDown() && !mc.options.keyUp.isDown()) {
         var0 += 180.0F;
         if (mc.options.keyLeft.isDown() && !mc.options.keyRight.isDown()) {
            var0 += 45.0F;
         } else if (mc.options.keyRight.isDown() && !mc.options.keyLeft.isDown()) {
            var0 -= 45.0F;
         }
      } else if (mc.options.keyLeft.isDown() && !mc.options.keyRight.isDown()) {
         var0 -= 90.0F;
      } else if (mc.options.keyRight.isDown() && !mc.options.keyLeft.isDown()) {
         var0 += 90.0F;
      }

      return Mth.wrapDegrees(var0);
   }

   @EventListener
   public void onGrimTravel(TravelEvent event) {
      if (!nullCheck() && mc.player != null && this.mode.is(ElytraFlight.Mode.Grim) && this.airStop.getValue() && this.isFallFlying() && !event.isPost()) {
         boolean var2 = mc.options.keyUp.isDown()
            || mc.options.keyDown.isDown()
            || mc.options.keyLeft.isDown()
            || mc.options.keyRight.isDown()
            || mc.options.keyJump.isDown()
            || mc.options.keyShift.isDown();
         if (!var2) {
            MovementUtil.setMotionX(0.0);
            MovementUtil.setMotionY(0.0);
            MovementUtil.setMotionZ(0.0);
            event.cancel();
            mc.player.move(MoverType.SELF, mc.player.getDeltaMovement());
         }
      }
   }

   private boolean shouldUseFirework() {
      return mc.options.keyUp.isDown()
         || mc.options.keyDown.isDown()
         || mc.options.keyLeft.isDown()
         || mc.options.keyRight.isDown()
         || mc.options.keyJump.isDown();
   }

   private void handleNCPFirework() {
      if (this.allowsAutomaticFirework()) {
         if (!mc.player.isUsingItem() && this.fireworkTimer.passed((long)this.ncpFireWorkDelay.getValue())) {
            for (Entity entity : FlowerClient.THREAD.getEntities()) {
               if (entity instanceof FireworkRocketEntity firework && ((IFireworkRocketEntity)firework).getShooter() == mc.player) {
                  return;
               }
            }

            this.useFirework();
            this.fireworkTimer.reset();
         }
      }
   }

   private void handleGrimFirework() {
      if (this.allowsAutomaticFirework()) {
         if (!mc.player.isUsingItem() && this.fireworkTimer.passed((long)this.fireWorkDelay.getValue())) {
            for (Entity entity : FlowerClient.THREAD.getEntities()) {
               if (entity instanceof FireworkRocketEntity firework && ((IFireworkRocketEntity)firework).getShooter() == mc.player) {
                  return;
               }
            }

            this.useFirework();
            this.fireworkTimer.reset();
         }
      }
   }

   private void useFirework() {
      if (this.allowsAutomaticFirework()) {
         if (mc.player.getMainHandItem().is(Items.FIREWORK_ROCKET)) {
            this.sendFireworkPacket();
         } else {
            int var1 = InventoryUtil.findItemInventorySlot(Items.FIREWORK_ROCKET);
            if (var1 != -1) {
               InventoryUtil.inventorySwap(var1, mc.player.getInventory().getSelectedSlot());
               this.sendFireworkPacket();
               InventoryUtil.inventorySwap(var1, mc.player.getInventory().getSelectedSlot());
               EntityUtil.syncInventory();
            } else {
               var1 = InventoryUtil.findItem(Items.FIREWORK_ROCKET);
               if (var1 != -1) {
                  int var2 = mc.player.getInventory().getSelectedSlot();
                  InventoryUtil.switchToSlot(var1);
                  this.sendFireworkPacket();
                  InventoryUtil.switchToSlot(var2);
               }
            }
         }
      }
   }

   private void sendFireworkPacket() {
      sendSequencedPacket(
         var0 -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, var0, FlowerClient.ROTATION.getLastYaw(), FlowerClient.ROTATION.getLastPitch())
      );
   }

   private void throwExp() {
      int var1 = mc.player.getInventory().getSelectedSlot();
      int var2;
      if ((var2 = InventoryUtil.findItemInventorySlotFromZero(Items.EXPERIENCE_BOTTLE)) != -1) {
         InventoryUtil.inventorySwap(var2, mc.player.getInventory().getSelectedSlot());
         sendSequencedPacket(
            var0 -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, var0, FlowerClient.ROTATION.getLastYaw(), 88.0F)
         );
         mc.player.swing(InteractionHand.MAIN_HAND);
         InventoryUtil.inventorySwap(var2, mc.player.getInventory().getSelectedSlot());
         EntityUtil.syncInventory();
      } else if ((var2 = InventoryUtil.findItem(Items.EXPERIENCE_BOTTLE)) != -1) {
         InventoryUtil.switchToSlot(var2);
         sendSequencedPacket(
            var0 -> new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, var0, FlowerClient.ROTATION.getLastYaw(), 88.0F)
         );
         mc.player.swing(InteractionHand.MAIN_HAND);
         InventoryUtil.switchToSlot(var1);
      }
   }

   private Vec3 getRotationVecFromAngles(float var1, float var2) {
      float var3 = var1 * 0.017453292F;
      float var4 = -var2 * 0.017453292F;
      float var5 = Mth.cos(var4);
      float var6 = Mth.sin(var4);
      float var7 = Mth.cos(var3);
      float var8 = Mth.sin(var3);
      return new Vec3(var6 * var7, -var8, var5 * var7);
   }

   private Vec3 getRotationVec(float var1) {
      float var2 = 0.0F;
      float var3 = mc.player.getViewYRot(var1);
      float var4 = var2 * 0.017453292F;
      float var5 = -var3 * 0.017453292F;
      float var6 = Mth.cos(var5);
      float var7 = Mth.sin(var5);
      float var8 = Mth.cos(var4);
      float var9 = Mth.sin(var4);
      return new Vec3(var7 * var8, -var9, var6 * var8);
   }

   private double getX() {
      return MovementUtil.getMotionX();
   }

   private void setX(double var1) {
      MovementUtil.setMotionX(var1);
   }

   private double getY() {
      return MovementUtil.getMotionY();
   }

   private void setY(double var1) {
      MovementUtil.setMotionY(var1);
   }

   private double getZ() {
      return MovementUtil.getMotionZ();
   }

   private void setZ(double var1) {
      MovementUtil.setMotionZ(var1);
   }

   public boolean isFallFlying() {
      return this.mode.is(ElytraFlight.Mode.Grim)
         ? mc.player != null && (mc.player.isFallFlying() || this.hasElytra && !mc.player.onGround())
         : mc.player != null && mc.player.isFallFlying();
   }

   public boolean isNoAnimationActive() {
      return this.isOn() && this.mode.is(ElytraFlight.Mode.Grim) && this.noAnimation.getValue();
   }

   public boolean isPacketMode() {
      return this.isOn() && this.mode.is(ElytraFlight.Mode.Grim);
   }

   public boolean flower$autoPathEnabled() {
      return this.flower$autoPath.getValue();
   }

   public void flower$setAutoPath(boolean var1) {
      this.flower$autoPath.setValueWithoutTask(var1);
   }

   public void flower$resetNavigationRamp() {
      this.cruiseRampActive = false;
      this.cruiseFirstStartConsumed = false;
      this.cruiseResumePending = false;
      this.resetBypassState();
   }

   private void updateFireworkRotation() {
      boolean var1 = MovementUtil.isMoving();
      boolean var2 = mc.options.keyJump.isDown();
      boolean var3 = mc.options.keyShift.isDown();
      Double double2 = this.getFollowerVerticalMotion();
      if (double2 != null) {
         var2 = double2 > 0.0;
         var3 = double2 < 0.0;
      }

      if (var1) {
         this.fireworkPitch = var2 ? -45.0F : (var3 ? 45.0F : -1.9F);
      } else if (var2) {
         this.fireworkPitch = -89.0F;
      } else if (var3) {
         this.fireworkPitch = 89.0F;
      }

      if (mc.options.keyUp.isDown() || mc.options.keyDown.isDown() || mc.options.keyLeft.isDown() || mc.options.keyRight.isDown()) {
         this.fireworkYaw = Sprint.getSprintYaw(mc.player.getYRot());
      }
   }

   private boolean isUpwardFlightCommand() {
      if (mc.options.keyShift.isDown()) {
         return false;
      }

      if (mc.options.keyJump.isDown()) {
         return true;
      }

      Double double2 = this.getFollowerVerticalMotion();
      return double2 != null && double2 > 0.0;
   }

   private boolean shouldApplyFireworkRotation() {
      return !FlightHooks.suppressAcceleration()
         && this.fireworkRotation.getValue()
         && this.isFallFlying()
         && (!this.fireworkRotationOnlyUp.getValue() || Follower.INSTANCE == null || !Follower.INSTANCE.isOn() || this.isUpwardFlightCommand());
   }

   private boolean allowsAutomaticFirework() {
      return !FlightHooks.suppressAcceleration() && (!this.fireworkOnlyUp.getValue() || this.isUpwardFlightCommand());
   }

   private boolean ncpFireworkRequested() {
      return this.allowsAutomaticFirework() && (FlightHooks.moving() || mc.options.keyJump.isDown() || this.getFollowerVerticalMotion() != null);
   }

   @EventListener(priority = 1000)
   public void onFireworkRotation(FireworkShooterRotationEvent fireworkShooterRotationEvent) {
      if (!nullCheck()
         && fireworkShooterRotationEvent.shooter == mc.player
         && this.shouldApplyFireworkRotation()
         && this.isFallFlying()
         && !this.isMending
         && (!this.isGotoActive || this.isBaritoneWalking)) {
         this.updateFireworkRotation();
         fireworkShooterRotationEvent.yaw = this.fireworkYaw;
         fireworkShooterRotationEvent.pitch = this.fireworkPitch;
         fireworkShooterRotationEvent.cancel();
      }
   }

   private double[] getNcpDirectionSpeed(double var1) {
      if (!this.shouldApplyFireworkRotation()) {
         return FlightHooks.direction(var1);
      } else {
         return MovementUtil.isMoving()
            ? MovementUtil.directionSpeed(var1, this.fireworkYaw)
            : new double[]{0.0, 0.0};
      }
   }

   private Double getFollowerVerticalMotion() {
      return !FlightHooks.suppressAcceleration()
            && this.followTarget.getValue()
            && this.mode.is(ElytraFlight.Mode.NCP)
            && !this.isMending
            && !this.isGotoActive
            && Follower.INSTANCE != null
         ? Follower.INSTANCE.getFlightFollowY(this.followVerticalSpeed.getValue())
         : null;
   }

   @Override
   public double flower$effectiveNcpSpeed() {
      return this.getEffectiveNcpSpeed();
   }

   @Override
   public String flowerConfigClassId() {
      return "ElytraFlight";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.mode == setting) {
         return "mode";
      } else if (this.fireWorkDelay == setting) {
         return "fireWorkDelay";
      } else if (this.packetDelay == setting) {
         return "packetDelay";
      } else if (this.noAnimation == setting) {
         return "noAnimation";
      } else if (this.setFlag == setting) {
         return "setFlag";
      } else if (this.defaultPitch == setting) {
         return "defaultPitch";
      } else if (this.upPitch == setting) {
         return "upPitch";
      } else if (this.downPitch == setting) {
         return "downPitch";
      } else if (this.controlRotation == setting) {
         return "controlRotation";
      } else if (this.airStop == setting) {
         return "airStop";
      } else if (this.ncpFireWorkDelay == setting) {
         return "ncpFireWorkDelay";
      } else if (this.ncpFirework == setting) {
         return "ncpFirework";
      } else if (this.upFactor == setting) {
         return "upFactor";
      } else if (this.downFactor == setting) {
         return "downFactor";
      } else if (this.speed == setting) {
         return "speed";
      } else if (this.cruiseSpeed == setting) {
         return "cruiseSpeed";
      } else if (this.cruiseSpeedRamp == setting) {
         return "cruiseSpeedRamp";
      } else if (this.cruiseSpeedMax == setting) {
         return "cruiseSpeedMax";
      } else if (this.cruiseSpeedRampTime == setting) {
         return "cruiseSpeedRampTime";
      } else if (this.resumeStartSpeed == setting) {
         return "resumeStartSpeed";
      } else if (this.resumeSpeed == setting) {
         return "resumeSpeed";
      } else if (this.cruiseOscillate == setting) {
         return "cruiseOscillate";
      } else if (this.cruiseDropSpeed == setting) {
         return "cruiseDropSpeed";
      } else if (this.cruiseTimer == setting) {
         return "cruiseTimer";
      } else if (this.cruiseTimerValue == setting) {
         return "cruiseTimerValue";
      } else if (this.slownessModifier == setting) {
         return "slownessModifier";
      } else if (this.slownessSpeed == setting) {
         return "slownessSpeed";
      } else if (this.slownessRampStartSpeed == setting) {
         return "slownessRampStartSpeed";
      } else if (this.bypassRate == setting) {
         return "bypassRate";
      } else if (this.rateTime == setting) {
         return "rateTime";
      } else if (this.boostBind == setting) {
         return "boostBind";
      } else if (this.slownessTimer == setting) {
         return "slownessTimer";
      } else if (this.slownessTimerValue == setting) {
         return "slownessTimerValue";
      } else if (this.slownessDebug == setting) {
         return "slownessDebug";
      } else if (this.slownessLagReset == setting) {
         return "slownessLagReset";
      } else if (this.slownessLagThreshold == setting) {
         return "slownessLagThreshold";
      } else if (this.slownessLagWindow == setting) {
         return "slownessLagWindow";
      } else if (this.slownessLagDuration == setting) {
         return "slownessLagDuration";
      } else if (this.lagReset == setting) {
         return "lagReset";
      } else if (this.lagThreshold == setting) {
         return "lagThreshold";
      } else if (this.lagWindow == setting) {
         return "lagWindow";
      } else if (this.resetDuration == setting) {
         return "resetDuration";
      } else if (this.speedLimit == setting) {
         return "speedLimit";
      } else if (this.maxSpeed == setting) {
         return "maxSpeed";
      } else if (this.noDrag == setting) {
         return "noDrag";
      } else if (this.sneakDownSpeed == setting) {
         return "sneakDownSpeed";
      } else if (this.autoMend == setting) {
         return "autoMend";
      } else if (this.mendThreshold == setting) {
         return "mendThreshold";
      } else if (this.mendDelay == setting) {
         return "mendDelay";
      } else if (this.flower$autoPath == setting) {
         return "flower$autoPath";
      } else if (this.fireworkRotation == setting) {
         return "fireworkRotation";
      } else if (this.fireworkRotationOnlyUp == setting) {
         return "fireworkRotationOnlyUp";
      } else if (this.fireworkOnlyUp == setting) {
         return "fireworkOnlyUp";
      } else if (this.obstacleSlowdown == setting) {
         return "obstacleSlowdown";
      } else if (this.obstacleRadius == setting) {
         return "obstacleRadius";
      } else if (this.obstacleSlowTime == setting) {
         return "obstacleSlowTime";
      } else if (this.followTarget == setting) {
         return "followTarget";
      } else {
         return this.followVerticalSpeed == setting ? "followVerticalSpeed" : super.flowerConfigSettingFieldId(setting);
      }
   }

   private enum CruisePhase {
      UP,
      DOWN;
   }

   public enum Mode {
      Grim,
      NCP;
   }
}
