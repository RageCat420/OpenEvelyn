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
   private boolean x = true;
   private boolean y = false;
   private boolean z = false;
   private boolean stop;
   private double A;
   private double B;
   private int C;
   private double D;
   private boolean E;
   private double F;
   private double G = 0.3;
   private int H;
   private boolean I;
   private static final double J = 1.35;
   private static final double K = 0.01;
   private static final double L = 1.6835;
   private static final double M = 1.395;
   private static final double N = 0.66;
   private static final double O = 159.0;
   private static final double P = 0.2;
   private static final double Q = 0.05;
   private static final double R = 1.0;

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
         this.A = MovementUtil.getSpeed(false);
         this.B = MovementUtil.getDistance2D();
         this.F = this.A;
      }

      this.C = 4;
      this.H = 0;
      this.I = false;
   }

   @EventListener(priority = 100)
   public void onPacketReceive(PacketEvent.Receive receive) {
      if (!BaritoneUtil.isActive()) {
         if (receive.getPacket() instanceof ClientboundExplodePacket clientboundExplodePacket && this.explosions.getValue()) {
            Vec3 vec = new Vec3(clientboundExplodePacket.center().x, clientboundExplodePacket.center().y, clientboundExplodePacket.center().z);
            if (mc.player.position().distanceTo(vec) < 15.0) {
               double var5 = Math.sqrt(
                  PacketMotion.explosion(clientboundExplodePacket).x * PacketMotion.explosion(clientboundExplodePacket).x + PacketMotion.explosion(clientboundExplodePacket).z * PacketMotion.explosion(clientboundExplodePacket).z
               );
               this.D = this.timer.passed(this.coolDown.getValueInt()) ? var5 : var5 - this.D;
               double var7 = this.D;
               if (this.D > 0.0) {
                  this.timer.reset();
                  this.A = this.A + this.D * this.hFactor.getValue();
                  this.B = this.B + this.D * this.hFactor.getValue();
               }
            }
         }

         if (receive.getPacket() instanceof ClientboundPlayerPositionPacket) {
            this.resetStrafe();
            if (this.noLag.getValue()) {
               this.a();
            }
         }
      }
   }

   private void a() {
      if (!this.I) {
         if (!this.timer3.passed(3000L)) {
            this.H++;
         } else {
            this.H = 1;
            this.timer3.reset();
         }

         if (this.H >= this.lagCount.getValueInt()) {
            this.I = true;
            this.timer2.reset();
            this.H = 0;
         }
      }
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (this.I && this.timer2.passed(this.lagDisableTime.getValueInt() * 1000L)) {
         this.I = false;
      }
   }

   @EventListener
   public void onMove(MovedEvent movedEvent) {
      if (!nullCheck()) {
         double var2 = mc.player.getX() - mc.player.xo;
         double var4 = mc.player.getZ() - mc.player.zo;
         this.B = Math.sqrt(var2 * var2 + var4 * var4);
      }
   }

   @EventListener
   public void onMove(MoveEvent event) {
      if (!this.I && (Fly.INSTANCE == null || !Fly.INSTANCE.isOn()) && (WindLongJump.INSTANCE == null || !WindLongJump.INSTANCE.isOn())) {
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
                  boolean var6 = mc.player.onGround();
                  if (!this.airStrafe.getValue()) {
                     this.x = var6;
                  } else {
                     if (!var6 && this.x) {
                        if (!(this.airCooldown.getValue() <= 0.0)
                           && !this.timer4.passed((long)(this.airCooldown.getValue() * 1000.0))) {
                           this.y = false;
                        } else {
                           this.y = true;
                        }

                        this.z = false;
                     }

                     if (var6) {
                        if (!this.x && this.z) {
                           this.timer4.reset();
                        }

                        this.y = false;
                        this.z = false;
                     }

                     this.x = var6;
                     if (!var6 && this.y) {
                        if (this.airSlowFall.getValue()) {
                           double var7 = MovementUtil.getMotionY();
                           if (var7 < 0.0) {
                              MovementUtil.setMotionY(Math.max(var7, -this.airFallSpeed.getValue()));
                           }
                        }

                        boolean var16 = false;
                        double airMinHeightValue = this.airMinHeight.getValue();
                        int var10 = (int)mc.player.getY();

                        for (int index = 1; index <= (int)(airMinHeightValue + 5.0); index++) {
                           BlockPosX pos = new BlockPosX(mc.player.getX(), var10 - index, mc.player.getZ());
                           if (mc.level.getBlockState(pos).isAir()) {
                              double var13 = mc.player.getY() - (var10 - index + 1);
                              var16 = var13 < airMinHeightValue;
                              break;
                           }
                        }

                        if (!var16) {
                           float var19 = InputCompatibility.forward(mc.player.input);
                           float var21 = InputCompatibility.strafe(mc.player.input);
                           if (var19 != 0.0F || var21 != 0.0F) {
                              double[] array = MovementUtil.directionSpeed(this.airSpeed.getValue());
                              event.setX(array[0]);
                              event.setZ(array[1]);
                              this.z = true;
                           }
                        }

                        return;
                     }
                  }

                  if (mc.player.onGround() || !(mc.player.getDeltaMovement().y <= this.airThreshold.getValue())) {
                     double inBlockSpeedValue = EntityUtil.isInsideBlock() ? this.inBlockSpeed.getValue() : MovementUtil.getSpeed(false, this.strafeSpeed.getValue());
                     if (this.C == 1) {
                        this.F = 1.35 * inBlockSpeedValue - 0.01;
                     } else if (this.C != 2 || !mc.player.onGround() || !mc.options.keyJump.isDown() && !this.jump.getValue()) {
                        if (this.C == 3) {
                           this.F = 0.33999999999999997 * this.B + 0.66 * inBlockSpeedValue;
                           this.E = !this.E;
                        } else {
                           boolean var9 = false;

                           for (double var18 = 0.2;
                              var18 <= 1.0;
                              var18 += 0.05
                           ) {
                              if (BlockUtil.canCollide(null, mc.player.getBoundingBox().move(0.0, var18, 0.0))) {
                                 var9 = true;
                                 break;
                              }
                           }

                           if ((var9 || mc.player.minorHorizontalCollision) && this.C > 0) {
                              this.C = 1;
                           }

                           this.F = this.B * 0.9937106918238994;
                        }
                     } else {
                        double var2 = 0.3999 + MovementUtil.getJumpSpeed();
                        MovementUtil.setMotionY(var2);
                        event.setY(var2);
                        this.F = this.F * (this.E ? 1.6835 : 1.395);
                     }

                     this.A = this.A + (this.F - this.A) * this.G;
                     this.A = Math.max(this.A, inBlockSpeedValue);
                     this.A = Math.min(this.A, 10.0);
                     double var15 = InputCompatibility.forward(mc.player.input);
                     double var17 = InputCompatibility.strafe(mc.player.input);
                     double var20 = mc.player.getYRot();
                     if (var15 == 0.0 && var17 == 0.0) {
                        event.setX(0.0);
                        event.setZ(0.0);
                     } else if (var15 != 0.0 && var17 != 0.0) {
                        var15 *= Math.sin(0.7853981633974483);
                        var17 *= Math.cos(0.7853981633974483);
                     }

                     event.setX(
                        (var15 * this.A * -Math.sin(Math.toRadians(var20)) + var17 * this.A * Math.cos(Math.toRadians(var20)))
                           * 0.99
                     );
                     event.setZ(
                        (var15 * this.A * Math.cos(Math.toRadians(var20)) - var17 * this.A * -Math.sin(Math.toRadians(var20)))
                           * 0.99
                     );
                     this.C++;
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
      this.C = 4;
      this.A = 0.0;
      this.F = 0.0;
      this.B = 0.0;
   }

   @Override
   public String getInfo() {
      return this.I ? "LagPause" : null;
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
