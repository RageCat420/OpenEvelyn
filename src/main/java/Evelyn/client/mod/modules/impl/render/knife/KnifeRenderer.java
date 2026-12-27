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

   static void mesh(KnifeMesh knifeMesh, KnifeWeapon knifeWeapon, Matrix4fc matrix4fc, boolean attacking, KnifeRenderer.Light light2, PoseStack poseStack, SubmitNodeCollector submitNodeCollector) {
      int light3 = light2.light;

      for (KnifeMesh.Part part2 : knifeMesh.parts) {
         KnifeWeapon.Look look = knifeWeapon.looks.get(part2.material);
         if (look != null && (look.kind() != KnifeWeapon.Kind.BLUR || attacking)) {
            KnifeRenderer.Shape shape = new KnifeRenderer.Shape(part2, matrix4fc, !light2.near || look.twoSided() || look.kind() != KnifeWeapon.Kind.SOLID);
            if (shape.count != 0) {
               if (look.shaded() != null) {
                  int glintColor = 0xFF000000 | part(light2.glint / 1.5F) << 16 | part(light2.shine / 2.0F) << 8;
                  submitNodeCollector.submitCustomGeometry(poseStack, look.shaded(), (shadedPose, shadedConsumer) -> shape.write(shadedConsumer, glintColor, null, light3));
               } else {
                  RenderType renderType = switch (look.kind()) {
                     case SOLID -> RenderTypes.entityCutout(look.color());
                     case GLASS, BLUR -> RenderTypes.entityTranslucent(look.color());
                     case GLOW -> RenderTypes.entityTranslucentEmissive(look.color());
                  };
                  submitNodeCollector.submitCustomGeometry(poseStack, renderType, (lookPose, lookConsumer) -> shape.write(lookConsumer, -1, null, light3));
                  if (light2.shine > 0.0F && look.shine() != null) {
                     int[] array = shape.mirror(light2.turn, light2.shine * brightness(light3) * (KnifeShader.shaderPack() ? 0.5F : 1.0F));
                     submitNodeCollector.order(1)
                        .submitCustomGeometry(poseStack, RenderTypes.entityTranslucentEmissive(look.shine()), (shinePose, shineConsumer) -> shape.write(shineConsumer, -1, array, light3));
                  }

                  if (light2.glint > 0.0F && look.kind() == KnifeWeapon.Kind.SOLID) {
                     submitNodeCollector.order(2).submitCustomGeometry(poseStack, RenderTypes.entityGlint(), (glintPose, glintConsumer) -> shape.write(glintConsumer, -1, null, light3));
                  }
               }
            }
         }
      }
   }

   private static int part(float intensity) {
      return Math.max(0, Math.min(255, Math.round(intensity * 255.0F)));
   }

   private static float brightness(int packedLight) {
      return 0.15F + 0.85F * Math.max(packedLight >> 4 & 15, packedLight >> 20 & 15) / 15.0F;
   }

   static void arm(
      AbstractClientPlayer player,
      boolean rightArm,
      boolean leftHanded,
      Matrix4fc matrix4fc,
      Matrix4f matrix4f4,
      Matrix4f matrix4f,
      float armScale,
      PoseStack poseStack,
      SubmitNodeCollector submitNodeCollector,
      int packedLight
   ) {
      Vector3f vector3f4 = matrix4f4.getTranslation(new Vector3f());
      Vector3f vector3f3 = vector3f4.sub(matrix4f.getTranslation(new Vector3f()), new Vector3f());
      float count = vector3f3.length();
      if (!(count < 1.0E-4F)) {
         vector3f3.div(count);
         float mirrorSign = rightArm != leftHanded ? -1.0F : 1.0F;
         Vector3f vector3f2 = new Vector3f(matrix4f4.m00(), matrix4f4.m01(), matrix4f4.m02()).mul(mirrorSign).normalize();
         Vector3f vector3f = new Vector3f(matrix4f4.m10(), matrix4f4.m11(), matrix4f4.m12()).normalize();
         Vector3f vector3f5 = new Vector3f(matrix4f4.m20(), matrix4f4.m21(), matrix4f4.m22()).mul(mirrorSign).normalize();
         float scaledPixel = 0.0225F * armScale;
         Matrix4f matrix4f3 = limb(matrix4fc, vector3f4.fma(0.012F, vector3f5, new Vector3f()), vector3f2, vector3f, scaledPixel, 0.095F * armScale / 4.0F, leftHanded);
         Matrix4f matrix4f2 = limb(matrix4fc, vector3f4.fma(-0.45F, vector3f3, new Vector3f()), vector3f3, vector3f, scaledPixel, 0.0575F, leftHanded);
         boolean slim = player.getSkin().model() == PlayerModelType.SLIM;
         boolean hasSleeve = player.isModelPartShown(rightArm ? PlayerModelPart.RIGHT_SLEEVE : PlayerModelPart.LEFT_SLEEVE);
         int armWidth = slim ? 3 : 4;
         submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(player.getSkin().body().texturePath()), (armPose, armConsumer) -> {
            box(armConsumer, matrix4f2, armWidth, 0.0F, rightArm ? 40 : 32, rightArm ? 16 : 48, 0, 8, packedLight);
            box(armConsumer, matrix4f3, armWidth, 0.1F, rightArm ? 40 : 32, rightArm ? 16 : 48, 8, 12, packedLight);
            if (hasSleeve) {
               box(armConsumer, matrix4f2, armWidth, 0.3F, rightArm ? 40 : 48, rightArm ? 32 : 48, 0, 8, packedLight);
               box(armConsumer, matrix4f3, armWidth, 0.4F, rightArm ? 40 : 48, rightArm ? 32 : 48, 8, 12, packedLight);
            }
         });
      }
   }

   private static Matrix4f limb(Matrix4fc matrix4fc, Vector3f vector3f4, Vector3f vector3f3, Vector3f vector3f, float width, float length, boolean mirrored) {
      Vector3f vector3f2 = vector3f.fma(-vector3f.dot(vector3f3), vector3f3, new Vector3f());
      if (vector3f2.lengthSquared() < 1.0E-6F) {
         vector3f2.set(vector3f3.y, -vector3f3.x, 0.0F);
      }

      vector3f2.normalize();
      Vector3f vector3f5 = vector3f2.cross(vector3f3, new Vector3f());
      if (mirrored) {
         vector3f5.negate();
      }

      return new Matrix4f(matrix4fc)
         .mul(
            new Matrix4f(
               vector3f2.x * width,
               vector3f2.y * width,
               vector3f2.z * width,
               0.0F,
               vector3f3.x * length,
               vector3f3.y * length,
               vector3f3.z * length,
               0.0F,
               vector3f5.x * width,
               vector3f5.y * width,
               vector3f5.z * width,
               0.0F,
               vector3f4.x,
               vector3f4.y,
               vector3f4.z,
               1.0F
            )
         );
   }

   private static void box(VertexConsumer vertexConsumer, Matrix4f matrix4f, int armWidth, float inflate, int texU, int texV, int vStart, int vEnd, int packedLight) {
      float halfWidth = armWidth / 2.0F + inflate;
      float halfDepth = 2.0F + inflate;
      float minY = 0.0F;
      float maxY = vEnd - vStart + inflate;
      byte thickness = 4;
      int segmentLength = vEnd - vStart;
      int sideV = texV + thickness + vStart;
      face(vertexConsumer, matrix4f, -halfWidth, minY, halfDepth, -halfWidth, maxY, halfDepth, -halfWidth, maxY, -halfDepth, -halfWidth, minY, -halfDepth, texU, sideV, thickness, segmentLength, packedLight);
      face(vertexConsumer, matrix4f, -halfWidth, minY, -halfDepth, -halfWidth, maxY, -halfDepth, halfWidth, maxY, -halfDepth, halfWidth, minY, -halfDepth, texU + thickness, sideV, armWidth, segmentLength, packedLight);
      face(vertexConsumer, matrix4f, halfWidth, minY, -halfDepth, halfWidth, maxY, -halfDepth, halfWidth, maxY, halfDepth, halfWidth, minY, halfDepth, texU + thickness + armWidth, sideV, thickness, segmentLength, packedLight);
      face(vertexConsumer, matrix4f, halfWidth, minY, halfDepth, halfWidth, maxY, halfDepth, -halfWidth, maxY, halfDepth, -halfWidth, minY, halfDepth, texU + thickness + armWidth + thickness, sideV, armWidth, segmentLength, packedLight);
      face(
         vertexConsumer,
         matrix4f,
         -halfWidth,
         minY,
         halfDepth,
         -halfWidth,
         minY,
         -halfDepth,
         halfWidth,
         minY,
         -halfDepth,
         halfWidth,
         minY,
         halfDepth,
         texU + thickness + (vStart == 0 ? 0 : armWidth),
         texV,
         armWidth,
         thickness,
         packedLight
      );
      face(vertexConsumer, matrix4f, -halfWidth, maxY, -halfDepth, -halfWidth, maxY, halfDepth, halfWidth, maxY, halfDepth, halfWidth, maxY, -halfDepth, texU + thickness + armWidth, texV, armWidth, thickness, packedLight);
   }

   private static void face(
      VertexConsumer vertexConsumer,
      Matrix4f matrix4f,
      float x1,
      float y1,
      float z1,
      float x2,
      float y2,
      float z2,
      float x3,
      float y3,
      float z3,
      float x4,
      float y4,
      float z4,
      int texU,
      int texV,
      int uSize,
      int vSize,
      int packedLight
   ) {
      Vector3f vector3f3 = matrix4f.transformPosition(new Vector3f(x1, y1, z1));
      Vector3f vector3f2 = matrix4f.transformPosition(new Vector3f(x2, y2, z2));
      Vector3f vector3f4 = matrix4f.transformPosition(new Vector3f(x3, y3, z3));
      Vector3f vector3f = matrix4f.transformPosition(new Vector3f(x4, y4, z4));
      Vector3f vector3f5 = vector3f2.sub(vector3f3, new Vector3f()).cross(vector3f4.sub(vector3f3, new Vector3f())).normalize();
      float u0 = texU / 64.0F;
      float u1 = (texU + uSize) / 64.0F;
      float v0 = texV / 64.0F;
      float v1 = (texV + vSize) / 64.0F;
      vertexConsumer.addVertex(vector3f3.x, vector3f3.y, vector3f3.z, -1, u0, v0, OverlayTexture.NO_OVERLAY, packedLight, vector3f5.x, vector3f5.y, vector3f5.z);
      vertexConsumer.addVertex(vector3f2.x, vector3f2.y, vector3f2.z, -1, u0, v1, OverlayTexture.NO_OVERLAY, packedLight, vector3f5.x, vector3f5.y, vector3f5.z);
      vertexConsumer.addVertex(vector3f4.x, vector3f4.y, vector3f4.z, -1, u1, v1, OverlayTexture.NO_OVERLAY, packedLight, vector3f5.x, vector3f5.y, vector3f5.z);
      vertexConsumer.addVertex(vector3f.x, vector3f.y, vector3f.z, -1, u1, v0, OverlayTexture.NO_OVERLAY, packedLight, vector3f5.x, vector3f5.y, vector3f5.z);
   }

   record Light(int light, float shine, float glint, boolean near, Quaternionf turn) {
   }

   private static final class Shape {
      private final KnifeMesh.Part part;
      private final float[] position;
      private final float[] normal;
      private final int[] corners;
      private int count;

      Shape(KnifeMesh.Part part2, Matrix4fc matrix4fc, boolean arg2) {
         this.part = part2;
         this.position = new float[part2.vertices * 3];
         this.normal = new float[part2.vertices * 3];
         float m002 = matrix4fc.m00();
         float m102 = matrix4fc.m10();
         float m202 = matrix4fc.m20();
         float m302 = matrix4fc.m30();
         float m012 = matrix4fc.m01();
         float m112 = matrix4fc.m11();
         float m212 = matrix4fc.m21();
         float m312 = matrix4fc.m31();
         float m022 = matrix4fc.m02();
         float m122 = matrix4fc.m12();
         float m222 = matrix4fc.m22();
         float m322 = matrix4fc.m32();

         for (byte index = 0; index < this.position.length; index += 3) {
            float coordX = part2.position[index];
            float coordY = part2.position[index + 1];
            float coordZ = part2.position[index + 2];
            this.position[index] = m002 * coordX + m102 * coordY + m202 * coordZ + m302;
            this.position[index + 1] = m012 * coordX + m112 * coordY + m212 * coordZ + m312;
            this.position[index + 2] = m022 * coordX + m122 * coordY + m222 * coordZ + m322;
            coordX = part2.normal[index];
            coordY = part2.normal[index + 1];
            coordZ = part2.normal[index + 2];
            float normalX = m002 * coordX + m102 * coordY + m202 * coordZ;
            float normalY = m012 * coordX + m112 * coordY + m212 * coordZ;
            float normalZ = m022 * coordX + m122 * coordY + m222 * coordZ;
            float distance = (float)Math.sqrt(normalX * normalX + normalY * normalY + normalZ * normalZ);
            distance = distance > 1.0E-9F ? distance : 1.0F;
            this.normal[index] = normalX / distance;
            this.normal[index + 1] = normalY / distance;
            this.normal[index + 2] = normalZ / distance;
         }

         float signedWinding = part2.winding * (matrix4fc.determinant3x3() < 0.0F ? -1.0F : 1.0F);
         int[] array = part2.triangles;
         this.corners = new int[array.length];
         float[] array2 = this.position;

         for (byte index2 = 0; index2 < array.length; index2 += 3) {
            int vertexA = array[index2] * 3;
            int vertexB = array[index2 + 1] * 3;
            int vertexC = array[index2 + 2] * 3;
            float edge1X = array2[vertexB] - array2[vertexA];
            float edge1Y = array2[vertexB + 1] - array2[vertexA + 1];
            float edge1Z = array2[vertexB + 2] - array2[vertexA + 2];
            float edge2X = array2[vertexC] - array2[vertexA];
            float edge2Y = array2[vertexC + 1] - array2[vertexA + 1];
            float edge2Z = array2[vertexC + 2] - array2[vertexA + 2];
            float signedVolume = (
                  (edge1Y * edge2Z - edge1Z * edge2Y) * array2[vertexA]
                     + (edge1Z * edge2X - edge1X * edge2Z) * array2[vertexA + 1]
                     + (edge1X * edge2Y - edge1Y * edge2X) * array2[vertexA + 2]
               )
               * signedWinding;
            if (!(signedVolume >= 0.0F) || arg2) {
               this.corners[this.count++] = array[index2];
               this.corners[this.count++] = signedWinding > 0.0F ? array[index2 + 1] : array[index2 + 2];
               this.corners[this.count++] = signedWinding > 0.0F ? array[index2 + 2] : array[index2 + 1];
            }
         }
      }

      int[] mirror(Quaternionf quaternionf, float strength) {
         int[] array = new int[this.part.vertices];
         Vector3f vector3f = new Vector3f();
         int outIndex = 0;

         for (byte index = 0; outIndex < array.length; index += 3) {
            float position2 = this.position[index];
            float position3 = this.position[index + 1];
            float position4 = this.position[index + 2];
            float distance = (float)Math.sqrt(position2 * position2 + position3 * position3 + position4 * position4);
            distance = distance > 1.0E-6F ? distance : 1.0F;
            position2 /= distance;
            position3 /= distance;
            position4 /= distance;
            float normal2 = this.normal[index];
            float normal3 = this.normal[index + 1];
            float normal4 = this.normal[index + 2];
            float dot = position2 * normal2 + position3 * normal3 + position4 * normal4;
            quaternionf.transform(vector3f.set(position2 - 2.0F * dot * normal2, position3 - 2.0F * dot * normal3, position4 - 2.0F * dot * normal4));
            float verticalLight = Math.max(0.0F, vector3f.y * 0.5F + 0.5F);
            float diagonalLight = Math.max(0.0F, vector3f.x * 0.48F + vector3f.y * 0.72F + vector3f.z * 0.5F);
            float backLight = Math.max(0.0F, vector3f.x * -0.62F + vector3f.y * 0.3F + vector3f.z * -0.72F);
            diagonalLight *= diagonalLight;
            diagonalLight *= diagonalLight;
            backLight *= backLight;
            backLight *= backLight;
            float fresnel = 1.0F - Math.min(1.0F, Math.abs(dot));
            float shade = 0.35F * verticalLight * verticalLight + 0.9F * diagonalLight * diagonalLight + 0.45F * backLight * backLight + 0.35F * fresnel * fresnel * fresnel;
            array[outIndex] = (int)(Math.min(1.0F, shade * strength) * 255.0F) << 24 | 16777215;
            outIndex++;
         }

         return array;
      }

      void write(VertexConsumer vertexConsumer, int color, int[] array, int packedLight) {
         for (byte index = 0; index < this.count; index += 3) {
            int corners2 = this.corners[index];
            int corners3 = this.corners[index + 1];
            int corners4 = this.corners[index + 2];
            if (array == null || (array[corners2] >>> 24) + (array[corners3] >>> 24) + (array[corners4] >>> 24) >= 9) {
               this.corner(vertexConsumer, corners2, color, array, packedLight);
               this.corner(vertexConsumer, corners3, color, array, packedLight);
               this.corner(vertexConsumer, corners4, color, array, packedLight);
               this.corner(vertexConsumer, corners4, color, array, packedLight);
            }
         }
      }

      private void corner(VertexConsumer vertexConsumer, int cornerIndex, int color, int[] array, int packedLight) {
         int positionIndex = cornerIndex * 3;
         vertexConsumer.addVertex(
            this.position[positionIndex],
            this.position[positionIndex + 1],
            this.position[positionIndex + 2],
            array == null ? color : array[cornerIndex],
            this.part.uv[cornerIndex * 2],
            this.part.uv[cornerIndex * 2 + 1],
            OverlayTexture.NO_OVERLAY,
            packedLight,
            this.normal[positionIndex],
            this.normal[positionIndex + 1],
            this.normal[positionIndex + 2]
         );
      }
   }
}
