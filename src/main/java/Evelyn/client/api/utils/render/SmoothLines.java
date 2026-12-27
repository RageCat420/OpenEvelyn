package Evelyn.client.api.utils.render;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.pipeline.RenderPipeline.UniformDescription;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.Optional;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class SmoothLines {
   public static final Identifier SHADER = Identifier.fromNamespaceAndPath("flower", "core/rendertype_lines_smooth");
   private static Boolean usable;

   private SmoothLines() {
   }

   public static Identifier vertex(RenderPipeline renderPipeline) {
      return renderPipeline == RenderPipelines.LINES && usable() ? SHADER : renderPipeline.getVertexShader();
   }

   public static Identifier fragment(RenderPipeline renderPipeline) {
      return renderPipeline == RenderPipelines.LINES && usable() ? SHADER : renderPipeline.getFragmentShader();
   }

   private static boolean usable() {
      if (usable == null) {
         try {
            Builder builder2 = RenderPipeline.builder(new Snippet[0])
               .withLocation(Identifier.fromNamespaceAndPath("flower", "pipeline/smooth_lines_probe"))
               .withVertexShader(SHADER)
               .withFragmentShader(SHADER)
               .withVertexFormat(DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH, Mode.LINES)
               .withCull(false)
               .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
               .withDepthStencilState(Optional.empty());

            for (UniformDescription uniformDescription : RenderPipelines.LINES.getUniforms()) {
               if (uniformDescription.textureFormat() == null) {
                  builder2.withUniform(uniformDescription.name(), uniformDescription.type());
               } else {
                  builder2.withUniform(uniformDescription.name(), uniformDescription.type(), uniformDescription.textureFormat());
               }
            }

            usable = RenderSystem.getDevice().precompilePipeline(builder2.build()).isValid();
         } catch (RuntimeException error) {
            usable = false;
         }

         if (!usable) {
            System.err.println("[Evelyn] smooth lines not supported by this GL driver, using vanilla lines");
         }
      }

      return usable;
   }
}
