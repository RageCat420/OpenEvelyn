package Evelyn.client.mod.modules.impl.movement;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.MoveEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.client.navigation.FlightHooks;
import java.util.Locale;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec2;

public final class AccelerationModule extends Module {
   private static final double EXPLOSION_RANGE_SQR = 144.0;
   private static final double EPSILON = 1.0E-6;
   private static final double SPEED_EPSILON = 1.0E-6;
   private static final long EXPLOSION_CONFIRM_WINDOW_NANOS = 350000000L;
   private static AccelerationModule INSTANCE;
   public final BooleanSetting stop = this.add(new BooleanSetting("Stop", true));
   public final BooleanSetting move = this.add(new BooleanSetting("Move", false));
   public final BooleanSetting air = this.add(new BooleanSetting("Air", true));
   public final BooleanSetting damageBoost = this.add(new BooleanSetting("DamageBoost", false).setParent());
   public final SliderSetting boostSpeed = this.add(
      new SliderSetting(
         "BoostSpeed",
         0.6,
         0.0,
         2.0,
         0.01,
         () -> this.damageBoost.getValue() && this.damageBoost.isOpen()
      )
   );
   public final SliderSetting boostFactor = this.add(
      new SliderSetting(
         "BoostFactor",
         0.1,
         0.01,
         1.0,
         0.01,
         () -> this.damageBoost.getValue() && this.damageBoost.isOpen()
      )
   );
   public final BooleanSetting lagCoolDown = this.add(
      new BooleanSetting("LagCoolDown", false, () -> this.damageBoost.getValue() && this.damageBoost.isOpen()).setParent()
   );
   public final SliderSetting coolDownTime = this.add(
      new SliderSetting(
            "CoolDownTime",
            500.0,
            0.0,
            3000.0,
            50.0,
            () -> this.damageBoost.getValue() && this.damageBoost.isOpen() && this.lagCoolDown.getValue() && this.lagCoolDown.isOpen()
         )
         .setSuffix("ms")
   );
   public final BooleanSetting debug = this.add(new BooleanSetting("Debug", false));
   private AccelerationModule.BoostPhase boostPhase = AccelerationModule.BoostPhase.IDLE;
   private double currentBoostSpeed;
   private ClientboundExplodePacket clientboundExplodePacket2;
   private ClientboundDamageEventPacket clientboundDamageEventPacket2;
   private ClientboundExplodePacket clientboundExplodePacket3;
   private long explosionPacketTime;
   private long damagePacketTime;
   private long lastTriggerTime;
   private long lastDebugLogTime;
   private long lastSpeedLogTime;
   private int lastHurtTime;
   private long lastPositionCorrectionTime;
   private volatile long stateGeneration;
   private ClientLevel clientLevel;
   private LocalPlayer player3;

   private void refreshStateOnPlayerChange() {
      if (this.clientLevel != mc.level || this.player3 != mc.player) {
         this.stateGeneration++;
         this.resetBoost();
         this.clearPendingPackets();
         this.lastPositionCorrectionTime = this.lastTriggerTime = 0L;
         this.lastHurtTime = mc.player == null ? 0 : mc.player.hurtTime;
         this.clientLevel = mc.level;
         this.player3 = mc.player;
      }
   }

   private boolean isAccelerationSuppressed() {
      return FlightHooks.suppressAcceleration() || mc.player != null && mc.player.isFallFlying();
   }

   public AccelerationModule() {
      super("Acceleration", "Strafe movement with ramping explosion damage boost", Module.Category.Movement);
      this.setChinese("灵活加速+");
      INSTANCE = this;
   }

   public static AccelerationModule getInstance() {
      return INSTANCE;
   }

   @Override
   public void onEnable() {
      this.stateGeneration++;
      this.resetBoost();
      this.clearPendingPackets();
      this.lastPositionCorrectionTime = this.lastTriggerTime = this.lastDebugLogTime = this.lastSpeedLogTime = 0L;
      this.lastHurtTime = mc.player == null ? 0 : mc.player.hurtTime;
   }

   @Override
   public void onDisable() {
      this.stateGeneration++;
      this.resetBoost();
      this.clearPendingPackets();
      this.clientLevel = null;
      this.player3 = null;
   }

