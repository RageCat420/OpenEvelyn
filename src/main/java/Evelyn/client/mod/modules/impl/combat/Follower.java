package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.LerpToEvent;
import Evelyn.client.api.events.impl.RotationEvent;
import Evelyn.client.api.utils.combat.TargetPriority;
import Evelyn.client.api.utils.math.Animation;
import Evelyn.client.api.utils.math.Easing;
import Evelyn.client.api.utils.math.MathUtil;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.FlightProximityController;
import Evelyn.client.api.utils.player.FollowerAimController;
import Evelyn.client.api.utils.player.RemoteEntityPosition;
import Evelyn.client.api.utils.render.ColorUtil;
import Evelyn.client.api.utils.render.JelloUtil;
import Evelyn.client.api.utils.render.Render3DUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.movement.ElytraFlight;
import Evelyn.client.mod.modules.impl.movement.ElytraFlightPlus;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.client.navigation.FlightHooks;
import Evelyn.visual.module.FlowerPortRuntime;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class Follower extends Module {
   public static Follower INSTANCE;
   private Entity target;
   private final EnumSetting<Follower.Mode> mode = this.add(new EnumSetting<>("Mode", Follower.Mode.LowestDistance));
   private final SliderSetting range = this.add(
      new SliderSetting(
         "Range", 50.0, 5.0, 100.0
      )
   );
   private final BooleanSetting heightPriority = this.add(new BooleanSetting("HeightPriority", true));
   private final SliderSetting heightRange = this.add(
      new SliderSetting(
            "HeightRange",
            5.0,
            0.0,
            100.0,
            0.5,
            this.heightPriority::getValue
         )
         .setSuffix(" blocks")
   );
   private final BooleanSetting followDescent = this.add(new BooleanSetting("FollowDescent", false));
   private final SliderSetting flightHeightTolerance = this.add(
      new SliderSetting(
            "FlightHeightTolerance",
            2.0,
            0.0,
            20.0,
            0.1
         )
         .setSuffix(" blocks")
   );
   private final SliderSetting descentSpeed = this.add(
      new SliderSetting(
         "DescentSpeed",
         0.5,
         0.05,
         3.0,
         0.05,
         this.followDescent::getValue
      )
   );
   private double lastTargetY = Double.NaN;
   private boolean descending;
   private ClientLevel clientLevel;
   private final BooleanSetting onlyElytraFlight = this.add(new BooleanSetting("OnlyElytraFlight", false));
   private final EnumSetting<Follower.TargetESP> renderMode = this.add(new EnumSetting<>("RenderMode", Follower.TargetESP.Fill));
   private final SliderSetting animationTime = this.add(
      new SliderSetting(
         "AnimationTime",
         200.0,
         0.0,
         2000.0,
         1.0
      )
   );
   private final EnumSetting<Easing> ease = this.add(new EnumSetting<>("Ease", Easing.CubicInOut));
   private final ColorSetting color = this.add(new ColorSetting("Color", new Color(160, 0, 225, 50)));
   private final ColorSetting outlineColor = this.add(new ColorSetting("OutlineColor", new Color(255, 255, 255, 100)));
   private final ColorSetting hitColor = this.add(new ColorSetting("HitColor", new Color(255, 255, 255, 150)));
   private final ColorSetting hitOutlineColor = this.add(new ColorSetting("HitOutlineColor", new Color(255, 255, 255, 150)));
   private final Animation animation = new Animation();
   private final BooleanSetting render = this.add(new BooleanSetting("Render", true));
   private final BooleanSetting deadLock = this.add(new BooleanSetting("DeadLock", true));
   private final SliderSetting stopRange = this.add(
      new SliderSetting(
         "StopRange",
         3.0,
         0.0,
         20.0,
         0.5
      )
   );
   private final BooleanSetting serverPosition = this.add(new BooleanSetting("ServerPosition", true));
   private final BooleanSetting proneOffset = this.add(new BooleanSetting("ProneOffset", true, this.serverPosition::getValue));
   private final SliderSetting predictTicks = this.add(
      new SliderSetting(
         "PredictTicks",
         4.0,
         0.0,
         10.0,
         0.1
      )
   );
   private final SliderSetting passCorrection = this.add(
      new SliderSetting(
         "PassCorrection",
         15.0,
         0.0,
         60.0,
         1.0
      )
   );
   private final FollowerAimController followerAimController = new FollowerAimController();
   private final SliderSetting rotationSpeed = this.add(
      new SliderSetting(
         "RotationSpeed",
         180.0,
         10.0,
         360.0
      )
   );
   private final SliderSetting priority = this.add(
      new SliderSetting("Priority", 5.0, 0.0, 10.0)
   );

   public Follower() {
      super("Follower", Module.Category.Combat);
      this.setChinese("自动追踪");
      INSTANCE = this;
   }

   @Override
   public String getInfo() {
      return this.target == null ? null : this.target.getName().getString();
   }

   public Entity getRenderTarget() {
      return this.isOn() ? this.target : null;
   }

   @Override
   public void onDisable() {
      this.target = null;
      this.followerAimController.reset();
      this.resetState();
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!FlightHooks.suppressAcceleration()) {
         if (!event.isPost()) {
            if (!nullCheck()) {
               if (this.onlyElytraFlight.getValue() && !this.isElytraFlightActive()) {
                  this.target = null;
                  this.followerAimController.reset();
                  this.resetState();
                  return;
               }

               if (this.clientLevel != mc.level) {
                  this.target = null;
                  this.followerAimController.reset();
                  this.resetState();
                  this.clientLevel = mc.level;
               }

               Entity entity = this.target;
               Entity entity2 = this.findBestTarget();
               if (!this.deadLock.getValue() || this.target == null || !this.isValidTarget(this.target) || this.compareCandidates(entity2, this.target) < 0) {
                  this.target = entity2;
               }

               if (entity != this.target) {
                  this.followerAimController.reset();
                  this.resetState();
                  this.clientLevel = mc.level;
               }

               if (this.target != null) {
                  Vec3 vec = this.getTargetPosition(this.target);
                  this.updateDescentState(vec.y);
                  this.followerAimController.sample(vec.x, vec.y, vec.z, mc.level.getGameTime());
                  float[] array = this.computeAimRotation();
                  mc.player.setYRot(array[0]);
                  mc.player.setXRot(array[1]);
               }
            } else {
               this.target = null;
               this.followerAimController.reset();
               this.resetState();
            }
         }
      }
   }

   @EventListener
   public void onLerp(LerpToEvent lerpToEvent) {
      if (this.serverPosition.getValue() && !nullCheck() && lerpToEvent.getEntity() == this.target) {
         this.followerAimController.sample(lerpToEvent.getX(), lerpToEvent.getY(), lerpToEvent.getZ(), mc.level.getGameTime());
      }
   }

   @EventListener
   public void onRotate(RotationEvent event) {
      if (!FlightHooks.suppressAcceleration()) {
         if (!nullCheck() && this.target != null && (!this.onlyElytraFlight.getValue() || this.isElytraFlightActive()) && this.isValidTarget(this.target)) {
            float[] array = this.computeAimRotation();
            event.setStableRotation(array[0], array[1], this.rotationSpeed.getValueFloat(), this.priority.getValueFloat());
         }
      }
   }

   @Override
   public void onRender3D(PoseStack poseStack) {
      if (this.target != null && this.render.getValue()) {
         float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
         this.renderTargetEsp(poseStack, partialTick, this.target);
      }
   }

   private void renderTargetEsp(PoseStack poseStack, float pitch, Entity entity) {
      AABB box = entity.getBoundingBox();
      Vec3 vec = new Vec3(
         MathUtil.interpolate(entity.xo, entity.getX(), pitch), MathUtil.interpolate(entity.yo, entity.getY(), pitch), MathUtil.interpolate(entity.zo, entity.getZ(), pitch)
      );
      AABB box2 = box.move(vec.subtract(entity.position()));
      if (this.serverPosition.getValue()) {
         box2 = this.getTargetBox(entity);
      }

      box2 = box2.inflate(0.0, 0.1, 0.0);
      switch ((Follower.TargetESP)this.renderMode.getValue()) {
         case Fill:
            Render3DUtil.draw3DBox(
               poseStack,
               box2,
               ColorUtil.fadeColor(this.color.getValue(), this.hitColor.getValue(), this.animation.get(0.0, this.animationTime.getValueInt(), this.ease.getValue())),
               ColorUtil.fadeColor(this.outlineColor.getValue(), this.hitOutlineColor.getValue(), this.animation.get(0.0, this.animationTime.getValueInt(), this.ease.getValue())),
               false,
               true
            );
            break;
         case Box:
            Render3DUtil.draw3DBox(
               poseStack,
               box2,
               ColorUtil.fadeColor(this.color.getValue(), this.hitColor.getValue(), this.animation.get(0.0, this.animationTime.getValueInt(), this.ease.getValue())),
               ColorUtil.fadeColor(this.outlineColor.getValue(), this.hitOutlineColor.getValue(), this.animation.get(0.0, this.animationTime.getValueInt(), this.ease.getValue())),
               true,
               true
            );
            break;
         case Jello:
            JelloUtil.drawJello(poseStack, entity, this.color.getValue());
            break;
         case ThunderHack:
            Render3DUtil.drawTargetEsp(poseStack, this.target, this.color.getValue());
      }
   }

   private Entity findBestTarget() {
      Entity entity2 = null;

      for (Entity entity : FlowerClient.THREAD.getEntities()) {
         if (this.isValidCandidate(entity)) {
            if (entity2 == null) {
               entity2 = entity;
            } else {
               int compare = this.compareCandidates(entity, entity2);
               if (compare < 0) {
                  entity2 = entity;
               } else if (compare <= 0) {
                  double distance = mc.player.getEyePosition().distanceTo(this.getTargetPosition(entity));
                  float health = EntityUtil.getHealth(entity);
                  switch ((Follower.Mode)this.mode.getValue()) {
                     case LowestDistance:
                        double bestDistance = mc.player.getEyePosition().distanceTo(this.getTargetPosition(entity2));
                        if (distance < bestDistance) {
                           entity2 = entity;
                        }
                        break;
                     case LowestHealth:
                        float bestHealth = EntityUtil.getHealth(entity2);
                        if (health < bestHealth) {
                           entity2 = entity;
                        } else if (health == bestHealth && distance < mc.player.getEyePosition().distanceTo(this.getTargetPosition(entity2))) {
                           entity2 = entity;
                        }
                  }
               }
            }
         }
      }

      return entity2;
   }

   private boolean isValidCandidate(Entity entity) {
      if (entity == null || entity.isRemoved() || entity.level() != mc.level) {
         return false;
      }

      if (entity instanceof Player targetPlayer) {
         if (targetPlayer == mc.player) {
            return false;
         }

         if (FlowerClient.FRIEND.isFriend(targetPlayer)) {
            return false;
         }

         if (!entity.isAlive()) {
            return false;
         }

         double distance = mc.player.getEyePosition().distanceTo(this.getTargetPosition(entity));
         return !(distance > this.range.getValue());
      } else {
         return false;
      }
   }

   private boolean isValidTarget(Entity entity) {
      if (entity != null && entity.isAlive() && !entity.isRemoved()) {
         if (entity.level() != mc.level) {
            return false;
         } else if (entity instanceof Player targetPlayer) {
            return FlowerClient.FRIEND.isFriend(targetPlayer) ? false : mc.player.getEyePosition().distanceTo(this.getTargetPosition(entity)) <= this.range.getValue();
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private Vec3 getTargetPosition(Entity entity) {
      return this.serverPosition.getValue() ? RemoteEntityPosition.position(entity) : entity.position();
   }

   private boolean isElytraFlightActive() {
      return ElytraFlight.INSTANCE != null && ElytraFlight.INSTANCE.isOn() || ElytraFlightPlus.INSTANCE != null && ElytraFlightPlus.INSTANCE.isOn();
   }

   private int compareCandidates(Entity entity2, Entity entity) {
      if (entity2 == null) {
         return 1;
      }

      if (entity == null) {
         return -1;
      }

      if (this.heightPriority.getValue()) {
         boolean heightRange2 = Math.abs(this.getTargetPosition(entity2).y - mc.player.getY()) <= this.heightRange.getValue();
         boolean heightRange3 = Math.abs(this.getTargetPosition(entity).y - mc.player.getY()) <= this.heightRange.getValue();
         if (heightRange2 != heightRange3) {
            return heightRange2 ? -1 : 1;
         }
      }

      return TargetPriority.compare(entity2, entity);
   }

   private void resetState() {
      this.lastTargetY = Double.NaN;
      this.descending = false;
      this.clientLevel = null;
   }

   private void updateDescentState(double angleIn) {
      if (!this.followDescent.getValue()) {
         this.descending = false;
      } else if (Double.isFinite(this.lastTargetY)) {
         if (angleIn < this.lastTargetY - 0.01) {
            this.descending = true;
         } else if (angleIn > this.lastTargetY + 0.01) {
            this.descending = false;
         }
      }

      this.lastTargetY = angleIn;
      if (mc.player.getY() < angleIn - 0.05) {
         this.descending = false;
      }
   }

   public Double getFlightFollowY() {
      if (this.isOn()
         && !FlightHooks.suppressAcceleration()
         && this.followDescent.getValue()
         && !nullCheck()
         && mc.player.isFallFlying()
         && this.clientLevel == mc.level
         && this.descending
         && this.isValidTarget(this.target)
         && mc.screen == null
         && !mc.options.keyJump.isDown()
         && !mc.options.keyShift.isDown()) {
         double y2 = this.getTargetPosition(this.target).y - mc.player.getY();
         double flightHeightToleranceValue = this.flightHeightTolerance.getValue();
         if (Math.abs(y2) <= flightHeightToleranceValue) {
            return 0.0;
         } else if (y2 > flightHeightToleranceValue) {
            this.descending = false;
            return null;
         } else {
            return FlightProximityController.followVertical(y2, this.descentSpeed.getValue(), flightHeightToleranceValue);
         }
      } else {
         return null;
      }
   }

   public Double getFlightFollowY(double descentSpeed) {
      if (this.isOn()
         && !FlightHooks.suppressAcceleration()
         && !nullCheck()
         && mc.player.isFallFlying()
         && this.clientLevel == mc.level
         && this.isValidTarget(this.target)
         && mc.screen == null
         && !mc.options.keyJump.isDown()
         && !mc.options.keyShift.isDown()) {
         double y2 = this.getTargetPosition(this.target).y - mc.player.getY();
         return FlightProximityController.followVertical(y2, descentSpeed, this.flightHeightTolerance.getValue());
      } else {
         return null;
      }
   }

   private AABB getTargetBox(Entity entity) {
      return this.serverPosition.getValue() ? RemoteEntityPosition.box(entity, this.proneOffset.getValue()) : entity.getBoundingBox();
   }

   private float[] computeAimRotation() {
      Vec3 vec3 = this.getTargetBox(this.target).getCenter();
      Vec3 vec = vec3.subtract(mc.player.getEyePosition());
      FollowerAimController.Motion motion2 = this.followerAimController.motion(mc.level.getGameTime());
      Vec3 vec4 = mc.player.getDeltaMovement();
      double predictTicksValue = FollowerAimController.leadTicks(vec.x, vec.y, vec.z, vec4.x, vec4.y, vec4.z, motion2.x(), motion2.y(), motion2.z(), this.predictTicks.getValue());
      Vec3 vec2 = vec3.add(motion2.x() * predictTicksValue, motion2.y() * predictTicksValue, motion2.z() * predictTicksValue);
      float[] array = this.computeRotationTo(vec2);
      FollowerAimController.Aim aim2 = this.followerAimController
         .aim(
            mc.player.position().distanceTo(this.getTargetPosition(this.target)),
            this.stopRange.getValue(),
            vec.x,
            vec.y,
            vec.z,
            array[0],
            array[1],
            mc.player.getYRot(),
            mc.player.getXRot(),
            this.passCorrection.getValue()
         );
      return new float[]{aim2.yaw(), aim2.pitch()};
   }

   private float[] computeRotationTo(Vec3 vec) {
      Vec3 vec2 = mc.player.getEyePosition();
      double dx = vec.x - vec2.x;
      double dy = vec.y - vec2.y;
      double dz = vec.z - vec2.z;
      double distance = Math.sqrt(dx * dx + dz * dz);
      float yaw = (float)Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
      float pitch = (float)(-Math.toDegrees(Math.atan2(dy, distance)));
      return new float[]{yaw, pitch};
   }

   @Override
   public String flowerConfigClassId() {
      return "Follower";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.mode == setting) {
         return "mode";
      } else if (this.range == setting) {
         return "range";
      } else if (this.heightPriority == setting) {
         return "heightPriority";
      } else if (this.heightRange == setting) {
         return "heightRange";
      } else if (this.followDescent == setting) {
         return "followDescent";
      } else if (this.flightHeightTolerance == setting) {
         return "flightHeightTolerance";
      } else if (this.descentSpeed == setting) {
         return "descentSpeed";
      } else if (this.onlyElytraFlight == setting) {
         return "onlyElytraFlight";
      } else if (this.renderMode == setting) {
         return "renderMode";
      } else if (this.animationTime == setting) {
         return "animationTime";
      } else if (this.ease == setting) {
         return "ease";
      } else if (this.color == setting) {
         return "color";
      } else if (this.outlineColor == setting) {
         return "outlineColor";
      } else if (this.hitColor == setting) {
         return "hitColor";
      } else if (this.hitOutlineColor == setting) {
         return "hitOutlineColor";
      } else if (this.render == setting) {
         return "render";
      } else if (this.deadLock == setting) {
         return "deadLock";
      } else if (this.stopRange == setting) {
         return "stopRange";
      } else if (this.serverPosition == setting) {
         return "serverPosition";
      } else if (this.proneOffset == setting) {
         return "proneOffset";
      } else if (this.predictTicks == setting) {
         return "predictTicks";
      } else if (this.passCorrection == setting) {
         return "passCorrection";
      } else if (this.rotationSpeed == setting) {
         return "rotationSpeed";
      } else {
         return this.priority == setting ? "priority" : super.flowerConfigSettingFieldId(setting);
      }
   }

   @Override
   public LivingEntity evelyn$runtimeTarget() {
      LivingEntity target2 = FlowerPortRuntime.validTarget(this.target);
      return target2 != null ? target2 : super.evelyn$runtimeTarget();
   }

   public enum Mode {
      LowestDistance,
      LowestHealth;
   }

   public enum TargetESP {
      Fill,
      Box,
      Jello,
      ThunderHack;
   }
}
