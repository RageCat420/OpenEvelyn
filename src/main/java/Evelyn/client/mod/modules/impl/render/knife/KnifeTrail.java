package Evelyn.client.mod.modules.impl.render.knife;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

public final class KnifeTrail {
   private static final double LIFE = 0.28;
   private static final double SPARK = 0.4;
   private static final int STEPS = 40;
   private static final int FULL = 15728880;
   private static final float CORE = 0.016F;
   private static final float HALO = 0.065F;
   private static final int[] OTHER = new int[]{6088447, 9059583};
   private static final Map<String, int[]> COLORS = Map.ofEntries(
      Map.entry("w01", OTHER),
      Map.entry("w02", new int[]{15003391, 8164280}),
      Map.entry("w03", new int[]{10335487, 4278496}),
      Map.entry("w04", new int[]{14928127, 8011248}),
      Map.entry("w05", new int[]{16771496, 15112736}),
      Map.entry("w06", new int[]{16732232, 9175064}),
      Map.entry("w07", new int[]{16773316, 14260538}),
      Map.entry("w08", new int[]{15397631, 9479880}),
      Map.entry("w09", new int[]{7128319, 1853656}),
      Map.entry("w10", new int[]{16738896, 10489888}),
      Map.entry("w11", new int[]{16768122, 12614168}),
      Map.entry("w12", new int[]{16758936, 11026472}),
      Map.entry("w13", new int[]{15266554, 9215148}),
      Map.entry("w14", new int[]{16769192, 13642280}),
      Map.entry("w15", new int[]{16747072, 12590096}),
      Map.entry("w16", new int[]{15134454, 8950948}),
      Map.entry("w17", new int[]{15134454, 8950948}),
      Map.entry("w18", new int[]{16765136, 10496048}),
      Map.entry("w19", new int[]{16734810, 9964572})
   );
   private static final int[] POP = new int[]{16773754, 3135050};
   private static final int[] KILL = new int[]{16747158, 16715824};
   private static Identifier veil;
   private static Identifier edge;
   private static Identifier spark;

   private KnifeTrail() {
   }

   private static Identifier upload(String text, KnifeImage knifeImage) {
      Identifier id = Identifier.fromNamespaceAndPath("evelyn", "knife/" + text);
      NativeImage[] array = knifeImage.levels();

      try {
         Minecraft.getInstance().getTextureManager().register(id, new KnifeTexture(text, array));
      } finally {
         for (NativeImage nativeImage : array) {
            nativeImage.close();
         }
      }

      return id;
   }

   private static float smooth(float edge0, float edge1, float x) {
      float t = Math.max(0.0F, Math.min(1.0F, (x - edge0) / (edge1 - edge0)));
      return t * t * (3.0F - 2.0F * t);
   }

   private static float hash(int seed) {
      seed = (seed ^ 61 ^ seed >>> 16) * 9;
      seed = (seed ^ seed >>> 4) * 668265261;
      return ((seed ^ seed >>> 15) & 65535) / 65535.0F;
   }

   private static float lines(float x, int frequency, int seed) {
      float scaled = x * frequency;
      int cell = (int)scaled;
      float hash2 = hash(cell + seed);
      float hash3 = hash(cell + 1 + seed);
      return hash2 + (hash3 - hash2) * smooth(0.0F, 1.0F, scaled - cell);
   }

