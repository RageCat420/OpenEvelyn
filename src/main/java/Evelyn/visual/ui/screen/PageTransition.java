package Evelyn.visual.ui.screen;

final class PageTransition {
   private static final long DURATION_NANOS = 220000000L;

   private PageTransition() {
   }

   static int overlayAlpha(long startNanos) {
      float now = Math.max(
         0.0F, Math.min(1.0F, (float)(System.nanoTime() - startNanos) / 2.2e+08F)
      );
      float remaining = 1.0F - now;
      return Math.round(255.0F * remaining * remaining * remaining);
   }
}
