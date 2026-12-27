package Evelyn.client.mod.modules.impl.render.knife;

import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class KnifeBody {
   private static final String[] SIDES = new String[]{"f", "fr", "r", "br", "b", "bl", "l", "fl"};
   private static final double FADE = 0.15;
   private static final int ROW = 270;
   private static final float PIXELS = 16.4F;
   private final float[] walk = new float[270];
   private final float[] walkFrom = new float[270];
   private final float[] fight = new float[270];
   private final float[] fightFrom = new float[270];
   private final Vector3f[] at = KnifeMotion.vectors();
   private final Quaternionf[] turn = KnifeMotion.turns();
   private String clip = "";
   private String fightClip = "";
   private double clipTime;
   private double clipFade = Double.NEGATIVE_INFINITY;
   private double fightFade = Double.NEGATIVE_INFINITY;
   private double fightElapsed;
   private double last = Double.NEGATIVE_INFINITY;
   private float forward;
   private float right;
   private float spin;
   private float facing;
   private double air;
   private double landed = Double.NEGATIVE_INFINITY;
   private boolean inAir;
   private final float[] own = new float[2];

   static boolean possible(AbstractClientPlayer player, AvatarRenderState avatarRenderState) {
      return !avatarRenderState.isPassenger
         && !avatarRenderState.isSpectator
         && !avatarRenderState.isFallFlying
         && !avatarRenderState.isAutoSpinAttack
         && !avatarRenderState.isBaby
         && !avatarRenderState.isVisuallySwimming
         && avatarRenderState.swimAmount <= 0.0F
         && avatarRenderState.deathTime <= 0.0F
         && avatarRenderState.bedOrientation == null
         && (avatarRenderState.pose == Pose.STANDING || avatarRenderState.pose == Pose.CROUCHING)
         && !player.isSleeping();
   }

   KnifeStance pose(KnifeMotion knifeMotion, AbstractClientPlayer player, AvatarRenderState avatarRenderState, boolean moving, KnifeBody.Action action2, double time) {
      double deltaTime = time - this.last;
      boolean discontinuous = deltaTime < 0.0 || deltaTime > 0.5;
      if (discontinuous) {
         this.clip = "";
         this.fightClip = "";
         this.forward = this.right = this.spin = 0.0F;
         this.facing = avatarRenderState.bodyRot;
         this.inAir = false;
         deltaTime = 0.0;
      }

      this.last = time;
      boolean leftHanded = avatarRenderState.mainArm == HumanoidArm.LEFT;
      this.measure(player, avatarRenderState, deltaTime, time, leftHanded);
      String text2 = moving ? this.choose(knifeMotion, player, avatarRenderState, time) : (avatarRenderState.isCrouching ? "common/crouch" : "common/idle");
      boolean contains2 = !text2.contains("enter") && !text2.contains("land");
      if (!text2.equals(this.clip)) {
         double oldDuration = knifeMotion.clips.seconds(this.clip);
         boolean strideTransition = isStride(this.clip) && isStride(text2) && oldDuration > 0.0;
         this.clipTime = strideTransition ? this.clipTime % oldDuration / oldDuration * knifeMotion.clips.seconds(text2) : 0.0;
         System.arraycopy(this.walk, 0, this.walkFrom, 0, 270);
         this.clipFade = this.clip.isEmpty() ? Double.NEGATIVE_INFINITY : time;
         this.clip = text2;
      } else {
         this.clipTime += deltaTime;
      }

      knifeMotion.clips.sample(this.clip, this.clipTime, contains2, this.walk);
      ease(this.walkFrom, this.walk, (time - this.clipFade) / 0.15);
      String text = action2 == null ? "" : action(knifeMotion, action2);
      if (!text.equals(this.fightClip) || action2 != null && action2.elapsed < this.fightElapsed - 0.05 && !text.endsWith("idle_pose")) {
         System.arraycopy(this.fight, 0, this.fightFrom, 0, 270);
         this.fightFade = discontinuous ? Double.NEGATIVE_INFINITY : time;
         this.fightClip = text;
      }

      this.fightElapsed = action2 == null ? 0.0 : action2.elapsed;
      if (text.isEmpty()) {
         System.arraycopy(this.walk, 0, this.fight, 0, 270);
      } else {
         knifeMotion.clips.sample(text, this.fightElapsed, false, this.fight);
      }

      ease(this.fightFrom, this.fight, (time - this.fightFade) / 0.15);
      float[] array = (float[])this.walk.clone();
      byte overlayStart = 30;
      System.arraycopy(this.fight, overlayStart, array, overlayStart, 190 - overlayStart);
      knifeMotion.place(array, this.at, this.turn);
      this.arms(avatarRenderState, action2 != null, action2 != null && action2.clip.contains("inspect"), discontinuous ? 1.0F : (float)Math.min(1.0, deltaTime * 12.0));
      return this.fit(knifeMotion, avatarRenderState, leftHanded, action2 != null);
   }

   private static boolean isStride(String text) {
      return text.contains("walk_") || text.contains("run_") && !text.contains("jump") || text.contains("sprint_");
   }

   private static void ease(float[] array, float[] array2, double progress) {
      if (progress >= 0.0 && progress < 1.0) {
         float weight = (float)(progress * progress * (3.0 - 2.0 * progress));
         KnifeClips.mix(array, 0, array2, 0, weight, array2, 27);
      }
   }

   private void measure(AbstractClientPlayer player, AvatarRenderState avatarRenderState, double deltaTime, double time, boolean leftHanded) {
      if (!(deltaTime <= 0.0)) {
         double x = (player.getX() - player.xo) * 20.0;
         double z = (player.getZ() - player.zo) * 20.0;
         float bodyRad = avatarRenderState.bodyRot * (float) (Math.PI / 180.0);
         float sinYaw = Mth.sin(bodyRad);
         float cosYaw = Mth.cos(bodyRad);
         float smoothing = (float)(1.0 - Math.exp(-deltaTime * 14.0));
         this.forward = this.forward + ((float)(-x * sinYaw + z * cosYaw) - this.forward) * smoothing;
         this.right = this.right + ((float)(-x * cosYaw - z * sinYaw) * (leftHanded ? -1.0F : 1.0F) - this.right) * smoothing;
         float yawDelta = Mth.wrapDegrees(avatarRenderState.bodyRot - this.facing) * (leftHanded ? -1.0F : 1.0F);
         this.facing = avatarRenderState.bodyRot;
         this.spin = this.spin + ((float)(yawDelta / deltaTime) - this.spin) * smoothing;
         boolean airborne = !player.onGround() && !player.isInWater() && !player.onClimbable() && !player.getAbilities().flying;
         if (airborne && !this.inAir) {
            this.air = time;
         } else if (!airborne && this.inAir && time - this.air > 0.25) {
            this.landed = time;
         }

         this.inAir = airborne;
      }
   }

   private String choose(KnifeMotion knifeMotion, AbstractClientPlayer player, AvatarRenderState avatarRenderState, double time) {
      float distance = (float)Math.hypot(this.forward, this.right);
      int directionIndex = Math.floorMod(Math.round((float)Math.toDegrees(Math.atan2(this.right, this.forward)) / 45.0F), 8);
      String text3 = SIDES[directionIndex];
      if (player.isInWater()) {
         return either(knifeMotion, distance > 0.6F ? "common/swim_" + text3 : (player.isUnderWater() ? "common/underwater_idle" : "common/swim_idle"), "common/idle");
      }

      if (this.inAir && time - this.air > 0.1) {
         String text2 = distance > 2.5F ? "common/run_jump_" : "common/jump_";
         return either(knifeMotion, time - this.air < 0.1 + knifeMotion.clips.seconds(text2 + "enter") ? text2 + "enter" : text2 + "loop", "common/jump_loop");
      }

      if (avatarRenderState.isCrouching) {
         return distance > 0.3F ? either(knifeMotion, "common/crouch_walk_" + text3, "common/crouch_walk_f") : "common/crouch";
      }

      if (distance < 0.35F) {
         if (time - this.landed < 0.3) {
            return either(knifeMotion, "common/jump_land", "common/idle");
         } else {
            return Math.abs(this.spin) > 80.0F ? either(knifeMotion, this.spin > 0.0F ? "common/turn_right" : "common/turn_left", "common/idle") : "common/idle";
         }
      } else {
         if (player.isSprinting() && this.forward > 1.5F) {
            return either(knifeMotion, "common/sprint_" + (directionIndex == 0 ? "f" : (directionIndex < 4 ? "fr" : "fl")), "common/sprint_f");
         }

         String text = distance > 2.4F ? "common/run_" : "common/walk_";
         return either(knifeMotion, text + text3, text + "f");
      }
   }

   private static String either(KnifeMotion knifeMotion, String text2, String text) {
      return knifeMotion.clips.has(text2) ? text2 : text;
   }

   private static String action(KnifeMotion knifeMotion, KnifeBody.Action action2) {
      boolean isSheathed = action2.clip.startsWith("sheathed_");
      String text3 = isSheathed ? action2.clip.substring(9) : action2.clip;

      for (String text : new String[]{isSheathed ? "sheathed" : "drawn", "normal"}) {
         String text4 = action2.folder + "/" + text + "/";
         if (text3.startsWith("attack") || text3.startsWith("equip")) {
            String text2 = text4 + text3;
            if (!knifeMotion.clips.has(text2) && text3.equals("equip_special")) {
               text2 = text4 + "equip";
            }

            if (knifeMotion.clips.has(text2) && action2.elapsed < knifeMotion.clips.seconds(text2)) {
               return text2;
            }
         }

         if (knifeMotion.clips.has(text4 + "idle_pose")) {
            return text4 + "idle_pose";
         }
      }

      return "";
   }

   private void arms(AvatarRenderState avatarRenderState, boolean hasAction, boolean inspecting, float blend) {
      for (int index = 0; index < 2; index++) {
         HumanoidArm humanoidArm = index == 0 ? HumanoidArm.RIGHT : HumanoidArm.LEFT;
         boolean isMainArm = humanoidArm == avatarRenderState.mainArm;
         ArmPose armPose = humanoidArm == HumanoidArm.RIGHT ? avatarRenderState.rightArmPose : avatarRenderState.leftArmPose;
         boolean usingMainItem = avatarRenderState.isUsingItem && avatarRenderState.useItemHand == InteractionHand.MAIN_HAND == isMainArm;
         float targetWeight = 0.0F;
         if (inspecting) {
            targetWeight = 0.0F;
         } else if (!usingMainItem && (armPose == null || armPose == ArmPose.EMPTY || armPose == ArmPose.ITEM)) {
            if (avatarRenderState.attackTime > 0.0F && avatarRenderState.attackArm == humanoidArm && (!hasAction || !isMainArm)) {
               targetWeight = Math.min(1.0F, 4.0F * Mth.sin(avatarRenderState.attackTime * (float) Math.PI));
            }
         } else {
            targetWeight = 1.0F;
         }

         this.own[index] = this.own[index] + (targetWeight - this.own[index]) * blend;
         if (this.own[index] < 0.01F) {
            this.own[index] = 0.0F;
         }
      }
   }

   private KnifeStance fit(KnifeMotion knifeMotion, AvatarRenderState avatarRenderState, boolean leftHanded, boolean hasAction) {
      KnifeStance knifeStance = new KnifeStance();
      Vector3f vector3f4 = this.way(11, 1, leftHanded);
      Vector3f vector3f5 = this.way(6, 14, leftHanded);
      if (leftHanded) {
         vector3f5.negate();
      }

      knifeStance.body.set(frame(vector3f4, vector3f5));
      Vector3f vector3f = this.spot(1, leftHanded);
      knifeStance.top.set(Mth.clamp(vector3f.x * 16.4F, -5.0F, 5.0F), 0.0F, Mth.clamp(vector3f.z * 16.4F, -5.0F, 5.0F)).sub(vector3f4.x * 12.0F, 0.0F, vector3f4.z * 12.0F);
      knifeStance.joint[0].set(-5.0F, 2.0F, 0.0F);
      knifeStance.joint[1].set(5.0F, 2.0F, 0.0F);
      knifeStance.joint[2].set(-1.9F, 12.0F, 0.0F);
      knifeStance.joint[3].set(1.9F, 12.0F, 0.0F);

      for (Vector3f vector3f3 : knifeStance.joint) {
         knifeStance.body.transform(vector3f3).add(knifeStance.top);
      }

      int mainArmIndex = leftHanded ? 1 : 0;
      int mainLegIndex = leftHanded ? 3 : 2;
      this.arm(knifeStance, mainArmIndex, 6, 7, 8, leftHanded);
      this.arm(knifeStance, 1 - mainArmIndex, 14, 15, 16, leftHanded);
      Vector3f vector3f7 = this.way(23, 19, leftHanded);
      if (leftHanded) {
         vector3f7.negate();
      }

      this.leg(knifeStance, mainLegIndex, 23, 24, 25, vector3f7, leftHanded);
      this.leg(knifeStance, 5 - mainLegIndex, 19, 20, 21, vector3f7, leftHanded);
      float lowestSole = Math.max(sole(knifeStance, 2), sole(knifeStance, 3));
      float inAir2 = this.inAir ? 0.0F : Mth.clamp(Math.min(this.at[22].y, this.at[26].y) - knifeMotion.ground, 0.0F, 0.3F) * 16.4F;
      float heightOffset = 24.0F - lowestSole - inAir2 - (avatarRenderState.isCrouching ? 2.13F : 0.0F);
      knifeStance.top.y += heightOffset;

      for (Vector3f vector3f6 : knifeStance.joint) {
         vector3f6.y += heightOffset;
      }

      System.arraycopy(this.own, 0, knifeStance.own, 0, 2);
      if (hasAction) {
         Quaternionf quaternionf2 = new Quaternionf(knifeStance.upper[mainArmIndex]).mul(knifeStance.lower[mainArmIndex]);
         float sideSign = mainArmIndex == 0 ? -1.0F : 1.0F;
         Vector3f vector3f2 = knifeStance.upper[mainArmIndex]
            .transform(new Vector3f(sideSign, 4.0F, 0.0F))
            .add(knifeStance.joint[mainArmIndex])
            .add(quaternionf2.transform(new Vector3f(0.0F, 5.0F, 0.0F)));
         Quaternionf quaternionf = this.turn[9];
         knifeStance.knife = new Matrix4f().translation(vector3f2.x / 16.0F, vector3f2.y / 16.0F, vector3f2.z / 16.0F).scale(leftHanded ? -1.0F : 1.0F, -1.0F, -1.0F).rotate(quaternionf);
         knifeStance.knifeArm = avatarRenderState.mainArm;
      }

      return knifeStance;
   }

   private Vector3f spot(int index, boolean leftHanded) {
      Vector3f vector3f = this.at[index];
      return new Vector3f(leftHanded ? -vector3f.x : vector3f.x, -vector3f.y, -vector3f.z);
   }

   private Vector3f way(int fromIndex, int toIndex, boolean leftHanded) {
      Vector3f vector3f = this.spot(toIndex, leftHanded).sub(this.spot(fromIndex, leftHanded));
      return vector3f.lengthSquared() < 1.0E-8F ? new Vector3f(0.0F, 1.0F, 0.0F) : vector3f.normalize();
   }

   private static Quaternionf frame(Vector3f vector3f2, Vector3f vector3f3) {
      Vector3f vector3f = new Vector3f(vector3f3).fma(-vector3f3.dot(vector3f2), vector3f2);
      if (vector3f.lengthSquared() < 1.0E-4F) {
         vector3f.set(0.0F, vector3f2.z, -vector3f2.y);
      }

      vector3f.normalize();
      Vector3f vector3f4 = vector3f.cross(vector3f2, new Vector3f());
      return new Matrix3f(vector3f, vector3f2, vector3f4).getNormalizedRotation(new Quaternionf());
   }

   private void arm(KnifeStance knifeStance, int armIndex, int fromJoint, int midJoint, int endJoint, boolean leftHanded) {
      Quaternionf quaternionf = towards(knifeStance.body, this.way(fromJoint, midJoint, leftHanded));
      Quaternionf quaternionf2 = towards(quaternionf, this.way(midJoint, endJoint, leftHanded));
      knifeStance.upper[armIndex].set(quaternionf);
      quaternionf.conjugate(knifeStance.lower[armIndex]).mul(quaternionf2);
   }

   private static Quaternionf towards(Quaternionf quaternionf, Vector3f vector3f) {
      Vector3f vector3f2 = quaternionf.transform(new Vector3f(0.0F, 1.0F, 0.0F));
      return new Quaternionf().rotationTo(vector3f2, vector3f).mul(quaternionf);
   }

   private void leg(KnifeStance knifeStance, int legIndex, int fromJoint, int midJoint, int endJoint, Vector3f vector3f, boolean leftHanded) {
      Quaternionf quaternionf2 = frame(this.way(fromJoint, midJoint, leftHanded), vector3f);
      Quaternionf quaternionf = frame(this.way(midJoint, endJoint, leftHanded), vector3f);
      knifeStance.upper[legIndex].set(quaternionf2);
      quaternionf2.conjugate(knifeStance.lower[legIndex]).mul(quaternionf);
   }

   private static float sole(KnifeStance knifeStance, int legIndex) {
      Quaternionf quaternionf = new Quaternionf(knifeStance.upper[legIndex]).mul(knifeStance.lower[legIndex]);
      Vector3f vector3f = knifeStance.upper[legIndex].transform(new Vector3f(0.0F, 6.0F, 0.0F)).add(knifeStance.joint[legIndex]);
      float lowestY = -Float.MAX_VALUE;

      for (int index = 0; index < 4; index++) {
         lowestY = Math.max(lowestY, quaternionf.transform(new Vector3f((index & 1) == 0 ? 2.0F : -2.0F, 6.0F, (index & 2) == 0 ? 2.0F : -2.0F)).y);
      }

      return vector3f.y + lowestY;
   }

   record Action(String folder, String clip, double elapsed) {
   }
}
