package Evelyn.client.mod.modules.impl.movement;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.MoveEvent;
import Evelyn.client.api.events.impl.MovedEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.path.BaritoneUtil;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InputCompatibility;
import Evelyn.client.api.utils.player.MovementUtil;
import Evelyn.client.api.utils.player.PacketMotion;
import Evelyn.client.api.utils.world.BlockPosX;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.world.phys.Vec3;

public class StrafeSpeed extends Module {
   public static StrafeSpeed INSTANCE;
   private final BooleanSetting inWater = this.add(new BooleanSetting("InWater", false));
   private final BooleanSetting inBlock = this.add(new BooleanSetting("InBlock", false).setParent());
   private final SliderSetting inBlockSpeed = this.add(
      new SliderSetting(
            "InBlockSpeed",
            0.4,
            0.1,
            2.0,
            0.01,
            this.inBlock::isOpen
         )
         .setSuffix("b/t")
   );
   private final BooleanSetting airStop = this.add(new BooleanSetting("AirStop", false));
   private final BooleanSetting jump = this.add(new BooleanSetting("Jump", true));
   private final SliderSetting strafeSpeed = this.add(
      new SliderSetting(
         "Speed",
         0.2873,
         0.0,
         1.0,
         0.0001
      )
   );
   private final BooleanSetting explosions = this.add(new BooleanSetting("ExplosionsBoost", false));
   private final SliderSetting hFactor = this.add(
      new SliderSetting(
         "H-Factor",
         1.0,
         0.0,
         5.0,
         0.01
      )
   );
   private final SliderSetting coolDown = this.add(
      new SliderSetting(
         "CoolDown",
         1000.0,
         0.0,
         5000.0,
         1.0
      )
   );
   private final SliderSetting airThreshold = this.add(
      new SliderSetting(
            "AirThreshold",
            0.0,
            -0.5,
            0.5,
            0.01
         )
         .setSuffix("b/t")
   );
   private final BooleanSetting airStrafe = this.add(new BooleanSetting("AirStrafe", false));
   private final SliderSetting airSpeed = this.add(
      new SliderSetting(
         "AirSpeed",
         0.5,
         0.1,
         2.0,
         0.01,
         this.airStrafe::getValue
      )
   );
   private final SliderSetting airCooldown = this.add(
      new SliderSetting(
            "AirCooldown",
            2.0,
            0.0,
            30.0,
            0.5,
            this.airStrafe::getValue
         )
         .setSuffix("s")
   );
   private final BooleanSetting airSlowFall = this.add(new BooleanSetting("AirSlowFall", false, this.airStrafe::getValue));
   private final SliderSetting airFallSpeed = this.add(
      new SliderSetting(
            "AirFallSpeed",
            0.05,
            0.01,
            0.5,
            0.01,
            () -> this.airStrafe.getValue() && this.airSlowFall.getValue()
         )
         .setSuffix("b/t")
   );
   private final SliderSetting airMinHeight = this.add(
      new SliderSetting(
            "AirMinHeight",
            5.0,
            0.0,
            20.0,
            0.5,
            this.airStrafe::getValue
         )
         .setSuffix("blocks")
   );
   private final BooleanSetting noLag = this.add(new BooleanSetting("NoLag", true).setParent());
   private final SliderSetting lagCount = this.add(
      new SliderSetting(
         "LagCount",
         2.0,
         1.0,
         10.0,
         1.0,
         this.noLag::isOpen
      )
   );
   private final SliderSetting lagDisableTime = this.add(
      new SliderSetting(
            "LagDisable",
            5.0,
            1.0,
            30.0,
            1.0,
            this.noLag::isOpen
         )
         .setSuffix("s")
   );
   private final Timer timer = new Timer();
   private final Timer timer2 = new Timer();
   private final Timer timer3 = new Timer();
   private final Timer timer4 = new Timer();
   private boolean wasOnGround = true;
   private boolean airStrafeActive = false;
   private boolean airStrafeApplied = false;
   private boolean stop;
   private double currentSpeed;
   private double lastMoveDistance;
   private int strafeTicks;
   private double explosionBoostDistance;
   private boolean highJumpFactorActive;
   private double targetSpeed;
   private double speedSmoothing = 0.3;
   private int lagPacketCount;
   private boolean lagPaused;
   private static final double FIRST_MOVE_SPEED_FACTOR = 1.35;
   private static final double FIRST_MOVE_SPEED_OFFSET = 0.01;
   private static final double HIGH_JUMP_BOOST_FACTOR = 1.6835;
   private static final double NORMAL_JUMP_BOOST_FACTOR = 1.395;
   private static final double MOMENTUM_SPEED_WEIGHT = 0.66;
   private static final double MOMENTUM_DECAY_DIVISOR = 159.0;
   private static final double COLLISION_CHECK_START = 0.2;
   private static final double COLLISION_CHECK_STEP = 0.05;
   private static final double COLLISION_CHECK_END = 1.0;

