package Evelyn.client.api.utils.render;

import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;

public final class PresentationRenderType extends RenderType {
   public final int color;
   public final boolean visible;
   public final RenderType original;

   PresentationRenderType(String name, RenderSetup setup, int color, boolean visible, RenderType original) {
      super(name, setup);
      this.color = color;
      this.visible = visible;
      this.original = original;
   }
}
