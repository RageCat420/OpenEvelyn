package Evelyn.client.api.utils.render;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.RenderSystem.AutoStorageIndexBuffer;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.MeshData.DrawState;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class StaticWorldMesh implements AutoCloseable {
   private final GpuBuffer vertices;
   private final DrawState state;
   private boolean closed;

   public StaticWorldMesh(MeshData mesh) {
      MeshData meshData = mesh;

      try {
         this.state = mesh.drawState();
         if (mesh.indexBuffer() != null) {
            throw new IllegalArgumentException("Static sky uses sequential quad indices");
         }

         this.vertices = RenderSystem.getDevice().createBuffer(() -> "FlowerClient sky mesh", 32, mesh.vertexBuffer());
      } catch (Throwable error2) {
         if (meshData != null) {
            try {
               meshData.close();
            } catch (Throwable error) {
               error2.addSuppressed(error);
            }
         }

         throw error2;
      }

      if (meshData != null) {
         meshData.close();
      }
   }

   public void draw(Matrix4f matrix, Identifier texture, float r, float g, float b, float a) {
      if (this.closed) {
         throw new IllegalStateException("Sky mesh has been released");
      }

      if (!(a <= 0.0F) && this.state.indexCount() != 0) {
         Minecraft client = Minecraft.getInstance();
         RenderTarget target = client.getMainRenderTarget();
         RenderPipeline pipeline = WorldDrawing.pipeline(this.state.format(), this.state.mode(), false);
         AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(this.state.mode());
         GpuBuffer indexBuffer = indices.getBuffer(this.state.indexCount());
         GpuBufferSlice transform = RenderSystem.getDynamicUniforms().writeTransform(matrix, new Vector4f(r, g, b, a), new Vector3f(), new Matrix4f());
         AbstractTexture source = texture == null ? null : client.getTextureManager().getTexture(texture);
         RenderPass pass = RenderSystem.getDevice()
            .createCommandEncoder()
            .createRenderPass(() -> "FlowerClient sky layer", RenderTargetScope.color(), OptionalInt.empty(), RenderTargetScope.depth(), OptionalDouble.empty());

         try {
            pass.setPipeline(pipeline);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms", transform);
            if (texture != null) {
               pass.bindTexture("Sampler0", source.getTextureView(), source.getSampler());
            }

            pass.setVertexBuffer(0, this.vertices);
            pass.setIndexBuffer(indexBuffer, indices.type());
            pass.drawIndexed(0, 0, this.state.indexCount(), 1);
         } catch (Throwable error) {
            if (pass != null) {
               try {
                  pass.close();
               } catch (Throwable error2) {
                  error.addSuppressed(error2);
               }
            }

            throw error;
         }

         if (pass != null) {
            pass.close();
         }
      }
   }

   @Override
   public void close() {
      if (!this.closed) {
         this.closed = true;
         this.vertices.close();
      }
   }
}
