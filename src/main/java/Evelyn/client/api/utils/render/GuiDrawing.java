package Evelyn.client.api.utils.render;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.pipeline.RenderPipeline.UniformDescription;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;

public final class GuiDrawing {
   private static final ThreadLocal<GuiGraphicsExtractor> CURRENT = new ThreadLocal<>();
   private static final Map<GuiDrawing.TextureBlend, RenderPipeline> TEXTURE_PIPELINES = new EnumMap<>(GuiDrawing.TextureBlend.class);

   private GuiDrawing() {
   }

   public static void bind(GuiGraphicsExtractor context) {
      CURRENT.set(context);
   }

   public static GuiGraphicsExtractor current() {
      GuiGraphicsExtractor context = CURRENT.get();
      if (context == null) {
         throw new IllegalStateException("GUI geometry requires a GUI extraction context");
      } else {
         return context;
      }
   }

   public static void submit(Matrix3x2fc pose, float[] coordinates, int color) {
      int[] colors = new int[coordinates.length / 2];
      Arrays.fill(colors, color);
      submit(pose, coordinates, colors);
   }

   public static void gradientLine(Matrix3x2fc pose, float x0, float y0, float x1, float y1, int start, int end, float width) {
      float dx = x1 - x0;
      float dy = y1 - y0;
      float length = (float)Math.hypot(dx, dy);
      if (length != 0.0F) {
         float nx = -dy / length * width * 0.5F;
         float ny = dx / length * width * 0.5F;
         submit(pose, new float[]{x0 + nx, y0 + ny, x1 + nx, y1 + ny, x1 - nx, y1 - ny, x0 - nx, y0 - ny}, new int[]{start, end, end, start});
      }
   }

   private static RenderPipeline texturePipeline(GuiDrawing.TextureBlend blend) {
      return TEXTURE_PIPELINES.computeIfAbsent(
         blend,
         key -> {
            RenderPipeline base = RenderPipelines.GUI_TEXTURED;

            BlendFunction function = switch (key) {
               case Normal -> BlendFunction.TRANSLUCENT;
               case Additive -> new BlendFunction(SourceFactor.SRC_ALPHA, DestFactor.ONE);
               case Multiplicative -> new BlendFunction(SourceFactor.DST_COLOR, DestFactor.ONE_MINUS_SRC_ALPHA);
            };
            Builder builder = RenderPipeline.builder(new Snippet[0])
               .withLocation(Identifier.fromNamespaceAndPath("flower", "pipeline/gui_texture_" + key.name().toLowerCase(Locale.ROOT)))
               .withVertexShader(base.getVertexShader())
               .withFragmentShader(base.getFragmentShader())
               .withVertexFormat(base.getVertexFormat(), base.getVertexFormatMode())
               .withCull(false)
               .withDepthStencilState(Optional.empty())
               .withColorTargetState(new ColorTargetState(function));

            for (UniformDescription uniform : base.getUniforms()) {
               builder.withUniform(uniform.name(), uniform.type());
            }

            for (String sampler : base.getSamplers()) {
               builder.withSampler(sampler);
            }

            for (String shaderFlag : base.getShaderDefines().flags()) {
               builder.withShaderDefine(shaderFlag);
            }

            return builder.build();
         }
      );
   }

   public static void texturedTriangles(Matrix3x2fc pose, Identifier texture, float[] xy, float[] uv, int color, GuiDrawing.TextureBlend blend) {
      if (xy.length != 0) {
         if (xy.length % 6 == 0 && uv.length == xy.length) {
            GuiGraphicsExtractor context = current();
            float minX = Float.POSITIVE_INFINITY;
            float minY = Float.POSITIVE_INFINITY;
            float maxX = Float.NEGATIVE_INFINITY;
            float maxY = Float.NEGATIVE_INFINITY;

            for (int i = 0; i < xy.length; i += 2) {
               minX = Math.min(minX, xy[i]);
               maxX = Math.max(maxX, xy[i]);
               minY = Math.min(minY, xy[i + 1]);
               maxY = Math.max(maxY, xy[i + 1]);
            }

            ScreenRectangle bounds = new ScreenRectangle(
                  (int)Math.floor(minX), (int)Math.floor(minY), (int)Math.ceil(maxX) - (int)Math.floor(minX), (int)Math.ceil(maxY) - (int)Math.floor(minY)
               )
               .transformMaxBounds(pose);
            ScreenRectangle scissor = context.scissorStack.peek();
            if (scissor != null) {
               bounds = bounds.intersection(scissor);
            }

            if (bounds != null && bounds.width() > 0 && bounds.height() > 0) {
               context.guiRenderState
                  .addGuiElement(
                     new GuiDrawing.TexturedTriangles(
                        new Matrix3x2f(pose), texture, (float[])xy.clone(), (float[])uv.clone(), GuiOpacity.apply(color), blend, scissor, bounds
                     )
                  );
            }
         } else {
            throw new IllegalArgumentException("Incomplete textured GUI triangles");
         }
      }
   }

