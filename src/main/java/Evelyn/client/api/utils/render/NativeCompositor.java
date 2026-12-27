package Evelyn.client.api.utils.render;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.Optional;
import java.util.OptionalInt;
import net.minecraft.resources.Identifier;

public final class NativeCompositor {
   private static RenderPipeline COPY;
   private static RenderPipeline OVERLAY;
   private static RenderPipeline PRESERVE_ALPHA;

   private NativeCompositor() {
   }

   private static RenderPipeline pipeline(String name, BlendFunction blend) {
      return RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("flower", "pipeline/" + name))
         .withVertexShader(Identifier.fromNamespaceAndPath("flower", "core/post_blit"))
         .withFragmentShader(Identifier.fromNamespaceAndPath("flower", "core/post_blit"))
         .withSampler("Sampler0")
         .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
         .withCull(false)
         .withDepthStencilState(Optional.empty())
         .withColorTargetState(new ColorTargetState(Optional.ofNullable(blend), 15))
         .build();
   }

   public static void copy(RenderTarget source, RenderTarget output) {
      if (source.getColorTexture() != output.getColorTexture()) {
         if (COPY == null) {
            COPY = pipeline("post_copy", null);
         }

         draw(source.getColorTextureView(), output.getColorTextureView(), COPY);
      }
   }

   public static void overlay(RenderTarget source, GpuTextureView output, boolean preserveAlpha) {
      if (OVERLAY == null) {
         OVERLAY = pipeline("post_overlay", BlendFunction.TRANSLUCENT);
      }

      if (PRESERVE_ALPHA == null) {
         PRESERVE_ALPHA = pipeline(
            "post_overlay_alpha", new BlendFunction(SourceFactor.SRC_ALPHA, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ZERO, DestFactor.ONE)
         );
      }

      draw(source.getColorTextureView(), output, preserveAlpha ? PRESERVE_ALPHA : OVERLAY);
   }

   private static void draw(GpuTextureView source, GpuTextureView output, RenderPipeline pipeline) {
      if (source.texture() == output.texture()) {
         throw new IllegalArgumentException("Cannot sample a composite output attachment");
      }

      RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "FlowerClient composite", output, OptionalInt.empty());

      try {
         pass.setPipeline(pipeline);
         ScreenEffectBounds.apply(pass, output.texture().getWidth(0), output.texture().getHeight(0));
         pass.bindTexture("Sampler0", source, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
         pass.draw(0, 3);
      } catch (Throwable error2) {
         if (pass != null) {
            try {
               pass.close();
            } catch (Throwable error) {
               error2.addSuppressed(error);
            }
         }

         throw error2;
      }

      if (pass != null) {
         pass.close();
      }
   }
}
