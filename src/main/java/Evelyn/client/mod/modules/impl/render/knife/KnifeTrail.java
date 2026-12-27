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

   private static float smooth(float var0, float var1, float var2) {
      float var3 = Math.max(0.0F, Math.min(1.0F, (var2 - var0) / (var1 - var0)));
      return var3 * var3 * (3.0F - 2.0F * var3);
   }

   private static float hash(int var0) {
      var0 = (var0 ^ 61 ^ var0 >>> 16) * 9;
      var0 = (var0 ^ var0 >>> 4) * 668265261;
      return ((var0 ^ var0 >>> 15) & 65535) / 65535.0F;
   }

   private static float lines(float var0, int var1, int var2) {
      float var3 = var0 * var1;
      int var4 = (int)var3;
      float var5 = hash(var4 + var2);
      float var6 = hash(var4 + 1 + var2);
      return var5 + (var6 - var5) * smooth(0.0F, 1.0F, var3 - var4);
   }

   private static void textures() {
      if (veil == null) {
         short var0 = 128;
         byte var1 = 64;
         int[] array3 = new int[var0 * var1];
         int[] array = new int[var0 * var1];

         for (int index = 0; index < var1; index++) {
            float var5 = (index + 0.5F) / var1;
            float var6 = 0.65F * lines(var5, 7, 11) + 0.35F * lines(var5, 19, 400);

            for (int index2 = 0; index2 < var0; index2++) {
               float var8 = (index2 + 0.5F) / var0;
               float var9 = smooth(0.0F, 0.06F, var5) * (float)Math.pow(1.0F - var5, 1.5);
               float var10 = 1.0F - smooth(0.3F + 0.4F * var6, 0.65F + 0.35F * var6, var8);
               array3[index * var0 + index2] = Math.round(255.0F * Math.min(1.0F, var9 * var10 * (0.5F + 0.7F * var6))) << 24 | 16777215;
               float var11 = Math.abs(var5 * 2.0F - 1.0F);
               float var12 = (float)Math.exp(-5.0F * var11 * var11) * (1.0F - smooth(0.8F, 1.0F, var11)) * (float)Math.pow(1.0F - var8, 0.9);
               array[index * var0 + index2] = Math.round(255.0F * var12) << 24 | 16777215;
            }
         }

         byte var13 = 32;
         int[] array2 = new int[var13 * var13];

         for (int index4 = 0; index4 < var13; index4++) {
            for (int index3 = 0; index3 < var13; index3++) {
               float var17 = (index3 + 0.5F) / var13 * 2.0F - 1.0F;
               float var18 = (index4 + 0.5F) / var13 * 2.0F - 1.0F;
               array2[index4 * var13 + index3] = Math.round(255.0F * (float)Math.pow(Math.max(0.0, 1.0 - Math.sqrt(var17 * var17 + var18 * var18)), 1.3)) << 24
                  | 16777215;
            }
         }

         edge = upload("trail_edge", new KnifeImage(var0, var1, array));
         spark = upload("trail_spark", new KnifeImage(var13, var13, array2));
         veil = upload("trail_veil", new KnifeImage(var0, var1, array3));
      }
   }

   private static int alpha(float var0) {
      return Math.max(0, Math.min(255, Math.round(var0 * 255.0F))) << 24;
   }

   private static int mix(int var0, int var1, float var2) {
      int var3 = 0;

      for (byte var4 = 0; var4 < 24; var4 += 8) {
         int var5 = var0 >> var4 & 0xFF;
         int var6 = var1 >> var4 & 0xFF;
         var3 |= Math.round(var5 + (var6 - var5) * var2) << var4;
      }

      return var3;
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
      double var3,
      double var5,
      float var7,
      KnifeDuel.Mood mood,
      int var9,
      Matrix4fc matrix4fc,
      PoseStack poseStack,
      SubmitNodeCollector submitNodeCollector
   ) {
      KnifeSweep knifeSweep = knifeWeapon.sweep;
      if (look.on && knifeSweep.has(text)) {
         double count = 0.28 * look.length;
         double var16 = Math.min(var5, knifeSweep.seconds(text));
         if (!(var3 - var16 >= Math.max(count, look.sparks ? 0.4 : 0.0))) {
            textures();
            int[] array = colors(look, knifeWeapon.id, mood);
            float var19 = strength(look, mood);
            double var20 = Math.max(0.0, var3 - count);
            double var22 = Math.min(var3, var16);
            if (var22 > var20) {
               Vector3f vector3f = new Vector3f();
               Vector3f vector3f2 = new Vector3f();
               KnifeTrail.Ribbon ribbon = new KnifeTrail.Ribbon(41, width(look, mood), 0.08F);

               for (int index = 0; index <= 40; index++) {
                  double var28 = var22 - (var22 - var20) * index / 40.0;
                  float var30 = knifeSweep.fast(text, knifeSweep.at(text, var28, vector3f, vector3f2));
                  vector3f2.sub(vector3f).mul(var7).add(vector3f);
                  matrix4fc.transformPosition(vector3f);
                  matrix4fc.transformPosition(vector3f2);
                  ribbon.add(vector3f, vector3f2, (float)((var3 - var28) / count), var30 * smooth(0.0F, 0.06F, (float)var28));
               }

               ribbon.submit(array, var19, broad(mood), poseStack, submitNodeCollector);
            }

            if (look.sparks) {
               sparks(knifeSweep, text, var3, var16, var7, mood, var9, matrix4fc, mix(16777215, array[0], 0.55F), var19, poseStack, submitNodeCollector);
            }
         }
      }
   }

   private static void sparks(
      KnifeSweep knifeSweep,
      String text,
      double var2,
      double var4,
      float var6,
      KnifeDuel.Mood mood,
      int var8,
      Matrix4fc matrix4fc,
      int var10,
      float var11,
      PoseStack poseStack,
      SubmitNodeCollector submitNodeCollector
   ) {
      double var14 = mood == KnifeDuel.Mood.Normal ? 0.014 : 0.005;
      int var16 = Math.max(1, (int)Math.ceil((var2 - 0.4) / var14));
      int var17 = (int)Math.floor(Math.min(var2, var4) / var14);
      if (var17 >= var16) {
         float[] array = new float[(var17 - var16 + 1) * 8];
         int var19 = 0;
         Vector3f vector3f3 = new Vector3f();
         Vector3f vector3f5 = new Vector3f();
         Vector3f vector3f = new Vector3f();
         Vector3f vector3f4 = new Vector3f();
         Vector3f vector3f2 = new Vector3f();

         for (int index = var16; index <= var17; index++) {
            int var26 = var8 * 7919 + index * 31;
            double var27 = index * var14;
            float var29 = 0.4F * (0.45F + 0.55F * hash(var26 + 1));
            float var30 = (float)(var2 - var27);
            float var31 = knifeSweep.fast(text, knifeSweep.at(text, var27, vector3f3, vector3f5));
            if (!(var30 >= var29) && !(var27 < 0.05) && !(var31 < 0.35F + 0.5F * hash(var26 + 2))) {
               knifeSweep.at(text, var27 - 0.01, vector3f2, vector3f);
               knifeSweep.at(text, var27 + 0.01, vector3f2, vector3f4);
               vector3f4.sub(vector3f).mul(5.0F);
               float count = vector3f4.length();
               if (count > 1.6F) {
                  vector3f4.mul(1.6F / count);
               }

               vector3f4.add((hash(var26 + 3) - 0.5F) * 0.6F, (hash(var26 + 4) - 0.35F) * 0.6F, (hash(var26 + 5) - 0.5F) * 0.6F);
               float var33 = (1.0F - (float)Math.exp(-4.0F * var30)) / 4.0F;
               Vector3f vector3f6 = vector3f5.sub(vector3f3).mul(var6 * (0.85F + 0.15F * hash(var26 + 6))).add(vector3f3).fma(var33, vector3f4);
               vector3f6.y -= 0.9F * var30 * var30;
               vector3f4.mul((float)Math.exp(-4.0F * var30));
               vector3f4.y -= 1.8F * var30;
               matrix4fc.transformPosition(vector3f6);
               matrix4fc.transformDirection(vector3f4);
               array[var19++] = vector3f6.x;
               array[var19++] = vector3f6.y;
               array[var19++] = vector3f6.z;
               array[var19++] = vector3f4.x;
               array[var19++] = vector3f4.y;
               array[var19++] = vector3f4.z;
               array[var19++] = (0.0035F + 0.0035F * hash(var26 + 7)) * (mood == KnifeDuel.Mood.Normal ? 1.0F : 1.3F);
               array[var19++] = 1.0F - var30 / var29;
            }
         }

         int var42 = var19;
         if (var42 != 0) {
            submitNodeCollector.order(2).submitCustomGeometry(poseStack, RenderTypes.eyes(spark), (var4x, vertexConsumer) -> {
               KnifeTrail.Quad var6x = new KnifeTrail.Quad(vertexConsumer);

               for (byte var7x = 0; var7x < var42; var7x += 8) {
                  streak(var6x, array, var7x, var10 | alpha(array[var7x + 7] * Math.min(1.0F, var11 * 1.2F)));
               }
            });
         }
      }
   }

   private static void streak(KnifeTrail.Quad quad, float[] array, int var2, int var3) {
      float var4 = array[var2];
      float var5 = array[var2 + 1];
      float var6 = array[var2 + 2];
      float var7 = array[var2 + 3];
      float var8 = array[var2 + 4];
      float var9 = array[var2 + 5];
      float var10 = array[var2 + 6];
      float var11 = (float)Math.sqrt(var7 * var7 + var8 * var8 + var9 * var9);
      float var12 = 0.012F + (var11 > 1.0E-6F ? var10 / var11 : 0.0F);
      float var13 = var7 * var12;
      float var14 = var8 * var12;
      float var15 = var9 * var12;
      float var16 = var8 * var6 - var9 * var5;
      float var17 = var9 * var4 - var7 * var6;
      float var18 = var7 * var5 - var8 * var4;
      float var19 = (float)Math.sqrt(var16 * var16 + var17 * var17 + var18 * var18);
      float var20 = var19 > 1.0E-6F ? var10 / var19 : 0.0F;
      var16 *= var20;
      var17 *= var20;
      var18 *= var20;
      quad.corner(var4 - var13 - var16, var5 - var14 - var17, var6 - var15 - var18, var3, 0.02F, 0.02F);
      quad.corner(var4 - var13 + var16, var5 - var14 + var17, var6 - var15 + var18, var3, 0.02F, 0.98F);
      quad.corner(var4 + var13 + var16, var5 + var14 + var17, var6 + var15 + var18, var3, 0.98F, 0.98F);
      quad.corner(var4 + var13 - var16, var5 + var14 - var17, var6 + var15 - var18, var3, 0.98F, 0.02F);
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

      void corner(float var1, float var2, float var3, int var4, float var5, float var6) {
         int var7 = this.count * 5;
         this.at[var7] = var1;
         this.at[var7 + 1] = var2;
         this.at[var7 + 2] = var3;
         this.at[var7 + 3] = var5;
         this.at[var7 + 4] = var6;
         this.color[this.count++] = var4;
         if (this.count == 4) {
            this.count = 0;
            this.write();
         }
      }

      private void write() {
         float[] array = this.at;
         float var2 = array[10] - array[0];
         float var3 = array[11] - array[1];
         float var4 = array[12] - array[2];
         float var5 = array[15] - array[5];
         float var6 = array[16] - array[6];
         float var7 = array[17] - array[7];
         float var8 = (var3 * var7 - var4 * var6) * (array[0] + array[10])
            + (var4 * var5 - var2 * var7) * (array[1] + array[11])
            + (var2 * var6 - var3 * var5) * (array[2] + array[12]);

         for (int index = 0; index < 4; index++) {
            int var10 = var8 > 0.0F ? 3 - index : index;
            this.out
               .addVertex(
                  array[var10 * 5],
                  array[var10 * 5 + 1],
                  array[var10 * 5 + 2],
                  this.color[var10],
                  array[var10 * 5 + 3],
                  array[var10 * 5 + 4],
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

      Ribbon(int var1, float var2, float var3) {
         this.row = new float[var1 * 11];
         this.width = var2;
         this.close = var3;
      }

      void add(Vector3f vector3f, Vector3f vector3f2, float var3, float var4) {
         int var5 = this.count++ * 11;
         float var6 = this.width * (1.0F - 0.85F * var3);
         this.row[var5] = vector3f2.x;
         this.row[var5 + 1] = vector3f2.y;
         this.row[var5 + 2] = vector3f2.z;
         this.row[var5 + 3] = vector3f2.x + (vector3f.x - vector3f2.x) * var6;
         this.row[var5 + 4] = vector3f2.y + (vector3f.y - vector3f2.y) * var6;
         this.row[var5 + 5] = vector3f2.z + (vector3f.z - vector3f2.z) * var6;
         this.row[var5 + 6] = var3;
         this.row[var5 + 7] = var4 * KnifeTrail.smooth(this.close, 2.5F * this.close, vector3f2.length());
         this.most = Math.max(this.most, this.row[var5 + 7]);
      }

      private void turn() {
         Vector3f vector3f = new Vector3f();

         for (int index = 0; index < this.count; index++) {
            int var3 = Math.max(0, index - 1) * 11;
            int var4 = Math.min(this.count - 1, index + 1) * 11;
            int var5 = index * 11;
            Vector3f vector3f2 = new Vector3f(this.row[var4] - this.row[var3], this.row[var4 + 1] - this.row[var3 + 1], this.row[var4 + 2] - this.row[var3 + 2])
               .cross(this.row[var5], this.row[var5 + 1], this.row[var5 + 2]);
            if (vector3f2.lengthSquared() > 1.0E-12F) {
               vector3f2.normalize();
               if (vector3f2.dot(vector3f) < 0.0F) {
                  vector3f2.negate();
               }

               vector3f.set(vector3f2);
            }

            this.row[var5 + 8] = vector3f.x;
            this.row[var5 + 9] = vector3f.y;
            this.row[var5 + 10] = vector3f.z;
         }
      }

      void submit(int[] array, float var2, float var3, PoseStack poseStack, SubmitNodeCollector submitNodeCollector) {
         if (this.count >= 2 && !(this.most * var2 < 0.02F)) {
            this.turn();
            submitNodeCollector.order(1)
               .submitCustomGeometry(
                  poseStack, RenderTypes.eyes(KnifeTrail.veil), (var3x, var4x) -> this.veil(new KnifeTrail.Quad(var4x), array[0], array[1], 0.75F * var2)
               );
            submitNodeCollector.order(2)
               .submitCustomGeometry(
                  poseStack,
                  RenderTypes.eyes(KnifeTrail.edge),
                  (var4x, var5x) -> this.line(new KnifeTrail.Quad(var5x), 0.065F * var3, array[0], array[1], 0.8F * var2)
               );
            submitNodeCollector.order(3)
               .submitCustomGeometry(
                  poseStack,
                  RenderTypes.eyes(KnifeTrail.edge),
                  (var4x, var5x) -> this.line(new KnifeTrail.Quad(var5x), 0.016F * var3, KnifeTrail.mix(16777215, array[0], 0.2F), array[0], var2)
               );
         }
      }

      private boolean empty(int var1) {
         return this.row[var1 + 7] + this.row[var1 + 11 + 7] < 0.01F;
      }

      private void veil(KnifeTrail.Quad quad, int var2, int var3, float var4) {
         for (byte var5 = 0; var5 < (this.count - 1) * 11; var5 += 11) {
            if (!this.empty(var5)) {
               this.corner(quad, var5, 0, 0.0F, var2, var3, var4);
               this.corner(quad, var5, 3, 0.0F, var2, var3, var4);
               this.corner(quad, var5 + 11, 3, 0.0F, var2, var3, var4);
               this.corner(quad, var5 + 11, 0, 0.0F, var2, var3, var4);
            }
         }
      }

      private void line(KnifeTrail.Quad quad, float var2, int var3, int var4, float var5) {
         for (byte var6 = 0; var6 < (this.count - 1) * 11; var6 += 11) {
            if (!this.empty(var6)) {
               this.corner(quad, var6, 0, -var2, var3, var4, var5);
               this.corner(quad, var6, 0, var2, var3, var4, var5);
               this.corner(quad, var6 + 11, 0, var2, var3, var4, var5);
               this.corner(quad, var6 + 11, 0, -var2, var3, var4, var5);
            }
         }
      }

      private void corner(KnifeTrail.Quad quad, int var2, int var3, float var4, int var5, int var6, float var7) {
         float[] array = this.row;
         float var9 = array[var2 + 6];
         float var10 = var4 == 0.0F
            ? 0.0F
            : var4
               * (1.0F - 0.85F * var9)
               * (float)Math.sqrt(Math.min(1.0F, var9 / 0.06F))
               * (float)Math.sqrt(array[var2] * array[var2] + array[var2 + 1] * array[var2 + 1] + array[var2 + 2] * array[var2 + 2]);
         float var11 = var4 == 0.0F ? (var3 == 0 ? 0.01F : 0.99F) : (var4 < 0.0F ? 0.01F : 0.99F);
         quad.corner(
            array[var2 + var3] + array[var2 + 8] * var10,
            array[var2 + var3 + 1] + array[var2 + 9] * var10,
            array[var2 + var3 + 2] + array[var2 + 10] * var10,
            KnifeTrail.mix(var5, var6, var9) | KnifeTrail.alpha(array[var2 + 7] * var7),
            var9 * 0.98F + 0.01F,
            var11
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

      void draw(KnifeTrail.Look look, KnifeWeapon knifeWeapon, Matrix4f matrix4f, boolean var4, KnifeDuel.Mood mood, double var6, PoseStack poseStack, SubmitNodeCollector submitNodeCollector) {
         Minecraft client = Minecraft.getInstance();
         if (look.on && knifeWeapon.worldTip != null && client.player != null && !KnifeShader.shadows()) {
            Vec3 vec = client.gameRenderer.getMainCamera().position();
            Vector3f vector3f2 = matrix4f.getTranslation(new Vector3f());
            float[] array2 = knifeWeapon.worldTip.part().position;
            int var14 = knifeWeapon.worldTip.vertex() * 3;
            Vector3f vector3f = matrix4f.transformPosition(array2[var14], array2[var14 + 1], array2[var14 + 2], new Vector3f());
            Vec3 vec2 = client.player.getPosition(client.getDeltaTracker().getGameTimeDeltaPartialTick(true));
            double var17 = vec.x + vector3f.x - vec2.x;
            double var19 = vec.y + vector3f.y - vec2.y;
            double var21 = vec.z + vector3f.z - vec2.z;
            if (!(var17 * var17 + var19 * var19 + var21 * var21 > 25.0)) {
               double count2 = 0.28 * look.length;
               if (this.count > 0 && (var6 - this.row[0] > 0.25 || var6 < this.row[0])) {
                  this.count = 0;
               }

               if (this.count == 0 || var6 - this.row[0] > 0.001) {
                  double var25 = 0.0;
                  if (this.count > 0) {
                     double var27 = var17 - this.row[7];
                     double var29 = var19 - this.row[8];
                     double var31 = var21 - this.row[9];
                     double var33 = Math.sqrt(var27 * var27 + var29 * var29 + var31 * var31) / (var6 - this.row[0]);
                     var25 = var4 ? KnifeTrail.smooth(4.0F, 11.0F, (float)(var33 / Math.max(0.2, vector3f2.distance(vector3f)))) : 0.0;
                     var25 = 0.5 * (var25 + this.row[10]);
                  }

                  this.count = Math.min(64, this.count + 1);
                  System.arraycopy(this.row, 0, this.row, 11, (this.count - 1) * 11);
                  double[] array = new double[]{
                     var6,
                     vec.x + vector3f2.x,
                     vec.y + vector3f2.y,
                     vec.z + vector3f2.z,
                     vector3f.x - vector3f2.x,
                     vector3f.y - vector3f2.y,
                     vector3f.z - vector3f2.z,
                     var17,
                     var19,
                     var21,
                     var25
                  };
                  System.arraycopy(array, 0, this.row, 0, 11);
               }

               while (this.count > 2 && var6 - this.row[(this.count - 2) * 11] > count2) {
                  this.count--;
               }

               if (this.count >= 2) {
                  KnifeTrail.textures();
                  int var36 = Math.max(2, Math.min(10, 120 / (this.count - 1)));
                  KnifeTrail.Ribbon ribbon = new KnifeTrail.Ribbon((this.count - 1) * var36 + 1, KnifeTrail.width(look, mood), 0.5F);

                  for (int index = 0; index <= (this.count - 1) * var36; index++) {
                     int var28 = Math.min(index / var36, this.count - 2);
                     double var39 = (double)index / var36 - var28;
                     this.curve(var28, var39, 1, vec, vector3f2);
                     this.curve(var28, var39, 4, Vec3.ZERO, vector3f);
                     float count3 = vector3f.length();
                     vector3f.mul((float)(this.length(var28) + (this.length(var28 + 1) - this.length(var28)) * var39) / Math.max(1.0E-4F, count3)).add(vector3f2);
                     double var32 = this.between(var28, var39, 0);
                     ribbon.add(vector3f2, vector3f, (float)Math.min(1.0, (var6 - var32) / count2), (float)this.between(var28, var39, 10));
                  }

                  ribbon.submit(KnifeTrail.colors(look, knifeWeapon.id, mood), KnifeTrail.strength(look, mood), 0.3F * KnifeTrail.broad(mood), poseStack, submitNodeCollector);
               }
            }
         }
      }

      private double between(int var1, double var2, int var4) {
         double var5 = this.row[var1 * 11 + var4];
         return var5 + (this.row[(var1 + 1) * 11 + var4] - var5) * var2;
      }

      private double length(int var1) {
         double var2 = this.row[var1 * 11 + 4];
         double var4 = this.row[var1 * 11 + 5];
         double var6 = this.row[var1 * 11 + 6];
         return Math.sqrt(var2 * var2 + var4 * var4 + var6 * var6);
      }

      private void curve(int var1, double var2, int var4, Vec3 vec, Vector3f vector3f) {
         int var7 = Math.max(0, var1 - 1) * 11 + var4;
         int var8 = var1 * 11 + var4;
         int var9 = (var1 + 1) * 11 + var4;
         int var10 = Math.min(this.count - 1, var1 + 2) * 11 + var4;
         double var11 = var2 * var2;
         double var13 = var11 * var2;
         double var15 = -0.5 * var13 + var11 - 0.5 * var2;
         double var17 = 1.5 * var13 - 2.5 * var11 + 1.0;
         double var19 = -1.5 * var13 + 2.0 * var11 + 0.5 * var2;
         double var21 = 0.5 * var13 - 0.5 * var11;
         double[] array = this.row;
         vector3f.set(
            (float)(array[var7] * var15 + array[var8] * var17 + array[var9] * var19 + array[var10] * var21 - vec.x),
            (float)(array[var7 + 1] * var15 + array[var8 + 1] * var17 + array[var9 + 1] * var19 + array[var10 + 1] * var21 - vec.y),
            (float)(array[var7 + 2] * var15 + array[var8 + 2] * var17 + array[var9 + 2] * var19 + array[var10 + 2] * var21 - vec.z)
         );
      }
   }
}
