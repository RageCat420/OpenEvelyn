package Evelyn.client.api.utils.render;

import org.joml.Matrix4f;

public final class RiftShape {
   public static final int SEGMENTS = 96;
   public static final float SOURCE_ASPECT = 1.8152704F;
   private static final float[] QX = new float[]{
      0.0F,
      0.0065729F,
      0.025831F,
      0.0570844F,
      0.0996427F,
      0.1528158F,
      0.2159134F,
      0.2882454F,
      0.3691215F,
      0.4578515F,
      0.5537452F,
      0.6561124F,
      0.7642629F,
      0.881101F,
      1.0086855F,
      1.1450573F,
      1.2882576F,
      1.4363276F,
      1.5873082F,
      1.7392406F,
      1.8901658F,
      2.038125F,
      2.1811593F,
      2.3173099F,
      2.4446175F
   };
   private static final float[] QY = new float[]{
      1.346696F,
      1.3341646F,
      1.2988603F,
      1.2442175F,
      1.1736708F,
      1.0906547F,
      0.9986038F,
      0.9009524F,
      0.8011352F,
      0.7025867F,
      0.6087413F,
      0.5230338F,
      0.4488986F,
      0.3835958F,
      0.3223075F,
      0.2653509F,
      0.2130431F,
      0.1657013F,
      0.1236427F,
      0.0871845F,
      0.0566438F,
      0.0323378F,
      0.0145837F,
      0.0036987F,
      0.0F
   };
   private static final float[] X = new float[97];
   private static final float[] Y = new float[97];

   private RiftShape() {
   }

   public static float x(int var0) {
      return X[var0];
   }

   public static float y(int var0) {
      return Y[var0];
   }

   public static Matrix4f orientation(float var0, float var1) {
      return new Matrix4f().rotateY((float)Math.toRadians(180.0F - var0)).rotateZ((float)Math.toRadians(var1));
   }

   public static float smooth(double var0) {
      float var2 = (float)Math.clamp(var0, 0.0, 1.0);
      return var2 * var2 * (3.0F - 2.0F * var2);
   }

   public static float width(double var0) {
      return smooth(var0 / 0.12)
         * (1.0F - smooth((var0 - 0.82) / 0.18));
   }

   public static float height(double var0) {
      return smooth((var0 - 0.045) / 0.18)
         * (1.0F - smooth((var0 - 0.72) / 0.23));
   }

   public static float opacity(double var0) {
      return smooth(var0 / 0.035)
         * (1.0F - smooth((var0 - 0.86) / 0.14));
   }

   public static float random(long var0, int var2, int var3) {
      long var4 = var0 ^ var2 * -7046029254386353131L ^ var3 * -3335678366873096957L;
      var4 = (var4 ^ var4 >>> 30) * -4658895280553007687L;
      var4 = (var4 ^ var4 >>> 27) * -7723592293110705685L;
      var4 ^= var4 >>> 31;
      return (float)(var4 >>> 40) * 5.9604645e-08F;
   }

   static {
      for (int index = 0; index < 96; index++) {
         int var1 = index / 24;
         int var2 = index % 24;
         float var3 = (var1 % 2 == 0 ? 24 - var2 : var2) * 1.0F;
         int var4 = (int)var3;
         int var5 = Math.min(24, var4 + 1);
         float var6 = var3 - var4;
         X[index] = (QX[var4] + (QX[var5] - QX[var4]) * var6) / QX[24] * (var1 != 1 && var1 != 2 ? 1 : -1);
         Y[index] = (QY[var4] + (QY[var5] - QY[var4]) * var6) / QY[0] * (var1 >= 2 ? -1 : 1);
      }

      X[96] = X[0];
      Y[96] = Y[0];
   }
}