   public static void submit(Matrix3x2fc pose, float[] coordinates, int[] colors) {
      if (coordinates.length != 0) {
         if (coordinates.length % 8 == 0 && colors.length * 2 == coordinates.length) {
            GuiGraphicsExtractor context = current();
            float minX = Float.POSITIVE_INFINITY;
            float minY = Float.POSITIVE_INFINITY;
            float maxX = Float.NEGATIVE_INFINITY;
            float maxY = Float.NEGATIVE_INFINITY;

            for (int i = 0; i < coordinates.length; i += 2) {
               minX = Math.min(minX, coordinates[i]);
               maxX = Math.max(maxX, coordinates[i]);
               minY = Math.min(minY, coordinates[i + 1]);
               maxY = Math.max(maxY, coordinates[i + 1]);
            }

            int left = (int)Math.floor(minX);
            int top = (int)Math.floor(minY);
            ScreenRectangle bounds = new ScreenRectangle(left, top, (int)Math.ceil(maxX) - left, (int)Math.ceil(maxY) - top).transformMaxBounds(pose);
            ScreenRectangle scissor = context.scissorStack.peek();
            if (scissor != null) {
               bounds = bounds.intersection(scissor);
            }

            if (bounds != null && bounds.width() > 0 && bounds.height() > 0) {
               int[] capturedColors = (int[])colors.clone();

               for (int i = 0; i < capturedColors.length; i++) {
                  capturedColors[i] = GuiOpacity.apply(capturedColors[i]);
               }

               context.guiRenderState.addGuiElement(new GuiDrawing.Mesh(new Matrix3x2f(pose), (float[])coordinates.clone(), capturedColors, scissor, bounds));
            }
         } else {
            throw new IllegalArgumentException("GUI geometry must contain complete colored quads");
         }
      }
   }

   private static final class ColoredPipeline {
      private static final RenderPipeline INSTANCE = create();

      private static RenderPipeline create() {
         RenderPipeline base = RenderPipelines.GUI;
         Builder builder = RenderPipeline.builder(new Snippet[0])
            .withLocation(Identifier.fromNamespaceAndPath("flower", "pipeline/gui_colored"))
            .withVertexShader(base.getVertexShader())
            .withFragmentShader(base.getFragmentShader())
            .withVertexFormat(base.getVertexFormat(), base.getVertexFormatMode())
            .withCull(false)
            .withDepthStencilState(Optional.ofNullable(base.getDepthStencilState()))
            .withColorTargetState(base.getColorTargetState());

         for (UniformDescription uniform : base.getUniforms()) {
            if (uniform.textureFormat() == null) {
               builder.withUniform(uniform.name(), uniform.type());
            } else {
               builder.withUniform(uniform.name(), uniform.type(), uniform.textureFormat());
            }
         }

         for (String sampler : base.getSamplers()) {
            builder.withSampler(sampler);
         }

         for (String shaderFlag : base.getShaderDefines().flags()) {
            builder.withShaderDefine(shaderFlag);
         }

         for (Entry<String, String> define : base.getShaderDefines().values().entrySet()) {
            try {
               builder.withShaderDefine(define.getKey(), Integer.parseInt(define.getValue()));
            } catch (NumberFormatException floating) {
               builder.withShaderDefine(define.getKey(), Float.parseFloat(define.getValue()));
            }
         }

         return builder.build();
      }
   }

   private record Mesh(Matrix3x2fc pose, float[] coordinates, int[] colors, ScreenRectangle scissorArea, ScreenRectangle bounds)
      implements GuiElementRenderState {
      public RenderPipeline pipeline() {
         return GuiDrawing.ColoredPipeline.INSTANCE;
      }

      public TextureSetup textureSetup() {
         return TextureSetup.noTexture();
      }

      public void buildVertices(VertexConsumer consumer) {
         for (int i = 0; i < this.colors.length; i++) {
            consumer.addVertexWith2DPose(this.pose, this.coordinates[i * 2], this.coordinates[i * 2 + 1]).setColor(this.colors[i]);
         }
      }
   }

   public enum TextureBlend {
      Normal,
      Additive,
      Multiplicative;
   }

   private record TexturedTriangles(
      Matrix3x2fc pose,
      Identifier texture,
      float[] xy,
      float[] uv,
      int color,
      GuiDrawing.TextureBlend blend,
      ScreenRectangle scissorArea,
      ScreenRectangle bounds
   ) implements GuiElementRenderState {
      public RenderPipeline pipeline() {
         return GuiDrawing.texturePipeline(this.blend);
      }

      public TextureSetup textureSetup() {
         return TextureSetup.singleTexture(
            Minecraft.getInstance().getTextureManager().getTexture(this.texture).getTextureView(),
            RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)
         );
      }

      public void buildVertices(VertexConsumer consumer) {
         for (int i = 0; i < this.xy.length; i += 6) {
            for (int vertex : new int[]{0, 1, 2, 2}) {
               int index = i + vertex * 2;
               consumer.addVertexWith2DPose(this.pose, this.xy[index], this.xy[index + 1]).setUv(this.uv[index], this.uv[index + 1]).setColor(this.color);
            }
         }
      }
   }
}
