package Evelyn.client.mod.modules.impl.render.knife;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class KnifeStance {
   static final int RIGHT_ARM = 0;
   static final int LEFT_ARM = 1;
   static final int RIGHT_LEG = 2;
   static final int LEFT_LEG = 3;
   final Vector3f top = new Vector3f();
   final Quaternionf body = new Quaternionf();
   final Vector3f[] joint = new Vector3f[]{new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
   final Quaternionf[] upper = new Quaternionf[]{new Quaternionf(), new Quaternionf(), new Quaternionf(), new Quaternionf()};
   final Quaternionf[] lower = new Quaternionf[]{new Quaternionf(), new Quaternionf(), new Quaternionf(), new Quaternionf()};
   final float[] own = new float[2];
   Matrix4f knife;
   HumanoidArm knifeArm = HumanoidArm.RIGHT;

   void apply(HumanoidModel<?> humanoidModel) {
      humanoidModel.head.setPos(this.top.x, this.top.y, this.top.z);
      humanoidModel.body.setPos(this.top.x, this.top.y, this.top.z);
      turn(humanoidModel.body, this.body);
      this.limb(humanoidModel.rightArm, 0);
      this.limb(humanoidModel.leftArm, 1);
      this.limb(humanoidModel.rightLeg, 2);
      this.limb(humanoidModel.leftLeg, 3);
   }

   private void limb(ModelPart modelPart, int var2) {
      Quaternionf quaternionf = new Quaternionf(this.upper[var2]);
      Quaternionf quaternionf2 = new Quaternionf(this.lower[var2]);
      float var5 = var2 < 2 ? this.own[var2] : 0.0F;
      if (var5 > 0.0F) {
         quaternionf.slerp(new Quaternionf().rotationZYX(modelPart.zRot, modelPart.yRot, modelPart.xRot), var5);
         quaternionf2.slerp(new Quaternionf(), var5);
      }

      modelPart.setPos(this.joint[var2].x, this.joint[var2].y, this.joint[var2].z);
      turn(modelPart, quaternionf);
      KnifeLimb.bend(modelPart, var2 < 2 ? 4.0F : 6.0F, quaternionf2);
   }

   private static void turn(ModelPart modelPart, Quaternionf quaternionf) {
      Vector3f vector3f = quaternionf.getEulerAnglesZYX(new Vector3f());
      modelPart.setRotation(vector3f.x, vector3f.y, vector3f.z);
   }

   void toHand(HumanoidModel<?> humanoidModel, HumanoidArm humanoidArm, PoseStack poseStack) {
      KnifeLimb.follow(humanoidModel.getArm(humanoidArm), poseStack);
   }
}