   private static void textures() {
      if (veil == null) {
         short width = 128;
         byte height = 64;
         int[] array3 = new int[width * height];
         int[] array = new int[width * height];

         for (int index = 0; index < height; index++) {
            float v = (index + 0.5F) / height;
            float noise = 0.65F * lines(v, 7, 11) + 0.35F * lines(v, 19, 400);

            for (int index2 = 0; index2 < width; index2++) {
               float u = (index2 + 0.5F) / width;
               float smooth2 = smooth(0.0F, 0.06F, v) * (float)Math.pow(1.0F - v, 1.5);
               float veilMask = 1.0F - smooth(0.3F + 0.4F * noise, 0.65F + 0.35F * noise, u);
               array3[index * width + index2] = Math.round(255.0F * Math.min(1.0F, smooth2 * veilMask * (0.5F + 0.7F * noise))) << 24 | 16777215;
               float centerDistance = Math.abs(v * 2.0F - 1.0F);
               float sparkIntensity = (float)Math.exp(-5.0F * centerDistance * centerDistance) * (1.0F - smooth(0.8F, 1.0F, centerDistance)) * (float)Math.pow(1.0F - u, 0.9);
               array[index * width + index2] = Math.round(255.0F * sparkIntensity) << 24 | 16777215;
            }
         }

         byte sparkSize = 32;
         int[] array2 = new int[sparkSize * sparkSize];

         for (int index4 = 0; index4 < sparkSize; index4++) {
            for (int index3 = 0; index3 < sparkSize; index3++) {
               float nx = (index3 + 0.5F) / sparkSize * 2.0F - 1.0F;
               float ny = (index4 + 0.5F) / sparkSize * 2.0F - 1.0F;
               array2[index4 * sparkSize + index3] = Math.round(255.0F * (float)Math.pow(Math.max(0.0, 1.0 - Math.sqrt(nx * nx + ny * ny)), 1.3)) << 24
                  | 16777215;
            }
         }

         edge = upload("trail_edge", new KnifeImage(width, height, array));
         spark = upload("trail_spark", new KnifeImage(sparkSize, sparkSize, array2));
         veil = upload("trail_veil", new KnifeImage(width, height, array3));
      }
   }

   private static int alpha(float opacity) {
      return Math.max(0, Math.min(255, Math.round(opacity * 255.0F))) << 24;
   }

   private static int mix(int startColor, int endColor, float progress) {
      int result = 0;

      for (byte index = 0; index < 24; index += 8) {
         int startChannel = startColor >> index & 0xFF;
         int endChannel = endColor >> index & 0xFF;
         result |= Math.round(startChannel + (endChannel - startChannel) * progress) << index;
      }

      return result;
   }

   private static int[] colors(KnifeTrail.Look look, String text, KnifeDuel.Mood mood) {
      return switch (mood) {
         case Pop -> POP;
         case Kill -> KILL;
         case Normal -> look.custom ? new int[]{look.head, look.tail} : (int[])COLORS.getOrDefault(text, OTHER);
      };
   }

   private static float broad(KnifeDuel.Mood mood) {
      return switch (mood) {
         case Pop -> 1.4F;
         case Kill -> 1.8F;
         case Normal -> 1.0F;
      };
   }

   private static float width(KnifeTrail.Look look, KnifeDuel.Mood mood) {
      return Math.min(1.0F, look.width * broad(mood));
   }

   private static float strength(KnifeTrail.Look look, KnifeDuel.Mood mood) {
      return look.strength * (mood == KnifeDuel.Mood.Normal ? 0.95F : 1.0F) * (KnifeShader.shaderPack() ? 0.75F : 1.0F);
   }

   static void near(
      KnifeTrail.Look look,
      KnifeWeapon knifeWeapon,
      String text,
      double elapsed,
      double until,
      float scale,
      KnifeDuel.Mood mood,
      int playIndex,
      Matrix4fc matrix4fc,
      PoseStack poseStack,
      SubmitNodeCollector submitNodeCollector
   ) {
      KnifeSweep knifeSweep = knifeWeapon.sweep;
      if (look.on && knifeSweep.has(text)) {
         double count = 0.28 * look.length;
         double endTime = Math.min(until, knifeSweep.seconds(text));
         if (!(elapsed - endTime >= Math.max(count, look.sparks ? 0.4 : 0.0))) {
            textures();
            int[] array = colors(look, knifeWeapon.id, mood);
            float strength2 = strength(look, mood);
            double trailStart = Math.max(0.0, elapsed - count);
            double trailEnd = Math.min(elapsed, endTime);
            if (trailEnd > trailStart) {
               Vector3f vector3f = new Vector3f();
               Vector3f vector3f2 = new Vector3f();
               KnifeTrail.Ribbon ribbon = new KnifeTrail.Ribbon(41, width(look, mood), 0.08F);

               for (int index = 0; index <= 40; index++) {
                  double sampleTime = trailEnd - (trailEnd - trailStart) * index / 40.0;
                  float visibility = knifeSweep.fast(text, knifeSweep.at(text, sampleTime, vector3f, vector3f2));
                  vector3f2.sub(vector3f).mul(scale).add(vector3f);
                  matrix4fc.transformPosition(vector3f);
                  matrix4fc.transformPosition(vector3f2);
                  ribbon.add(vector3f, vector3f2, (float)((elapsed - sampleTime) / count), visibility * smooth(0.0F, 0.06F, (float)sampleTime));
               }

               ribbon.submit(array, strength2, broad(mood), poseStack, submitNodeCollector);
            }

            if (look.sparks) {
               sparks(knifeSweep, text, elapsed, endTime, scale, mood, playIndex, matrix4fc, mix(16777215, array[0], 0.55F), strength2, poseStack, submitNodeCollector);
            }
         }
      }
   }