   @EventListener
   public void onPreTick(ClientTickEvent event) {
      this.refreshStateOnPlayerChange();
      if (!event.isPost()) {
         if (!nullCheck() && !this.isAccelerationSuppressed() && this.damageBoost.getValue() && !this.isLagCooldownActive()) {
            if (this.clientboundExplodePacket3 != null) {
               if (System.nanoTime() - this.explosionPacketTime > 350000000L) {
                  this.clientboundExplodePacket3 = null;
               } else if (mc.player.hurtTime > this.lastHurtTime && this.tryTriggerBoost("爆炸 + 本人受伤状态")) {
                  this.clientboundExplodePacket3 = null;
               }
            }

            this.lastHurtTime = mc.player.hurtTime;
            if (this.boostPhase != AccelerationModule.BoostPhase.IDLE) {
               double baseSpeed = this.computeBaseSpeed(mc.player);
               switch (this.boostPhase) {
                  case IDLE:
                  default:
                     break;
                  case RAMPING:
                     this.currentBoostSpeed = this.currentBoostSpeed + this.boostFactor.getValue();
                     if (this.currentBoostSpeed >= this.boostSpeed.getValue()) {
                        this.currentBoostSpeed = this.boostSpeed.getValue();
                        this.boostPhase = AccelerationModule.BoostPhase.DECAYING;
                     }
                     break;
                  case DECAYING:
                     this.currentBoostSpeed = this.currentBoostSpeed - this.boostFactor.getValue();
                     if (this.currentBoostSpeed <= baseSpeed + 1e-06) {
                        this.resetBoost();
                     }
               }
            }
         } else {
            this.resetBoost();
            this.clearPendingPackets();
            this.lastHurtTime = mc.player == null ? 0 : mc.player.hurtTime;
         }
      }
   }

   @EventListener(priority = 100)
   public void onPacketReceive(PacketEvent.MainReceive mainReceive) {
      this.refreshStateOnPlayerChange();
      if (this.isAccelerationSuppressed()) {
         this.resetBoost();
         this.clearPendingPackets();
      } else {
         if (!nullCheck()) {
            if (mainReceive.getPacket() instanceof ClientboundPlayerPositionPacket) {
               this.lastPositionCorrectionTime = System.nanoTime();
               if (this.damageBoost.getValue() && this.lagCoolDown.getValue()) {
                  this.resetBoost();
                  this.clearPendingPackets();
                  this.logDebug("位置修正：受击加速进入冷却");
               }
            } else if (mainReceive.getPacket() instanceof ClientboundExplodePacket clientboundExplodePacket) {
               this.processExplosionPacket(clientboundExplodePacket);
            } else if (mainReceive.getPacket() instanceof ClientboundDamageEventPacket clientboundDamageEventPacket) {
               this.handleDamagePacket(clientboundDamageEventPacket);
            }
         }
      }
   }

   public double getCurrentSpeed() {
      return !this.isAccelerationSuppressed() && this.isEnabled() && this.isBoosting() && this.damageBoost.getValue() && !this.isLagCooldownActive() ? this.currentBoostSpeed : this.computeBaseSpeed(mc.player);
   }

   public static void on1206TranslatedExplosion(ClientboundExplodePacket clientboundExplodePacket) {
      AccelerationModule accelerationModule = INSTANCE;
      if (accelerationModule != null && accelerationModule.isEnabled()) {
         accelerationModule.handleExplosionPacket(clientboundExplodePacket);
      }
   }

