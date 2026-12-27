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

   private static RenderPipeline pipeline(boolean var0, boolean var1) {
      RenderPipeline[] array = var1 ? PARTICLES : BACKGROUND;
      int var3 = var0 ? 1 : 0;
      if (array[var3] == null) {
         String text = var1 ? "rift_particle" : "rift_stars";
         Builder builder2 = RenderPipeline.builder(new Snippet[0])
            .withLocation(Identifier.fromNamespaceAndPath("flower", "pipeline/" + text + var3))
            .withVertexShader(Identifier.fromNamespaceAndPath("flower", "core/rift"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("flower", "core/" + text))
            .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
            .withUniform("Projection", UniformType.UNIFORM_BUFFER)
            .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, Mode.QUADS)
            .withCull(false)
            .withColorTargetState(new ColorTargetState(var1 ? new BlendFunction(SourceFactor.SRC_ALPHA, DestFactor.ONE) : BlendFunction.TRANSLUCENT))
            .withDepthStencilState(var0 ? Optional.of(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false)) : Optional.empty());
         if (!var1) {
            builder2.withUniform("RiftStars", UniformType.UNIFORM_BUFFER);
         }

         array[var3] = builder2.build();
      }

      return array[var3];
   }

   public static void background(MeshData meshData, boolean var1, float var2, float var3) {
      GpuBufferSlice gpuBufferSlice = WorldDrawing.float4Uniform(
         "RiftStars", new WorldDrawing.Float4(var2, var3, 720.0F, 0.0F)
      );
      WorldDrawing.draw(meshData, pipeline(var1, false), var1x -> var1x.setUniform("RiftStars", gpuBufferSlice));
   }

   public static void particles(MeshData meshData, boolean var1) {
      WorldDrawing.draw(meshData, pipeline(var1, true), var0x -> {});
   }

   public static void quad(BufferBuilder bufferBuilder, Matrix4f matrix4f, float var2, float var3, float var4, float var5, float var6, int var7) {
      vertex(bufferBuilder, matrix4f, var2 - var5, var3 - var6, var4, -1.0F, -1.0F, var7);
      vertex(bufferBuilder, matrix4f, var2 + var5, var3 - var6, var4, 1.0F, -1.0F, var7);
      vertex(bufferBuilder, matrix4f, var2 + var5, var3 + var6, var4, 1.0F, 1.0F, var7);
      vertex(bufferBuilder, matrix4f, var2 - var5, var3 + var6, var4, -1.0F, 1.0F, var7);
   }

   public static void ribbon(BufferBuilder bufferBuilder, Matrix4f matrix4f, float var2, float var3, float var4, float var5, float var6, int var7) {
      ribbon(bufferBuilder, matrix4f, var2, var3, var4, var5, 0.005F, var6, var7);
   }

   public static void ribbon(BufferBuilder bufferBuilder, Matrix4f matrix4f, float var2, float var3, float var4, float var5, float var6, float var7, int var8) {
      float var9 = var4 - var2;
      float var10 = var5 - var3;
      float var11 = (float)Math.sqrt(var9 * var9 + var10 * var10);
      if (!(var11 < 1e-06F)) {
         float var12 = -var10 / var11 * var7;
         float var13 = var9 / var11 * var7;
         vertex(bufferBuilder, matrix4f, var2 - var12, var3 - var13, var6, 0.0F, -1.0F, var8);
         vertex(bufferBuilder, matrix4f, var4 - var12, var5 - var13, var6, 0.0F, -1.0F, var8);
         vertex(bufferBuilder, matrix4f, var4 + var12, var5 + var13, var6, 0.0F, 1.0F, var8);
         vertex(bufferBuilder, matrix4f, var2 + var12, var3 + var13, var6, 0.0F, 1.0F, var8);
      }
   }

   public static void cap(BufferBuilder bufferBuilder, Matrix4f matrix4f, int var2, float var3, float var4, float var5, int var6) {
      vertex(bufferBuilder, matrix4f, 0.0F, 0.0F, var5, 0.0F, 0.0F, var6);
      vertex(bufferBuilder, matrix4f, RiftShape.x(var2) * var3, RiftShape.y(var2) * var4, var5, RiftShape.x(var2), RiftShape.y(var2), var6);
      vertex(bufferBuilder, matrix4f, RiftShape.x(var2 + 1) * var3, RiftShape.y(var2 + 1) * var4, var5, RiftShape.x(var2 + 1), RiftShape.y(var2 + 1), var6);
      vertex(bufferBuilder, matrix4f, RiftShape.x(var2 + 1) * var3, RiftShape.y(var2 + 1) * var4, var5, RiftShape.x(var2 + 1), RiftShape.y(var2 + 1), var6);
   }

   public static void wall(BufferBuilder bufferBuilder, Matrix4f matrix4f, int var2, float var3, float var4, float var5, float var6, float var7, float var8, int var9) {
      float var10 = RiftShape.x(var2);
      float var11 = RiftShape.y(var2);
      float var12 = RiftShape.x(var2 + 1);
      float var13 = RiftShape.y(var2 + 1);
      vertex(bufferBuilder, matrix4f, var10 * var3 * var6, var11 * var4 * var6, var5, 4.0F + var10, var11, var9);
      vertex(bufferBuilder, matrix4f, var12 * var3 * var6, var13 * var4 * var6, var5, 4.0F + var12, var13, var9);
      vertex(bufferBuilder, matrix4f, var12 * var3 * var8, var13 * var4 * var8, var7, 4.0F + var12, var13, var9);
      vertex(bufferBuilder, matrix4f, var10 * var3 * var8, var11 * var4 * var8, var7, 4.0F + var10, var11, var9);
   }

   public static void tube(BufferBuilder bufferBuilder, Matrix4f matrix4f, float var2, float var3, float var4, float var5, float var6, float var7, float var8, int var9) {
      float var10 = var5 - var2;
      float var11 = var6 - var3;
      float var12 = var7 - var4;
      float var13 = (float)Math.sqrt(var10 * var10 + var11 * var11 + var12 * var12);
      if (!(var13 < 1e-06F)) {
         float var14 = (float)Math.sqrt(var10 * var10 + var11 * var11);
         float var15 = var14 > 1e-06F ? -var11 / var14 : 1.0F;
         float var16 = var14 > 1e-06F ? var10 / var14 : 0.0F;
         float var17 = -var12 / var13 * var16;
         float var18 = var12 / var13 * var15;
         float var19 = (var10 * var16 - var11 * var15) / var13;

         for (int index = 0; index < 4; index++) {
            int var21 = (index + 1) % 4;
            float var22 = (var15 * COS[index] + var17 * SIN[index]) * var8;
            float var23 = (var16 * COS[index] + var18 * SIN[index]) * var8;
            float var24 = var19 * SIN[index] * var8;
            float var25 = (var15 * COS[var21] + var17 * SIN[var21]) * var8;
            float var26 = (var16 * COS[var21] + var18 * SIN[var21]) * var8;
            float var27 = var19 * SIN[var21] * var8;
            vertex(bufferBuilder, matrix4f, var2 + var22, var3 + var23, var4 + var24, 3.0F, 0.0F, var9);
            vertex(bufferBuilder, matrix4f, var5 + var22, var6 + var23, var7 + var24, 3.0F, 0.0F, var9);
            vertex(bufferBuilder, matrix4f, var5 + var25, var6 + var26, var7 + var27, 3.0F, 0.0F, var9);
            vertex(bufferBuilder, matrix4f, var2 + var25, var3 + var26, var4 + var27, 3.0F, 0.0F, var9);
         }
      }
   }

   public static void shard(BufferBuilder bufferBuilder, Matrix4f matrix4f, float var2, float var3, float var4, float var5, int var6) {
      float var7 = var3 + var5 * 2.0F;
      float var8 = var3 - var5 * 0.6F;
      triangle(
         bufferBuilder,
         matrix4f,
         var2,
         var7,
         var4,
         var2 - var5,
         var8,
         var4 + var5 * 0.6F,
         var2 + var5,
         var8,
         var4 + var5 * 0.6F,
         var6
      );
      triangle(
         bufferBuilder,
         matrix4f,
         var2,
         var7,
         var4,
         var2 + var5,
         var8,
         var4 + var5 * 0.6F,
         var2,
         var8,
         var4 - var5,
         shade(var6, 0.72F)
      );
      triangle(
         bufferBuilder,
         matrix4f,
         var2,
         var7,
         var4,
         var2,
         var8,
         var4 - var5,
         var2 - var5,
         var8,
         var4 + var5 * 0.6F,
         shade(var6, 0.9F)
      );
      triangle(
         bufferBuilder,
         matrix4f,
         var2 - var5,
         var8,
         var4 + var5 * 0.6F,
         var2,
         var8,
         var4 - var5,
         var2 + var5,
         var8,
         var4 + var5 * 0.6F,
         shade(var6, 0.55F)
      );
      int var9 = (int)((var6 >>> 24) * 0.45F) << 24 | var6 & 16777215;
      float var10 = var5 * 3.0F;
      quad(bufferBuilder, matrix4f, var2, var3, var4, var10, var10, var9);
      vertex(bufferBuilder, matrix4f, var2 - var10, var3, var4 - var10, -1.0F, -1.0F, var9);
      vertex(bufferBuilder, matrix4f, var2 + var10, var3, var4 - var10, 1.0F, -1.0F, var9);
      vertex(bufferBuilder, matrix4f, var2 + var10, var3, var4 + var10, 1.0F, 1.0F, var9);
      vertex(bufferBuilder, matrix4f, var2 - var10, var3, var4 + var10, -1.0F, 1.0F, var9);
      vertex(bufferBuilder, matrix4f, var2, var3 - var10, var4 - var10, -1.0F, -1.0F, var9);
      vertex(bufferBuilder, matrix4f, var2, var3 + var10, var4 - var10, 1.0F, -1.0F, var9);
      vertex(bufferBuilder, matrix4f, var2, var3 + var10, var4 + var10, 1.0F, 1.0F, var9);
      vertex(bufferBuilder, matrix4f, var2, var3 - var10, var4 + var10, -1.0F, 1.0F, var9);
   }

   private static int shade(int var0, float var1) {
      return var0 & 0xFF000000 | (int)((var0 >> 16 & 0xFF) * var1) << 16 | (int)((var0 >> 8 & 0xFF) * var1) << 8 | (int)((var0 & 0xFF) * var1);
   }

   private static void triangle(
      BufferBuilder bufferBuilder, Matrix4f matrix4f, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, float var10, int var11
   ) {
      vertex(bufferBuilder, matrix4f, var2, var3, var4, 3.0F, 0.0F, var11);
      vertex(bufferBuilder, matrix4f, var5, var6, var7, 3.0F, 0.0F, var11);
      vertex(bufferBuilder, matrix4f, var8, var9, var10, 3.0F, 0.0F, var11);
      vertex(bufferBuilder, matrix4f, var8, var9, var10, 3.0F, 0.0F, var11);
   }

   private static void vertex(BufferBuilder bufferBuilder, Matrix4f matrix4f, float var2, float var3, float var4, float var5, float var6, int var7) {
      bufferBuilder.addVertex(matrix4f, var2, var3, var4).setUv(var5, var6).setColor(var7);
   }
}