   private static void sparks(
      KnifeSweep knifeSweep,
      String text,
      double elapsed,
      double endTime,
      float scale,
      KnifeDuel.Mood mood,
      int playIndex,
      Matrix4fc matrix4fc,
      int color,
      float strength,
      PoseStack poseStack,
      SubmitNodeCollector submitNodeCollector
   ) {
      double spacing = mood == KnifeDuel.Mood.Normal ? 0.014 : 0.005;
      int startIndex = Math.max(1, (int)Math.ceil((elapsed - 0.4) / spacing));
      int endIndex = (int)Math.floor(Math.min(elapsed, endTime) / spacing);
      if (endIndex >= startIndex) {
         float[] array = new float[(endIndex - startIndex + 1) * 8];
         int cursor = 0;
         Vector3f vector3f3 = new Vector3f();
         Vector3f vector3f5 = new Vector3f();
         Vector3f vector3f = new Vector3f();
         Vector3f vector3f4 = new Vector3f();
         Vector3f vector3f2 = new Vector3f();

         for (int index = startIndex; index <= endIndex; index++) {
            int seed = playIndex * 7919 + index * 31;
            double sparkTime = index * spacing;
            float lifetime = 0.4F * (0.45F + 0.55F * hash(seed + 1));
            float age = (float)(elapsed - sparkTime);
            float visibility = knifeSweep.fast(text, knifeSweep.at(text, sparkTime, vector3f3, vector3f5));
            if (!(age >= lifetime) && !(sparkTime < 0.05) && !(visibility < 0.35F + 0.5F * hash(seed + 2))) {
               knifeSweep.at(text, sparkTime - 0.01, vector3f2, vector3f);
               knifeSweep.at(text, sparkTime + 0.01, vector3f2, vector3f4);
               vector3f4.sub(vector3f).mul(5.0F);
               float count = vector3f4.length();
               if (count > 1.6F) {
                  vector3f4.mul(1.6F / count);
               }

               vector3f4.add((hash(seed + 3) - 0.5F) * 0.6F, (hash(seed + 4) - 0.35F) * 0.6F, (hash(seed + 5) - 0.5F) * 0.6F);
               float travel = (1.0F - (float)Math.exp(-4.0F * age)) / 4.0F;
               Vector3f vector3f6 = vector3f5.sub(vector3f3).mul(scale * (0.85F + 0.15F * hash(seed + 6))).add(vector3f3).fma(travel, vector3f4);
               vector3f6.y -= 0.9F * age * age;
               vector3f4.mul((float)Math.exp(-4.0F * age));
               vector3f4.y -= 1.8F * age;
               matrix4fc.transformPosition(vector3f6);
               matrix4fc.transformDirection(vector3f4);
               array[cursor++] = vector3f6.x;
               array[cursor++] = vector3f6.y;
               array[cursor++] = vector3f6.z;
               array[cursor++] = vector3f4.x;
               array[cursor++] = vector3f4.y;
               array[cursor++] = vector3f4.z;
               array[cursor++] = (0.0035F + 0.0035F * hash(seed + 7)) * (mood == KnifeDuel.Mood.Normal ? 1.0F : 1.3F);
               array[cursor++] = 1.0F - age / lifetime;
            }
         }

         int floatCount = cursor;
         if (floatCount != 0) {
            submitNodeCollector.order(2).submitCustomGeometry(poseStack, RenderTypes.eyes(spark), (pose, vertexConsumer) -> {
               KnifeTrail.Quad quad = new KnifeTrail.Quad(vertexConsumer);

               for (byte floatOffset = 0; floatOffset < floatCount; floatOffset += 8) {
                  streak(quad, array, floatOffset, color | alpha(array[floatOffset + 7] * Math.min(1.0F, strength * 1.2F)));
               }
            });
         }
      }
   }

