package Evelyn.asm.accessors;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexFormat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RenderPipeline.class)
public interface IRenderPipeline {
   @Accessor("vertexFormat")
   VertexFormat flower$getRawVertexFormat();
}
