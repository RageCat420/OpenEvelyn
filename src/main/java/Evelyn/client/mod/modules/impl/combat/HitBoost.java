package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.MoveEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.utils.math.LagPauseCounter;
import Evelyn.client.api.utils.math.TimedMovementBoost;
import Evelyn.client.api.utils.player.ClientMessage;
import Evelyn.client.api.utils.player.MovementUtil;
import Evelyn.client.api.utils.player.PacketMotion;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.phys.Vec3;

public final class HitBoost extends Module {
   public static HitBoost INSTANCE;
   private static final double ZERO_KB_MAX_DISTANCE = 6.0;
   private static final long ZERO_KB_CONFIRM_WINDOW_MS = 500L;
   private final BooleanSetting velocityBoost = this.add(new BooleanSetting("VelocityBoost", true));
   private final BooleanSetting explosionsBoost = this.add(new BooleanSetting("ExplosionsBoost", true));
   private final SliderSetting multiplier = this.add(
      new SliderSetting(
         "Multiplier",
         2.0,
         0.0,
         5.0,
         0.05
      )
   );
   private final SliderSetting rampUp = this.add(
      new SliderSetting(
            "RampUp",
            500.0,
            50.0,
            2000.0,
            50.0
         )
         .setSuffix("ms")
   );
   private final SliderSetting duration = this.add(
      new SliderSetting(
            "Duration",
            1500.0,
            100.0,
            5000.0,
            50.0
         )
         .setSuffix("ms")
   );
   private final BooleanSetting fade = this.add(new BooleanSetting("Fade", false));
   private final SliderSetting maxSpeed = this.add(
      new SliderSetting(
         "MaxSpeed",
         0.8,
         0.1,
         3.0,
         0.05
      )
   );
   private final SliderSetting boostInterval = this.add(
      new SliderSetting(
            "BoostInterval",
            60.0,
            0.0,
            5000.0,
            10.0
         )
         .setSuffix("ms")
   );
   private final BooleanSetting noLag = this.add(new BooleanSetting("NoLag", false).setParent());
   private final SliderSetting lagCount = this.add(
      new SliderSetting(
         "LagCount",
         2.0,
         1.0,
         10.0,
         1.0,
         () -> this.noLag.getValue() && this.noLag.isOpen()
      )
   );
   private final SliderSetting lagDisable = this.add(
      new SliderSetting(
            "LagDisable",
            5.0,
            0.5,
            30.0,
            0.5,
            () -> this.noLag.getValue() && this.noLag.isOpen()
         )
         .setSuffix("s")
   );
   private final BooleanSetting debug = this.add(new BooleanSetting("Debug", false));
   private final LagPauseCounter lagPauseCounter = new LagPauseCounter();
   private volatile long boostStartTime = -1L;
   private volatile long boostEndTime = -1L;
   private volatile long lastKnockbackTime = -1L;
   private volatile double lastKnockbackHorizontal;
   private volatile double accumulatedImpulse;
   private volatile double baseSpeed;
   private volatile boolean boostApplied;
   private boolean debugReadyLogged;
   private long explosionPacketTime = -1L;
   private double pendingExplosionDistance;
   private long explosionDamageTime = -1L;

   public HitBoost() {
      super("HitBoost", "Gradually accelerates movement from server knockback packets.", Module.Category.Combat);
      this.setChinese("受击加速");
      INSTANCE = this;
      this.noLag.injectTask(this::resetLagTracking);
   }

   @Override
   public String getInfo() {
      if (this.isLagPaused()) {
         return "LagPause";
      } else {
         return this.isBoosting(System.currentTimeMillis()) ? "Boost" : Math.round(this.multiplier.getValue() * 100.0) + "% KB";
      }
   }

   @Override
   public void onEnable() {
      this.resetBoostState();
   }

