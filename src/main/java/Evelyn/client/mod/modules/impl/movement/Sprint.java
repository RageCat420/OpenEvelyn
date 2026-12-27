package Evelyn.client.mod.modules.impl.movement;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.MoveEvent;
import Evelyn.client.api.events.impl.MovedEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.SprintEvent;
import Evelyn.client.api.events.impl.TickEvent;
import Evelyn.client.api.events.impl.TickMovementEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.events.impl.UpdateRotateEvent;
import Evelyn.client.api.utils.path.BaritoneUtil;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InputCompatibility;
import Evelyn.client.api.utils.player.MovementUtil;
import Evelyn.client.api.utils.player.PacketMotion;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.client.AntiCheat;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.util.Objects;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;

public class Sprint extends Module {
   public static Sprint INSTANCE;
   public final EnumSetting<Sprint.Mode> mode = this.add(new EnumSetting<>("Mode", Sprint.Mode.Legit));
   public final BooleanSetting inWaterPause = this.add(new BooleanSetting("InWaterPause", true));
   public final BooleanSetting inWebPause = this.add(new BooleanSetting("InWebPause", true));
   public final BooleanSetting sneakingPause = this.add(new BooleanSetting("SneakingPause", false));
   public final BooleanSetting blindnessPause = this.add(new BooleanSetting("BlindnessPause", false));
   public final BooleanSetting usingPause = this.add(new BooleanSetting("UsingPause", false));
   public final BooleanSetting lagPause = this.add(new BooleanSetting("LagPause", true));
   public final SliderSetting strafeSpeed = this.add(
      new SliderSetting(
         "StrafeSpeed",
         0.2873,
         0.1,
         1.0,
         0.01,
         () -> this.mode.getValue() == Sprint.Mode.Instance
      )
   );
   public final BooleanSetting speedEffect = this.add(new BooleanSetting("SpeedEffect", true, () -> this.mode.getValue() == Sprint.Mode.Instance));
   public final BooleanSetting entityBoost = this.add(new BooleanSetting("EntityBoost", false, () -> this.mode.getValue() == Sprint.Mode.Instance));
   public final SliderSetting perBoostDelay = this.add(
      new SliderSetting(
         "PerBoostDelay",
         500.0,
         0.0,
         5000.0,
         50.0,
         () -> this.mode.getValue() == Sprint.Mode.Instance && this.entityBoost.getValue()
      )
   );
   public final SliderSetting rampUpTicks = this.add(
      new SliderSetting(
         "RampUpTicks",
         5.0,
         1.0,
         20.0,
         1.0,
         () -> this.mode.getValue() == Sprint.Mode.Instance && this.entityBoost.getValue()
      )
   );
   public final SliderSetting peakMultiplier = this.add(
      new SliderSetting(
         "PeakMultiplier",
         2.5,
         0.1,
         3.0,
         0.05,
         () -> this.mode.getValue() == Sprint.Mode.Instance && this.entityBoost.getValue()
      )
   );
   public final SliderSetting decayFriction = this.add(
      new SliderSetting(
         "DecayFriction",
         0.945,
         0.85,
         1.0,
         0.005,
         () -> this.mode.getValue() == Sprint.Mode.Instance && this.entityBoost.getValue()
      )
   );
   public final SliderSetting cutoffThreshold = this.add(
      new SliderSetting(
         "CutoffThreshold",
         0.1,
         0.001,
         0.1,
         0.001,
         () -> this.mode.getValue() == Sprint.Mode.Instance && this.entityBoost.getValue()
      )
   );
   public final SliderSetting maxBoostSpeed = this.add(
      new SliderSetting(
         "MaxBoostSpeed",
         5.0,
         0.5,
         5.0,
         0.1,
         () -> this.mode.getValue() == Sprint.Mode.Instance && this.entityBoost.getValue()
      )
   );
   boolean pause = false;
   private Sprint.BoostPhase boostPhase = Sprint.BoostPhase.IDLE;
   private double targetBoostSpeed = 0.0;
   private double boostSpeed = 0.0;
   private int elapsedRampTicks = 0;
   private int rampDuration = 0;
   private double rampIncrement = 0.0;
   private double lastMoveDistance = 0.0;
   private long lastBoostTime = 0L;

   public Sprint() {
      super("Sprint", "Permanently keeps player in sprinting mode.", Module.Category.Movement);
      this.setChinese("强制疾跑");
      INSTANCE = this;
   }

   @Override
   public void onDisable() {
      this.resetBoost();
   }

