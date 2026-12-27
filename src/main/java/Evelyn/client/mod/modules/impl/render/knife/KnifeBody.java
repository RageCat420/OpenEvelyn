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

   KnifeStance pose(KnifeMotion knifeMotion, AbstractClientPlayer player, AvatarRenderState avatarRenderState, boolean var4, KnifeBody.Action action2, double var6) {
      double var8 = var6 - this.last;
      boolean var10 = var8 < 0.0 || var8 > 0.5;
      if (var10) {
         this.clip = "";
         this.fightClip = "";
         this.forward = this.right = this.spin = 0.0F;
         this.facing = avatarRenderState.bodyRot;
         this.inAir = false;
         var8 = 0.0;
      }

      this.last = var6;
      boolean var11 = avatarRenderState.mainArm == HumanoidArm.LEFT;
      this.measure(player, avatarRenderState, var8, var6, var11);
      String text2 = var4 ? this.choose(knifeMotion, player, avatarRenderState, var6) : (avatarRenderState.isCrouching ? "common/crouch" : "common/idle");
      boolean var13 = !text2.contains("enter") && !text2.contains("land");
      if (!text2.equals(this.clip)) {
         double var14 = knifeMotion.clips.seconds(this.clip);
         boolean var16 = isStride(this.clip) && isStride(text2) && var14 > 0.0;
         this.clipTime = var16 ? this.clipTime % var14 / var14 * knifeMotion.clips.seconds(text2) : 0.0;
         System.arraycopy(this.walk, 0, this.walkFrom, 0, 270);
         this.clipFade = this.clip.isEmpty() ? Double.NEGATIVE_INFINITY : var6;
         this.clip = text2;
      } else {
         this.clipTime += var8;
      }

      knifeMotion.clips.sample(this.clip, this.clipTime, var13, this.walk);
      ease(this.walkFrom, this.walk, (var6 - this.clipFade) / 0.15);
      String text = action2 == null ? "" : action(knifeMotion, action2);
      if (!text.equals(this.fightClip) || action2 != null && action2.elapsed < this.fightElapsed - 0.05 && !text.endsWith("idle_pose")) {
         System.arraycopy(this.fight, 0, this.fightFrom, 0, 270);
         this.fightFade = var10 ? Double.NEGATIVE_INFINITY : var6;
         this.fightClip = text;
      }

      this.fightElapsed = action2 == null ? 0.0 : action2.elapsed;
      if (text.isEmpty()) {
         System.arraycopy(this.walk, 0, this.fight, 0, 270);
      } else {
         knifeMotion.clips.sample(text, this.fightElapsed, false, this.fight);
      }

      ease(this.fightFrom, this.fight, (var6 - this.fightFade) / 0.15);
      float[] array = (float[])this.walk.clone();
      byte var18 = 30;
      System.arraycopy(this.fight, var18, array, var18, 190 - var18);
      knifeMotion.place(array, this.at, this.turn);
      this.arms(avatarRenderState, action2 != null, action2 != null && action2.clip.contains("inspect"), var10 ? 1.0F : (float)Math.min(1.0, var8 * 12.0));
      return this.fit(knifeMotion, avatarRenderState, var11, action2 != null);
   }

   private static boolean isStride(String text) {
      return text.contains("walk_") || text.contains("run_") && !text.contains("jump") || text.contains("sprint_");
   }

   private static void ease(float[] array, float[] array2, double var2) {
      if (var2 >= 0.0 && var2 < 1.0) {
         float var4 = (float)(var2 * var2 * (3.0 - 2.0 * var2));
         KnifeClips.mix(array, 0, array2, 0, var4, array2, 27);
      }
   }

   private void measure(AbstractClientPlayer player, AvatarRenderState avatarRenderState, double var3, double var5, boolean var7) {
      if (!(var3 <= 0.0)) {
         double var8 = (player.getX() - player.xo) * 20.0;
         double var10 = (player.getZ() - player.zo) * 20.0;
         float var12 = avatarRenderState.bodyRot * (float) (Math.PI / 180.0);
         float var13 = Mth.sin(var12);
         float var14 = Mth.cos(var12);
         float var15 = (float)(1.0 - Math.exp(-var3 * 14.0));
         this.forward = this.forward + ((float)(-var8 * var13 + var10 * var14) - this.forward) * var15;
         this.right = this.right + ((float)(-var8 * var14 - var10 * var13) * (var7 ? -1.0F : 1.0F) - this.right) * var15;
         float var16 = Mth.wrapDegrees(avatarRenderState.bodyRot - this.facing) * (var7 ? -1.0F : 1.0F);
         this.facing = avatarRenderState.bodyRot;
         this.spin = this.spin + ((float)(var16 / var3) - this.spin) * var15;
         boolean var17 = !player.onGround() && !player.isInWater() && !player.onClimbable() && !player.getAbilities().flying;
         if (var17 && !this.inAir) {
            this.air = var5;
         } else if (!var17 && this.inAir && var5 - this.air > 0.25) {
            this.landed = var5;
         }

         this.inAir = var17;
      }
   }

   private String choose(KnifeMotion knifeMotion, AbstractClientPlayer player, AvatarRenderState avatarRenderState, double var4) {
      float var6 = (float)Math.hypot(this.forward, this.right);
      int var7 = Math.floorMod(Math.round((float)Math.toDegrees(Math.atan2(this.right, this.forward)) / 45.0F), 8);
      String text3 = SIDES[var7];
      if (player.isInWater()) {
         return either(knifeMotion, var6 > 0.6F ? "common/swim_" + text3 : (player.isUnderWater() ? "common/underwater_idle" : "common/swim_idle"), "common/idle");
      }

      if (this.inAir && var4 - this.air > 0.1) {
         String text2 = var6 > 2.5F ? "common/run_jump_" : "common/jump_";
         return either(knifeMotion, var4 - this.air < 0.1 + knifeMotion.clips.seconds(text2 + "enter") ? text2 + "enter" : text2 + "loop", "common/jump_loop");
      }

      if (avatarRenderState.isCrouching) {
         return var6 > 0.3F ? either(knifeMotion, "common/crouch_walk_" + text3, "common/crouch_walk_f") : "common/crouch";
      }

      if (var6 < 0.35F) {
         if (var4 - this.landed < 0.3) {
            return either(knifeMotion, "common/jump_land", "common/idle");
         } else {
            return Math.abs(this.spin) > 80.0F ? either(knifeMotion, this.spin > 0.0F ? "common/turn_right" : "common/turn_left", "common/idle") : "common/idle";
         }
      } else {
         if (player.isSprinting() && this.forward > 1.5F) {
            return either(knifeMotion, "common/sprint_" + (var7 == 0 ? "f" : (var7 < 4 ? "fr" : "fl")), "common/sprint_f");
         }

         String text = var6 > 2.4F ? "common/run_" : "common/walk_";
         return either(knifeMotion, text + text3, text + "f");
      }
   }

   private static String either(KnifeMotion knifeMotion, String text2, String text) {
      return knifeMotion.clips.has(text2) ? text2 : text;
   }

   private static String action(KnifeMotion knifeMotion, KnifeBody.Action action2) {
      boolean var2 = action2.clip.startsWith("sheathed_");
      String text3 = var2 ? action2.clip.substring(9) : action2.clip;

      for (String text : new String[]{var2 ? "sheathed" : "drawn", "normal"}) {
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

   private void arms(AvatarRenderState avatarRenderState, boolean var2, boolean var3, float var4) {
      for (int index = 0; index < 2; index++) {
         HumanoidArm humanoidArm = index == 0 ? HumanoidArm.RIGHT : HumanoidArm.LEFT;
         boolean var7 = humanoidArm == avatarRenderState.mainArm;
         ArmPose armPose = humanoidArm == HumanoidArm.RIGHT ? avatarRenderState.rightArmPose : avatarRenderState.leftArmPose;
         boolean var9 = avatarRenderState.isUsingItem && avatarRenderState.useItemHand == InteractionHand.MAIN_HAND == var7;
         float var10 = 0.0F;
         if (var3) {
            var10 = 0.0F;
         } else if (!var9 && (armPose == null || armPose == ArmPose.EMPTY || armPose == ArmPose.ITEM)) {
            if (avatarRenderState.attackTime > 0.0F && avatarRenderState.attackArm == humanoidArm && (!var2 || !var7)) {
               var10 = Math.min(1.0F, 4.0F * Mth.sin(avatarRenderState.attackTime * (float) Math.PI));
            }
         } else {
            var10 = 1.0F;
         }

         this.own[index] = this.own[index] + (var10 - this.own[index]) * var4;
         if (this.own[index] < 0.01F) {
            this.own[index] = 0.0F;
         }
      }
   }

   private KnifeStance fit(KnifeMotion knifeMotion, AvatarRenderState avatarRenderState, boolean var3, boolean var4) {
      KnifeStance knifeStance = new KnifeStance();
      Vector3f vector3f4 = this.way(11, 1, var3);
      Vector3f vector3f5 = this.way(6, 14, var3);
      if (var3) {
         vector3f5.negate();
      }

      knifeStance.body.set(frame(vector3f4, vector3f5));
      Vector3f vector3f = this.spot(1, var3);
      knifeStance.top.set(Mth.clamp(vector3f.x * 16.4F, -5.0F, 5.0F), 0.0F, Mth.clamp(vector3f.z * 16.4F, -5.0F, 5.0F)).sub(vector3f4.x * 12.0F, 0.0F, vector3f4.z * 12.0F);
      knifeStance.joint[0].set(-5.0F, 2.0F, 0.0F);
      knifeStance.joint[1].set(5.0F, 2.0F, 0.0F);
      knifeStance.joint[2].set(-1.9F, 12.0F, 0.0F);
      knifeStance.joint[3].set(1.9F, 12.0F, 0.0F);

      for (Vector3f vector3f3 : knifeStance.joint) {
         knifeStance.body.transform(vector3f3).add(knifeStance.top);
      }

      int var19 = var3 ? 1 : 0;
      int var20 = var3 ? 3 : 2;
      this.arm(knifeStance, var19, 6, 7, 8, var3);
      this.arm(knifeStance, 1 - var19, 14, 15, 16, var3);
      Vector3f vector3f7 = this.way(23, 19, var3);
      if (var3) {
         vector3f7.negate();
      }

      this.leg(knifeStance, var20, 23, 24, 25, vector3f7, var3);
      this.leg(knifeStance, 5 - var20, 19, 20, 21, vector3f7, var3);
      float var22 = Math.max(sole(knifeStance, 2), sole(knifeStance, 3));
      float var13 = this.inAir ? 0.0F : Mth.clamp(Math.min(this.at[22].y, this.at[26].y) - knifeMotion.ground, 0.0F, 0.3F) * 16.4F;
      float var14 = 24.0F - var22 - var13 - (avatarRenderState.isCrouching ? 2.13F : 0.0F);
      knifeStance.top.y += var14;

      for (Vector3f vector3f6 : knifeStance.joint) {
         vector3f6.y += var14;
      }

      System.arraycopy(this.own, 0, knifeStance.own, 0, 2);
      if (var4) {
         Quaternionf quaternionf2 = new Quaternionf(knifeStance.upper[var19]).mul(knifeStance.lower[var19]);
         float var24 = var19 == 0 ? -1.0F : 1.0F;
         Vector3f vector3f2 = knifeStance.upper[var19]
            .transform(new Vector3f(var24, 4.0F, 0.0F))
            .add(knifeStance.joint[var19])
            .add(quaternionf2.transform(new Vector3f(0.0F, 5.0F, 0.0F)));
         Quaternionf quaternionf = this.turn[9];
         knifeStance.knife = new Matrix4f().translation(vector3f2.x / 16.0F, vector3f2.y / 16.0F, vector3f2.z / 16.0F).scale(var3 ? -1.0F : 1.0F, -1.0F, -1.0F).rotate(quaternionf);
         knifeStance.knifeArm = avatarRenderState.mainArm;
      }

      return knifeStance;
   }

   private Vector3f spot(int var1, boolean var2) {
      Vector3f vector3f = this.at[var1];
      return new Vector3f(var2 ? -vector3f.x : vector3f.x, -vector3f.y, -vector3f.z);
   }

   private Vector3f way(int var1, int var2, boolean var3) {
      Vector3f vector3f = this.spot(var2, var3).sub(this.spot(var1, var3));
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

   private void arm(KnifeStance knifeStance, int var2, int var3, int var4, int var5, boolean var6) {
      Quaternionf quaternionf = towards(knifeStance.body, this.way(var3, var4, var6));
      Quaternionf quaternionf2 = towards(quaternionf, this.way(var4, var5, var6));
      knifeStance.upper[var2].set(quaternionf);
      quaternionf.conjugate(knifeStance.lower[var2]).mul(quaternionf2);
   }

   private static Quaternionf towards(Quaternionf quaternionf, Vector3f vector3f) {
      Vector3f vector3f2 = quaternionf.transform(new Vector3f(0.0F, 1.0F, 0.0F));
      return new Quaternionf().rotationTo(vector3f2, vector3f).mul(quaternionf);
   }

   private void leg(KnifeStance knifeStance, int var2, int var3, int var4, int var5, Vector3f vector3f, boolean var7) {
      Quaternionf quaternionf2 = frame(this.way(var3, var4, var7), vector3f);
      Quaternionf quaternionf = frame(this.way(var4, var5, var7), vector3f);
      knifeStance.upper[var2].set(quaternionf2);
      quaternionf2.conjugate(knifeStance.lower[var2]).mul(quaternionf);
   }

   private static float sole(KnifeStance knifeStance, int var1) {
      Quaternionf quaternionf = new Quaternionf(knifeStance.upper[var1]).mul(knifeStance.lower[var1]);
      Vector3f vector3f = knifeStance.upper[var1].transform(new Vector3f(0.0F, 6.0F, 0.0F)).add(knifeStance.joint[var1]);
      float var4 = -Float.MAX_VALUE;

      for (int index = 0; index < 4; index++) {
         var4 = Math.max(var4, quaternionf.transform(new Vector3f((index & 1) == 0 ? 2.0F : -2.0F, 6.0F, (index & 2) == 0 ? 2.0F : -2.0F)).y);
      }

      return vector3f.y + var4;
   }

   record Action(String folder, String clip, double elapsed) {
   }
}
