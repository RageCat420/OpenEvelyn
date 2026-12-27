package Evelyn.client.api.utils.render;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.Optional;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;

public final class RiftDrawing {
   private static final RenderPipeline[] BACKGROUND = new RenderPipeline[2];
   private static final RenderPipeline[] PARTICLES = new RenderPipeline[2];
   private static final float[] COS = new float[]{
      1.0F, 0.0F, -1.0F, 0.0F
   };
   private static final float[] SIN = new float[]{
      0.0F, 1.0F, 0.0F, -1.0F
   };

   private RiftDrawing() {
   }

   private static RenderPipeline pipeline(boolean depthTest, boolean particlePass) {
      RenderPipeline[] array = particlePass ? PARTICLES : BACKGROUND;
      int variantIndex = depthTest ? 1 : 0;
      if (array[variantIndex] == null) {
         String text = particlePass ? "rift_particle" : "rift_stars";
         Builder builder2 = RenderPipeline.builder(new Snippet[0])
            .withLocation(Identifier.fromNamespaceAndPath("flower", "pipeline/" + text + variantIndex))
            .withVertexShader(Identifier.fromNamespaceAndPath("flower", "core/rift"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("flower", "core/" + text))
            .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
            .withUniform("Projection", UniformType.UNIFORM_BUFFER)
            .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, Mode.QUADS)
            .withCull(false)
            .withColorTargetState(new ColorTargetState(particlePass ? new BlendFunction(SourceFactor.SRC_ALPHA, DestFactor.ONE) : BlendFunction.TRANSLUCENT))
            .withDepthStencilState(depthTest ? Optional.of(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false)) : Optional.empty());
         if (!particlePass) {
            builder2.withUniform("RiftStars", UniformType.UNIFORM_BUFFER);
         }

         array[variantIndex] = builder2.build();
      }