   private void resetBoost() {
      this.boostPhase = Sprint.BoostPhase.IDLE;
      this.targetBoostSpeed = 0.0;
      this.boostSpeed = 0.0;
      this.elapsedRampTicks = 0;
      this.rampDuration = 0;
      this.rampIncrement = 0.0;
      this.lastMoveDistance = 0.0;
   }

   @EventListener
   public void onPacket(PacketEvent.Receive event) {
      if (mc.player != null && mc.level != null) {
         if (this.lagPause.getValue() && event.getPacket() instanceof ClientboundPlayerPositionPacket) {
            this.pause = true;
            this.resetBoost();
         }

         if (this.mode.getValue() == Sprint.Mode.Instance && this.entityBoost.getValue()) {
            if (event.getPacket() instanceof ClientboundExplodePacket packet) {
               this.handleExplosionBoost(packet);
            }

            if (event.getPacket() instanceof ClientboundSetEntityMotionPacket packet && packet.id() == mc.player.getId()) {
               this.handleMotionBoost(packet);
            }
         }
      }
   }

   private void handleExplosionBoost(ClientboundExplodePacket packet) {
      if (!(System.currentTimeMillis() - this.lastBoostTime < this.perBoostDelay.getValue())) {
         double vx = PacketMotion.explosion(packet).x;
         double vz = PacketMotion.explosion(packet).z;
         double incomingSpeed = Math.hypot(vx, vz);
         if (!(incomingSpeed < 0.01)) {
            double newPeak = this.boostSpeed + incomingSpeed * this.peakMultiplier.getValue();
            newPeak = Math.min(newPeak, this.maxBoostSpeed.getValue());
            this.lastBoostTime = System.currentTimeMillis();
            this.startBoost(newPeak);
         }
      }
   }

   private void handleMotionBoost(ClientboundSetEntityMotionPacket packet) {
      if (!(System.currentTimeMillis() - this.lastBoostTime < this.perBoostDelay.getValue())) {
         double vx = packet.movement().x;
         double vz = packet.movement().z;
         double incomingSpeed = Math.hypot(vx, vz);
         if (!(incomingSpeed < 0.1)) {
            double newPeak = this.boostSpeed + incomingSpeed * this.peakMultiplier.getValue();
            newPeak = Math.min(newPeak, this.maxBoostSpeed.getValue());
            this.lastBoostTime = System.currentTimeMillis();
            this.startBoost(newPeak);
         }
      }
   }

   private void startBoost(double targetPeak) {
      this.targetBoostSpeed = targetPeak;
      this.rampDuration = this.rampUpTicks.getValueInt();
      this.elapsedRampTicks = 0;
      double speedDifference = this.targetBoostSpeed - this.boostSpeed;
      if (speedDifference <= 0.0) {
         this.boostSpeed = this.targetBoostSpeed;
         this.boostPhase = Sprint.BoostPhase.DECAY;
      } else {
         this.rampIncrement = speedDifference / this.rampDuration;
         this.boostPhase = Sprint.BoostPhase.RAMP_UP;
      }
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (mc.player != null && mc.level != null) {
         if (this.mode.getValue() == Sprint.Mode.Instance) {
            if (this.entityBoost.getValue()) {
               if (this.boostPhase != Sprint.BoostPhase.IDLE) {
                  switch (this.boostPhase) {
                     case RAMP_UP:
                        this.elapsedRampTicks++;
                        this.boostSpeed = this.boostSpeed + this.rampIncrement;
                        if (this.elapsedRampTicks >= this.rampDuration) {
                           this.boostSpeed = this.targetBoostSpeed;
                           this.boostPhase = Sprint.BoostPhase.DECAY;
                        }
                        break;
                     case DECAY:
                        this.boostSpeed = this.boostSpeed * this.decayFriction.getValue();
                        if (this.lastMoveDistance > 0.0) {
                           double baseSpeed = this.computeBaseSpeed();
                           double expectedTotal = baseSpeed + this.boostSpeed;
                           if (this.lastMoveDistance < expectedTotal * 0.8) {
                              this.boostSpeed = this.boostSpeed * 0.8;
                           }
                        }

                        if (this.boostSpeed < this.cutoffThreshold.getValue()) {
                           this.resetBoost();
                        }
                  }
               }
            }
         }
      }
   }

   @EventListener
   public void onMoved(MovedEvent event) {
      if (mc.player != null) {
         if (this.mode.getValue() == Sprint.Mode.Instance) {
            double dx = mc.player.getX() - mc.player.xo;
            double dz = mc.player.getZ() - mc.player.zo;
            this.lastMoveDistance = Math.sqrt(dx * dx + dz * dz);
         }
      }
   }