   @EventListener(priority = -1000)
   public void onMove(MoveEvent event) {
      this.refreshStateOnPlayerChange();
      if (!this.isAccelerationSuppressed()) {
         if (!nullCheck() && !event.isCancelled()) {
            LocalPlayer player2 = mc.player;
            if (!player2.isShiftKeyDown() && !player2.getAbilities().flying && (this.air.getValue() || player2.onGround())) {
               Vec2 vec2 = player2.input.getMoveVector();
               boolean hasInput = Math.abs(vec2.x) > 1e-05F || Math.abs(vec2.y) > 1e-05F;
               boolean damageBoost2 = this.damageBoost.getValue() && this.isBoosting() && !this.isLagCooldownActive();
               boolean horizontalModified = event.isHorizontalModified();
               if (damageBoost2 && !hasInput) {
                  this.logDebug("已触发，等待移动输入");
               }

               if (damageBoost2 && hasInput && this.isMovementRestricted(player2)) {
                  this.logDebug("已触发，当前处于飞行、攀爬、液体或长距离下落，跳过本次加速");
               }

               if (!horizontalModified || damageBoost2 && hasInput && !this.isMovementRestricted(player2)) {
                  if ((this.move.getValue() || damageBoost2) && hasInput && !this.isMovementRestricted(player2)) {
                     double x2 = Math.hypot(event.getX(), event.getZ());
                     double baseSpeed = this.computeBaseSpeed(player2);
                     double extraSpeed = damageBoost2 ? Math.max(0.0, this.currentBoostSpeed - baseSpeed) : 0.0;
                     if (horizontalModified && (x2 <= 1e-06 || extraSpeed <= 1e-06)) {
                        if (x2 <= 1e-06) {
                           this.logDebug("已触发，其他移动模块将水平速度设为零");
                        }

                        return;
                     }

                     double targetSpeed = horizontalModified ? x2 + extraSpeed : Math.max(x2, baseSpeed + extraSpeed);
                     if (targetSpeed <= x2 + 1e-06) {
                        return;
                     }

                     double dirX;
                     double dirZ;
                     if (x2 > 1e-06) {
                        dirX = event.getX() / x2;
                        dirZ = event.getZ() / x2;
                     } else {
                        double yawRad = Math.toRadians(player2.getYRot());
                        double distance = Math.hypot(vec2.x, vec2.y);
                        dirX = (vec2.y * -Math.sin(yawRad) + vec2.x * Math.cos(yawRad)) / distance;
                        dirZ = (vec2.y * Math.cos(yawRad) + vec2.x * Math.sin(yawRad)) / distance;
                     }

                     player2.setDeltaMovement(dirX * targetSpeed, player2.getDeltaMovement().y, dirZ * targetSpeed);
                     event.setX(dirX * targetSpeed);
                     event.setZ(dirZ * targetSpeed);
                     if (this.debug.getValue()) {
                        long now = System.nanoTime();
                        if (now - this.lastSpeedLogTime >= 500000000L) {
                           this.lastSpeedLogTime = now;
                           this.sendMessage(String.format(Locale.ROOT, "§7[Acceleration] 生效：原速度=%.3f，增量=%.3f，结果=%.3f", x2, extraSpeed, targetSpeed));
                        }
                     }
                  }

                  if (!horizontalModified && !this.hasMovementInput(player2) && this.stop.getValue()) {
                     player2.setDeltaMovement(0.0, player2.getDeltaMovement().y, 0.0);
                     event.setX(0.0);
                     event.setZ(0.0);
                  }
               }
            }
         }
      }
   }

   private boolean isLagCooldownActive() {
      if (this.damageBoost.getValue() && this.lagCoolDown.getValue()) {
         long now = System.nanoTime();
         return this.lastPositionCorrectionTime != 0L && now - this.lastPositionCorrectionTime < this.coolDownTime.getValue() * 1000000.0;
      } else {
         return false;
      }
   }

   private void handleExplosionPacket(ClientboundExplodePacket clientboundExplodePacket) {
      if (this.isEnabled() && this.damageBoost.getValue()) {
         long expectedGeneration = this.stateGeneration;
         ClientPacketListener clientPacketListener = mc.getConnection();
         ClientLevel level2 = mc.level;
         LocalPlayer player2 = mc.player;
         if (clientPacketListener != null && level2 != null && player2 != null) {
            mc.execute(
               () -> {
                  if (expectedGeneration == this.stateGeneration
                     && clientPacketListener == mc.getConnection()
                     && level2 == mc.level
                     && player2 == mc.player
                     && this.isEnabled()
                     && this.damageBoost.getValue()
                     && !nullCheck()) {
                     this.processExplosionPacket(clientboundExplodePacket);
                  }
               }
            );
         }
      }
   }

   private void processExplosionPacket(ClientboundExplodePacket clientboundExplodePacket) {
      if (!this.isAccelerationSuppressed()) {
         if (this.damageBoost.getValue() && this.clientboundExplodePacket2 != clientboundExplodePacket) {
            this.clientboundExplodePacket2 = clientboundExplodePacket;
            if (!(mc.player.position().distanceToSqr(clientboundExplodePacket.center()) > 144.0)) {
               if (clientboundExplodePacket.playerKnockback().filter(vec -> vec.lengthSqr() > 1e-06).isPresent()) {
                  this.clientboundExplodePacket3 = null;
                  this.tryTriggerBoost("爆炸击退包");
               } else {
                  long now = System.nanoTime();
                  this.clientboundExplodePacket3 = clientboundExplodePacket;
                  this.explosionPacketTime = now;
                  if (this.damagePacketTime != 0L && now - this.damagePacketTime <= 350000000L && this.tryTriggerBoost("无击退爆炸 + 本人受伤包")) {
                     this.clientboundExplodePacket3 = null;
                  } else {
                     this.logDebug("收到附近无击退爆炸，等待本人受伤确认");
                  }
               }
            }
         }
      }
   }

