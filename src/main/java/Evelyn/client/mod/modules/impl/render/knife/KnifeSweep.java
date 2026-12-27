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
      KnifeSweep.Pose pose = (clipName, clipTime) -> {
         knifeClips.sample(clipName, clipTime, false, array3);
         boolean sampledBones = knifeClips2 != null && knifeClips2.bones == knifeMesh.bones && (knifeClips2.sample(clipName, clipTime, false, array) || knifeClips2.sample("idle", 0.0, false, array));
         knifeMesh.bones(sampledBones ? array : null);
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
               float maxSpeed = 1.0F;
               float tipDistance = new Vector3f(array2[0], array2[1], array2[2]).distance(array2[3], array2[4], array2[5]);

               for (int index2 = 7; index2 < array2.length / 7 * 0.6; index2++) {
                  maxSpeed = Math.max(maxSpeed, array2[index2 * 7 + 6]);
               }

               this.peaks.put(text, Math.min(maxSpeed, 35.0F * tipDistance));
            }
         }
      }
   }

   static KnifeSweep.Tip world(KnifeMesh knifeMesh, KnifeClips knifeClips) {
      KnifeSweep.Tip tip = null;
      float maxLengthSq = 0.0F;
      Vector3f vector3f = new Vector3f();
      float[] array = new float[knifeMesh.bones * 10];
      knifeMesh.bones(knifeClips != null && knifeClips.bones == knifeMesh.bones && knifeClips.sample("idle", 0.0, false, array) ? array : null);

      for (KnifeMesh.Part part : knifeMesh.parts) {
         if (!part.material.equals("motion_blur")) {
            int vertexIndex = 0;

            for (int index = Math.max(1, part.vertices / 600); vertexIndex < part.vertices; vertexIndex += index) {
               float count = knifeMesh.point(part, vertexIndex, vector3f).lengthSquared();
               if (count > maxLengthSq) {
                  maxLengthSq = count;
                  tip = new KnifeSweep.Tip(part, vertexIndex);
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
            int vertexIndex = 0;

            for (int index3 = Math.max(1, part2.vertices / 300); vertexIndex < part2.vertices; vertexIndex += index3) {
               list.add(new KnifeSweep.Tip(part2, vertexIndex));
            }
         }
      }

      double[] array = new double[list.size()];
      Vector3f[] array2 = new Vector3f[list.size()];
      Vector3f vector3f = new Vector3f();

      for (String text : list2) {
         for (double progress = 0.0; progress <= knifeClips.seconds(text); progress += 0.03333333333333333) {
            Matrix4f matrix4f = pose.at(text, progress);

            for (int index = 0; index < array2.length; index++) {
               matrix4f.transformPosition(knifeMesh.point(((KnifeSweep.Tip)list.get(index)).part, ((KnifeSweep.Tip)list.get(index)).vertex, vector3f));
               if (progress == 0.0) {
                  array2[index] = new Vector3f();
               } else {
                  array[index] += array2[index].distance(vector3f);
               }

               array2[index].set(vector3f);
            }
         }
      }

      byte bestIndex = 0;

      for (int index2 = 1; index2 < array.length; index2++) {
         bestIndex = (byte)(array[index2] > array[bestIndex] ? index2 : bestIndex);
      }

      return (KnifeSweep.Tip)list.get(bestIndex);
   }

   private static float[] way(KnifeMesh knifeMesh, KnifeSweep.Tip tip, String text, double duration, KnifeSweep.Pose pose) {
      int frameCount = (int)Math.ceil(duration * 120.0) + 1;
      float[] array2 = new float[frameCount * 7];
      Vector3f vector3f = new Vector3f();
      int frameIndex = 0;

      for (byte index6 = 0; frameIndex < frameCount; index6 += 7) {
         Matrix4f matrix4f = pose.at(text, frameIndex / 120.0);
         matrix4f.getTranslation(vector3f);
         array2[index6] = vector3f.x;
         array2[index6 + 1] = vector3f.y;
         array2[index6 + 2] = vector3f.z;
         matrix4f.transformPosition(knifeMesh.point(tip.part, tip.vertex, vector3f));
         array2[index6 + 3] = vector3f.x;
         array2[index6 + 4] = vector3f.y;
         array2[index6 + 5] = vector3f.z;
         frameIndex++;
      }

      for (int index3 = 0; index3 < frameCount; index3++) {
         int prevOffset = Math.max(0, index3 - 1) * 7;
         int nextOffset = Math.min(frameCount - 1, index3 + 1) * 7;
         float deltaX = array2[nextOffset + 3] - array2[prevOffset + 3];
         float deltaY = array2[nextOffset + 4] - array2[prevOffset + 4];
         float deltaZ = array2[nextOffset + 5] - array2[prevOffset + 5];
         array2[index3 * 7 + 6] = nextOffset == prevOffset ? 0.0F : (float)(Math.sqrt(deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ) * 120.0 * 7.0 / (nextOffset - prevOffset));
      }

      float[] array = new float[frameCount];

      for (int index2 = 0; index2 < frameCount; index2++) {
         for (int index = Math.max(0, index2 - 3); index <= Math.min(frameCount - 1, index2 + 3); index++) {
            array[index2] = Math.max(array[index2], array2[index * 7 + 6]);
         }
      }

      for (int index4 = 0; index4 < frameCount; index4++) {
         float speedSum = 0.0F;

         for (int index5 = index4 - 3; index5 <= index4 + 3; index5++) {
            speedSum += array[Math.max(0, Math.min(frameCount - 1, index5))];
         }

         array2[index4 * 7 + 6] = speedSum / 7.0F;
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

   float fast(String text, float speed) {
      float progress = Math.max(0.0F, Math.min(1.0F, (speed / this.peaks.get(text) - 0.22F) / 0.35F));
      return progress * progress * (3.0F - 2.0F * progress);
   }

   float at(String text, double time, Vector3f vector3f, Vector3f vector3f2) {
      float[] array = this.ways.get(text);
      double count = Math.max(0.0, Math.min(array.length / 7 - 1, time * 120.0));
      int frameOffset = (int)count * 7;
      int count2 = Math.min(array.length - 7, frameOffset + 7);
      float fraction = (float)(count - (int)count);
      vector3f.set(
         array[frameOffset] + (array[count2] - array[frameOffset]) * fraction,
         array[frameOffset + 1] + (array[count2 + 1] - array[frameOffset + 1]) * fraction,
         array[frameOffset + 2] + (array[count2 + 2] - array[frameOffset + 2]) * fraction
      );
      vector3f2.set(
         array[frameOffset + 3] + (array[count2 + 3] - array[frameOffset + 3]) * fraction,
         array[frameOffset + 4] + (array[count2 + 4] - array[frameOffset + 4]) * fraction,
         array[frameOffset + 5] + (array[count2 + 5] - array[frameOffset + 5]) * fraction
      );
      return array[frameOffset + 6] + (array[count2 + 6] - array[frameOffset + 6]) * fraction;
   }

   private interface Pose {
      Matrix4f at(String text, double time);
   }

   record Tip(KnifeMesh.Part part, int vertex) {
   }
}
