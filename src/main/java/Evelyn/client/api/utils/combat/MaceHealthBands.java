package Evelyn.client.api.utils.combat;

public final class MaceHealthBands {
   public static final int COUNT = 8;
   private static final double[] LOWER_BOUNDS = new double[]{
      31.0,
      26.0,
      21.0,
      16.0,
      11.0,
      6.0,
      1.0,
      0.0
   };
   private static final String[] KEYS = new String[]{"31_36", "26_31", "21_26", "16_21", "11_16", "6_11", "1_6", "0_1"};
   private static final String[] LABELS = new String[]{"31及以上", "26–不足31", "21–不足26", "16–不足21", "11–不足16", "6–不足11", "1–不足6", "0–不足1"};

   private MaceHealthBands() {
   }

   public static int index(double health) {
      if (!Double.isFinite(health)) {
         return 7;
      }

      for (int index2 = 0; index2 < 7; index2++) {
         if (health >= LOWER_BOUNDS[index2]) {
            return index2;
         }
      }

      return 7;
   }

   public static String key(int bandIndex) {
      return KEYS[bandIndex];
   }

   public static String label(int bandIndex) {
      return LABELS[bandIndex];
   }
}
