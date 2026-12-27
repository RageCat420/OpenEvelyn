package Evelyn.client.api.utils.render;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class GuiTextures {
   private GuiTextures() {
   }

   public static void draw(GuiGraphicsExtractor context, Identifier texture, int x, int y, int width, int height, int tint) {
      if (width > 0 && height > 0) {
         context.blit(
            RenderPipelines.GUI_TEXTURED, texture, x, y, 0.0F, 0.0F, width, height, width, height, GuiOpacity.apply(tint)
         );
      }
   }
}
