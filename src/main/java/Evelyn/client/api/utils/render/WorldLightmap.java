package Evelyn.client.api.utils.render;

import Evelyn.client.mod.modules.impl.render.Ambience;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.pipeline.RenderPipeline.UniformDescription;
import com.mojang.blaze3d.shaders.UniformType;
import java.util.Optional;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class WorldLightmap {
   private static long tintFrame = Long.MIN_VALUE;
   private static int frameAlpha = 255;
   private static final RenderPipeline PIPELINE = build();

   private WorldLightmap() {
   }

   public static RenderPipeline pipeline() {
      return PIPELINE;
   }

   private static RenderPipeline build() {
      RenderPipeline base = RenderPipelines.LIGHTMAP;
      Builder builder = RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("flower", "pipeline/world_lightmap"))
         .withVertexShader(base.getVertexShader())
         .withFragmentShader(Identifier.fromNamespaceAndPath("flower", "core/world_lightmap"))
         .withVertexFormat(base.getVertexFormat(), base.getVertexFormatMode())
         .withCull(base.isCull())
         .withColorTargetState(base.getColorTargetState())
         .withDepthStencilState(Optional.ofNullable(base.getDepthStencilState()));

      for (UniformDescription uniform : base.getUniforms()) {
         builder.withUniform(uniform.name(), uniform.type());
      }

      builder.withUniform("WorldTint", UniformType.UNIFORM_BUFFER);
      return builder.build();
   }

   public static WorldDrawing.Float4 tint(int argb) {
      return new WorldDrawing.Float4(
         (argb >>> 16 & 0xFF) / 255.0F,
         (argb >>> 8 & 0xFF) / 255.0F,
         (argb & 0xFF) / 255.0F,
         1.0F
      );
   }

   public static int modelTint(int original) {
      long frame = WorldDrawing.frame();
      if (tintFrame != frame) {
         tintFrame = frame;
         Ambience ambience = Ambience.INSTANCE;
         frameAlpha = ambience != null && ambience.isOn() && ambience.worldColor.booleanValue ? ambience.worldColor.getValue().getAlpha() : 255;
      }

      if (frameAlpha == 255) {
         return original;
      }

      int combined = Math.round((original >>> 24) * (frameAlpha / 255.0F));
      return original & 16777215 | combined << 24;
   }
}
