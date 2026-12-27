package Evelyn.client.mod.modules.impl.misc.laugh;

public enum LaughPlace {
   Full,
   Center,
   Corner;

   private static final int MARGIN = 6;

   int[] box(int screenWidth, int screenHeight, int sourceWidth, int sourceHeight, float sizeMultiplier) {
      if (this == Full) {
         return new int[]{0, 0, screenWidth, screenHeight};
      }

      double scale = Math.min((double)screenWidth / sourceWidth, (double)screenHeight / sourceHeight) * sizeMultiplier;
      int scaledWidth = Math.max(1, (int)Math.round(sourceWidth * scale));
      int scaledHeight = Math.max(1, (int)Math.round(sourceHeight * scale));
      return this == Center
         ? new int[]{(screenWidth - scaledWidth) / 2, (screenHeight - scaledHeight) / 2, scaledWidth, scaledHeight}
         : new int[]{Math.max(0, screenWidth - scaledWidth - 6), Math.max(0, screenHeight - scaledHeight - 6), scaledWidth, scaledHeight};
   }
}
