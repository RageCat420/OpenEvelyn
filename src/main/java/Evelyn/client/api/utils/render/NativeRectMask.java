package Evelyn.client.api.utils.render;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.RenderSystem.AutoStorageIndexBuffer;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fc;
import org.joml.Vector2f;

public final class NativeRectMask {
   private static RenderPipeline pipeline;

   private NativeRectMask() {
   }

   public static float[] vertices(List<float[]> rectangles, Matrix3x2fc pose, float width, float height) {
      float[] result = new float[rectangles.size() * 8];
      int index = 0;
      Vector2f point = new Vector2f();

      for (float[] rect : rectangles) {
         for (int corner = 0; corner < 4; corner++) {
            float x = rect[0] + (corner != 1 && corner != 2 ? 0.0F : rect[2]);
            float y = rect[1] + (corner >= 2 ? rect[3] : 0.0F);
            pose.transformPosition(x, y, point);
            result[index++] = point.x / width * 2.0F - 1.0F;
            result[index++] = 1.0F - point.y / height * 2.0F;
         }
      }

      return result;
   }

   public static void draw(RenderTarget output, float[] vertices) {
      RenderSystem.getDevice()
         .createCommandEncoder()
         .clearColorAndDepthTextures(output.getColorTexture(), 0, output.getDepthTexture(), 1.0);
      if (vertices.length != 0) {
         if (pipeline == null) {
            pipeline = RenderPipeline.builder(new Snippet[0])
               .withLocation(Identifier.fromNamespaceAndPath("flower", "pipeline/rect_mask"))
               .withVertexShader(Identifier.fromNamespaceAndPath("flower", "core/rect_mask"))
               .withFragmentShader(Identifier.fromNamespaceAndPath("flower", "core/rect_mask"))
               .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, Mode.QUADS)
               .withCull(false)
               .withDepthStencilState(Optional.empty())
               .withColorTargetState(new ColorTargetState(Optional.empty(), 15))
               .build();
         }

         ByteBufferBuilder storage = new ByteBufferBuilder(vertices.length * 16);

         try {
            BufferBuilder builder = new BufferBuilder(storage, Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

            for (int i = 0; i < vertices.length; i += 2) {
               builder.addVertex(vertices[i], vertices[i + 1], 0.0F).setColor(-1);
            }

            MeshData mesh = builder.buildOrThrow();

            try {
               GpuBuffer data = DefaultVertexFormat.POSITION_COLOR.uploadImmediateVertexBuffer(mesh.vertexBuffer());
               AutoStorageIndexBuffer sequence = RenderSystem.getSequentialBuffer(Mode.QUADS);
               GpuBuffer indices = sequence.getBuffer(mesh.drawState().indexCount());
               RenderPass pass = RenderSystem.getDevice()
                  .createCommandEncoder()
                  .createRenderPass(() -> "FlowerClient GUI shader mask", output.getColorTextureView(), OptionalInt.empty());

               try {
                  pass.setPipeline(pipeline);
                  pass.setVertexBuffer(0, data);
                  pass.setIndexBuffer(indices, sequence.type());
                  pass.drawIndexed(0, 0, mesh.drawState().indexCount(), 1);
               } catch (Throwable error5) {
                  if (pass != null) {
                     try {
                        pass.close();
                     } catch (Throwable error6) {
                        error5.addSuppressed(error6);
                     }
                  }

                  throw error5;
               }

               if (pass != null) {
                  pass.close();
               }
            } catch (Throwable error) {
               if (mesh != null) {
                  try {
                     mesh.close();
                  } catch (Throwable error4) {
                     error.addSuppressed(error4);
                  }
               }

               throw error;
            }

            if (mesh != null) {
               mesh.close();
            }
         } catch (Throwable error2) {
            try {
               storage.close();
            } catch (Throwable error3) {
               error2.addSuppressed(error3);
            }

            throw error2;
         }

         storage.close();
      }
   }
}
