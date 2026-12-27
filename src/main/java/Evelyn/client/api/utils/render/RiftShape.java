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
   private static final float[] SHAPE_X = new float[97];
   private static final float[] SHAPE_Y = new float[97];

   private RiftShape() {
   }

   public static float getX(int index) {
      return SHAPE_X[index];
   }

   public static float getY(int index) {
      return SHAPE_Y[index];
   }

   public static Matrix4f orientation(float yaw, float tilt) {
      return new Matrix4f().rotateY((float)Math.toRadians(180.0F - yaw)).rotateZ((float)Math.toRadians(tilt));
   }

   public static float smooth(double progress) {
      float clamped = (float)Math.clamp(progress, 0.0, 1.0);
      return clamped * clamped * (3.0F - 2.0F * clamped);
   }

   public static float width(double progress) {
      return smooth(progress / 0.12)
         * (1.0F - smooth((progress - 0.82) / 0.18));
   }

   public static float height(double progress) {
      return smooth((progress - 0.045) / 0.18)
         * (1.0F - smooth((progress - 0.72) / 0.23));
   }

   public static float opacity(double progress) {
      return smooth(progress / 0.035)
         * (1.0F - smooth((progress - 0.86) / 0.14));
   }

   public static float random(long seed, int index, int salt) {
      long hash = seed ^ index * -7046029254386353131L ^ salt * -3335678366873096957L;
      hash = (hash ^ hash >>> 30) * -4658895280553007687L;
      hash = (hash ^ hash >>> 27) * -7723592293110705685L;
      hash ^= hash >>> 31;
      return (float)(hash >>> 40) * 5.9604645e-08F;
   }

   static {
      for (int index = 0; index < 96; index++) {
         int quadrant = index / 24;
         int quadrantIndex = index % 24;
         float localOffset = (quadrant % 2 == 0 ? 24 - quadrantIndex : quadrantIndex) * 1.0F;
         int baseIndex = (int)localOffset;
         int nextIndex = Math.min(24, baseIndex + 1);
         float fraction = localOffset - baseIndex;
         SHAPE_X[index] = (QX[baseIndex] + (QX[nextIndex] - QX[baseIndex]) * fraction) / QX[24] * (quadrant != 1 && quadrant != 2 ? 1 : -1);
         SHAPE_Y[index] = (QY[baseIndex] + (QY[nextIndex] - QY[baseIndex]) * fraction) / QY[0] * (quadrant >= 2 ? -1 : 1);
      }

      SHAPE_X[96] = SHAPE_X[0];
      SHAPE_Y[96] = SHAPE_Y[0];
   }
}