   @EventListener
   public void onStrafe(MoveEvent event) {
      if (this.mode.getValue() == Sprint.Mode.Instance) {
         if (mc.player != null && mc.level != null) {
            if (!BaritoneUtil.isActive()) {
               if (BlockStrafe.INSTANCE == null || !BlockStrafe.INSTANCE.isOn() || !EntityUtil.isInsideBlock()) {
                  if (!mc.player.isShiftKeyDown()
                     && !Fly.INSTANCE.isOn()
                     && !HoleSnap.INSTANCE.isOn()
                     && !Speed.INSTANCE.isOn()
                     && !mc.player.isFallFlying()
                     && !mc.player.isInLava()
                     && !mc.player.isInWater()
                     && !mc.player.getAbilities().flying) {
                     if (!MovementUtil.isMoving()) {
                        MovementUtil.setMotionX(0.0);
                        MovementUtil.setMotionZ(0.0);
                        if (this.boostPhase != Sprint.BoostPhase.IDLE) {
                           this.boostSpeed = this.boostSpeed * 0.5;
                           if (this.boostSpeed < this.cutoffThreshold.getValue()) {
                              this.resetBoost();
                           }
                        }
                     } else {
                        double baseSpeed = this.computeBaseSpeed();
                        if (Speed.INSTANCE != null && Speed.INSTANCE.isOn()) {
                           double currentSpeed = Math.hypot(MovementUtil.getMotionX(), MovementUtil.getMotionZ());
                           baseSpeed = Math.max(baseSpeed, currentSpeed);
                        }

                        double finalSpeed = baseSpeed;
                        if (this.boostPhase != Sprint.BoostPhase.IDLE && this.entityBoost.getValue()) {
                           finalSpeed = baseSpeed + this.boostSpeed;
                           finalSpeed = Math.min(finalSpeed, baseSpeed + this.maxBoostSpeed.getValue());
                        }

                        double[] dir = MovementUtil.directionSpeed(finalSpeed);
                        event.setX(dir[0]);
                        event.setZ(dir[1]);
                     }
                  }
               }
            }
         }
      }
   }

   private double computeBaseSpeed() {
      double n = this.strafeSpeed.getValue();
      if (this.speedEffect.getValue() && mc.player.hasEffect(MobEffects.SPEED) && !mc.player.hasEffect(MobEffects.SLOWNESS)) {
         n *= 1.0
            + 0.2 * (Objects.requireNonNull(mc.player.getEffect(MobEffects.SPEED)).getAmplifier() + 1);
      }

      return n;
   }

   public static float getSprintYaw(float yaw) {
      if (mc.options.keyUp.isDown() && !mc.options.keyDown.isDown()) {
         if (mc.options.keyLeft.isDown() && !mc.options.keyRight.isDown()) {
            yaw -= 45.0F;
         } else if (mc.options.keyRight.isDown() && !mc.options.keyLeft.isDown()) {
            yaw += 45.0F;
         }
      } else if (mc.options.keyDown.isDown() && !mc.options.keyUp.isDown()) {
         yaw += 180.0F;
         if (mc.options.keyLeft.isDown() && !mc.options.keyRight.isDown()) {
            yaw += 45.0F;
         } else if (mc.options.keyRight.isDown() && !mc.options.keyLeft.isDown()) {
            yaw -= 45.0F;
         }
      } else if (mc.options.keyLeft.isDown() && !mc.options.keyRight.isDown()) {
         yaw -= 90.0F;
      } else if (mc.options.keyRight.isDown() && !mc.options.keyLeft.isDown()) {
         yaw += 90.0F;
      }

      return Mth.wrapDegrees(yaw);
   }

   @Override
   public String getInfo() {
      return this.mode.getValue().name();
   }

   @EventListener
   public void onMove(TickMovementEvent event) {
      if (mc.player != null && mc.level != null) {
         if (!BaritoneUtil.isPathing()) {
            if (!this.inWater()) {
               if (this.mode.getValue() == Sprint.Mode.Instance) {
                  if (MovementUtil.isMoving() && !mc.player.isShiftKeyDown()) {
                     mc.player.setSprinting(true);
                  }
               } else if (this.mode.getValue() == Sprint.Mode.PressKey) {
                  mc.options.keySprint.setDown(true);
               } else {
                  mc.player.setSprinting(this.shouldSprint());
               }
            }
         }
      }
   }

   @EventListener
   public void tick(TickEvent event) {
      if (event.isPost()) {
         this.pause = false;
      }
   }

