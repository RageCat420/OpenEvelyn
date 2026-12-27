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

   private KnifeClips(int slotId) {
      this.bones = slotId;
   }

   static KnifeClips model(DataInputStream dataInputStream, Predicate<String> predicate) throws IOException {
      if (dataInputStream.readInt() != 1380073777) {
         throw new IOException("not an RBA1 file");
      } else {
         return rows(dataInputStream, KnifeMesh.count(dataInputStream, 512), predicate);
      }
   }

   static KnifeClips rows(DataInputStream dataInputStream, int boneCount, Predicate<String> predicate) throws IOException {
      KnifeClips knifeClips = new KnifeClips(boneCount);
      int clipCount = KnifeMesh.count(dataInputStream, 2048);

      for (int index = 0; index < clipCount; index++) {
         String text = dataInputStream.readUTF();
         float readFloat2 = dataInputStream.readFloat();
         int frameCount = KnifeMesh.count(dataInputStream, 24000);
         long floatCount = (long)frameCount * knifeClips.bones * 10L;
         if (!predicate.test(text)) {
            dataInputStream.skipNBytes(floatCount * 4L);
         } else {
            knifeClips.put(text, readFloat2, frameCount, KnifeMesh.floats(dataInputStream, size(floatCount)));
         }
      }

      return knifeClips;
   }

   static KnifeClips hands(DataInputStream dataInputStream, Predicate<String> predicate) throws IOException {
      if (dataInputStream.readInt() != 1380075570) {
         throw new IOException("not an RBH2 file");
      }

      KnifeClips knifeClips = new KnifeClips(5);
      int clipCount = KnifeMesh.count(dataInputStream, 2048);

      for (int index = 0; index < clipCount; index++) {
         String text = dataInputStream.readUTF();
         float readFloat2 = dataInputStream.readFloat();
         int frameCount = KnifeMesh.count(dataInputStream, 24000);
         if (!predicate.test(text)) {
            dataInputStream.skipNBytes(frameCount * 5L * 16L * 4L);
         } else {
            float[] array = new float[size(frameCount * 5L * 10L)];
            Matrix4f matrix4f = new Matrix4f();
            Vector3f vector3f = new Vector3f();
            Quaternionf quaternionf = new Quaternionf();

            for (byte index2 = 0; index2 < array.length; index2 += 10) {
               matrix4f.set(KnifeMesh.floats(dataInputStream, 16));
               matrix4f.getTranslation(vector3f);
               array[index2] = vector3f.x;
               array[index2 + 1] = vector3f.y;
               array[index2 + 2] = vector3f.z;
               matrix4f.getNormalizedRotation(quaternionf);
               array[index2 + 3] = quaternionf.x;
               array[index2 + 4] = quaternionf.y;
               array[index2 + 5] = quaternionf.z;
               array[index2 + 6] = quaternionf.w;
               matrix4f.getScale(vector3f);
               array[index2 + 7] = vector3f.x;
               array[index2 + 8] = vector3f.y;
               array[index2 + 9] = vector3f.z;
            }

            knifeClips.put(text, readFloat2, frameCount, array);
         }
      }

      return knifeClips;
   }

   private static int size(long count) throws IOException {
      if (count > 8000000L) {
         throw new IOException("clip too long");
      } else {
         return (int)count;
      }
   }

   private void put(String text, float fps, int frames, float[] array) {
      if (frames > 0) {
         this.clips.put(text, new KnifeClips.Clip(fps > 0.0F ? fps : 30.0F, frames, array));
      }
   }

   boolean has(String text) {
      return this.clips.containsKey(text);
   }

   double seconds(String text) {
      KnifeClips.Clip clip = this.clips.get(text);
      return clip == null ? 0.0 : clip.seconds();
   }

   boolean sample(String text, double y, boolean looping, float[] array) {
      KnifeClips.Clip clip = this.clips.get(text);
      if (clip == null) {
         return false;
      }

      int bones2 = this.bones * 10;
      double seconds2 = clip.seconds();
      double framePosition = seconds2 <= 0.0 ? 0.0 : (looping ? y % seconds2 : Math.min(y, seconds2)) * clip.fps;
      int frameIndex = Math.max(0, Math.min(clip.frames - 1, (int)framePosition));
      int nextFrameIndex = Math.min(clip.frames - 1, frameIndex + 1);
      mix(clip.data, frameIndex * bones2, clip.data, nextFrameIndex * bones2, (float)Math.max(0.0, Math.min(1.0, framePosition - frameIndex)), array, this.bones);
      return true;
   }

   static void mix(float[] array, int fromOffset, float[] array2, int toOffset, float blend, float[] array3, int boneCount) {
      int boneIndex = 0;

      for (byte index2 = 0; boneIndex < boneCount; index2 += 10) {
         for (int index = 0; index < 10; index++) {
            if (index < 3 || index > 6) {
               array3[index2 + index] = array[fromOffset + index2 + index] + (array2[toOffset + index2 + index] - array[fromOffset + index2 + index]) * blend;
            }
         }

         int fromQuatOffset = fromOffset + index2 + 3;
         int toQuatOffset = toOffset + index2 + 3;
         float dot = array[fromQuatOffset] * array2[toQuatOffset] + array[fromQuatOffset + 1] * array2[toQuatOffset + 1] + array[fromQuatOffset + 2] * array2[toQuatOffset + 2] + array[fromQuatOffset + 3] * array2[toQuatOffset + 3];
         float sign = dot < 0.0F ? -1.0F : 1.0F;
         float fromWeight = 1.0F - blend;
         float toWeight = blend * sign;
         if (dot * sign < 0.95F) {
            double angle = Math.acos(Math.min(1.0F, dot * sign));
            double sinAngle = Math.sin(angle);
            fromWeight = (float)(Math.sin((1.0F - blend) * angle) / sinAngle);
            toWeight = (float)(Math.sin(blend * angle) / sinAngle) * sign;
         }

         float qx = array[fromQuatOffset] * fromWeight + array2[toQuatOffset] * toWeight;
         float qy = array[fromQuatOffset + 1] * fromWeight + array2[toQuatOffset + 1] * toWeight;
         float qz = array[fromQuatOffset + 2] * fromWeight + array2[toQuatOffset + 2] * toWeight;
         float qw = array[fromQuatOffset + 3] * fromWeight + array2[toQuatOffset + 3] * toWeight;
         float distance = (float)Math.sqrt(qx * qx + qy * qy + qz * qz + qw * qw);
         distance = distance > 1.0E-6F ? distance : 1.0F;
         array3[index2 + 3] = qx / distance;
         array3[index2 + 4] = qy / distance;
         array3[index2 + 5] = qz / distance;
         array3[index2 + 6] = qw / distance;
         boneIndex++;
      }
   }

   static Matrix4f matrix(float[] array, int boneIndex) {
      int offset = boneIndex * 10;
      return new Matrix4f()
         .translationRotateScale(
            array[offset],
            array[offset + 1],
            array[offset + 2],
            array[offset + 3],
            array[offset + 4],
            array[offset + 5],
            array[offset + 6],
            array[offset + 7],
            array[offset + 8],
            array[offset + 9]
         );
   }

   record Clip(float fps, int frames, float[] data) {
      double seconds() {
         return (double)(this.frames - 1) / this.fps;
      }
   }
}
