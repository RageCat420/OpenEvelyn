package Evelyn.client.api.utils.render;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.RenderPipeline.Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.pipeline.RenderPipeline.UniformDescription;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.RenderSystem.AutoStorageIndexBuffer;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.MeshData.DrawState;
import com.mojang.blaze3d.vertex.VertexFormat.IndexType;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.Map.Entry;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.DynamicUniformStorage;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.DynamicUniformStorage.DynamicUniform;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class WorldDrawing {
   private static final Map<WorldDrawing.Key, RenderPipeline> PIPELINES = new HashMap<>();
   private static final Map<String, DynamicUniformStorage<WorldDrawing.Float4>> UNIFORMS = new HashMap<>();
   private static long frame;

   public static long frame() {
      return frame;
   }

   private WorldDrawing() {
   }

   public static GpuBufferSlice float4Uniform(String text, WorldDrawing.Float4 float4) {
      return UNIFORMS.computeIfAbsent(text, uniformName -> new DynamicUniformStorage("FlowerClient " + uniformName, 16, 16)).writeUniform(float4);
   }

   public static void endFrame() {
      UNIFORMS.values().forEach(DynamicUniformStorage::endFrame);
      frame++;
   }

   public static void close() {
      UNIFORMS.values().forEach(DynamicUniformStorage::close);
      UNIFORMS.clear();
   }

   public static RenderPipeline pipeline(VertexFormat vertexFormat, Mode mode, boolean depth) {
      return pipeline(vertexFormat, mode, depth, false);
   }

   private static RenderPipeline pipeline(VertexFormat vertexFormat, Mode mode, boolean depth, boolean additive) {
      if (vertexFormat != DefaultVertexFormat.POSITION_COLOR
         && vertexFormat != DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH
         && vertexFormat != DefaultVertexFormat.POSITION_TEX_COLOR) {
         throw new IllegalArgumentException("Unsupported world overlay format: " + vertexFormat);
      } else {
         return PIPELINES.computeIfAbsent(
            new WorldDrawing.Key(vertexFormat, mode, depth, additive),
            key -> {
               RenderPipeline renderPipeline = vertexFormat == DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH
                  ? RenderPipelines.LINES
                  : (vertexFormat == DefaultVertexFormat.POSITION_TEX_COLOR ? RenderPipelines.GUI_TEXTURED : RenderPipelines.DEBUG_QUADS);
               Builder builder2 = RenderPipeline.builder(new Snippet[0])
                  .withLocation(
                     Identifier.fromNamespaceAndPath(
                        "flower",
                        "pipeline/world_"
                           + (
                              vertexFormat == DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH
                                 ? "lines_"
                                 : (vertexFormat == DefaultVertexFormat.POSITION_TEX_COLOR ? "texture_" : "color_")
                           )
                           + mode.name().toLowerCase(Locale.ROOT)
                           + (depth ? "_depth" : "_visible")
                           + (additive ? "_additive" : "")
                     )
                  )
                  .withVertexShader(SmoothLines.vertex(renderPipeline))
                  .withFragmentShader(SmoothLines.fragment(renderPipeline))
                  .withVertexFormat(vertexFormat, mode)
                  .withCull(false)
                  .withColorTargetState(new ColorTargetState(additive ? new BlendFunction(SourceFactor.SRC_ALPHA, DestFactor.ONE) : BlendFunction.TRANSLUCENT))
                  .withDepthStencilState(depth ? Optional.of(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false)) : Optional.empty());

               for (UniformDescription uniformDescription : renderPipeline.getUniforms()) {
                  if (uniformDescription.textureFormat() == null) {
                     builder2.withUniform(uniformDescription.name(), uniformDescription.type());
                  } else {
                     builder2.withUniform(uniformDescription.name(), uniformDescription.type(), uniformDescription.textureFormat());
                  }
               }

               for (String text2 : renderPipeline.getShaderDefines().flags()) {
                  builder2.withShaderDefine(text2);
               }

               for (String text : renderPipeline.getSamplers()) {
                  builder2.withSampler(text);
               }

               for (Entry entry : renderPipeline.getShaderDefines().values().entrySet()) {
                  try {
                     builder2.withShaderDefine((String)entry.getKey(), Integer.parseInt((String)entry.getValue()));
                  } catch (NumberFormatException error) {
                     builder2.withShaderDefine((String)entry.getKey(), Float.parseFloat((String)entry.getValue()));
                  }
               }

               return builder2.build();
            }
         );
      }
   }

   public static void draw(MeshData meshData, boolean depth) {
      if (meshData != null) {
         draw(meshData, pipeline(meshData.drawState().format(), meshData.drawState().mode(), depth), renderPass -> {});
      }
   }

   public static void drawTexture(MeshData meshData, Identifier id, boolean depth) {
      drawTexture(meshData, id, depth, false);
   }

   public static void drawTexture(MeshData meshData, Identifier id, boolean depth, boolean additive) {
      if (meshData != null) {
         AbstractTexture abstractTexture = Minecraft.getInstance().getTextureManager().getTexture(id);
         draw(
            meshData,
            pipeline(meshData.drawState().format(), meshData.drawState().mode(), depth, additive),
            renderPass -> renderPass.bindTexture("Sampler0", abstractTexture.getTextureView(), abstractTexture.getSampler())
         );
      }
   }

   public static void drawTexture(MeshData meshData, GpuTextureView gpuTextureView, boolean depth) {
      if (meshData != null) {
         draw(
            meshData,
            pipeline(meshData.drawState().format(), meshData.drawState().mode(), depth),
            renderPass -> renderPass.bindTexture("Sampler0", gpuTextureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST))
         );
      }
   }

   public static void draw(MeshData meshData2, RenderPipeline renderPipeline, Consumer<RenderPass> consumer) {
      if (meshData2 != null) {
         MeshData meshData = meshData2;

         drawMesh: {
            try {
               DrawState drawState2 = meshData2.drawState();
               if (drawState2.indexCount() != 0) {
                  if (renderPipeline.getVertexFormat() == drawState2.format() && renderPipeline.getVertexFormatMode() == drawState2.mode()) {
                     GpuBuffer gpuBuffer = drawState2.format().uploadImmediateVertexBuffer(meshData2.vertexBuffer());
                     GpuBuffer gpuBuffer2;
                     IndexType indexType2;
                     if (meshData2.indexBuffer() != null) {
                        gpuBuffer2 = drawState2.format().uploadImmediateIndexBuffer(meshData2.indexBuffer());
                        indexType2 = drawState2.indexType();
                     } else {
                        AutoStorageIndexBuffer autoStorageIndexBuffer = RenderSystem.getSequentialBuffer(drawState2.mode());
                        gpuBuffer2 = autoStorageIndexBuffer.getBuffer(drawState2.indexCount());
                        indexType2 = autoStorageIndexBuffer.type();
                     }

                     RenderTarget renderTarget = Minecraft.getInstance().getMainRenderTarget();
                     GpuBufferSlice gpuBufferSlice = RenderSystem.getDynamicUniforms()
                        .writeTransform(
                           new Matrix4f(),
                           new Vector4f(
                              1.0F,
                              1.0F,
                              1.0F,
                              1.0F
                           ),
                           new Vector3f(),
                           new Matrix4f()
                        );
                     RenderPass renderPass = RenderSystem.getDevice()
                        .createCommandEncoder()
                        .createRenderPass(
                           () -> "FlowerClient world overlay",
                           RenderTargetScope.color(),
                           OptionalInt.empty(),
                           RenderTargetScope.depth(),
                           OptionalDouble.empty()
                        );

                     try {
                        renderPass.setPipeline(renderPipeline);
                        RenderSystem.bindDefaultUniforms(renderPass);
                        renderPass.setUniform("DynamicTransforms", gpuBufferSlice);
                        consumer.accept(renderPass);
                        renderPass.setVertexBuffer(0, gpuBuffer);
                        renderPass.setIndexBuffer(gpuBuffer2, indexType2);
                        renderPass.drawIndexed(0, 0, drawState2.indexCount(), 1);
                     } catch (Throwable error4) {
                        if (renderPass != null) {
                           try {
                              renderPass.close();
                           } catch (Throwable error) {
                              error4.addSuppressed(error);
                           }
                        }

                        throw error4;
                     }

                     if (renderPass != null) {
                        renderPass.close();
                     }
                     break drawMesh;
                  }

                  throw new IllegalArgumentException("Mesh/pipeline vertex format mismatch");
               }
            } catch (Throwable error2) {
               if (meshData != null) {
                  try {
                     meshData.close();
                  } catch (Throwable error3) {
                     error2.addSuppressed(error3);
                  }
               }

               throw error2;
            }

            if (meshData != null) {
               meshData.close();
            }

            return;
         }

         if (meshData != null) {
            meshData.close();
         }
      }
   }

   public record Float4(float x, float y, float z, float wComponent) implements DynamicUniform {
      public void write(ByteBuffer byteBuffer) {
         byteBuffer.order(ByteOrder.nativeOrder()).putFloat(this.x).putFloat(this.y).putFloat(this.z).putFloat(this.wComponent);
      }
   }

   private record Key(VertexFormat format, Mode mode, boolean depth, boolean additive) {
   }
}