   private static void streak(KnifeTrail.Quad quad, float[] array, int offset, int color) {
      float posX = array[offset];
      float posY = array[offset + 1];
      float posZ = array[offset + 2];
      float dirX = array[offset + 3];
      float dirY = array[offset + 4];
      float dirZ = array[offset + 5];
      float radius = array[offset + 6];
      float distance = (float)Math.sqrt(dirX * dirX + dirY * dirY + dirZ * dirZ);
      float lengthScale = 0.012F + (distance > 1.0E-6F ? radius / distance : 0.0F);
      float alongX = dirX * lengthScale;
      float alongY = dirY * lengthScale;
      float alongZ = dirZ * lengthScale;
      float sideX = dirY * posZ - dirZ * posY;
      float sideY = dirZ * posX - dirX * posZ;
      float sideZ = dirX * posY - dirY * posX;
      float distance2 = (float)Math.sqrt(sideX * sideX + sideY * sideY + sideZ * sideZ);
      float sideScale = distance2 > 1.0E-6F ? radius / distance2 : 0.0F;
      sideX *= sideScale;
      sideY *= sideScale;
      sideZ *= sideScale;
      quad.corner(posX - alongX - sideX, posY - alongY - sideY, posZ - alongZ - sideZ, color, 0.02F, 0.02F);
      quad.corner(posX - alongX + sideX, posY - alongY + sideY, posZ - alongZ + sideZ, color, 0.02F, 0.98F);
      quad.corner(posX + alongX + sideX, posY + alongY + sideY, posZ + alongZ + sideZ, color, 0.98F, 0.98F);
      quad.corner(posX + alongX - sideX, posY + alongY - sideY, posZ + alongZ - sideZ, color, 0.98F, 0.02F);
   }

   public record Look(boolean on, boolean custom, int head, int tail, float strength, float length, float width, boolean sparks) {
   }

   private static final class Quad {
      private final VertexConsumer out;
      private final float[] at = new float[20];
      private final int[] color = new int[4];
      private int count;

      Quad(VertexConsumer vertexConsumer) {
         this.out = vertexConsumer;
      }

      void corner(float x, float y, float z, int vertexColor, float u, float v) {
         int count2 = this.count * 5;
         this.at[count2] = x;
         this.at[count2 + 1] = y;
         this.at[count2 + 2] = z;
         this.at[count2 + 3] = u;
         this.at[count2 + 4] = v;
         this.color[this.count++] = vertexColor;
         if (this.count == 4) {
            this.count = 0;
            this.write();
         }
      }

      private void write() {
         float[] array = this.at;
         float diag1X = array[10] - array[0];
         float diag1Y = array[11] - array[1];
         float diag1Z = array[12] - array[2];
         float diag2X = array[15] - array[5];
         float diag2Y = array[16] - array[6];
         float diag2Z = array[17] - array[7];
         float winding = (diag1Y * diag2Z - diag1Z * diag2Y) * (array[0] + array[10])
            + (diag1Z * diag2X - diag1X * diag2Z) * (array[1] + array[11])
            + (diag1X * diag2Y - diag1Y * diag2X) * (array[2] + array[12]);

         for (int index = 0; index < 4; index++) {
            int vertexIndex = winding > 0.0F ? 3 - index : index;
            this.out
               .addVertex(
                  array[vertexIndex * 5],
                  array[vertexIndex * 5 + 1],
                  array[vertexIndex * 5 + 2],
                  this.color[vertexIndex],
                  array[vertexIndex * 5 + 3],
                  array[vertexIndex * 5 + 4],
                  OverlayTexture.NO_OVERLAY,
                  15728880,
                  0.0F,
                  1.0F,
                  0.0F
               );
         }
      }
   }

