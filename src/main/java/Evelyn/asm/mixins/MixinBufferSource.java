package Evelyn.asm.mixins;

import Evelyn.client.api.utils.render.EntityRenderScope;
import Evelyn.client.api.utils.render.PresentationBuffers;
import Evelyn.client.api.utils.render.PresentationRenderType;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.SequencedMap;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(BufferSource.class)
public class MixinBufferSource {
   @Shadow
   @Final
   @Mutable
   protected SequencedMap<RenderType, ByteBufferBuilder> fixedBuffers;
   @Unique
   private Map<RenderType, ByteBufferBuilder> flower$presentationBuffers;

   @WrapMethod(method = "getBuffer")
   private VertexConsumer entityItems(RenderType type, Operation<VertexConsumer> original) {
      RenderType selected = EntityRenderScope.renderType(type);
      if (selected instanceof PresentationRenderType presentation
         && this.fixedBuffers.containsKey(presentation.original)
         && !this.fixedBuffers.containsKey(selected)) {
         if (this.flower$presentationBuffers == null) {
            this.flower$presentationBuffers = new LinkedHashMap<>();
            this.fixedBuffers = new LinkedHashMap<>(this.fixedBuffers);
         }

         if (this.flower$presentationBuffers.size() < 128) {
            ByteBufferBuilder memory = PresentationBuffers.allocate(presentation.original.bufferSize());
            this.flower$presentationBuffers.put(selected, memory);
            this.fixedBuffers.put(selected, memory);
         }
      }

      return (VertexConsumer)original.call(new Object[]{selected});
   }
}
