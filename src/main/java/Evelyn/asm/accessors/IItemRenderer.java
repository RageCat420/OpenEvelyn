package Evelyn.asm.accessors;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemStackRenderState.class)
public interface IItemRenderer {
   @Accessor("layers")
   LayerRenderState[] flowerLayers();

   @Accessor("activeLayerCount")
   int flowerActiveLayerCount();
}
