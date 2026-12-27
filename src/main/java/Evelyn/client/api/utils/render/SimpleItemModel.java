package Evelyn.client.api.utils.render;

import Evelyn.asm.accessors.IItemRenderer;
import java.util.List;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;

public final class SimpleItemModel {
   private SimpleItemModel() {
   }

   public static void retainFrontFace(List<BakedQuad> quads) {
      quads.removeIf(quad -> quad.direction() != Direction.SOUTH);
   }

   public static void flatten(ItemStackRenderState state) {
      IItemRenderer metadata = (IItemRenderer)state;
      LayerRenderState[] layers = metadata.flowerLayers();

      for (int i = 0; i < metadata.flowerActiveLayerCount(); i++) {
         retainFrontFace(layers[i].prepareQuadList());
      }
   }

   public static boolean isFlat(ItemStackRenderState state) {
      return !state.usesBlockLight() && state.getModelBoundingBox().getZsize() <= 0.06250001;
   }
}
