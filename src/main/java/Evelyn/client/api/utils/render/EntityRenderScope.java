package Evelyn.client.api.utils.render;

import net.minecraft.client.renderer.rendertype.RenderType;

public final class EntityRenderScope implements AutoCloseable {
   private static final EntityRenderScope.Settings DEFAULT = new EntityRenderScope.Settings(false, -1);
   private static final ThreadLocal<EntityRenderScope.Settings> CURRENT = ThreadLocal.withInitial(() -> DEFAULT);
   private final EntityRenderScope.Settings previous = CURRENT.get();
   private boolean closed;

   private EntityRenderScope(boolean visible, int color) {
      CURRENT.set(!visible && color == -1 ? DEFAULT : new EntityRenderScope.Settings(visible, color));
   }

   public static EntityRenderScope enter(boolean visible) {
      return enter(visible, color());
   }

   public static EntityRenderScope enter(boolean visible, int color) {
      return new EntityRenderScope(visible, color);
   }

   public static boolean visible() {
      return CURRENT.get().visible;
   }

   public static int color() {
      return CURRENT.get().color;
   }

   public static RenderType renderType(RenderType original) {
      EntityRenderScope.Settings settings = CURRENT.get();
      return !settings.visible && settings.color == -1 ? original : VisibleRenderTypes.apply(original, settings.visible, settings.color);
   }

   @Override
   public void close() {
      if (!this.closed) {
         this.closed = true;
         CURRENT.set(this.previous);
      }
   }

   private record Settings(boolean visible, int color) {
   }
}
