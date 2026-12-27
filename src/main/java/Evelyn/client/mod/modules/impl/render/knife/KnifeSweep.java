package Evelyn.client.mod.modules.impl.render.knife;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class KnifeSweep {
   static final double RATE = 120.0;
   private static final int ROW = 7;
   private final Map<String, float[]> ways = new HashMap<>();
   private final Map<String, Float> peaks = new HashMap<>();

   KnifeSweep(KnifeMesh knifeMesh, KnifeClips knifeClips2, KnifeClips knifeClips) {
      float[] array3 = new float[50];
      float[] array = new float[knifeMesh.bones * 10];
      KnifeSweep.Pose pose = (var5x, var6x) -> {
         knifeClips.sample(var5x, var6x, false, array3);
         boolean var8 = knifeClips2 != null && knifeClips2.bones == knifeMesh.bones && (knifeClips2.sample(var5x, var6x, false, array) || knifeClips2.sample("idle", 0.0, false, array));
         knifeMesh.bones(var8 ? array : null);
         return KnifeClips.matrix(array3, 0);
      };

      for (String text2 : new String[]{"", "sheathed_"}) {
         ArrayList<String> list = new ArrayList<>();

         for (int index = 1; index <= 3; index++) {
            if (knifeClips.has(text2 + "attack" + index)) {
               list.add(text2 + "attack" + index);
            }
         }

         if (!list.isEmpty()) {
            KnifeSweep.Tip tip = find(knifeMesh, list, knifeClips, pose);

            for (String text : list) {
               float[] array2 = way(knifeMesh, tip, text, knifeClips.seconds(text), pose);
               this.ways.put(text, array2);
               float var16 = 1.0F;
               float var17 = new Vector3f(array2[0], array2[1], array2[2]).distance(array2[3], array2[4], array2[5]);

               for (int index2 = 7; index2 < array2.length / 7 * 0.6; index2++) {
                  var16 = Math.max(var16, array2[index2 * 7 + 6]);
               }

               this.peaks.put(text, Math.min(var16, 35.0F * var17));
            }
         }
      }
   }

   static KnifeSweep.Tip world(KnifeMesh knifeMesh, KnifeClips knifeClips) {
      KnifeSweep.Tip tip = null;
      float var3 = 0.0F;
      Vector3f vector3f = new Vector3f();
      float[] array = new float[knifeMesh.bones * 10];
      knifeMesh.bones(knifeClips != null && knifeClips.bones == knifeMesh.bones && knifeClips.sample("idle", 0.0, false, array) ? array : null);

      for (KnifeMesh.Part part : knifeMesh.parts) {
         if (!part.material.equals("motion_blur")) {
            int var8 = 0;

            for (int index = Math.max(1, part.vertices / 600); var8 < part.vertices; var8 += index) {
               float count = knifeMesh.point(part, var8, vector3f).lengthSquared();
               if (count > var3) {
                  var3 = count;
                  tip = new KnifeSweep.Tip(part, var8);
               }
            }
         }
      }

      return tip;
   }

   private static KnifeSweep.Tip find(KnifeMesh knifeMesh, List<String> list2, KnifeClips knifeClips, KnifeSweep.Pose pose) {
      ArrayList list = new ArrayList();

      for (KnifeMesh.Part part2 : knifeMesh.parts) {
         if (!part2.material.equals("motion_blur")) {
            int var7 = 0;

            for (int index3 = Math.max(1, part2.vertices / 300); var7 < part2.vertices; var7 += index3) {
               list.add(new KnifeSweep.Tip(part2, var7));
            }
         }
      }

      double[] array = new double[list.size()];
      Vector3f[] array2 = new Vector3f[list.size()];
      Vector3f vector3f = new Vector3f();

      for (String text : list2) {
         for (double var10 = 0.0; var10 <= knifeClips.seconds(text); var10 += 0.03333333333333333) {
            Matrix4f matrix4f = pose.at(text, var10);

            for (int index = 0; index < array2.length; index++) {
               matrix4f.transformPosition(knifeMesh.point(((KnifeSweep.Tip)list.get(index)).part, ((KnifeSweep.Tip)list.get(index)).vertex, vector3f));
               if (var10 == 0.0) {
                  array2[index] = new Vector3f();
               } else {
                  array[index] += array2[index].distance(vector3f);
               }

               array2[index].set(vector3f);
            }
         }
      }

      byte var18 = 0;

      for (int index2 = 1; index2 < array.length; index2++) {
         var18 = (byte)(array[index2] > array[var18] ? index2 : var18);
      }

      return (KnifeSweep.Tip)list.get(var18);
   }

   private static float[] way(KnifeMesh knifeMesh, KnifeSweep.Tip tip, String text, double var3, KnifeSweep.Pose pose) {
      int var6 = (int)Math.ceil(var3 * 120.0) + 1;
      float[] array2 = new float[var6 * 7];
      Vector3f vector3f = new Vector3f();
      int var9 = 0;

      for (byte var10 = 0; var9 < var6; var10 += 7) {
         Matrix4f matrix4f = pose.at(text, var9 / 120.0);
         matrix4f.getTranslation(vector3f);
         array2[var10] = vector3f.x;
         array2[var10 + 1] = vector3f.y;
         array2[var10 + 2] = vector3f.z;
         matrix4f.transformPosition(knifeMesh.point(tip.part, tip.vertex, vector3f));
         array2[var10 + 3] = vector3f.x;
         array2[var10 + 4] = vector3f.y;
         array2[var10 + 5] = vector3f.z;
         var9++;
      }

      for (int index3 = 0; index3 < var6; index3++) {
         int var17 = Math.max(0, index3 - 1) * 7;
         int var20 = Math.min(var6 - 1, index3 + 1) * 7;
         float var12 = array2[var20 + 3] - array2[var17 + 3];
         float var13 = array2[var20 + 4] - array2[var17 + 4];
         float var14 = array2[var20 + 5] - array2[var17 + 5];
         array2[index3 * 7 + 6] = var20 == var17 ? 0.0F : (float)(Math.sqrt(var12 * var12 + var13 * var13 + var14 * var14) * 120.0 * 7.0 / (var20 - var17));
      }

      float[] array = new float[var6];

      for (int index2 = 0; index2 < var6; index2++) {
         for (int index = Math.max(0, index2 - 3); index <= Math.min(var6 - 1, index2 + 3); index++) {
            array[index2] = Math.max(array[index2], array2[index * 7 + 6]);
         }
      }

      for (int index4 = 0; index4 < var6; index4++) {
         float var22 = 0.0F;

         for (int index5 = index4 - 3; index5 <= index4 + 3; index5++) {
            var22 += array[Math.max(0, Math.min(var6 - 1, index5))];
         }

         array2[index4 * 7 + 6] = var22 / 7.0F;
      }

      return array2;
   }

   boolean has(String text) {
      return this.ways.containsKey(text);
   }

   double seconds(String text) {
      float[] array = this.ways.get(text);
      return array == null ? 0.0 : (array.length / 7 - 1) / 120.0;
   }

   float fast(String text, float var2) {
      float var3 = Math.max(0.0F, Math.min(1.0F, (var2 / this.peaks.get(text) - 0.22F) / 0.35F));
      return var3 * var3 * (3.0F - 2.0F * var3);
   }

   float at(String text, double var2, Vector3f vector3f, Vector3f vector3f2) {
      float[] array = this.ways.get(text);
      double count = Math.max(0.0, Math.min(array.length / 7 - 1, var2 * 120.0));
      int var9 = (int)count * 7;
      int count2 = Math.min(array.length - 7, var9 + 7);
      float var11 = (float)(count - (int)count);
      vector3f.set(
         array[var9] + (array[count2] - array[var9]) * var11,
         array[var9 + 1] + (array[count2 + 1] - array[var9 + 1]) * var11,
         array[var9 + 2] + (array[count2 + 2] - array[var9 + 2]) * var11
      );
      vector3f2.set(
         array[var9 + 3] + (array[count2 + 3] - array[var9 + 3]) * var11,
         array[var9 + 4] + (array[count2 + 4] - array[var9 + 4]) * var11,
         array[var9 + 5] + (array[count2 + 5] - array[var9 + 5]) * var11
      );
      return array[var9 + 6] + (array[count2 + 6] - array[var9 + 6]) * var11;
   }

   private interface Pose {
      Matrix4f at(String text, double var2);
   }

   record Tip(KnifeMesh.Part part, int vertex) {
   }
}
