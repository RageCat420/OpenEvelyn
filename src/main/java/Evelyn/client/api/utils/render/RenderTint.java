package Evelyn.client.api.utils.render;

import org.joml.Vector4f;
import org.joml.Vector4fc;

public final class RenderTint {
   private RenderTint() {
   }

   public static Vector4fc multiply(Vector4fc original, int color) {
      return (Vector4fc)(color == -1
         ? original
         : new Vector4f(original)
            .mul(
               (color >>> 16 & 0xFF) / 255.0F,
               (color >>> 8 & 0xFF) / 255.0F,
               (color & 0xFF) / 255.0F,
               (color >>> 24 & 0xFF) / 255.0F
            ));
   }
}
