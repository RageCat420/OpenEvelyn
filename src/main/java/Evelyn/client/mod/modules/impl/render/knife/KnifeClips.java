package Evelyn.client.mod.modules.impl.render.knife;

import java.io.DataInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class KnifeClips {
   static final int KNIFE = 0;
   static final int RIGHT_WRIST = 1;
   static final int LEFT_WRIST = 2;
   static final int RIGHT_FOREARM = 3;
   static final int LEFT_FOREARM = 4;
   final int bones;
   private final Map<String, KnifeClips.Clip> clips = new HashMap<>();

   private KnifeClips(int var1) {
      this.bones = var1;
   }

   static KnifeClips model(DataInputStream dataInputStream, Predicate<String> predicate) throws IOException {
      if (dataInputStream.readInt() != 1380073777) {
         throw new IOException("not an RBA1 file");
      } else {
         return rows(dataInputStream, KnifeMesh.count(dataInputStream, 512), predicate);
      }
   }

   static KnifeClips rows(DataInputStream dataInputStream, int var1, Predicate<String> predicate) throws IOException {
      KnifeClips knifeClips = new KnifeClips(var1);
      int var4 = KnifeMesh.count(dataInputStream, 2048);

      for (int index = 0; index < var4; index++) {
         String text = dataInputStream.readUTF();
         float var7 = dataInputStream.readFloat();
         int var8 = KnifeMesh.count(dataInputStream, 24000);
         long var9 = (long)var8 * knifeClips.bones * 10L;
         if (!predicate.test(text)) {
            dataInputStream.skipNBytes(var9 * 4L);
         } else {
            knifeClips.put(text, var7, var8, KnifeMesh.floats(dataInputStream, size(var9)));
         }
      }

      return knifeClips;
   }

   static KnifeClips hands(DataInputStream dataInputStream, Predicate<String> predicate) throws IOException {
      if (dataInputStream.readInt() != 1380075570) {
         throw new IOException("not an RBH2 file");
      }

      KnifeClips knifeClips = new KnifeClips(5);
      int var3 = KnifeMesh.count(dataInputStream, 2048);

      for (int index = 0; index < var3; index++) {
         String text = dataInputStream.readUTF();
         float var6 = dataInputStream.readFloat();
         int var7 = KnifeMesh.count(dataInputStream, 24000);
         if (!predicate.test(text)) {
            dataInputStream.skipNBytes(var7 * 5L * 16L * 4L);
         } else {
            float[] array = new float[size(var7 * 5L * 10L)];
            Matrix4f matrix4f = new Matrix4f();
            Vector3f vector3f = new Vector3f();
            Quaternionf quaternionf = new Quaternionf();

            for (byte var12 = 0; var12 < array.length; var12 += 10) {
               matrix4f.set(KnifeMesh.floats(dataInputStream, 16));
               matrix4f.getTranslation(vector3f);
               array[var12] = vector3f.x;
               array[var12 + 1] = vector3f.y;
               array[var12 + 2] = vector3f.z;
               matrix4f.getNormalizedRotation(quaternionf);
               array[var12 + 3] = quaternionf.x;
               array[var12 + 4] = quaternionf.y;
               array[var12 + 5] = quaternionf.z;
               array[var12 + 6] = quaternionf.w;
               matrix4f.getScale(vector3f);
               array[var12 + 7] = vector3f.x;
               array[var12 + 8] = vector3f.y;
               array[var12 + 9] = vector3f.z;
            }

            knifeClips.put(text, var6, var7, array);
         }
      }

      return knifeClips;
   }

   private static int size(long var0) throws IOException {
      if (var0 > 8000000L) {
         throw new IOException("clip too long");
      } else {
         return (int)var0;
      }
   }

   private void put(String text, float var2, int var3, float[] array) {
      if (var3 > 0) {
         this.clips.put(text, new KnifeClips.Clip(var2 > 0.0F ? var2 : 30.0F, var3, array));
      }
   }

   boolean has(String text) {
      return this.clips.containsKey(text);
   }

   double seconds(String text) {
      KnifeClips.Clip clip = this.clips.get(text);
      return clip == null ? 0.0 : clip.seconds();
   }

   boolean sample(String text, double var2, boolean var4, float[] array) {
      KnifeClips.Clip clip = this.clips.get(text);
      if (clip == null) {
         return false;
      }

      int var7 = this.bones * 10;
      double var8 = clip.seconds();
      double var10 = var8 <= 0.0 ? 0.0 : (var4 ? var2 % var8 : Math.min(var2, var8)) * clip.fps;
      int var12 = Math.max(0, Math.min(clip.frames - 1, (int)var10));
      int var13 = Math.min(clip.frames - 1, var12 + 1);
      mix(clip.data, var12 * var7, clip.data, var13 * var7, (float)Math.max(0.0, Math.min(1.0, var10 - var12)), array, this.bones);
      return true;
   }

   static void mix(float[] array, int var1, float[] array2, int var3, float var4, float[] array3, int var6) {
      int var7 = 0;

      for (byte var8 = 0; var7 < var6; var8 += 10) {
         for (int index = 0; index < 10; index++) {
            if (index < 3 || index > 6) {
               array3[var8 + index] = array[var1 + var8 + index] + (array2[var3 + var8 + index] - array[var1 + var8 + index]) * var4;
            }
         }

         int var20 = var1 + var8 + 3;
         int var10 = var3 + var8 + 3;
         float var11 = array[var20] * array2[var10] + array[var20 + 1] * array2[var10 + 1] + array[var20 + 2] * array2[var10 + 2] + array[var20 + 3] * array2[var10 + 3];
         float var12 = var11 < 0.0F ? -1.0F : 1.0F;
         float var13 = 1.0F - var4;
         float var14 = var4 * var12;
         if (var11 * var12 < 0.95F) {
            double var15 = Math.acos(Math.min(1.0F, var11 * var12));
            double var17 = Math.sin(var15);
            var13 = (float)(Math.sin((1.0F - var4) * var15) / var17);
            var14 = (float)(Math.sin(var4 * var15) / var17) * var12;
         }

         float var21 = array[var20] * var13 + array2[var10] * var14;
         float var16 = array[var20 + 1] * var13 + array2[var10 + 1] * var14;
         float var22 = array[var20 + 2] * var13 + array2[var10 + 2] * var14;
         float var18 = array[var20 + 3] * var13 + array2[var10 + 3] * var14;
         float var19 = (float)Math.sqrt(var21 * var21 + var16 * var16 + var22 * var22 + var18 * var18);
         var19 = var19 > 1.0E-6F ? var19 : 1.0F;
         array3[var8 + 3] = var21 / var19;
         array3[var8 + 4] = var16 / var19;
         array3[var8 + 5] = var22 / var19;
         array3[var8 + 6] = var18 / var19;
         var7++;
      }
   }

   static Matrix4f matrix(float[] array, int var1) {
      int var2 = var1 * 10;
      return new Matrix4f()
         .translationRotateScale(
            array[var2],
            array[var2 + 1],
            array[var2 + 2],
            array[var2 + 3],
            array[var2 + 4],
            array[var2 + 5],
            array[var2 + 6],
            array[var2 + 7],
            array[var2 + 8],
            array[var2 + 9]
         );
   }

   record Clip(float fps, int frames, float[] data) {
      double seconds() {
         return (double)(this.frames - 1) / this.fps;
      }
   }
}