   private static final class Ribbon {
      private static final int ROW = 11;
      private final float[] row;
      private final float width;
      private final float close;
      private int count;
      private float most;

      Ribbon(int x, float ribbonWidth, float closeDistance) {
         this.row = new float[x * 11];
         this.width = ribbonWidth;
         this.close = closeDistance;
      }

      void add(Vector3f vector3f, Vector3f vector3f2, float progress, float strength) {
         int count2 = this.count++ * 11;
         float width2 = this.width * (1.0F - 0.85F * progress);
         this.row[count2] = vector3f2.x;
         this.row[count2 + 1] = vector3f2.y;
         this.row[count2 + 2] = vector3f2.z;
         this.row[count2 + 3] = vector3f2.x + (vector3f.x - vector3f2.x) * width2;
         this.row[count2 + 4] = vector3f2.y + (vector3f.y - vector3f2.y) * width2;
         this.row[count2 + 5] = vector3f2.z + (vector3f.z - vector3f2.z) * width2;
         this.row[count2 + 6] = progress;
         this.row[count2 + 7] = strength * KnifeTrail.smooth(this.close, 2.5F * this.close, vector3f2.length());
         this.most = Math.max(this.most, this.row[count2 + 7]);
      }

      private void turn() {
         Vector3f vector3f = new Vector3f();

         for (int index = 0; index < this.count; index++) {
            int prevOffset = Math.max(0, index - 1) * 11;
            int nextOffset = Math.min(this.count - 1, index + 1) * 11;
            int currentOffset = index * 11;
            Vector3f vector3f2 = new Vector3f(this.row[nextOffset] - this.row[prevOffset], this.row[nextOffset + 1] - this.row[prevOffset + 1], this.row[nextOffset + 2] - this.row[prevOffset + 2])
               .cross(this.row[currentOffset], this.row[currentOffset + 1], this.row[currentOffset + 2]);
            if (vector3f2.lengthSquared() > 1.0E-12F) {
               vector3f2.normalize();
               if (vector3f2.dot(vector3f) < 0.0F) {
                  vector3f2.negate();
               }

               vector3f.set(vector3f2);
            }

            this.row[currentOffset + 8] = vector3f.x;
            this.row[currentOffset + 9] = vector3f.y;
            this.row[currentOffset + 10] = vector3f.z;
         }
      }

      void submit(int[] array, float strength, float widthScale, PoseStack poseStack, SubmitNodeCollector submitNodeCollector) {
         if (this.count >= 2 && !(this.most * strength < 0.02F)) {
            this.turn();
            submitNodeCollector.order(1)
               .submitCustomGeometry(
                  poseStack, RenderTypes.eyes(KnifeTrail.veil), (veilPose, veilConsumer) -> this.veil(new KnifeTrail.Quad(veilConsumer), array[0], array[1], 0.75F * strength)
               );
            submitNodeCollector.order(2)
               .submitCustomGeometry(
                  poseStack,
                  RenderTypes.eyes(KnifeTrail.edge),
                  (edgePose, edgeConsumer) -> this.line(new KnifeTrail.Quad(edgeConsumer), 0.065F * widthScale, array[0], array[1], 0.8F * strength)
               );
            submitNodeCollector.order(3)
               .submitCustomGeometry(
                  poseStack,
                  RenderTypes.eyes(KnifeTrail.edge),
                  (highlightPose, highlightConsumer) -> this.line(new KnifeTrail.Quad(highlightConsumer), 0.016F * widthScale, KnifeTrail.mix(16777215, array[0], 0.2F), array[0], strength)
               );
         }
      }

      private boolean empty(int offset) {
         return this.row[offset + 7] + this.row[offset + 11 + 7] < 0.01F;
      }

