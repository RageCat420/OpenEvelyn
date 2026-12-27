package Evelyn.asm.mixins;

import Evelyn.client.api.utils.render.EntityRenderScope;
import Evelyn.client.api.utils.render.ItemSubmissionMetadata;
import Evelyn.client.api.utils.render.PresentationRenderType;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.OutlineBufferSource;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.SubmitNodeStorage.ItemSubmit;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ItemFeatureRenderer.class)
public class MixinItemFeatureRenderer {
   @WrapMethod(
      method = "getFoilBuffer(Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/renderer/rendertype/RenderType;ZZ)Lcom/mojang/blaze3d/vertex/VertexConsumer;"
   )
   private static VertexConsumer modelFoil(MultiBufferSource buffers, RenderType type, boolean sheeted, boolean foil, Operation<VertexConsumer> original) {
      if (type instanceof PresentationRenderType presentation) {
         try (EntityRenderScope scope = EntityRenderScope.enter(presentation.visible, presentation.color)) {
            return (VertexConsumer)original.call(new Object[]{buffers, type, sheeted, foil});
         }
      } else {
         return (VertexConsumer)original.call(new Object[]{buffers, type, sheeted, foil});
      }
   }

   @WrapMethod(method = "renderItem")
   private void itemAppearance(BufferSource buffers, OutlineBufferSource outlines, ItemSubmit submit, Operation<Void> original) {
      ItemSubmissionMetadata metadata = (ItemSubmissionMetadata)(Object)submit;

      try (EntityRenderScope scope = EntityRenderScope.enter(metadata.flowerVisible(), metadata.flowerColor())) {
         original.call(new Object[]{buffers, outlines, submit});
      }
   }
}