   @EventListener
   public void sprint(SprintEvent event) {
      if (mc.player != null && mc.level != null) {
         if (!BaritoneUtil.isPathing()) {
            if (this.mode.getValue() == Sprint.Mode.Instance) {
               if (!this.inWater() && MovementUtil.isMoving() && !mc.player.isShiftKeyDown()) {
                  event.cancel();
                  event.setSprint(true);
               }
            } else {
               if (!this.mode.is(Sprint.Mode.PressKey) && !this.inWater()) {
                  event.cancel();
                  event.setSprint(this.shouldSprint());
               }
            }
         }
      }
   }

   @EventListener(priority = -100)
   public void rotate(UpdateRotateEvent event) {
      if (mc.player != null && mc.level != null) {
         if (!BaritoneUtil.isPathing()) {
            if ((mc.player.getFoodData().getFoodLevel() > 6 || mc.player.isCreative())
               && MovementUtil.isMoving()
               && !Evelyn.client.mod.modules.impl.player.Freecam.INSTANCE.isOn()
               && !mc.player.isFallFlying()
               && (!FlowerClient.PLAYER.isInWeb(mc.player) || !this.inWebPause.getValue())
               && (!mc.player.isShiftKeyDown() || !this.sneakingPause.getValue())
               && !mc.player.isHandsBusy()
               && (!mc.player.isUsingItem() || !this.usingPause.getValue())
               && !mc.player.isInLiquid()
               && (!mc.player.hasEffect(MobEffects.BLINDNESS) || !this.blindnessPause.getValue())
               && this.mode.is(Sprint.Mode.Rotation)
               && !event.isModified()) {
               event.setYaw(getSprintYaw(mc.player.getYRot()));
            }
         }
      }
   }

   public boolean inWater() {
      return this.inWaterPause.getValue() && mc.player.isInLiquid();
   }

   private boolean shouldSprint() {
      if ((mc.player.getFoodData().getFoodLevel() > 6 || mc.player.isCreative())
         && MovementUtil.isMoving()
         && !this.pause
         && (!mc.player.isShiftKeyDown() || !this.sneakingPause.getValue())
         && (!FlowerClient.PLAYER.isInWeb(mc.player) || !this.inWebPause.getValue())
         && (!mc.player.isUsingItem() || !this.usingPause.getValue())
         && !mc.player.isHandsBusy()
         && (!mc.player.hasEffect(MobEffects.BLINDNESS) || !this.blindnessPause.getValue())) {
         switch ((Sprint.Mode)this.mode.getValue()) {
            case Legit:
               if (AntiCheat.INSTANCE.movementSync()) {
                  return InputCompatibility.forward(mc.player.input) > 0.0F;
               }

               return HoleSnap.INSTANCE.isOn()
                  || mc.options.keyUp.isDown()
                     && Mth.degreesDifferenceAbs(mc.player.getYRot(), FlowerClient.ROTATION.rotationYaw) < 40.0F;
            case Rage:
               return true;
            case Rotation:
               if (AntiCheat.INSTANCE.movementSync()) {
                  return InputCompatibility.forward(mc.player.input) > 0.0F;
               }

               return HoleSnap.INSTANCE.isOn()
                  || Mth.degreesDifferenceAbs(getSprintYaw(mc.player.getYRot()), FlowerClient.ROTATION.rotationYaw) < 40.0F;
         }
      }

      return false;
   }

   @Override
   public String flowerConfigClassId() {
      return "Sprint";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.mode == setting) {
         return "mode";
      } else if (this.inWaterPause == setting) {
         return "inWaterPause";
      } else if (this.inWebPause == setting) {
         return "inWebPause";
      } else if (this.sneakingPause == setting) {
         return "sneakingPause";
      } else if (this.blindnessPause == setting) {
         return "blindnessPause";
      } else if (this.usingPause == setting) {
         return "usingPause";
      } else if (this.lagPause == setting) {
         return "lagPause";
      } else if (this.strafeSpeed == setting) {
         return "strafeSpeed";
      } else if (this.speedEffect == setting) {
         return "speedEffect";
      } else if (this.entityBoost == setting) {
         return "entityBoost";
      } else if (this.perBoostDelay == setting) {
         return "perBoostDelay";
      } else if (this.rampUpTicks == setting) {
         return "rampUpTicks";
      } else if (this.peakMultiplier == setting) {
         return "peakMultiplier";
      } else if (this.decayFriction == setting) {
         return "decayFriction";
      } else if (this.cutoffThreshold == setting) {
         return "cutoffThreshold";
      } else {
         return this.maxBoostSpeed == setting ? "maxBoostSpeed" : super.flowerConfigSettingFieldId(setting);
      }
   }

   private enum BoostPhase {
      IDLE,
      RAMP_UP,
      DECAY;
   }

   public enum Mode {
      PressKey,
      Legit,
      Rage,
      Rotation,
      Instance;
   }
}