      private void veil(KnifeTrail.Quad quad, int startColor, int endColor, float strength) {
         for (byte index = 0; index < (this.count - 1) * 11; index += 11) {
            if (!this.empty(index)) {
               this.corner(quad, index, 0, 0.0F, startColor, endColor, strength);
               this.corner(quad, index, 3, 0.0F, startColor, endColor, strength);
               this.corner(quad, index + 11, 3, 0.0F, startColor, endColor, strength);
               this.corner(quad, index + 11, 0, 0.0F, startColor, endColor, strength);
            }
         }
      }

      private void line(KnifeTrail.Quad quad, float y0, int startColor, int endColor, float width2) {
         for (byte index = 0; index < (this.count - 1) * 11; index += 11) {
            if (!this.empty(index)) {
               this.corner(quad, index, 0, -y0, startColor, endColor, width2);
               this.corner(quad, index, 0, y0, startColor, endColor, width2);
               this.corner(quad, index + 11, 0, y0, startColor, endColor, width2);
               this.corner(quad, index + 11, 0, -y0, startColor, endColor, width2);
            }
         }
      }

      private void corner(KnifeTrail.Quad quad, int offset, int pointOffset, float side, int startColor, int endColor, float strength) {
         float[] array = this.row;
         float progress = array[offset + 6];
         float distance = side == 0.0F
            ? 0.0F
            : side
               * (1.0F - 0.85F * progress)
               * (float)Math.sqrt(Math.min(1.0F, progress / 0.06F))
               * (float)Math.sqrt(array[offset] * array[offset] + array[offset + 1] * array[offset + 1] + array[offset + 2] * array[offset + 2]);
         float texV = side == 0.0F ? (pointOffset == 0 ? 0.01F : 0.99F) : (side < 0.0F ? 0.01F : 0.99F);
         quad.corner(
            array[offset + pointOffset] + array[offset + 8] * distance,
            array[offset + pointOffset + 1] + array[offset + 9] * distance,
            array[offset + pointOffset + 2] + array[offset + 10] * distance,
            KnifeTrail.mix(startColor, endColor, progress) | KnifeTrail.alpha(array[offset + 7] * strength),
            progress * 0.98F + 0.01F,
            texV
         );
      }
   }

   static final class World {
      private static final int MOST = 64;
      private static final int ROW = 11;
      private final double[] row = new double[704];
      private int count;

      void clear() {
         this.count = 0;
      }

