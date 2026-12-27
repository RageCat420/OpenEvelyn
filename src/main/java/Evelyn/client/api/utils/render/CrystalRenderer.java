package Evelyn.client.api.utils.render;

import Evelyn.client.api.events.impl.Render3DEvent;
import Evelyn.client.mod.modules.impl.render.Chams;
import Evelyn.client.mod.modules.impl.render.CrystalModel;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.mojang.math.Axis;
import java.awt.Color;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStopping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public class CrystalRenderer {
   private static final long WAVE_START_NANOS = System.nanoTime();
   private static RenderPipeline waveProgram;
   private static final float SINE_45 = (float)Math.sin(0.7853981633974483);
   private static final Quaternionf CRYSTAL_TILT = new Quaternionf().setAngleAxis(1.0471976F, SINE_45, 0.0F, SINE_45);
   private static final IdentityHashMap<EndCrystal, Matrix4f[]> LAYERS = new IdentityHashMap<>();
   private static long layersFrame = Long.MIN_VALUE;
   private static final float CUBE_MIN_EXTENT = -0.25F;
   private static final float CUBE_MAX_EXTENT = 0.25F;
   private static final float[][] CUBE_VERTICES = new float[][]{
      {-0.25F, -0.25F, -0.25F},
      {0.25F, -0.25F, -0.25F},
      {0.25F, 0.25F, -0.25F},
      {-0.25F, 0.25F, -0.25F},
      {-0.25F, -0.25F, 0.25F},
      {0.25F, -0.25F, 0.25F},
      {0.25F, 0.25F, 0.25F},
      {-0.25F, 0.25F, 0.25F}
   };
   private static final int[][] CUBE_FACES = new int[][]{
      {0, 3, 2}, {0, 2, 1}, {4, 5, 6}, {4, 6, 7}, {0, 4, 7}, {0, 7, 3}, {1, 2, 6}, {1, 6, 5}, {3, 7, 6}, {3, 6, 2}, {0, 1, 5}, {0, 5, 4}
   };
   private static final int[][] CUBE_EDGES = new int[][]{{0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
   private static final int[][] CUBE_QUADS = new int[][]{{0, 3, 2, 1}, {4, 5, 6, 7}, {0, 4, 7, 3}, {1, 2, 6, 5}, {3, 7, 6, 2}, {0, 1, 5, 4}};
   private static final float[][] FACE_UVS = new float[][]{
      {0.0F, 0.0F},
      {1.0F, 0.0F},
      {1.0F, 1.0F},
      {0.0F, 1.0F}
   };

   public static void registerShaders() {
      waveProgram = RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("flower", "pipeline/crystal_wave"))
         .withVertexShader(Identifier.fromNamespaceAndPath("flower", "core/crystal_wave"))
         .withFragmentShader(Identifier.fromNamespaceAndPath("flower", "core/crystal_wave"))
         .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
         .withUniform("Projection", UniformType.UNIFORM_BUFFER)
         .withUniform("CrystalWave", UniformType.UNIFORM_BUFFER)
         .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, Mode.QUADS)
         .withCull(false)
         .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
         .withDepthStencilState(Optional.empty())
         .build();
      ClientLifecycleEvents.CLIENT_STOPPING.register((ClientStopping)client -> WorldDrawing.close());
   }

   public static void renderCrystal(Render3DEvent event, EndCrystal entity, Chams module) {
      renderCrystal(event, entity, module, module.crystalFill.getValue(), module.crystalOutline.getValue(), true, true, module.lineWidth.getValueFloat());
   }

   public static void renderCrystal(Render3DEvent event, EndCrystal entity, Chams module, Color fill, Color outline) {
      renderCrystal(event, entity, module, fill, outline, true, true, module.lineWidth.getValueFloat());
   }

   public static void renderCrystal(
      Render3DEvent event, EndCrystal entity, Chams module, Color fill, Color outline, boolean drawFill, boolean drawOutline, float lineWidth
   ) {
      renderCrystals(event, Collections.singletonList(entity), module, fill, outline, drawFill, drawOutline, lineWidth);
   }

   public static void renderCrystals(
      Render3DEvent event, List<EndCrystal> entities, Chams module, Color fill, Color outline, boolean drawFill, boolean drawOutline, float lineWidth
   ) {
      if (entities != null && !entities.isEmpty() && (drawFill || drawOutline)) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.gameRenderer != null) {
            if (drawFill && fill.getAlpha() > 0) {
               if (module.waveGlass.getValue() && waveProgram != null) {
                  drawWaveGlassBatch(event, entities, module, fill);
               } else {
                  drawCubeFillBatch(event, entities, module, fill);
               }
            }

            if (drawOutline && outline.getAlpha() > 0) {
               drawCubeOutlineBatch(event, entities, module, outline, lineWidth);
            }
         }
      }
   }

   private static void forEachCrystalLayer(
      Render3DEvent event, List<EndCrystal> entities, Chams module, int selectedLayer, CrystalRenderer.CrystalLayerEmitter emitter
   ) {
      Minecraft mc = Minecraft.getInstance();
      PoseStack matrices = event.matrixStack;
      float tickDelta = event.tickDelta;
      Vec3 camPos = mc.gameRenderer.getMainCamera().position();
      CrystalModel crystalModel = CrystalModel.INSTANCE;
      boolean customModel = crystalModel != null && crystalModel.isOn();
      float modelScale = customModel ? crystalModel.scale.getValueFloat() : 1.0F;
      float scale = 2.0F * module.crystalScale.getValueFloat() * modelScale;
      if (layersFrame != WorldDrawing.frame()) {
         LAYERS.clear();
         layersFrame = WorldDrawing.frame();
      }

      for (EndCrystal entity : entities) {
         if (entity != null && entity.isAlive()) {
            Matrix4f[] cached = LAYERS.get(entity);
            if (cached != null) {
               for (int layer = 0; layer < 3; layer++) {
                  if (selectedLayer < 0 || selectedLayer == layer) {
                     emitter.emit(cached[layer], layer);
                  }
               }
            } else {
               Matrix4f[] layers = new Matrix4f[3];
               float age = entity.time + tickDelta;
               float bounceOffset;
               if (customModel) {
                  bounceOffset = crystalModel.getYOffset(entity, tickDelta);
               } else {
                  float g = Mth.sin(age * 0.2F) / 2.0F + 0.5F;
                  g = (g * g + g) * 0.4F;
                  bounceOffset = g - 1.4F;
               }

               float rotY = customModel ? crystalModel.transformRotation(age * 3.0F) : age * 3.0F;
               Quaternionf layerRotation = Axis.YP.rotationDegrees(rotY);
               double renderX = Mth.lerp(tickDelta, entity.xOld, entity.getX()) - camPos.x;
               double renderY = Mth.lerp(tickDelta, entity.yOld, entity.getY()) - camPos.y;
               double renderZ = Mth.lerp(tickDelta, entity.zOld, entity.getZ()) - camPos.z;
               matrices.pushPose();

               try {
                  matrices.translate(renderX, renderY, renderZ);
                  matrices.scale(scale, scale, scale);
                  matrices.translate(0.0F, -0.5F, 0.0F);
                  matrices.mulPose(Axis.YP.rotationDegrees(rotY));
                  matrices.translate(
                     0.0F, 1.5F + bounceOffset / 2.0F, 0.0F
                  );

                  for (int layer = 0; layer < 3; layer++) {
                     if (layer > 0) {
                        matrices.scale(0.875F, 0.875F, 0.875F);
                     }

                     matrices.mulPose(CRYSTAL_TILT);
                     if (layer > 0) {
                        matrices.mulPose(layerRotation);
                     }

                     if (selectedLayer < 0 || selectedLayer == layer) {
                        emitter.emit(matrices.last().pose(), layer);
                     }

                     layers[layer] = new Matrix4f(matrices.last().pose());
                  }
               } finally {
                  matrices.popPose();
               }

               LAYERS.put(entity, layers);
            }
         }
      }
   }

   private static void drawCubeFillBatch(Render3DEvent event, List<EndCrystal> entities, Chams module, Color color) {
      BufferBuilder buffer = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
      forEachCrystalLayer(event, entities, module, -1, (matrix, layer) -> appendCubeFill(buffer, matrix, color));
      WorldDrawing.draw(buffer.build(), false);
   }

   private static void drawCubeOutlineBatch(Render3DEvent event, List<EndCrystal> entities, Chams module, Color color, float lineWidth) {
      BufferBuilder buffer = Tesselator.getInstance().begin(Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH);
      boolean brighten = module.waveGlass.getValue();
      forEachCrystalLayer(
         event, entities, module, -1, (matrix, layer) -> appendCubeOutline(buffer, matrix, brighten ? brightenLayer(color, layer) : color, lineWidth)
      );
      WorldDrawing.draw(buffer.build(), false);
   }

   private static void drawWaveGlassBatch(Render3DEvent event, List<EndCrystal> entities, Chams module, Color color) {
      if (waveProgram == null) {
         drawCubeFillBatch(event, entities, module, color);
      } else {
         float[] alphaScale = new float[]{0.52F, 0.44F, 0.36F};

         for (int layer = 0; layer < 3; layer++) {
            float light = 1.0F + layer * 0.12F;
            float r = Math.min(1.0F, color.getRed() / 255.0F * light);
            float g = Math.min(1.0F, color.getGreen() / 255.0F * light);
            float b = Math.min(1.0F, color.getBlue() / 255.0F * light);
            float alpha = color.getAlpha() / 255.0F * alphaScale[layer];
            BufferBuilder buffer = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            int currentLayer = layer;
            forEachCrystalLayer(event, entities, module, layer, (matrix, ignored) -> appendWaveCube(buffer, matrix, r, g, b, alpha));
            drawWaveMesh(buffer.build(), module, currentLayer);
         }
      }
   }

   private static void appendCubeFill(BufferBuilder buffer, Matrix4f matrix, Color color) {
      float red = color.getRed() / 255.0F;
      float green = color.getGreen() / 255.0F;
      float blue = color.getBlue() / 255.0F;
      float alpha = color.getAlpha() / 255.0F;

      for (int[] face : CUBE_QUADS) {
         for (int index : face) {
            float[] vertex = CUBE_VERTICES[index];
            buffer.addVertex(matrix, vertex[0], vertex[1], vertex[2]).setColor(red, green, blue, alpha);
         }
      }
   }

   private static void appendCubeOutline(BufferBuilder buffer, Matrix4f matrix, Color color, float lineWidth) {
      float red = color.getRed() / 255.0F;
      float green = color.getGreen() / 255.0F;
      float blue = color.getBlue() / 255.0F;
      float alpha = color.getAlpha() / 255.0F;

      for (int[] edge : CUBE_EDGES) {
         float[] first = CUBE_VERTICES[edge[0]];
         float[] second = CUBE_VERTICES[edge[1]];
         WorldGeometry.line(matrix, buffer, first[0], first[1], first[2], second[0], second[1], second[2], color.getRGB(), lineWidth);
      }
   }

   private static void appendWaveCube(BufferBuilder buffer, Matrix4f matrix, float red, float green, float blue, float alpha) {
      for (int[] face : CUBE_QUADS) {
         for (int i = 0; i < face.length; i++) {
            float[] vertex = CUBE_VERTICES[face[i]];
            float[] uv = FACE_UVS[i];
            buffer.addVertex(matrix, vertex[0], vertex[1], vertex[2]).setUv(uv[0], uv[1]).setColor(red, green, blue, alpha);
         }
      }
   }

   private static void renderCube(Matrix4f matrix, Color fill, Color outline, boolean drawFill, boolean drawOutline, Chams module, int layer) {
      if (drawFill) {
         if (module.waveGlass.getValue() && waveProgram != null) {
            drawWaveGlass(matrix, module.waveColor.getValue(), module, layer);
         } else {
            drawCubeFill(matrix, fill);
         }
      }

      if (drawOutline) {
         drawCubeOutline(matrix, module.waveGlass.getValue() ? brightenLayer(outline, layer) : outline, module.lineWidth.getValueFloat());
      }
   }

   private static void drawWaveGlass(Matrix4f matrix, Color color, Chams module, int layer) {
      if (waveProgram == null) {
         drawCubeFill(matrix, color);
      } else {
         float light = 1.0F + layer * 0.12F;
         float[] alphaScale = new float[]{0.52F, 0.44F, 0.36F};
         float r = Math.min(1.0F, color.getRed() / 255.0F * light);
         float g = Math.min(1.0F, color.getGreen() / 255.0F * light);
         float b = Math.min(1.0F, color.getBlue() / 255.0F * light);
         float alpha = color.getAlpha() / 255.0F * alphaScale[Math.max(0, Math.min(layer, 2))];
         BufferBuilder buffer = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
         appendWaveCube(buffer, matrix, r, g, b, alpha);
         drawWaveMesh(buffer.build(), module, layer);
      }
   }

   private static Color brightenLayer(Color color, int layer) {
      if (color.getAlpha() == 0) {
         return color;
      }

      float whiteMix = switch (layer) {
         case 1 -> 0.16F;
         case 2 -> 0.34F;
         default -> 0.06F;
      };
      int red = Math.round(color.getRed() + (255 - color.getRed()) * whiteMix);
      int green = Math.round(color.getGreen() + (255 - color.getGreen()) * whiteMix);
      int blue = Math.round(color.getBlue() + (255 - color.getBlue()) * whiteMix);
      return new Color(red, green, blue, color.getAlpha());
   }

   private static void drawCubeFill(Matrix4f matrix, Color color) {
      float r = color.getRed() / 255.0F;
      float g = color.getGreen() / 255.0F;
      float b = color.getBlue() / 255.0F;
      float a = color.getAlpha() / 255.0F;
      Tesselator tess = Tesselator.getInstance();
      BufferBuilder buf = tess.begin(Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);

      for (int[] face : CUBE_FACES) {
         float[] v0 = CUBE_VERTICES[face[0]];
         float[] v1 = CUBE_VERTICES[face[1]];
         float[] v2 = CUBE_VERTICES[face[2]];
         buf.addVertex(matrix, v0[0], v0[1], v0[2]).setColor(r, g, b, a);
         buf.addVertex(matrix, v1[0], v1[1], v1[2]).setColor(r, g, b, a);
         buf.addVertex(matrix, v2[0], v2[1], v2[2]).setColor(r, g, b, a);
      }

      WorldDrawing.draw(buf.build(), false);
   }

   private static void drawCubeOutline(Matrix4f matrix, Color color, float lineWidth) {
      float r = color.getRed() / 255.0F;
      float g = color.getGreen() / 255.0F;
      float b = color.getBlue() / 255.0F;
      float a = color.getAlpha() / 255.0F;
      Tesselator tess = Tesselator.getInstance();
      BufferBuilder buf = tess.begin(Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH);

      for (int[] edge : CUBE_EDGES) {
         float[] first = CUBE_VERTICES[edge[0]];
         float[] second = CUBE_VERTICES[edge[1]];
         WorldGeometry.line(matrix, buf, first[0], first[1], first[2], second[0], second[1], second[2], color.getRGB(), lineWidth);
      }

      WorldDrawing.draw(buf.build(), false);
   }

   private static void drawWaveMesh(MeshData mesh, Chams module, int layer) {
      if (mesh != null) {
         float seconds = (float)(System.nanoTime() - WAVE_START_NANOS) / 1e+09F;
         GpuBufferSlice uniform = WorldDrawing.float4Uniform(
            "CrystalWave",
            new WorldDrawing.Float4(seconds * module.waveSpeed.getValueFloat(), module.waveScale.getValueFloat(), module.waveStrength.getValueFloat(), layer)
         );
         WorldDrawing.draw(mesh, waveProgram, pass -> pass.setUniform("CrystalWave", uniform));
      }
   }

   @FunctionalInterface
   private interface CrystalLayerEmitter {
      void emit(Matrix4f matrix4f, int layer);
   }
}