   @Override
   public void onDisable() {
      this.resetBoostState();
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!event.isPost() && !nullCheck()) {
         if (this.debug.getValue()) {
            if (!this.debugReadyLogged) {
               this.debugReadyLogged = true;
               this.debugLog("Ready: velocity=" + this.velocityBoost.getValue() + ", explosion=" + this.explosionsBoost.getValue() + ", NoLag=" + this.noLag.getValue());
            }
         } else {
            this.debugReadyLogged = false;
         }

         long now = System.currentTimeMillis();
         this.lagPauseCounter.useWorld(mc.level);
         if (this.boostEndTime >= 0L && now >= this.boostEndTime) {
            if (!this.boostApplied) {
               this.debugLog("Boost expired without increasing movement speed");
            }

            this.clearActiveBoost();
         }
      }
   }

   @EventListener(priority = 1000)
   public void onPacket(PacketEvent.Receive event) {
      if (event.getPacket() instanceof ClientboundPlayerPositionPacket correction) {
         this.runOnClientThread(() -> this.handlePositionCorrection(correction));
      } else if (event.getPacket() instanceof ClientboundDamageEventPacket damage) {
         int entityId = damage.entityId();
         boolean explosionDamage = damage.sourceType().is(DamageTypeTags.IS_EXPLOSION);
         this.runOnClientThread(() -> {
            if (mc.player != null && entityId == mc.player.getId() && explosionDamage) {
               this.explosionDamageTime = System.currentTimeMillis();
               this.debugLog("Self explosion damage received");
               this.tryConfirmZeroKbExplosion(this.explosionDamageTime);
            }
         });
      } else {
         if (event.getPacket() instanceof ClientboundSetEntityMotionPacket velocity) {
            int entityId = velocity.id();
            double horizontal = Math.hypot(velocity.movement().x, velocity.movement().z);
            this.runOnClientThread(() -> {
               if (mc.player != null && entityId == mc.player.getId()) {
                  this.debugLog(String.format(Locale.ROOT, "Velocity packet: horizontal=%.3f, enabled=%s", horizontal, this.velocityBoost.getValue()));
                  if (this.velocityBoost.getValue()) {
                     this.handleKnockback(entityId, horizontal, "Velocity");
                  }
               }
            });
         } else if (event.getPacket() instanceof ClientboundExplodePacket explosion) {
            double horizontal = Math.hypot(PacketMotion.explosion(explosion).x, PacketMotion.explosion(explosion).z);
            double x = explosion.center().x;
            double y = explosion.center().y;
            double z = explosion.center().z;
            this.runOnClientThread(
               () -> {
                  if (mc.player != null) {
                     double distance = mc.player.position().distanceTo(new Vec3(x, y, z));
                     if (!(distance > 16.0)) {
                        this.debugLog(
                           String.format(Locale.ROOT, "Explosion packet: distance=%.1f, horizontal=%.3f, enabled=%s", distance, horizontal, this.explosionsBoost.getValue())
                        );
                        if (this.explosionsBoost.getValue()) {
                           if (horizontal > 1e-06) {
                              this.explosionPacketTime = -1L;
                              this.handleKnockback(-1, horizontal, "Explosion");
                           } else if (distance < 6.0) {
                              this.pendingExplosionDistance = distance;
                              this.explosionPacketTime = System.currentTimeMillis();
                              this.tryConfirmZeroKbExplosion(this.explosionPacketTime);
                           }
                        }
                     }
                  }
               }
            );
         }
      }
   }

   private void tryConfirmZeroKbExplosion(long now) {
      if (this.explosionPacketTime >= 0L && this.explosionDamageTime >= 0L && Math.abs(this.explosionPacketTime - this.explosionDamageTime) <= 500L) {
         double distance = this.pendingExplosionDistance;
         this.explosionPacketTime = -1L;
         this.explosionDamageTime = -1L;
         double syntheticImpulse = 0.45
            * (1.0 - distance / 6.0);
         this.debugLog(String.format(Locale.ROOT, "Zero-KB explosion confirmed at %.1fm; synthetic impulse %.3f", distance, syntheticImpulse));
         this.handleKnockback(-1, syntheticImpulse, "Explosion fallback");
      }
   }

   private void runOnClientThread(Runnable task) {
      if (mc.isSameThread()) {
         task.run();
      } else {
         mc.execute(task);
      }
   }

   private void handleKnockback(int entityId, double horizontal, String source) {
      if (this.isOn() && !nullCheck() && (entityId < 0 || entityId == mc.player.getId())) {
         if (this.isLagPaused()) {
            this.debugLog(source + " ignored: NoLag pause");
         } else if (Double.isFinite(horizontal) && !(horizontal <= 1e-06)) {
            long now = System.currentTimeMillis();
            int interval = this.boostInterval.getValueInt();
            boolean sameHitWindow = this.lastKnockbackTime >= 0L && now - this.lastKnockbackTime < interval;
            double newImpulse = sameHitWindow ? Math.max(0.0, horizontal - this.lastKnockbackHorizontal) : horizontal;
            this.lastKnockbackHorizontal = sameHitWindow ? Math.max(this.lastKnockbackHorizontal, horizontal) : horizontal;
            this.lastKnockbackTime = now;
            if (newImpulse <= 1e-06) {
               this.debugLog(source + " ignored: duplicate within BoostInterval");
            } else {
               if (!this.isBoosting(now)) {
                  this.boostStartTime = now;
                  this.accumulatedImpulse = 0.0;
                  this.baseSpeed = MovementUtil.getSpeed(false);
                  this.boostApplied = false;
               }

               this.accumulatedImpulse = this.accumulatedImpulse + newImpulse * this.multiplier.getValue();
               this.boostEndTime = Math.max(this.boostEndTime, now + this.duration.getValueInt());
               this.debugLog(String.format(Locale.ROOT, "%s knockback %.3f, added %.3f, total %.3f", source, horizontal, newImpulse * this.multiplier.getValue(), this.accumulatedImpulse));
            }
         } else {
            this.debugLog(source + " ignored: no horizontal knockback in packet");
         }
      }
   }

   @EventListener(priority = -1000)
   public void onMove(MoveEvent event) {
      if (!nullCheck() && !this.isLagPaused() && MovementUtil.isMoving()) {
         long now = System.currentTimeMillis();
         if (this.isBoosting(now)) {
            double ramp = TimedMovementBoost.factor(now, this.boostStartTime, this.boostEndTime, this.rampUp.getValueInt(), 2.0, this.fade.getValue())
               - 1.0;
            double x = event.getX();
            double z = event.getZ();
            double speed = Math.hypot(x, z);
            double desiredSpeed = Math.min(this.baseSpeed + this.accumulatedImpulse * ramp, this.maxSpeed.getValue());
            if (speed <= 1e-06) {
               double boostedSpeed = Math.max(this.baseSpeed, desiredSpeed);
               double[] direction = MovementUtil.directionSpeed(boostedSpeed);
               event.setX(direction[0]);
               event.setZ(direction[1]);
               this.markBoostApplied(0.0, boostedSpeed);
            } else {
               double targetSpeed = Math.max(speed, desiredSpeed);
               double scale = targetSpeed / speed;
               event.setX(x * scale);
               event.setZ(z * scale);
               this.markBoostApplied(speed, targetSpeed);
            }
         }
      }
   }

   private boolean isBoosting(long now) {
      return this.boostStartTime >= 0L && now < this.boostEndTime;
   }

   private boolean isLagPaused() {
      if (!this.noLag.getValue()) {
         return false;
      }

      if (mc != null) {
         this.lagPauseCounter.useWorld(mc.level);
      }

      return this.lagPauseCounter.isPaused(monotonicMillis());
   }

   private void handlePositionCorrection(ClientboundPlayerPositionPacket packet) {
      if (this.noLag.getValue() && !nullCheck() && this.isBoosting(System.currentTimeMillis())) {
         Vec3 correctionDelta = PacketMotion.correctionOffset(mc.player.position(), packet);
         double dx = correctionDelta.x;
         double dy = correctionDelta.y;
         double dz = correctionDelta.z;
         if (!(dx * dx + dy * dy + dz * dz <= 0.25)) {
            this.lagPauseCounter.useWorld(mc.level);
            boolean paused = this.lagPauseCounter.record(this.lagCount.getValueInt(), Math.round(this.lagDisable.getValue() * 1000.0), monotonicMillis());
            if (paused) {
               this.clearActiveBoost();
               this.debugLog("LagPause " + this.lagDisable.getValue() + "s");
            }
         }
      }
   }

   private static long monotonicMillis() {
      return System.nanoTime() / 1000000L;
   }

   private void markBoostApplied(double before, double after) {
      if (!this.boostApplied && after - before > 0.005) {
         this.boostApplied = true;
         this.debugLog(String.format(Locale.ROOT, "Applied %.3f -> %.3f", before, after));
      }
   }

   private void debugLog(String message) {
      if (this.debug.getValue() && mc != null) {
         mc.execute(() -> {
            if (mc.player != null) {
               ClientMessage.display(Component.literal("§b[HitBoost] §f" + message), false);
            }
         });
         System.out.println("[HitBoost] " + message);
      }
   }

   private void resetBoostState() {
      this.debugReadyLogged = false;
      this.explosionPacketTime = -1L;
      this.explosionDamageTime = -1L;
      this.resetLagTracking();
   }

   private void resetLagTracking() {
      this.lagPauseCounter.reset();
      this.clearActiveBoost();
      this.lastKnockbackTime = -1L;
      this.lastKnockbackHorizontal = 0.0;
   }

   private void clearActiveBoost() {
      this.boostStartTime = -1L;
      this.boostEndTime = -1L;
      this.accumulatedImpulse = 0.0;
      this.baseSpeed = 0.0;
      this.boostApplied = false;
   }

   @Override
   public String flowerConfigClassId() {
      return "HitBoost";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.velocityBoost == setting) {
         return "velocityBoost";
      } else if (this.explosionsBoost == setting) {
         return "explosionsBoost";
      } else if (this.multiplier == setting) {
         return "multiplier";
      } else if (this.rampUp == setting) {
         return "rampUp";
      } else if (this.duration == setting) {
         return "duration";
      } else if (this.fade == setting) {
         return "fade";
      } else if (this.maxSpeed == setting) {
         return "maxSpeed";
      } else if (this.boostInterval == setting) {
         return "boostInterval";
      } else if (this.noLag == setting) {
         return "noLag";
      } else if (this.lagCount == setting) {
         return "lagCount";
      } else if (this.lagDisable == setting) {
         return "lagDisable";
      } else {
         return this.debug == setting ? "debug" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
