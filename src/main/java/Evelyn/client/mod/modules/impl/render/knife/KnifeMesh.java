package Evelyn.client.mod.modules.impl.render.knife;

import java.io.DataInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class KnifeMesh {
   static final int BONE = 10;
   final int bones;
   final List<KnifeMesh.Part> parts = new ArrayList<>();
   private final int[] parent;
   private final Matrix4f[] inverseBind;
   private final Matrix4f[] world;
   private final float[] skin;
   private boolean posed;

   KnifeMesh(DataInputStream dataInputStream) throws IOException {
      if (dataInputStream.readInt() != 1380076849) {
         throw new IOException("not an RBM1 model");
      }

      this.bones = count(dataInputStream, 512);
      this.parent = new int[this.bones];
      this.inverseBind = new Matrix4f[this.bones];
      this.world = new Matrix4f[this.bones];
      this.skin = new float[this.bones * 12];

      for (int index = 0; index < this.bones; index++) {
         dataInputStream.readUTF();
         this.parent[index] = dataInputStream.readInt();
         floats(dataInputStream, 10);
         this.inverseBind[index] = new Matrix4f().set(floats(dataInputStream, 16));
         this.world[index] = new Matrix4f();
         if (this.parent[index] >= index) {
            throw new IOException("bone order");
         }
      }

      int count2 = count(dataInputStream, 64);

      for (int index2 = 0; index2 < count2; index2++) {
         this.parts.add(this.part(dataInputStream));
      }
   }

   private KnifeMesh.Part part(DataInputStream dataInputStream) throws IOException {
      String text = dataInputStream.readUTF();
      int count2 = count(dataInputStream, 350000);
      int count3 = count(dataInputStream, 1500000);
      float[] array = new float[count2 * 3];
      float[] array5 = new float[count2 * 3];
      float[] array3 = new float[count2 * 2];
      int[] array2 = new int[count2 * 4];
      float[] array6 = new float[count2 * 4];

      for (int index6 = 0; index6 < count2; index6++) {
         for (int index3 = 0; index3 < 3; index3++) {
            array[index6 * 3 + index3] = dataInputStream.readFloat();
         }

         for (int index8 = 0; index8 < 3; index8++) {
            array5[index6 * 3 + index8] = dataInputStream.readFloat();
         }

         array3[index6 * 2] = dataInputStream.readFloat();
         array3[index6 * 2 + 1] = dataInputStream.readFloat();

         for (int index4 = 0; index4 < 4; index4++) {
            array2[index6 * 4 + index4] = dataInputStream.readUnsignedShort();
         }

         float weightSum = 0.0F;

         for (int index2 = 0; index2 < 4; index2++) {
            float readFloat2 = dataInputStream.readFloat();
            array6[index6 * 4 + index2] = array2[index6 * 4 + index2] < this.bones && readFloat2 > 1.0E-5F ? readFloat2 : 0.0F;
            weightSum += array6[index6 * 4 + index2];
         }

         for (int index5 = 0; index5 < 4; index5++) {
            array6[index6 * 4 + index5] = weightSum > 0.0F ? array6[index6 * 4 + index5] / weightSum : 0.0F;
            if (array6[index6 * 4 + index5] == 0.0F) {
               array2[index6 * 4 + index5] = 0;
            }
         }
      }

      int[] array4 = new int[count3 - count3 % 3];

      for (int index7 = 0; index7 < count3; index7++) {
         int readInt2 = dataInputStream.readInt();
         if (readInt2 < 0 || readInt2 >= count2) {
            throw new IOException("vertex index");
         }

         if (index7 < array4.length) {
            array4[index7] = readInt2;
         }
      }

      return new KnifeMesh.Part(text, array, array5, array3, array2, array6, array4);
   }

   void pose(float[] array2) {
      if (!this.bones(array2)) {
         for (KnifeMesh.Part part3 : this.parts) {
            System.arraycopy(part3.restPosition, 0, part3.position, 0, part3.position.length);
            System.arraycopy(part3.restNormal, 0, part3.normal, 0, part3.normal.length);
         }
      } else {
         float[] array = new float[12];

         for (KnifeMesh.Part part2 : this.parts) {
            this.pose(part2, array);
         }
      }
   }

   boolean bones(float[] array) {
      this.posed = array != null && array.length >= this.bones * 10;
      if (!this.posed) {
         return false;
      }

      Matrix4f matrix4f = new Matrix4f();
      Quaternionf quaternionf = new Quaternionf();
      int boneIndex = 0;

      for (byte index = 0; boneIndex < this.bones; index += 10) {
         quaternionf.set(array[index + 3], array[index + 4], array[index + 5], array[index + 6]).normalize();
         matrix4f.translationRotateScale(array[index], array[index + 1], array[index + 2], quaternionf.x, quaternionf.y, quaternionf.z, quaternionf.w, array[index + 7], array[index + 8], array[index + 9]);
         if (this.parent[boneIndex] >= 0) {
            this.world[this.parent[boneIndex]].mul(matrix4f, this.world[boneIndex]);
         } else {
            this.world[boneIndex].set(matrix4f);
         }

         this.world[boneIndex].mul(this.inverseBind[boneIndex], matrix4f);
         int skinOffset = boneIndex * 12;
         this.skin[skinOffset] = matrix4f.m00();
         this.skin[skinOffset + 1] = matrix4f.m10();
         this.skin[skinOffset + 2] = matrix4f.m20();
         this.skin[skinOffset + 3] = matrix4f.m30();
         this.skin[skinOffset + 4] = matrix4f.m01();
         this.skin[skinOffset + 5] = matrix4f.m11();
         this.skin[skinOffset + 6] = matrix4f.m21();
         this.skin[skinOffset + 7] = matrix4f.m31();
         this.skin[skinOffset + 8] = matrix4f.m02();
         this.skin[skinOffset + 9] = matrix4f.m12();
         this.skin[skinOffset + 10] = matrix4f.m22();
         this.skin[skinOffset + 11] = matrix4f.m32();
         boneIndex++;
      }

      return true;
   }

   Vector3f point(KnifeMesh.Part part2, int vertexIndex, Vector3f vector3f) {
      float restX = part2.restPosition[vertexIndex * 3];
      float restY = part2.restPosition[vertexIndex * 3 + 1];
      float restZ = part2.restPosition[vertexIndex * 3 + 2];
      vector3f.set(restX, restY, restZ);
      if (!this.posed) {
         return vector3f;
      }

      float blendedX = 0.0F;
      float blendedY = 0.0F;
      float blendedZ = 0.0F;
      float totalWeight = 0.0F;

      for (int index = vertexIndex * 4; index < vertexIndex * 4 + 4; index++) {
         float vertexWeight = part2.weight[index];
         if (vertexWeight > 0.0F) {
            int jointOffset = part2.joint[index] * 12;
            blendedX += vertexWeight * (this.skin[jointOffset] * restX + this.skin[jointOffset + 1] * restY + this.skin[jointOffset + 2] * restZ + this.skin[jointOffset + 3]);
            blendedY += vertexWeight * (this.skin[jointOffset + 4] * restX + this.skin[jointOffset + 5] * restY + this.skin[jointOffset + 6] * restZ + this.skin[jointOffset + 7]);
            blendedZ += vertexWeight * (this.skin[jointOffset + 8] * restX + this.skin[jointOffset + 9] * restY + this.skin[jointOffset + 10] * restZ + this.skin[jointOffset + 11]);
            totalWeight += vertexWeight;
         }
      }

      return totalWeight > 0.0F ? vector3f.set(blendedX, blendedY, blendedZ) : vector3f;
   }

   private void pose(KnifeMesh.Part part2, float[] array3) {
      float[] array = part2.restPosition;
      float[] array2 = part2.restNormal;
      int currentJoint = -1;

      for (int index3 = 0; index3 < part2.vertices; index3++) {
         int vertexOffset = index3 * 4;
         if (part2.weight[vertexOffset] > 0.9999F) {
            if (currentJoint != part2.joint[vertexOffset]) {
               currentJoint = part2.joint[vertexOffset];
               System.arraycopy(this.skin, currentJoint * 12, array3, 0, 12);
            }
         } else {
            currentJoint = -1;
            Arrays.fill(array3, 0.0F);

            for (int index2 = 0; index2 < 4; index2++) {
               float vertexWeight = part2.weight[vertexOffset + index2];
               if (vertexWeight > 0.0F) {
                  int jointOffset = part2.joint[vertexOffset + index2] * 12;

                  for (int index = 0; index < 12; index++) {
                     array3[index] += vertexWeight * this.skin[jointOffset + index];
                  }
               }
            }
         }

         int vecOffset = index3 * 3;
         float componentX = array[vecOffset];
         float componentY = array[vecOffset + 1];
         float componentZ = array[vecOffset + 2];
         part2.position[vecOffset] = array3[0] * componentX + array3[1] * componentY + array3[2] * componentZ + array3[3];
         part2.position[vecOffset + 1] = array3[4] * componentX + array3[5] * componentY + array3[6] * componentZ + array3[7];
         part2.position[vecOffset + 2] = array3[8] * componentX + array3[9] * componentY + array3[10] * componentZ + array3[11];
         componentX = array2[vecOffset];
         componentY = array2[vecOffset + 1];
         componentZ = array2[vecOffset + 2];
         part2.normal[vecOffset] = array3[0] * componentX + array3[1] * componentY + array3[2] * componentZ;
         part2.normal[vecOffset + 1] = array3[4] * componentX + array3[5] * componentY + array3[6] * componentZ;
         part2.normal[vecOffset + 2] = array3[8] * componentX + array3[9] * componentY + array3[10] * componentZ;
      }
   }

   static int count(DataInputStream dataInputStream, int maxCount) throws IOException {
      int readInt2 = dataInputStream.readInt();
      if (readInt2 >= 0 && readInt2 <= maxCount) {
         return readInt2;
      } else {
         throw new IOException("count " + readInt2);
      }
   }

   static float[] floats(DataInputStream dataInputStream, int floatCount) throws IOException {
      float[] array = new float[floatCount];

      for (int index = 0; index < floatCount; index++) {
         array[index] = dataInputStream.readFloat();
      }

      return array;
   }

   static final class Part {
      final String material;
      final int vertices;
      final int[] triangles;
      final float[] uv;
      final float[] position;
      final float[] normal;
      private final float[] restPosition;
      private final float[] restNormal;
      private final int[] joint;
      private final float[] weight;
      final float winding;

      Part(String text, float[] array6, float[] array, float[] array4, int[] array5, float[] array3, int[] array2) {
         this.material = text;
         this.vertices = array4.length / 2;
         this.restPosition = array6;
         this.restNormal = array;
         this.position = (float[])array6.clone();
         this.normal = (float[])array.clone();
         this.uv = array4;
         this.joint = array5;
         this.weight = array3;
         this.triangles = array2;
         this.winding = vote(array6, array, array2);
      }

      private static float vote(float[] array, float[] array3, int[] array2) {
         byte windingSum = 0;

         for (byte index = 0; index + 2 < array2.length; index += 3) {
            int v0Offset = array2[index] * 3;
            int v1Offset = array2[index + 1] * 3;
            int v2Offset = array2[index + 2] * 3;
            float edge1X = array[v1Offset] - array[v0Offset];
            float edge1Y = array[v1Offset + 1] - array[v0Offset + 1];
            float edge1Z = array[v1Offset + 2] - array[v0Offset + 2];
            float edge2X = array[v2Offset] - array[v0Offset];
            float edge2Y = array[v2Offset + 1] - array[v0Offset + 1];
            float edge2Z = array[v2Offset + 2] - array[v0Offset + 2];
            float windingDot = (edge1Y * edge2Z - edge1Z * edge2Y) * array3[v0Offset]
               + (edge1Z * edge2X - edge1X * edge2Z) * array3[v0Offset + 1]
               + (edge1X * edge2Y - edge1Y * edge2X) * array3[v0Offset + 2];
            windingSum += windingDot > 0.0F ? 1 : (windingDot < 0.0F ? -1 : 0);
         }

         return windingSum >= 0 ? 1.0F : -1.0F;
      }
   }
}
