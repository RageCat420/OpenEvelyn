package Evelyn.client.mod.modules.impl.render.knife;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.entity.player.PlayerModelType;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class KnifeRenderer {
   private static final int WHITE = -1;
   private static final float PIXEL = 0.0225F;
   private static final float FIST = 0.095F;

   private KnifeRenderer() {
   }

   static void mesh(KnifeMesh knifeMesh, KnifeWeapon knifeWeapon, Matrix4fc matrix4fc, boolean var3, KnifeRenderer.Light light2, PoseStack poseStack, SubmitNodeCollector submitNodeCollector) {
      int var7 = light2.light;

      for (KnifeMesh.Part part2 : knifeMesh.parts) {
         KnifeWeapon.Look look = knifeWeapon.looks.get(part2.material);
         if (look != null && (look.kind() != KnifeWeapon.Kind.BLUR || var3)) {
            KnifeRenderer.Shape shape = new KnifeRenderer.Shape(part2, matrix4fc, !light2.near || look.twoSided() || look.kind() != KnifeWeapon.Kind.SOLID);
            if (shape.count != 0) {
               if (look.shaded() != null) {
                  int var12 = 0xFF000000 | part(light2.glint / 1.5F) << 16 | part(light2.shine / 2.0F) << 8;
                  submitNodeCollector.submitCustomGeometry(poseStack, look.shaded(), (var3x, var4x) -> shape.write(var4x, var12, null, var7));
               } else {
                  RenderType renderType = switch (look.kind()) {
                     case SOLID -> RenderTypes.entityCutout(look.color());
                     case GLASS, BLUR -> RenderTypes.entityTranslucent(look.color());
                     case GLOW -> RenderTypes.entityTranslucentEmissive(look.color());
                  };
                  submitNodeCollector.submitCustomGeometry(poseStack, renderType, (var2x, var3x) -> shape.write(var3x, -1, null, var7));
                  if (light2.shine > 0.0F && look.shine() != null) {
                     int[] array = shape.mirror(light2.turn, light2.shine * brightness(var7) * (KnifeShader.shaderPack() ? 0.5F : 1.0F));
                     submitNodeCollector.order(1)
                        .submitCustomGeometry(poseStack, RenderTypes.entityTranslucentEmissive(look.shine()), (var3x, var4x) -> shape.write(var4x, -1, array, var7));
                  }

                  if (light2.glint > 0.0F && look.kind() == KnifeWeapon.Kind.SOLID) {
                     submitNodeCollector.order(2).submitCustomGeometry(poseStack, RenderTypes.entityGlint(), (var2x, var3x) -> shape.write(var3x, -1, null, var7));
                  }
               }
            }
         }
      }
   }

   private static int part(float var0) {
      return Math.max(0, Math.min(255, Math.round(var0 * 255.0F)));
   }

   private static float brightness(int var0) {
      return 0.15F + 0.85F * Math.max(var0 >> 4 & 15, var0 >> 20 & 15) / 15.0F;
   }

   static void arm(
      AbstractClientPlayer player,
      boolean var1,
      boolean var2,
      Matrix4fc matrix4fc,
      Matrix4f matrix4f4,
      Matrix4f matrix4f,
      float var6,
      PoseStack poseStack,
      SubmitNodeCollector submitNodeCollector,
      int var9
   ) {
      Vector3f vector3f4 = matrix4f4.getTranslation(new Vector3f());
      Vector3f vector3f3 = vector3f4.sub(matrix4f.getTranslation(new Vector3f()), new Vector3f());
      float count = vector3f3.length();
      if (!(count < 1.0E-4F)) {
         vector3f3.div(count);
         float var13 = var1 != var2 ? -1.0F : 1.0F;
         Vector3f vector3f2 = new Vector3f(matrix4f4.m00(), matrix4f4.m01(), matrix4f4.m02()).mul(var13).normalize();
         Vector3f vector3f = new Vector3f(matrix4f4.m10(), matrix4f4.m11(), matrix4f4.m12()).normalize();
         Vector3f vector3f5 = new Vector3f(matrix4f4.m20(), matrix4f4.m21(), matrix4f4.m22()).mul(var13).normalize();
         float var17 = 0.0225F * var6;
         Matrix4f matrix4f3 = limb(matrix4fc, vector3f4.fma(0.012F, vector3f5, new Vector3f()), vector3f2, vector3f, var17, 0.095F * var6 / 4.0F, var2);
         Matrix4f matrix4f2 = limb(matrix4fc, vector3f4.fma(-0.45F, vector3f3, new Vector3f()), vector3f3, vector3f, var17, 0.0575F, var2);
         boolean var20 = player.getSkin().model() == PlayerModelType.SLIM;
         boolean var21 = player.isModelPartShown(var1 ? PlayerModelPart.RIGHT_SLEEVE : PlayerModelPart.LEFT_SLEEVE);
         int var22 = var20 ? 3 : 4;
         submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(player.getSkin().body().texturePath()), (var6x, var7x) -> {
            box(var7x, matrix4f2, var22, 0.0F, var1 ? 40 : 32, var1 ? 16 : 48, 0, 8, var9);
            box(var7x, matrix4f3, var22, 0.1F, var1 ? 40 : 32, var1 ? 16 : 48, 8, 12, var9);
            if (var21) {
               box(var7x, matrix4f2, var22, 0.3F, var1 ? 40 : 48, var1 ? 32 : 48, 0, 8, var9);
               box(var7x, matrix4f3, var22, 0.4F, var1 ? 40 : 48, var1 ? 32 : 48, 8, 12, var9);
            }
         });
      }
   }

   private static Matrix4f limb(Matrix4fc matrix4fc, Vector3f vector3f4, Vector3f vector3f3, Vector3f vector3f, float var4, float var5, boolean var6) {
      Vector3f vector3f2 = vector3f.fma(-vector3f.dot(vector3f3), vector3f3, new Vector3f());
      if (vector3f2.lengthSquared() < 1.0E-6F) {
         vector3f2.set(vector3f3.y, -vector3f3.x, 0.0F);
      }

      vector3f2.normalize();
      Vector3f vector3f5 = vector3f2.cross(vector3f3, new Vector3f());
      if (var6) {
         vector3f5.negate();
      }

      return new Matrix4f(matrix4fc)
         .mul(
            new Matrix4f(
               vector3f2.x * var4,
               vector3f2.y * var4,
               vector3f2.z * var4,
               0.0F,
               vector3f3.x * var5,
               vector3f3.y * var5,
               vector3f3.z * var5,
               0.0F,
               vector3f5.x * var4,
               vector3f5.y * var4,
               vector3f5.z * var4,
               0.0F,
               vector3f4.x,
               vector3f4.y,
               vector3f4.z,
               1.0F
            )
         );
   }

   private static void box(VertexConsumer vertexConsumer, Matrix4f matrix4f, int var2, float var3, int var4, int var5, int var6, int var7, int var8) {
      float var9 = var2 / 2.0F + var3;
      float var10 = 2.0F + var3;
      float var11 = 0.0F;
      float var12 = var7 - var6 + var3;
      byte var13 = 4;
      int var14 = var7 - var6;
      int var15 = var5 + var13 + var6;
      face(vertexConsumer, matrix4f, -var9, var11, var10, -var9, var12, var10, -var9, var12, -var10, -var9, var11, -var10, var4, var15, var13, var14, var8);
      face(vertexConsumer, matrix4f, -var9, var11, -var10, -var9, var12, -var10, var9, var12, -var10, var9, var11, -var10, var4 + var13, var15, var2, var14, var8);
      face(vertexConsumer, matrix4f, var9, var11, -var10, var9, var12, -var10, var9, var12, var10, var9, var11, var10, var4 + var13 + var2, var15, var13, var14, var8);
      face(vertexConsumer, matrix4f, var9, var11, var10, var9, var12, var10, -var9, var12, var10, -var9, var11, var10, var4 + var13 + var2 + var13, var15, var2, var14, var8);
      face(
         vertexConsumer,
         matrix4f,
         -var9,
         var11,
         var10,
         -var9,
         var11,
         -var10,
         var9,
         var11,
         -var10,
         var9,
         var11,
         var10,
         var4 + var13 + (var6 == 0 ? 0 : var2),
         var5,
         var2,
         var13,
         var8
      );
      face(vertexConsumer, matrix4f, -var9, var12, -var10, -var9, var12, var10, var9, var12, var10, var9, var12, -var10, var4 + var13 + var2, var5, var2, var13, var8);
   }

   private static void face(
      VertexConsumer vertexConsumer,
      Matrix4f matrix4f,
      float var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      float var10,
      float var11,
      float var12,
      float var13,
      int var14,
      int var15,
      int var16,
      int var17,
      int var18
   ) {
      Vector3f vector3f3 = matrix4f.transformPosition(new Vector3f(var2, var3, var4));
      Vector3f vector3f2 = matrix4f.transformPosition(new Vector3f(var5, var6, var7));
      Vector3f vector3f4 = matrix4f.transformPosition(new Vector3f(var8, var9, var10));
      Vector3f vector3f = matrix4f.transformPosition(new Vector3f(var11, var12, var13));
      Vector3f vector3f5 = vector3f2.sub(vector3f3, new Vector3f()).cross(vector3f4.sub(vector3f3, new Vector3f())).normalize();
      float var24 = var14 / 64.0F;
      float var25 = (var14 + var16) / 64.0F;
      float var26 = var15 / 64.0F;
      float var27 = (var15 + var17) / 64.0F;
      vertexConsumer.addVertex(vector3f3.x, vector3f3.y, vector3f3.z, -1, var24, var26, OverlayTexture.NO_OVERLAY, var18, vector3f5.x, vector3f5.y, vector3f5.z);
      vertexConsumer.addVertex(vector3f2.x, vector3f2.y, vector3f2.z, -1, var24, var27, OverlayTexture.NO_OVERLAY, var18, vector3f5.x, vector3f5.y, vector3f5.z);
      vertexConsumer.addVertex(vector3f4.x, vector3f4.y, vector3f4.z, -1, var25, var27, OverlayTexture.NO_OVERLAY, var18, vector3f5.x, vector3f5.y, vector3f5.z);
      vertexConsumer.addVertex(vector3f.x, vector3f.y, vector3f.z, -1, var25, var26, OverlayTexture.NO_OVERLAY, var18, vector3f5.x, vector3f5.y, vector3f5.z);
   }

   record Light(int light, float shine, float glint, boolean near, Quaternionf turn) {
   }

   private static final class Shape {
      private final KnifeMesh.Part part;
      private final float[] position;
      private final float[] normal;
      private final int[] corners;
      private int count;

      Shape(KnifeMesh.Part part2, Matrix4fc matrix4fc, boolean var3) {
         this.part = part2;
         this.position = new float[part2.vertices * 3];
         this.normal = new float[part2.vertices * 3];
         float var4 = matrix4fc.m00();
         float var5 = matrix4fc.m10();
         float var6 = matrix4fc.m20();
         float var7 = matrix4fc.m30();
         float var8 = matrix4fc.m01();
         float var9 = matrix4fc.m11();
         float var10 = matrix4fc.m21();
         float var11 = matrix4fc.m31();
         float var12 = matrix4fc.m02();
         float var13 = matrix4fc.m12();
         float var14 = matrix4fc.m22();
         float var15 = matrix4fc.m32();

         for (byte var16 = 0; var16 < this.position.length; var16 += 3) {
            float var17 = part2.position[var16];
            float var18 = part2.position[var16 + 1];
            float var19 = part2.position[var16 + 2];
            this.position[var16] = var4 * var17 + var5 * var18 + var6 * var19 + var7;
            this.position[var16 + 1] = var8 * var17 + var9 * var18 + var10 * var19 + var11;
            this.position[var16 + 2] = var12 * var17 + var13 * var18 + var14 * var19 + var15;
            var17 = part2.normal[var16];
            var18 = part2.normal[var16 + 1];
            var19 = part2.normal[var16 + 2];
            float var20 = var4 * var17 + var5 * var18 + var6 * var19;
            float var21 = var8 * var17 + var9 * var18 + var10 * var19;
            float var22 = var12 * var17 + var13 * var18 + var14 * var19;
            float var23 = (float)Math.sqrt(var20 * var20 + var21 * var21 + var22 * var22);
            var23 = var23 > 1.0E-9F ? var23 : 1.0F;
            this.normal[var16] = var20 / var23;
            this.normal[var16 + 1] = var21 / var23;
            this.normal[var16 + 2] = var22 / var23;
         }

         float var30 = part2.winding * (matrix4fc.determinant3x3() < 0.0F ? -1.0F : 1.0F);
         int[] array = part2.triangles;
         this.corners = new int[array.length];
         float[] array2 = this.position;

         for (byte var36 = 0; var36 < array.length; var36 += 3) {
            int var37 = array[var36] * 3;
            int var38 = array[var36 + 1] * 3;
            int var39 = array[var36 + 2] * 3;
            float var41 = array2[var38] - array2[var37];
            float var24 = array2[var38 + 1] - array2[var37 + 1];
            float var25 = array2[var38 + 2] - array2[var37 + 2];
            float var26 = array2[var39] - array2[var37];
            float var27 = array2[var39 + 1] - array2[var37 + 1];
            float var28 = array2[var39 + 2] - array2[var37 + 2];
            float var29 = (
                  (var24 * var28 - var25 * var27) * array2[var37]
                     + (var25 * var26 - var41 * var28) * array2[var37 + 1]
                     + (var41 * var27 - var24 * var26) * array2[var37 + 2]
               )
               * var30;
            if (!(var29 >= 0.0F) || var3) {
               this.corners[this.count++] = array[var36];
               this.corners[this.count++] = var30 > 0.0F ? array[var36 + 1] : array[var36 + 2];
               this.corners[this.count++] = var30 > 0.0F ? array[var36 + 2] : array[var36 + 1];
            }
         }
      }

      int[] mirror(Quaternionf quaternionf, float var2) {
         int[] array = new int[this.part.vertices];
         Vector3f vector3f = new Vector3f();
         int var5 = 0;

         for (byte var6 = 0; var5 < array.length; var6 += 3) {
            float var7 = this.position[var6];
            float var8 = this.position[var6 + 1];
            float var9 = this.position[var6 + 2];
            float var10 = (float)Math.sqrt(var7 * var7 + var8 * var8 + var9 * var9);
            var10 = var10 > 1.0E-6F ? var10 : 1.0F;
            var7 /= var10;
            var8 /= var10;
            var9 /= var10;
            float var11 = this.normal[var6];
            float var12 = this.normal[var6 + 1];
            float var13 = this.normal[var6 + 2];
            float var14 = var7 * var11 + var8 * var12 + var9 * var13;
            quaternionf.transform(vector3f.set(var7 - 2.0F * var14 * var11, var8 - 2.0F * var14 * var12, var9 - 2.0F * var14 * var13));
            float var15 = Math.max(0.0F, vector3f.y * 0.5F + 0.5F);
            float var16 = Math.max(0.0F, vector3f.x * 0.48F + vector3f.y * 0.72F + vector3f.z * 0.5F);
            float var17 = Math.max(0.0F, vector3f.x * -0.62F + vector3f.y * 0.3F + vector3f.z * -0.72F);
            var16 *= var16;
            var16 *= var16;
            var17 *= var17;
            var17 *= var17;
            float var18 = 1.0F - Math.min(1.0F, Math.abs(var14));
            float var19 = 0.35F * var15 * var15 + 0.9F * var16 * var16 + 0.45F * var17 * var17 + 0.35F * var18 * var18 * var18;
            array[var5] = (int)(Math.min(1.0F, var19 * var2) * 255.0F) << 24 | 16777215;
            var5++;
         }

         return array;
      }

      void write(VertexConsumer vertexConsumer, int var2, int[] array, int var4) {
         for (byte var5 = 0; var5 < this.count; var5 += 3) {
            int var6 = this.corners[var5];
            int var7 = this.corners[var5 + 1];
            int var8 = this.corners[var5 + 2];
            if (array == null || (array[var6] >>> 24) + (array[var7] >>> 24) + (array[var8] >>> 24) >= 9) {
               this.corner(vertexConsumer, var6, var2, array, var4);
               this.corner(vertexConsumer, var7, var2, array, var4);
               this.corner(vertexConsumer, var8, var2, array, var4);
               this.corner(vertexConsumer, var8, var2, array, var4);
            }
         }
      }

      private void corner(VertexConsumer vertexConsumer, int var2, int var3, int[] array, int var5) {
         int var6 = var2 * 3;
         vertexConsumer.addVertex(
            this.position[var6],
            this.position[var6 + 1],
            this.position[var6 + 2],
            array == null ? var3 : array[var2],
            this.part.uv[var2 * 2],
            this.part.uv[var2 * 2 + 1],
            OverlayTexture.NO_OVERLAY,
            var5,
            this.normal[var6],
            this.normal[var6 + 1],
            this.normal[var6 + 2]
         );
      }
   }
}