      return array[variantIndex];
   }

   public static void background(MeshData meshData, boolean depthTest, float time, float brightness) {
      GpuBufferSlice gpuBufferSlice = WorldDrawing.float4Uniform(
         "RiftStars", new WorldDrawing.Float4(time, brightness, 720.0F, 0.0F)
      );
      WorldDrawing.draw(meshData, pipeline(depthTest, false), renderPass -> renderPass.setUniform("RiftStars", gpuBufferSlice));
   }

   public static void particles(MeshData meshData, boolean depthTest) {
      WorldDrawing.draw(meshData, pipeline(depthTest, true), renderPass -> {});
   }

   public static void quad(BufferBuilder bufferBuilder, Matrix4f matrix4f, float x, float y, float angle, float rx, float ry, int color) {
      vertex(bufferBuilder, matrix4f, x - rx, y - ry, angle, -1.0F, -1.0F, color);
      vertex(bufferBuilder, matrix4f, x + rx, y - ry, angle, 1.0F, -1.0F, color);
      vertex(bufferBuilder, matrix4f, x + rx, y + ry, angle, 1.0F, 1.0F, color);
      vertex(bufferBuilder, matrix4f, x - rx, y + ry, angle, -1.0F, 1.0F, color);
   }

   public static void ribbon(BufferBuilder bufferBuilder, Matrix4f matrix4f, float startX, float startY, float endX, float endY, float z, int width) {
      ribbon(bufferBuilder, matrix4f, startX, startY, endX, endY, 0.005F, z, width);
   }

   public static void ribbon(BufferBuilder bufferBuilder, Matrix4f matrix4f, float startX, float startY, float endX, float endY, float z, float width, int color) {
      float deltaX = endX - startX;
      float deltaY = endY - startY;
      float distance = (float)Math.sqrt(deltaX * deltaX + deltaY * deltaY);
      if (!(distance < 1e-06F)) {
         float offsetX = -deltaY / distance * width;
         float offsetY = deltaX / distance * width;
         vertex(bufferBuilder, matrix4f, startX - offsetX, startY - offsetY, z, 0.0F, -1.0F, color);
         vertex(bufferBuilder, matrix4f, endX - offsetX, endY - offsetY, z, 0.0F, -1.0F, color);
         vertex(bufferBuilder, matrix4f, endX + offsetX, endY + offsetY, z, 0.0F, 1.0F, color);
         vertex(bufferBuilder, matrix4f, startX + offsetX, startY + offsetY, z, 0.0F, 1.0F, color);
      }
   }

   public static void cap(BufferBuilder bufferBuilder, Matrix4f matrix4f, int shapeIndex, float scaleX, float scaleY, float z, int color) {
      vertex(bufferBuilder, matrix4f, 0.0F, 0.0F, z, 0.0F, 0.0F, color);
      vertex(bufferBuilder, matrix4f, RiftShape.getX(shapeIndex) * scaleX, RiftShape.getY(shapeIndex) * scaleY, z, RiftShape.getX(shapeIndex), RiftShape.getY(shapeIndex), color);
      vertex(bufferBuilder, matrix4f, RiftShape.getX(shapeIndex + 1) * scaleX, RiftShape.getY(shapeIndex + 1) * scaleY, z, RiftShape.getX(shapeIndex + 1), RiftShape.getY(shapeIndex + 1), color);
      vertex(bufferBuilder, matrix4f, RiftShape.getX(shapeIndex + 1) * scaleX, RiftShape.getY(shapeIndex + 1) * scaleY, z, RiftShape.getX(shapeIndex + 1), RiftShape.getY(shapeIndex + 1), color);
   }

   public static void wall(BufferBuilder bufferBuilder, Matrix4f matrix4f, int shapeIndex, float scaleX, float scaleY, float zStart, float startScale, float zEnd, float endScale, int color) {
      float shapeX0 = RiftShape.getX(shapeIndex);
      float shapeY0 = RiftShape.getY(shapeIndex);
      float shapeX1 = RiftShape.getX(shapeIndex + 1);
      float shapeY1 = RiftShape.getY(shapeIndex + 1);
      vertex(bufferBuilder, matrix4f, shapeX0 * scaleX * startScale, shapeY0 * scaleY * startScale, zStart, 4.0F + shapeX0, shapeY0, color);
      vertex(bufferBuilder, matrix4f, shapeX1 * scaleX * startScale, shapeY1 * scaleY * startScale, zStart, 4.0F + shapeX1, shapeY1, color);
      vertex(bufferBuilder, matrix4f, shapeX1 * scaleX * endScale, shapeY1 * scaleY * endScale, zEnd, 4.0F + shapeX1, shapeY1, color);
      vertex(bufferBuilder, matrix4f, shapeX0 * scaleX * endScale, shapeY0 * scaleY * endScale, zEnd, 4.0F + shapeX0, shapeY0, color);
   }

   public static void tube(BufferBuilder bufferBuilder, Matrix4f matrix4f, float startX, float startY, float startZ, float endX, float endY, float endZ, float radius, int color) {
      float deltaX = endX - startX;
      float deltaY = endY - startY;
      float deltaZ = endZ - startZ;
      float distance = (float)Math.sqrt(deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ);
      if (!(distance < 1e-06F)) {
         float distance2 = (float)Math.sqrt(deltaX * deltaX + deltaY * deltaY);
         float normalX = distance2 > 1e-06F ? -deltaY / distance2 : 1.0F;
         float normalY = distance2 > 1e-06F ? deltaX / distance2 : 0.0F;
         float binormalX = -deltaZ / distance * normalY;
         float binormalY = deltaZ / distance * normalX;
         float binormalZ = (deltaX * normalY - deltaY * normalX) / distance;

         for (int index = 0; index < 4; index++) {
            int nextIndex = (index + 1) % 4;
            float offsetX0 = (normalX * COS[index] + binormalX * SIN[index]) * radius;
            float offsetY0 = (normalY * COS[index] + binormalY * SIN[index]) * radius;
            float offsetZ0 = binormalZ * SIN[index] * radius;
            float offsetX1 = (normalX * COS[nextIndex] + binormalX * SIN[nextIndex]) * radius;
            float offsetY1 = (normalY * COS[nextIndex] + binormalY * SIN[nextIndex]) * radius;
            float offsetZ1 = binormalZ * SIN[nextIndex] * radius;
            vertex(bufferBuilder, matrix4f, startX + offsetX0, startY + offsetY0, startZ + offsetZ0, 3.0F, 0.0F, color);
            vertex(bufferBuilder, matrix4f, endX + offsetX0, endY + offsetY0, endZ + offsetZ0, 3.0F, 0.0F, color);
            vertex(bufferBuilder, matrix4f, endX + offsetX1, endY + offsetY1, endZ + offsetZ1, 3.0F, 0.0F, color);
            vertex(bufferBuilder, matrix4f, startX + offsetX1, startY + offsetY1, startZ + offsetZ1, 3.0F, 0.0F, color);
         }
      }
   }

   public static void shard(BufferBuilder bufferBuilder, Matrix4f matrix4f, float centerX, float centerY, float centerZ, float size, int color) {
      float topY = centerY + size * 2.0F;
      float bottomY = centerY - size * 0.6F;
      triangle(
         bufferBuilder,
         matrix4f,
         centerX,
         topY,
         centerZ,
         centerX - size,
         bottomY,
         centerZ + size * 0.6F,
         centerX + size,
         bottomY,
         centerZ + size * 0.6F,
         color
      );
      triangle(
         bufferBuilder,
         matrix4f,
         centerX,
         topY,
         centerZ,
         centerX + size,
         bottomY,
         centerZ + size * 0.6F,
         centerX,
         bottomY,
         centerZ - size,
         shade(color, 0.72F)
      );
      triangle(
         bufferBuilder,
         matrix4f,
         centerX,
         topY,
         centerZ,
         centerX,
         bottomY,
         centerZ - size,
         centerX - size,
         bottomY,
         centerZ + size * 0.6F,
         shade(color, 0.9F)
      );
      triangle(
         bufferBuilder,
         matrix4f,
         centerX - size,
         bottomY,
         centerZ + size * 0.6F,
         centerX,
         bottomY,
         centerZ - size,
         centerX + size,
         bottomY,
         centerZ + size * 0.6F,
         shade(color, 0.55F)
      );
      int dimColor = (int)((color >>> 24) * 0.45F) << 24 | color & 16777215;
      float quadHalfSize = size * 3.0F;
      quad(bufferBuilder, matrix4f, centerX, centerY, centerZ, quadHalfSize, quadHalfSize, dimColor);
      vertex(bufferBuilder, matrix4f, centerX - quadHalfSize, centerY, centerZ - quadHalfSize, -1.0F, -1.0F, dimColor);
      vertex(bufferBuilder, matrix4f, centerX + quadHalfSize, centerY, centerZ - quadHalfSize, 1.0F, -1.0F, dimColor);
      vertex(bufferBuilder, matrix4f, centerX + quadHalfSize, centerY, centerZ + quadHalfSize, 1.0F, 1.0F, dimColor);
      vertex(bufferBuilder, matrix4f, centerX - quadHalfSize, centerY, centerZ + quadHalfSize, -1.0F, 1.0F, dimColor);
      vertex(bufferBuilder, matrix4f, centerX, centerY - quadHalfSize, centerZ - quadHalfSize, -1.0F, -1.0F, dimColor);
      vertex(bufferBuilder, matrix4f, centerX, centerY + quadHalfSize, centerZ - quadHalfSize, 1.0F, -1.0F, dimColor);
      vertex(bufferBuilder, matrix4f, centerX, centerY + quadHalfSize, centerZ + quadHalfSize, 1.0F, 1.0F, dimColor);
      vertex(bufferBuilder, matrix4f, centerX, centerY - quadHalfSize, centerZ + quadHalfSize, -1.0F, 1.0F, dimColor);
   }

   private static int shade(int color, float brightness) {
      return color & 0xFF000000 | (int)((color >> 16 & 0xFF) * brightness) << 16 | (int)((color >> 8 & 0xFF) * brightness) << 8 | (int)((color & 0xFF) * brightness);
   }

   private static void triangle(
      BufferBuilder bufferBuilder, Matrix4f matrix4f, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, int color
   ) {
      vertex(bufferBuilder, matrix4f, x1, y1, z1, 3.0F, 0.0F, color);
      vertex(bufferBuilder, matrix4f, x2, y2, z2, 3.0F, 0.0F, color);
      vertex(bufferBuilder, matrix4f, x3, y3, z3, 3.0F, 0.0F, color);
      vertex(bufferBuilder, matrix4f, x3, y3, z3, 3.0F, 0.0F, color);
   }

   private static void vertex(BufferBuilder bufferBuilder, Matrix4f matrix4f, float x, float y, float z, float u, float v, int color) {
      bufferBuilder.addVertex(matrix4f, x, y, z).setUv(u, v).setColor(color);
   }
}
