package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.RotationEvent;
import Evelyn.client.api.utils.combat.TargetPriority;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.core.impl.PotionManager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.visual.module.FlowerPortRuntime;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class CrossbowAim extends Module {
   public static CrossbowAim INSTANCE;
   private Entity target;
   private static final double ARROW_SPEED = 3.15;
   private static final double ARROW_GRAVITY = 0.05;
   private static final double ARROW_DRAG = 0.99;
   private static final int MAX_SIMULATION_TICKS = 120;
   private final EnumSetting<CrossbowAim.Mode> mode = this.add(new EnumSetting<>("Mode", CrossbowAim.Mode.LowestDistance));
   private final SliderSetting range = this.add(
      new SliderSetting(
         "Range", 50.0, 5.0, 100.0
      )
   );
   private final BooleanSetting deadLock = this.add(new BooleanSetting("DeadLock", true));
   private final BooleanSetting ignoreSlowFalling = this.add(new BooleanSetting("IgnoreSlowFalling", false));
   private final BooleanSetting slowFallDebug = this.add(new BooleanSetting("SlowFallDebug", false, () -> this.ignoreSlowFalling.getValue()));
   private final BooleanSetting predict = this.add(new BooleanSetting("Predict", true));
   private final SliderSetting lead = this.add(
      new SliderSetting(
         "Lead",
         100.0,
         0.0,
         100.0,
         1.0
      )
   );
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
   private long lastDebugTime;

   public CrossbowAim() {
      super("CrossbowAim", Module.Category.Combat);
      this.setChinese("连弩自瞄");
      INSTANCE = this;
   }

   @Override
   public String getInfo() {
      return this.target == null ? null : this.target.getName().getString();
   }

   @Override
   public void onDisable() {
      this.target = null;
   }

   private boolean isHoldingCrossbow() {
      return mc.player.getMainHandItem().getItem() instanceof CrossbowItem || mc.player.getOffhandItem().getItem() instanceof CrossbowItem;
   }

   private boolean isBowSpamActive() {
      return Evelyn.client.mod.modules.impl.exploit.BowSpam.INSTANCE != null && Evelyn.client.mod.modules.impl.exploit.BowSpam.INSTANCE.isOn() && this.isHoldingCrossbow();
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!event.isPost() && !nullCheck()) {
         if (!this.isBowSpamActive()) {
            this.target = null;
         } else {
            if (!this.deadLock.getValue() || this.target == null || !this.isTargetStillValid(this.target) || TargetPriority.compare(this.findBestTarget(), this.target) < 0) {
               this.target = this.findBestTarget();
            }

            this.sendSlowFallDebug();
            if (this.target != null) {
               float[] rot = this.computeRotations(this.target);
               if (rot != null) {
                  mc.player.setYRot(rot[0]);
                  mc.player.setXRot(rot[1]);
               }
            }
         }
      }
   }

   @EventListener
   public void onRotate(RotationEvent event) {
      if (!nullCheck() && this.target != null) {
         if (this.isBowSpamActive()) {
            if (!this.isTargetStillValid(this.target)) {
               this.target = null;
            } else {
               float[] rot = this.computeRotations(this.target);
               if (rot != null) {
                  event.setRotation(rot[0], rot[1], this.rotationSpeed.getValueFloat(), this.priority.getValueFloat());
               }
            }
         }
      }
   }

   private float[] computeRotations(Entity target) {
      return this.predict.getValue() ? this.predictRotations(target) : this.computeRotationTo(this.getTargetPoint(target));
   }

   private Entity findBestTarget() {
      Entity bestTarget = null;

      for (Player entity : mc.level.players()) {
         if (this.isValidTarget(entity)) {
            if (bestTarget == null) {
               bestTarget = entity;
            } else if (TargetPriority.compare(entity, bestTarget) < 0) {
               bestTarget = entity;
            } else if (TargetPriority.compare(entity, bestTarget) <= 0) {
               double distance = mc.player.getEyePosition().distanceTo(entity.position());
               float health = EntityUtil.getHealth(entity);
               switch ((CrossbowAim.Mode)this.mode.getValue()) {
                  case LowestDistance:
                     double bestDistance = mc.player.getEyePosition().distanceTo(bestTarget.position());
                     if (distance < bestDistance) {
                        bestTarget = entity;
                     }
                     break;
                  case LowestHealth:
                     float bestHealth = EntityUtil.getHealth(bestTarget);
                     if (health < bestHealth) {
                        bestTarget = entity;
                     } else if (health == bestHealth && distance < mc.player.getEyePosition().distanceTo(bestTarget.position())) {
                        bestTarget = entity;
                     }
               }
            }
         }
      }

      return bestTarget;
   }

   private boolean isValidTarget(Entity entity) {
      if (entity instanceof Player player) {
         if (player == mc.player) {
            return false;
         } else if (FlowerClient.FRIEND.isFriend(player)) {
            return false;
         } else if (this.isSlowFallingIgnored(player)) {
            return false;
         } else {
            return !entity.isAlive() ? false : mc.player.getEyePosition().distanceTo(entity.position()) <= this.range.getValue();
         }
      } else {
         return false;
      }
   }

   private boolean isTargetStillValid(Entity entity) {
      return entity != null && !entity.isRemoved() && this.isValidTarget(entity);
   }

   private boolean isSlowFallingIgnored(Player player) {
      return this.ignoreSlowFalling.getValue()
         && (player.hasEffect(MobEffects.SLOW_FALLING) || FlowerClient.POTION != null && FlowerClient.POTION.hasEffect(player, MobEffects.SLOW_FALLING));
   }

   private void sendSlowFallDebug() {
      if (this.ignoreSlowFalling.getValue() && this.slowFallDebug.getValue() && System.currentTimeMillis() - this.lastDebugTime >= 2000L) {
         this.lastDebugTime = System.currentTimeMillis();
         Player nearest = null;
         double nearestDistance = this.range.getValue() * this.range.getValue();

         for (Player player : mc.level.players()) {
            if (player != mc.player && player.isAlive() && !FlowerClient.FRIEND.isFriend(player)) {
               double distance = mc.player.distanceToSqr(player);
               if (distance <= nearestDistance) {
                  nearest = player;
                  nearestDistance = distance;
               }
            }
         }

         if (nearest != null) {
            PotionManager.EffectInfo effect = FlowerClient.POTION == null ? null : FlowerClient.POTION.getEffect(nearest, MobEffects.SLOW_FALLING);
            this.sendMessage(
               "§7[CrossbowAim] §f最近="
                  + nearest.getName().getString()
                  + " 直接缓降="
                  + nearest.hasEffect(MobEffects.SLOW_FALLING)
                  + " 追踪="
                  + (effect == null ? "无" : effect.source + "/" + effect.remaining + "tick")
                  + " 已锁="
                  + (this.target == null ? "无" : this.target.getName().getString())
            );
         }
      }
   }

   private Vec3 getTargetPoint(Entity entity) {
      Vec3 eyePos = mc.player.getEyePosition();
      AABB box = entity.getBoundingBox();
      double heightOffset = entity instanceof Player
         ? entity.getBbHeight() * 0.5
         : mc.player.getEyeHeight(mc.player.getPose()) * 0.5;
      double targetY = box.minY + heightOffset;
      double closestX = Math.max(box.minX, Math.min(eyePos.x, box.maxX));
      double closestZ = Math.max(box.minZ, Math.min(eyePos.z, box.maxZ));
      return new Vec3(closestX, targetY, closestZ);
   }

   private float[] computeRotationTo(Vec3 vec) {
      Vec3 eyes = mc.player.getEyePosition();
      double diffX = vec.x - eyes.x;
      double diffY = vec.y - eyes.y;
      double diffZ = vec.z - eyes.z;
      double dist = Math.sqrt(diffX * diffX + diffZ * diffZ);
      float yaw = (float)Math.toDegrees(Math.atan2(diffZ, diffX)) - 90.0F;
      float pitch = (float)(-Math.toDegrees(Math.atan2(diffY, dist)));
      return new float[]{yaw, pitch};
   }

   private float[] predictRotations(Entity target) {
      Vec3 start = mc.player.getEyePosition();
      AABB box = target.getBoundingBox();
      Vec3 targetPos = new Vec3(
         (box.minX + box.maxX) / 2.0,
         box.minY + target.getBbHeight() * 0.5,
         (box.minZ + box.maxZ) / 2.0
      );
      Vec3 targetVel = target.getDeltaMovement().scale(this.lead.getValue() / 100.0);
      double dx0 = targetPos.x - start.x;
      double dz0 = targetPos.z - start.z;
      if (dx0 * dx0 + dz0 * dz0 < 1e-06) {
         return new float[]{
            mc.player.getYRot(),
            (float)(targetPos.y > start.y ? -90.0 : 90.0)
         };
      }

      double t = start.distanceTo(targetPos) / 3.15;
      double yaw = 0.0;
      double pitch = 0.0;

      for (int iter = 0; iter < 4; iter++) {
         Vec3 predicted = targetPos.add(targetVel.scale(t));
         double dx = predicted.x - start.x;
         double dz = predicted.z - start.z;
         if (dx * dx + dz * dz < 1e-06) {
            return new float[]{
               mc.player.getYRot(),
               (float)(predicted.y > start.y ? -90.0 : 90.0)
            };
         }

         yaw = Math.toDegrees(Math.atan2(dz, dx)) - 90.0;
         double lo = -90.0;
         double hi = 90.0;

         for (int b = 0; b < 30; b++) {
            double m1 = lo + (hi - lo) / 3.0;
            double m2 = hi - (hi - lo) / 3.0;
            if (this.simulateArrow(start, yaw, m1, targetPos, targetVel)[0] < this.simulateArrow(start, yaw, m2, targetPos, targetVel)[0]) {
               hi = m2;
            } else {
               lo = m1;
            }
         }

         pitch = (lo + hi) / 2.0;
         t = this.simulateArrow(start, yaw, pitch, targetPos, targetVel)[1];
      }

      return new float[]{(float)yaw, (float)pitch};
   }

   private double[] simulateArrow(Vec3 start, double yawDeg, double pitchDeg, Vec3 targetPos, Vec3 targetVel) {
      double yawR = Math.toRadians(yawDeg);
      double pitchR = Math.toRadians(pitchDeg);
      double vx = -Math.sin(yawR) * Math.cos(pitchR) * 3.15;
      double vy = -Math.sin(pitchR) * 3.15;
      double vz = Math.cos(yawR) * Math.cos(pitchR) * 3.15;
      double px = start.x;
      double py = start.y;
      double pz = start.z;
      double bestDist = 1.7976931348623157e+308;
      double bestTick = 0.0;

      for (int tick = 0; tick < 120; tick++) {
         px += vx;
         py += vy;
         pz += vz;
         vx *= 0.99;
         vy *= 0.99;
         vz *= 0.99;
         vy -= 0.05;
         double tx = targetPos.x + targetVel.x * tick;
         double ty = targetPos.y + targetVel.y * tick;
         double tz = targetPos.z + targetVel.z * tick;
         double dx = px - tx;
         double dy = py - ty;
         double dz = pz - tz;
         double dist = dx * dx + dy * dy + dz * dz;
         if (dist < bestDist) {
            bestDist = dist;
            bestTick = tick;
         }
      }

      return new double[]{bestDist, bestTick};
   }

   @Override
   public String flowerConfigClassId() {
      return "CrossbowAim";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.mode == setting) {
         return "mode";
      } else if (this.range == setting) {
         return "range";
      } else if (this.deadLock == setting) {
         return "deadLock";
      } else if (this.ignoreSlowFalling == setting) {
         return "ignoreSlowFalling";
      } else if (this.slowFallDebug == setting) {
         return "slowFallDebug";
      } else if (this.predict == setting) {
         return "predict";
      } else if (this.lead == setting) {
         return "lead";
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
}
