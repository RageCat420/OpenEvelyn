package Evelyn.client.mod.modules.impl.render.knife;

import java.io.DataInputStream;
import java.io.IOException;
import java.util.function.Predicate;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class KnifeMotion {
   static final int HIPS = 1;
   static final int UPPER_FIRST = 3;
   static final int UPPER_LAST = 18;
   static final int RIGHT_ARM = 6;
   static final int RIGHT_FOREARM = 7;
   static final int RIGHT_HAND = 8;
   static final int RIGHT_WEAPON = 9;
   static final int NECK = 11;
   static final int LEFT_ARM = 14;
   static final int LEFT_FOREARM = 15;
   static final int LEFT_HAND = 16;
   static final int LEFT_THIGH = 19;
   static final int LEFT_SHIN = 20;
   static final int LEFT_FOOT = 21;
   static final int LEFT_TOES = 22;
   static final int RIGHT_THIGH = 23;
   static final int RIGHT_SHIN = 24;
   static final int RIGHT_FOOT = 25;
   static final int RIGHT_TOES = 26;
   static final int BONES = 27;
   final KnifeClips clips;
   private final int[] parent = new int[27];
   final float ground;

   KnifeMotion(DataInputStream dataInputStream) throws IOException {
      if (dataInputStream.readInt() == 1111773233 && dataInputStream.readInt() == 27) {
         for (int index = 0; index < 27; index++) {
            dataInputStream.readUTF();
            this.parent[index] = dataInputStream.readInt();
            if (this.parent[index] >= index) {
               throw new IOException("bone order");
            }
         }

         this.clips = KnifeClips.rows(dataInputStream, 27, wanted());
         if (!this.clips.has("common/idle")) {
            throw new IOException("common/idle is missing");
         }

         float[] array2 = new float[270];
         this.clips.sample("common/idle", 0.0, false, array2);
         Vector3f[] array = vectors();
         this.place(array2, array, turns());
         this.ground = Math.min(array[22].y, array[26].y);
      } else {
         throw new IOException("not a BDP1 file");
      }
   }

   private static Predicate<String> wanted() {
      return text2 -> {
         String text = text2.substring(text2.lastIndexOf(47) + 1);
         return text2.startsWith("common/")
            ? !text.contains("prone")
               && !text.contains("reference")
               && !text.contains("exit")
               && (!text.contains("enter") || text.contains("jump"))
               && !text.contains("crouch_run")
               && !text.startsWith("swim_up")
               && !text.startsWith("swim_down")
            : text2.startsWith("w") && (text.startsWith("attack") || text.startsWith("equip") || text.equals("idle_pose"));
      };
   }

   static Vector3f[] vectors() {
      Vector3f[] array = new Vector3f[27];

      for (int index = 0; index < 27; index++) {
         array[index] = new Vector3f();
      }

      return array;
   }

   static Quaternionf[] turns() {
      Quaternionf[] array = new Quaternionf[27];

      for (int index = 0; index < 27; index++) {
         array[index] = new Quaternionf();
      }

      return array;
   }

   void place(float[] array3, Vector3f[] array2, Quaternionf[] array) {
      int boneIndex = 0;

      for (byte index = 0; boneIndex < 27; index += 10) {
         array2[boneIndex].set(array3[index], array3[index + 1], array3[index + 2]);
         array[boneIndex].set(array3[index + 3], array3[index + 4], array3[index + 5], array3[index + 6]).normalize();
         int parent2 = this.parent[boneIndex];
         if (parent2 >= 0) {
            array[parent2].transform(array2[boneIndex]).add(array2[parent2]);
            array[parent2].mul(array[boneIndex], array[boneIndex]);
         }

         boneIndex++;
      }
   }
}
