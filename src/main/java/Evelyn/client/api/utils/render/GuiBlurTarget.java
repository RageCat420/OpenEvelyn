package Evelyn.client.api.utils.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import java.util.Map;
import net.minecraft.client.Minecraft;

public final class GuiBlurTarget {
   private static RenderTarget buffer;

   private GuiBlurTarget() {
   }

   public static RenderTarget render(NativePostEffect effect, Map<String, float[]> parameters) {
      RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
      if (buffer == null) {
         buffer = new TextureTarget("FlowerClient GUI blur source", main.width, main.height, false);
      } else if (buffer.width != main.width || buffer.height != main.height) {
         buffer.resize(main.width, main.height);
      }

      NativeCompositor.copy(main, buffer);
      return effect.process(Map.of("minecraft:main", buffer), parameters);
   }

   public static void close() {
      if (buffer != null) {
         buffer.destroyBuffers();
         buffer = null;
      }
   }
}