   public StrafeSpeed() {
      super("StrafeSpeed", "Strafe speed with explosion boost", Module.Category.Movement);
      this.setChinese("灵活加速");
      INSTANCE = this;

      try {
         if (FlowerClient.MODULE != null && FlowerClient.MODULE.getModuleByName("WindLongJump") == null) {
            FlowerClient.MODULE.addModule(new WindLongJump());
         }
      } catch (Exception error) {
      }
   }

   @Override
   public void onEnable() {
      if (mc.player != null) {
         this.currentSpeed = MovementUtil.getSpeed(false);
         this.lastMoveDistance = MovementUtil.getDistance2D();
         this.targetSpeed = this.currentSpeed;
      }

      this.strafeTicks = 4;
      this.lagPacketCount = 0;
      this.lagPaused = false;
   }

   @EventListener(priority = 100)
   public void onPacketReceive(PacketEvent.Receive receive) {
      if (!BaritoneUtil.isActive()) {
         if (receive.getPacket() instanceof ClientboundExplodePacket clientboundExplodePacket && this.explosions.getValue()) {
            Vec3 vec = new Vec3(clientboundExplodePacket.center().x, clientboundExplodePacket.center().y, clientboundExplodePacket.center().z);
            if (mc.player.position().distanceTo(vec) < 15.0) {
               double distance = Math.sqrt(
                  PacketMotion.explosion(clientboundExplodePacket).x * PacketMotion.explosion(clientboundExplodePacket).x + PacketMotion.explosion(clientboundExplodePacket).z * PacketMotion.explosion(clientboundExplodePacket).z
               );
               this.explosionBoostDistance = this.timer.passed(this.coolDown.getValueInt()) ? distance : distance - this.explosionBoostDistance;
               double boostDistance = this.explosionBoostDistance;
               if (this.explosionBoostDistance > 0.0) {
                  this.timer.reset();
                  this.currentSpeed = this.currentSpeed + this.explosionBoostDistance * this.hFactor.getValue();
                  this.lastMoveDistance = this.lastMoveDistance + this.explosionBoostDistance * this.hFactor.getValue();
               }
            }
         }

         if (receive.getPacket() instanceof ClientboundPlayerPositionPacket) {
            this.resetStrafe();
            if (this.noLag.getValue()) {
               this.countLagPacket();
            }
         }
      }
   }

   private void countLagPacket() {
      if (!this.lagPaused) {
         if (!this.timer3.passed(3000L)) {
            this.lagPacketCount++;
         } else {
            this.lagPacketCount = 1;
            this.timer3.reset();
         }

         if (this.lagPacketCount >= this.lagCount.getValueInt()) {
            this.lagPaused = true;
            this.timer2.reset();
            this.lagPacketCount = 0;
         }
      }
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (this.lagPaused && this.timer2.passed(this.lagDisableTime.getValueInt() * 1000L)) {
         this.lagPaused = false;
      }
   }

   @EventListener
   public void onMove(MovedEvent movedEvent) {
      if (!nullCheck()) {
         double x2 = mc.player.getX() - mc.player.xo;
         double z2 = mc.player.getZ() - mc.player.zo;
         this.lastMoveDistance = Math.sqrt(x2 * x2 + z2 * z2);
      }
   }