      void draw(KnifeTrail.Look look, KnifeWeapon knifeWeapon, Matrix4f matrix4f, boolean isAttack, KnifeDuel.Mood mood, double elapsed, PoseStack poseStack, SubmitNodeCollector submitNodeCollector) {
         Minecraft client = Minecraft.getInstance();
         if (look.on && knifeWeapon.worldTip != null && client.player != null && !KnifeShader.shadows()) {
            Vec3 vec = client.gameRenderer.getMainCamera().position();
            Vector3f vector3f2 = matrix4f.getTranslation(new Vector3f());
            float[] array2 = knifeWeapon.worldTip.part().position;
            int vertexOffset = knifeWeapon.worldTip.vertex() * 3;
            Vector3f vector3f = matrix4f.transformPosition(array2[vertexOffset], array2[vertexOffset + 1], array2[vertexOffset + 2], new Vector3f());
            Vec3 vec2 = client.player.getPosition(client.getDeltaTracker().getGameTimeDeltaPartialTick(true));
            double relX = vec.x + vector3f.x - vec2.x;
            double relY = vec.y + vector3f.y - vec2.y;
            double relZ = vec.z + vector3f.z - vec2.z;
            if (!(relX * relX + relY * relY + relZ * relZ > 25.0)) {
               double count2 = 0.28 * look.length;
               if (this.count > 0 && (elapsed - this.row[0] > 0.25 || elapsed < this.row[0])) {
                  this.count = 0;
               }

               if (this.count == 0 || elapsed - this.row[0] > 0.001) {
                  double speedFactor = 0.0;
                  if (this.count > 0) {
                     double deltaX = relX - this.row[7];
                     double deltaY = relY - this.row[8];
                     double deltaZ = relZ - this.row[9];
                     double distance2 = Math.sqrt(deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ) / (elapsed - this.row[0]);
                     speedFactor = isAttack ? KnifeTrail.smooth(4.0F, 11.0F, (float)(distance2 / Math.max(0.2, vector3f2.distance(vector3f)))) : 0.0;
                     speedFactor = 0.5 * (speedFactor + this.row[10]);
                  }

                  this.count = Math.min(64, this.count + 1);
                  System.arraycopy(this.row, 0, this.row, 11, (this.count - 1) * 11);
                  double[] array = new double[]{
                     elapsed,
                     vec.x + vector3f2.x,
                     vec.y + vector3f2.y,
                     vec.z + vector3f2.z,
                     vector3f.x - vector3f2.x,
                     vector3f.y - vector3f2.y,
                     vector3f.z - vector3f2.z,
                     relX,
                     relY,
                     relZ,
                     speedFactor
                  };
                  System.arraycopy(array, 0, this.row, 0, 11);
               }

               while (this.count > 2 && elapsed - this.row[(this.count - 2) * 11] > count2) {
                  this.count--;
               }

               if (this.count >= 2) {
                  KnifeTrail.textures();
                  int subSteps = Math.max(2, Math.min(10, 120 / (this.count - 1)));
                  KnifeTrail.Ribbon ribbon = new KnifeTrail.Ribbon((this.count - 1) * subSteps + 1, KnifeTrail.width(look, mood), 0.5F);

                  for (int index = 0; index <= (this.count - 1) * subSteps; index++) {
                     int segment = Math.min(index / subSteps, this.count - 2);
                     double segmentT = (double)index / subSteps - segment;
                     this.curve(segment, segmentT, 1, vec, vector3f2);
                     this.curve(segment, segmentT, 4, Vec3.ZERO, vector3f);
                     float count3 = vector3f.length();
                     vector3f.mul((float)(this.length(segment) + (this.length(segment + 1) - this.length(segment)) * segmentT) / Math.max(1.0E-4F, count3)).add(vector3f2);
                     double sampleTime = this.between(segment, segmentT, 0);
                     ribbon.add(vector3f2, vector3f, (float)Math.min(1.0, (elapsed - sampleTime) / count2), (float)this.between(segment, segmentT, 10));
                  }

                  ribbon.submit(KnifeTrail.colors(look, knifeWeapon.id, mood), KnifeTrail.strength(look, mood), 0.3F * KnifeTrail.broad(mood), poseStack, submitNodeCollector);
               }
            }
         }
      }

      private double between(int index, double t, int column) {
         double row2 = this.row[index * 11 + column];
         return row2 + (this.row[(index + 1) * 11 + column] - row2) * t;
      }

      private double length(int index) {
         double row2 = this.row[index * 11 + 4];
         double row3 = this.row[index * 11 + 5];
         double row4 = this.row[index * 11 + 6];
         return Math.sqrt(row2 * row2 + row3 * row3 + row4 * row4);
      }

      private void curve(int index, double t, int column, Vec3 vec, Vector3f vector3f) {
         int prevOffset = Math.max(0, index - 1) * 11 + column;
         int currentOffset = index * 11 + column;
         int nextOffset = (index + 1) * 11 + column;
         int afterNextOffset = Math.min(this.count - 1, index + 2) * 11 + column;
         double t2 = t * t;
         double t3 = t2 * t;
         double w0 = -0.5 * t3 + t2 - 0.5 * t;
         double w1 = 1.5 * t3 - 2.5 * t2 + 1.0;
         double w2 = -1.5 * t3 + 2.0 * t2 + 0.5 * t;
         double w3 = 0.5 * t3 - 0.5 * t2;
         double[] array = this.row;
         vector3f.set(
            (float)(array[prevOffset] * w0 + array[currentOffset] * w1 + array[nextOffset] * w2 + array[afterNextOffset] * w3 - vec.x),
            (float)(array[prevOffset + 1] * w0 + array[currentOffset + 1] * w1 + array[nextOffset + 1] * w2 + array[afterNextOffset + 1] * w3 - vec.y),
            (float)(array[prevOffset + 2] * w0 + array[currentOffset + 2] * w1 + array[nextOffset + 2] * w2 + array[afterNextOffset + 2] * w3 - vec.z)
         );
      }
   }
}
