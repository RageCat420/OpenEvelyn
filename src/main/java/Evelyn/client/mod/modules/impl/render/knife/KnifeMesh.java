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

      int var4 = count(dataInputStream, 64);

      for (int index2 = 0; index2 < var4; index2++) {
         this.parts.add(this.part(dataInputStream));
      }
   }

   private KnifeMesh.Part part(DataInputStream dataInputStream) throws IOException {
      String text = dataInputStream.readUTF();
      int var3 = count(dataInputStream, 350000);
      int var4 = count(dataInputStream, 1500000);
      float[] array = new float[var3 * 3];
      float[] array5 = new float[var3 * 3];
      float[] array3 = new float[var3 * 2];
      int[] array2 = new int[var3 * 4];
      float[] array6 = new float[var3 * 4];

      for (int index6 = 0; index6 < var3; index6++) {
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

         float var17 = 0.0F;

         for (int index2 = 0; index2 < 4; index2++) {
            float var13 = dataInputStream.readFloat();
            array6[index6 * 4 + index2] = array2[index6 * 4 + index2] < this.bones && var13 > 1.0E-5F ? var13 : 0.0F;
            var17 += array6[index6 * 4 + index2];
         }

         for (int index5 = 0; index5 < 4; index5++) {
            array6[index6 * 4 + index5] = var17 > 0.0F ? array6[index6 * 4 + index5] / var17 : 0.0F;
            if (array6[index6 * 4 + index5] == 0.0F) {
               array2[index6 * 4 + index5] = 0;
            }
         }
      }

      int[] array4 = new int[var4 - var4 % 3];

      for (int index7 = 0; index7 < var4; index7++) {
         int var20 = dataInputStream.readInt();
         if (var20 < 0 || var20 >= var3) {
            throw new IOException("vertex index");
         }

         if (index7 < array4.length) {
            array4[index7] = var20;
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
      int var4 = 0;

      for (byte var5 = 0; var4 < this.bones; var5 += 10) {
         quaternionf.set(array[var5 + 3], array[var5 + 4], array[var5 + 5], array[var5 + 6]).normalize();
         matrix4f.translationRotateScale(array[var5], array[var5 + 1], array[var5 + 2], quaternionf.x, quaternionf.y, quaternionf.z, quaternionf.w, array[var5 + 7], array[var5 + 8], array[var5 + 9]);
         if (this.parent[var4] >= 0) {
            this.world[this.parent[var4]].mul(matrix4f, this.world[var4]);
         } else {
            this.world[var4].set(matrix4f);
         }

         this.world[var4].mul(this.inverseBind[var4], matrix4f);
         int var6 = var4 * 12;
         this.skin[var6] = matrix4f.m00();
         this.skin[var6 + 1] = matrix4f.m10();
         this.skin[var6 + 2] = matrix4f.m20();
         this.skin[var6 + 3] = matrix4f.m30();
         this.skin[var6 + 4] = matrix4f.m01();
         this.skin[var6 + 5] = matrix4f.m11();
         this.skin[var6 + 6] = matrix4f.m21();
         this.skin[var6 + 7] = matrix4f.m31();
         this.skin[var6 + 8] = matrix4f.m02();
         this.skin[var6 + 9] = matrix4f.m12();
         this.skin[var6 + 10] = matrix4f.m22();
         this.skin[var6 + 11] = matrix4f.m32();
         var4++;
      }

      return true;
   }

   Vector3f point(KnifeMesh.Part part2, int var2, Vector3f vector3f) {
      float var4 = part2.restPosition[var2 * 3];
      float var5 = part2.restPosition[var2 * 3 + 1];
      float var6 = part2.restPosition[var2 * 3 + 2];
      vector3f.set(var4, var5, var6);
      if (!this.posed) {
         return vector3f;
      }

      float var7 = 0.0F;
      float var8 = 0.0F;
      float var9 = 0.0F;
      float var10 = 0.0F;

      for (int index = var2 * 4; index < var2 * 4 + 4; index++) {
         float var12 = part2.weight[index];
         if (var12 > 0.0F) {
            int var13 = part2.joint[index] * 12;
            var7 += var12 * (this.skin[var13] * var4 + this.skin[var13 + 1] * var5 + this.skin[var13 + 2] * var6 + this.skin[var13 + 3]);
            var8 += var12 * (this.skin[var13 + 4] * var4 + this.skin[var13 + 5] * var5 + this.skin[var13 + 6] * var6 + this.skin[var13 + 7]);
            var9 += var12 * (this.skin[var13 + 8] * var4 + this.skin[var13 + 9] * var5 + this.skin[var13 + 10] * var6 + this.skin[var13 + 11]);
            var10 += var12;
         }
      }

      return var10 > 0.0F ? vector3f.set(var7, var8, var9) : vector3f;
   }

   private void pose(KnifeMesh.Part part2, float[] array3) {
      float[] array = part2.restPosition;
      float[] array2 = part2.restNormal;
      int var5 = -1;

      for (int index3 = 0; index3 < part2.vertices; index3++) {
         int var7 = index3 * 4;
         if (part2.weight[var7] > 0.9999F) {
            if (var5 != part2.joint[var7]) {
               var5 = part2.joint[var7];
               System.arraycopy(this.skin, var5 * 12, array3, 0, 12);
            }
         } else {
            var5 = -1;
            Arrays.fill(array3, 0.0F);

            for (int index2 = 0; index2 < 4; index2++) {
               float var9 = part2.weight[var7 + index2];
               if (var9 > 0.0F) {
                  int var10 = part2.joint[var7 + index2] * 12;

                  for (int index = 0; index < 12; index++) {
                     array3[index] += var9 * this.skin[var10 + index];
                  }
               }
            }
         }

         int var12 = index3 * 3;
         float var13 = array[var12];
         float var15 = array[var12 + 1];
         float var17 = array[var12 + 2];
         part2.position[var12] = array3[0] * var13 + array3[1] * var15 + array3[2] * var17 + array3[3];
         part2.position[var12 + 1] = array3[4] * var13 + array3[5] * var15 + array3[6] * var17 + array3[7];
         part2.position[var12 + 2] = array3[8] * var13 + array3[9] * var15 + array3[10] * var17 + array3[11];
         var13 = array2[var12];
         var15 = array2[var12 + 1];
         var17 = array2[var12 + 2];
         part2.normal[var12] = array3[0] * var13 + array3[1] * var15 + array3[2] * var17;
         part2.normal[var12 + 1] = array3[4] * var13 + array3[5] * var15 + array3[6] * var17;
         part2.normal[var12 + 2] = array3[8] * var13 + array3[9] * var15 + array3[10] * var17;
      }
   }

   static int count(DataInputStream dataInputStream, int var1) throws IOException {
      int var2 = dataInputStream.readInt();
      if (var2 >= 0 && var2 <= var1) {
         return var2;
      } else {
         throw new IOException("count " + var2);
      }
   }

   static float[] floats(DataInputStream dataInputStream, int var1) throws IOException {
      float[] array = new float[var1];

      for (int index = 0; index < var1; index++) {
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
         byte var3 = 0;

         for (byte var4 = 0; var4 + 2 < array2.length; var4 += 3) {
            int var5 = array2[var4] * 3;
            int var6 = array2[var4 + 1] * 3;
            int var7 = array2[var4 + 2] * 3;
            float var8 = array[var6] - array[var5];
            float var9 = array[var6 + 1] - array[var5 + 1];
            float var10 = array[var6 + 2] - array[var5 + 2];
            float var11 = array[var7] - array[var5];
            float var12 = array[var7 + 1] - array[var5 + 1];
            float var13 = array[var7 + 2] - array[var5 + 2];
            float var14 = (var9 * var13 - var10 * var12) * array3[var5]
               + (var10 * var11 - var8 * var13) * array3[var5 + 1]
               + (var8 * var12 - var9 * var11) * array3[var5 + 2];
            var3 += var14 > 0.0F ? 1 : (var14 < 0.0F ? -1 : 0);
         }

         return var3 >= 0 ? 1.0F : -1.0F;
      }
   }
}
