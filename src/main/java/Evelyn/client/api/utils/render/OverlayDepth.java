package Evelyn.client.api.utils.render;

import Evelyn.asm.accessors.IRenderPipeline;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.pipeline.RenderPipeline.UniformDescription;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.Identifier;

public final class OverlayDepth implements AutoCloseable {
   private static final ThreadLocal<Integer> NESTING = ThreadLocal.withInitial(() -> 0);
   private static final Map<OverlayDepth.Key, RenderPipeline> PIPELINES = new HashMap<>();
   private static final Map<RenderPipeline, RenderPipeline> ORIGINALS = new IdentityHashMap<>();
   private boolean closed;

   private OverlayDepth() {
      NESTING.set(NESTING.get() + 1);
   }

   public static OverlayDepth enter() {
      return new OverlayDepth();
   }

   public static boolean active() {
      return NESTING.get() > 0;
   }

   public static RenderPipeline apply(RenderPipeline original) {
      return !active() ? original : visiblePipeline(original);
   }

   public static RenderPipeline originalPipeline(RenderPipeline pipeline) {
      return ORIGINALS.getOrDefault(pipeline, pipeline);
   }

   public static boolean translucentOverride(RenderPipeline pipeline) {
      RenderPipeline nativePipeline = ORIGINALS.get(pipeline);
      return nativePipeline != null
         && nativePipeline.getColorTargetState().blendFunction().isEmpty()
         && pipeline.getColorTargetState().blendFunction().isPresent()
         && nativePipeline.getFragmentShader().getPath().equals("core/entity");
   }

   public static RenderPipeline visiblePipeline(RenderPipeline original) {
      return original.getDepthStencilState() == null ? original : presentationPipeline(original, true, false);
   }

   public static RenderPipeline presentationPipeline(RenderPipeline original, boolean visible, boolean translucent) {
      return !visible && !translucent
         ? original
         : PIPELINES.computeIfAbsent(
            new OverlayDepth.Key(original, visible, translucent),
            key -> {
               RenderPipeline base = key.pipeline;
               DepthStencilState depth = base.getDepthStencilState();
               if (depth != null && translucent) {
                  depth = new DepthStencilState(depth.depthTest(), false, depth.depthBiasScaleFactor(), depth.depthBiasConstant());
               }

               ColorTargetState color = base.getColorTargetState();
               if (translucent && color.blendFunction().isEmpty()) {
                  color = new ColorTargetState(Optional.of(BlendFunction.TRANSLUCENT), color.writeMask());
               }

               Builder builder = RenderPipeline.builder(new Snippet[0])
                  .withLocation(Identifier.fromNamespaceAndPath("flower", "pipeline/nametag_" + PIPELINES.size()))
                  .withVertexShader(base.getVertexShader())
                  .withFragmentShader(base.getFragmentShader())
                  .withVertexFormat(((IRenderPipeline)base).flower$getRawVertexFormat(), base.getVertexFormatMode())
                  .withColorTargetState(color)
                  .withPolygonMode(base.getPolygonMode())
                  .withCull(base.isCull())
                  .withDepthStencilState(visible ? Optional.empty() : Optional.ofNullable(depth));

               for (UniformDescription uniform : base.getUniforms()) {
                  if (uniform.textureFormat() == null) {
                     builder.withUniform(uniform.name(), uniform.type());
                  } else {
                     builder.withUniform(uniform.name(), uniform.type(), uniform.textureFormat());
                  }
               }

               base.getSamplers().forEach(builder::withSampler);
               base.getShaderDefines().flags().forEach(builder::withShaderDefine);
               base.getShaderDefines().values().forEach((name, defineValue) -> {
                  try {
                     builder.withShaderDefine(name, Integer.parseInt(defineValue));
                  } catch (NumberFormatException floating) {
                     builder.withShaderDefine(name, Float.parseFloat(defineValue));
                  }
               });
               RenderPipeline clone = builder.build();
               ORIGINALS.put(clone, originalPipeline(base));
               return clone;
            }
         );
   }

   @Override
   public void close() {
      if (!this.closed) {
         this.closed = true;
         int depth = NESTING.get() - 1;
         if (depth == 0) {
            NESTING.remove();
         } else {
            NESTING.set(depth);
         }
      }
   }

   private record Key(RenderPipeline pipeline, boolean visible, boolean translucent) {
   }
}