   @EventListener
   public void onMove(MoveEvent event) {
      if (!this.lagPaused && (Fly.INSTANCE == null || !Fly.INSTANCE.isOn()) && (WindLongJump.INSTANCE == null || !WindLongJump.INSTANCE.isOn())) {
         if (!mc.player.isFallFlying()) {
            if (!MovementUtil.isMoving()) {
               if (this.airStop.getValue()) {
                  MovementUtil.setMotionX(0.0);
                  MovementUtil.setMotionZ(0.0);
               }

               event.setX(0.0);
               event.setZ(0.0);
               this.resetStrafe();
               this.stop = true;
               return;
            }

            if ((this.inWater.getValue() || !mc.player.isUnderWater() && !mc.player.isInWater() && !mc.player.isInLava())
               && !mc.player.isHandsBusy()
               && !mc.player.isSuppressingSlidingDownLadder()
               && (this.inBlock.getValue() || !EntityUtil.isInsideBlock())
               && !mc.player.getAbilities().flying) {
               if (this.stop) {
                  this.stop = false;
               } else {
                  boolean grounded = mc.player.onGround();
                  if (!this.airStrafe.getValue()) {
                     this.wasOnGround = grounded;
                  } else {
                     if (!grounded && this.wasOnGround) {
                        if (!(this.airCooldown.getValue() <= 0.0)
                           && !this.timer4.passed((long)(this.airCooldown.getValue() * 1000.0))) {
                           this.airStrafeActive = false;
                        } else {
                           this.airStrafeActive = true;
                        }

                        this.airStrafeApplied = false;
                     }

                     if (grounded) {
                        if (!this.wasOnGround && this.airStrafeApplied) {
                           this.timer4.reset();
                        }

                        this.airStrafeActive = false;
                        this.airStrafeApplied = false;
                     }

                     this.wasOnGround = grounded;
                     if (!grounded && this.airStrafeActive) {
                        if (this.airSlowFall.getValue()) {
                           double motionY = MovementUtil.getMotionY();
                           if (motionY < 0.0) {
                              MovementUtil.setMotionY(Math.max(motionY, -this.airFallSpeed.getValue()));
                           }
                        }

                        boolean withinMinHeight = false;
                        double airMinHeightValue = this.airMinHeight.getValue();
                        int y2 = (int)mc.player.getY();

                        for (int index = 1; index <= (int)(airMinHeightValue + 5.0); index++) {
                           BlockPosX pos = new BlockPosX(mc.player.getX(), y2 - index, mc.player.getZ());
                           if (mc.level.getBlockState(pos).isAir()) {
                              double y3 = mc.player.getY() - (y2 - index + 1);
                              withinMinHeight = y3 < airMinHeightValue;
                              break;
                           }
                        }

                        if (!withinMinHeight) {
                           float airForward = InputCompatibility.forward(mc.player.input);
                           float airStrafeInput = InputCompatibility.strafe(mc.player.input);
                           if (airForward != 0.0F || airStrafeInput != 0.0F) {
                              double[] array = MovementUtil.directionSpeed(this.airSpeed.getValue());
                              event.setX(array[0]);
                              event.setZ(array[1]);
                              this.airStrafeApplied = true;
                           }
                        }

                        return;
                     }
                  }

                  if (mc.player.onGround() || !(mc.player.getDeltaMovement().y <= this.airThreshold.getValue())) {
                     double inBlockSpeedValue = EntityUtil.isInsideBlock() ? this.inBlockSpeed.getValue() : MovementUtil.getSpeed(false, this.strafeSpeed.getValue());
                     if (this.strafeTicks == 1) {
                        this.targetSpeed = 1.35 * inBlockSpeedValue - 0.01;
                     } else if (this.strafeTicks != 2 || !mc.player.onGround() || !mc.options.keyJump.isDown() && !this.jump.getValue()) {
                        if (this.strafeTicks == 3) {
                           this.targetSpeed = 0.33999999999999997 * this.lastMoveDistance + 0.66 * inBlockSpeedValue;
                           this.highJumpFactorActive = !this.highJumpFactorActive;
                        } else {
                           boolean collided = false;

                           for (double progress = 0.2;
                              progress <= 1.0;
                              progress += 0.05
                           ) {
                              if (BlockUtil.canCollide(null, mc.player.getBoundingBox().move(0.0, progress, 0.0))) {
                                 collided = true;
                                 break;
                              }
                           }

                           if ((collided || mc.player.minorHorizontalCollision) && this.strafeTicks > 0) {
                              this.strafeTicks = 1;
                           }

                           this.targetSpeed = this.lastMoveDistance * 0.9937106918238994;
                        }
                     } else {
                        double jumpSpeed = 0.3999 + MovementUtil.getJumpSpeed();
                        MovementUtil.setMotionY(jumpSpeed);
                        event.setY(jumpSpeed);
                        this.targetSpeed = this.targetSpeed * (this.highJumpFactorActive ? 1.6835 : 1.395);
                     }

                     this.currentSpeed = this.currentSpeed + (this.targetSpeed - this.currentSpeed) * this.speedSmoothing;
                     this.currentSpeed = Math.max(this.currentSpeed, inBlockSpeedValue);
                     this.currentSpeed = Math.min(this.currentSpeed, 10.0);
                     double forwardInput = InputCompatibility.forward(mc.player.input);
                     double strafeInput = InputCompatibility.strafe(mc.player.input);
                     double yaw = mc.player.getYRot();
                     if (forwardInput == 0.0 && strafeInput == 0.0) {
                        event.setX(0.0);
                        event.setZ(0.0);
                     } else if (forwardInput != 0.0 && strafeInput != 0.0) {
                        forwardInput *= Math.sin(0.7853981633974483);
                        strafeInput *= Math.cos(0.7853981633974483);
                     }

                     event.setX(
                        (forwardInput * this.currentSpeed * -Math.sin(Math.toRadians(yaw)) + strafeInput * this.currentSpeed * Math.cos(Math.toRadians(yaw)))
                           * 0.99
                     );
                     event.setZ(
                        (forwardInput * this.currentSpeed * Math.cos(Math.toRadians(yaw)) - strafeInput * this.currentSpeed * -Math.sin(Math.toRadians(yaw)))
                           * 0.99
                     );
                     this.strafeTicks++;
                     return;
                  }
               }

               return;
            }
         }

         this.resetStrafe();
         this.stop = true;
      }
   }

