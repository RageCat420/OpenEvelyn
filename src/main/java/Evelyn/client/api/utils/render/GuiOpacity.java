package Evelyn.client.api.utils.render;

public final class GuiOpacity {
   private static final ThreadLocal<Float> ALPHA = ThreadLocal.withInitial(() -> 1.0F);

   private GuiOpacity() {
   }

   public static int apply(int color) {
      return Math.round((color >>> 24) * ALPHA.get()) << 24 | color & 16777215;
   }

   public static GuiOpacity.Scope push(float alpha) {
      float previous = ALPHA.get();
      ALPHA.set(previous * Math.clamp(alpha, 0.0F, 1.0F));
      return new GuiOpacity.Scope(previous);
   }

   public static final class Scope implements AutoCloseable {
      private final float previous;
      private boolean closed;

      private Scope(float previous) {
         this.previous = previous;
      }

      @Override
      public void close() {
         if (!this.closed) {
            GuiOpacity.ALPHA.set(this.previous);
            this.closed = true;
         }
      }
   }
}
