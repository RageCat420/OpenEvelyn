package Evelyn.client.api.utils.combat;

public final class LegacyMaceHealthBands {
   public static final int COUNT = 7;
   private static final double[] LOWER_BOUNDS = new double[]{
      30.0,
      25.0,
      20.0,
      15.0,
      10.0,
      5.0
   };
   private static final String[] KEYS = new String[]{"Over30", "25To30", "20To25", "15To20", "10To15", "5To10", "UpTo5"};
   private static final String[] LABELS = new String[]{">30 HP", "25<HP<=30", "20<HP<=25", "15<HP<=20", "10<HP<=15", "5<HP<=10", "HP<=5"};

   private LegacyMaceHealthBands() {
   }

   public static int index(double health) {
      if (!Double.isFinite(health)) {
         return 0;
      }

      for (int index2 = 0; index2 < LOWER_BOUNDS.length; index2++) {
         if (health > LOWER_BOUNDS[index2]) {
            return index2;
         }
      }

      return 6;
   }

   public static String key(int bandIndex) {
      return KEYS[bandIndex];
   }

   public static String label(int bandIndex) {
      return LABELS[bandIndex];
   }
}