   public void resetStrafe() {
      this.strafeTicks = 4;
      this.currentSpeed = 0.0;
      this.targetSpeed = 0.0;
      this.lastMoveDistance = 0.0;
   }

   @Override
   public String getInfo() {
      return this.lagPaused ? "LagPause" : null;
   }

   static {
      try {
         Class.forName("Evelyn.client.mod.modules.impl.movement.WindLongJump");
      } catch (Exception error) {
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "StrafeSpeed";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.inWater == setting) {
         return "inWater";
      } else if (this.inBlock == setting) {
         return "inBlock";
      } else if (this.inBlockSpeed == setting) {
         return "inBlockSpeed";
      } else if (this.airStop == setting) {
         return "airStop";
      } else if (this.jump == setting) {
         return "jump";
      } else if (this.strafeSpeed == setting) {
         return "strafeSpeed";
      } else if (this.explosions == setting) {
         return "explosions";
      } else if (this.hFactor == setting) {
         return "hFactor";
      } else if (this.coolDown == setting) {
         return "coolDown";
      } else if (this.airThreshold == setting) {
         return "airThreshold";
      } else if (this.airStrafe == setting) {
         return "airStrafe";
      } else if (this.airSpeed == setting) {
         return "airSpeed";
      } else if (this.airCooldown == setting) {
         return "airCooldown";
      } else if (this.airSlowFall == setting) {
         return "airSlowFall";
      } else if (this.airFallSpeed == setting) {
         return "airFallSpeed";
      } else if (this.airMinHeight == setting) {
         return "airMinHeight";
      } else if (this.noLag == setting) {
         return "noLag";
      } else if (this.lagCount == setting) {
         return "lagCount";
      } else {
         return this.lagDisableTime == setting ? "lagDisableTime" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
