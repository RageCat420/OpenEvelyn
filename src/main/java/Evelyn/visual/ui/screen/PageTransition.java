package Evelyn.visual.ui.screen;

final class PageTransition {
   private static final long DURATION_NANOS = 220000000L;

   private PageTransition() {
   }

   static int overlayAlpha(long var0) {
      float var2 = Math.max(
         0.0F, Math.min(1.0F, (float)(System.nanoTime() - var0) / 2.2e+08F)
      );
      float var3 = 1.0F - var2;
      return Math.round(255.0F * var3 * var3 * var3);
   }
}