   private void handleDamagePacket(ClientboundDamageEventPacket clientboundDamageEventPacket) {
      if (this.damageBoost.getValue() && clientboundDamageEventPacket.entityId() == mc.player.getId() && this.clientboundDamageEventPacket2 != clientboundDamageEventPacket) {
         this.clientboundDamageEventPacket2 = clientboundDamageEventPacket;
         this.damagePacketTime = System.nanoTime();
         boolean isExplosionDamage = clientboundDamageEventPacket.sourceType().is(DamageTypeTags.IS_EXPLOSION)
            || clientboundDamageEventPacket.sourceType().is(DamageTypes.EXPLOSION)
            || clientboundDamageEventPacket.sourceType().is(DamageTypes.PLAYER_EXPLOSION);
         if ((isExplosionDamage || this.clientboundExplodePacket3 != null && this.damagePacketTime - this.explosionPacketTime <= 350000000L) && this.tryTriggerBoost(isExplosionDamage ? "本人爆炸伤害包" : "附近爆炸 + 本人受伤包")) {
            this.clientboundExplodePacket3 = null;
         }
      }
   }

   private boolean tryTriggerBoost(String text) {
      if (this.isAccelerationSuppressed()) {
         return false;
      }

      if (!this.damageBoost.getValue()) {
         return false;
      }

      if (this.isLagCooldownActive()) {
         this.logDebug("收到受击，但位置修正冷却尚未结束");
         return false;
      }

      if (this.boostSpeed.getValue() <= this.computeBaseSpeed(mc.player) + 1e-06) {
         this.logDebug("BoostSpeed 不高于当前药水基础速度，无法增加速度");
         return false;
      }

      long now = System.nanoTime();
      if (this.isBoosting() && now - this.lastTriggerTime < 75000000L) {
         return true;
      }

      this.startBoostRamp();
      this.lastTriggerTime = now;
      this.logDebug("触发：" + text);
      return true;
   }

   private void clearPendingPackets() {
      this.clientboundExplodePacket2 = null;
      this.clientboundDamageEventPacket2 = null;
      this.clientboundExplodePacket3 = null;
      this.explosionPacketTime = this.damagePacketTime = 0L;
   }

   private void logDebug(String text) {
      if (this.debug.getValue() && !nullCheck()) {
         long now = System.nanoTime();
         if (now - this.lastDebugLogTime >= 500000000L) {
            this.lastDebugLogTime = now;
            this.sendMessage("§7[Acceleration] " + text);
         }
      }
   }

   private void startBoostRamp() {
      double baseSpeed = this.computeBaseSpeed(mc.player);
      if (!(this.boostSpeed.getValue() <= baseSpeed + 1e-06)) {
         this.currentBoostSpeed = this.isBoosting() ? Math.max(baseSpeed, this.currentBoostSpeed) : baseSpeed;
         this.boostPhase = AccelerationModule.BoostPhase.RAMPING;
      }
   }

   private boolean isBoosting() {
      return this.boostPhase != AccelerationModule.BoostPhase.IDLE;
   }

   private void resetBoost() {
      this.boostPhase = AccelerationModule.BoostPhase.IDLE;
      this.currentBoostSpeed = 0.0;
   }

   private boolean hasMovementInput(LocalPlayer player) {
      return player.input.keyPresses.forward() || player.input.keyPresses.backward() || player.input.keyPresses.left() || player.input.keyPresses.right();
   }

   private boolean isMovementRestricted(LocalPlayer player) {
      return player.fallDistance > 5.0
         || player.isUnderWater()
         || player.isInLava()
         || player.onClimbable()
         || player.isFallFlying()
         || player.isInPowderSnow;
   }

   private double computeBaseSpeed(LocalPlayer player) {
      if (player == null) {
         return 0.287;
      }

      double baseSpeed = 0.287;
      MobEffectInstance effect = player.getEffect(MobEffects.SPEED);
      if (effect != null) {
         baseSpeed *= 1.0
            + 0.2 * (effect.getAmplifier() + 1.0);
      }

      MobEffectInstance effect2 = player.getEffect(MobEffects.SLOWNESS);
      if (effect2 != null) {
         baseSpeed /= 1.0
            + 0.2 * (effect2.getAmplifier() + 1.0);
      }

      return baseSpeed;
   }

   @Override
   public String flowerConfigClassId() {
      return "AccelerationModule";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.stop == setting) {
         return "stop";
      } else if (this.move == setting) {
         return "move";
      } else if (this.air == setting) {
         return "air";
      } else if (this.damageBoost == setting) {
         return "damageBoost";
      } else if (this.boostSpeed == setting) {
         return "boostSpeed";
      } else if (this.boostFactor == setting) {
         return "boostFactor";
      } else if (this.lagCoolDown == setting) {
         return "lagCoolDown";
      } else if (this.coolDownTime == setting) {
         return "coolDownTime";
      } else {
         return this.debug == setting ? "debug" : super.flowerConfigSettingFieldId(setting);
      }
   }

   private enum BoostPhase {
      IDLE,
      RAMPING,
      DECAYING;
   }
}
