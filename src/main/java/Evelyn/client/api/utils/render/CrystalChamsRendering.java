package Evelyn.client.api.utils.render;

import Evelyn.client.mod.modules.impl.render.CrystalChams;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.minecraft.client.model.geom.ModelPart.Cube;
import net.minecraft.client.model.geom.ModelPart.Polygon;
import net.minecraft.client.model.geom.ModelPart.Vertex;
import net.minecraft.client.model.object.crystal.EndCrystalModel;
import net.minecraft.client.renderer.entity.state.EndCrystalRenderState;

public final class CrystalChamsRendering {
   private static final ByteBufferBuilder[] MEMORY = new ByteBufferBuilder[4];
   private static final BufferBuilder[] BATCH = new BufferBuilder[4];

   private CrystalChamsRendering() {
   }

   private static VertexConsumer buffer(boolean lines, boolean depth) {
      int index = (lines ? 2 : 0) + (depth ? 1 : 0);
      if (BATCH[index] == null) {
         if (MEMORY[index] == null) {
            MEMORY[index] = new ByteBufferBuilder(65536);
         }

         BATCH[index] = new BufferBuilder(
            MEMORY[index], lines ? Mode.LINES : Mode.QUADS, lines ? DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH : DefaultVertexFormat.POSITION_COLOR
         );
      }

      return BATCH[index];
   }

   public static void flush() {
      for (int index = 0; index < 4; index++) {
         if (BATCH[index] != null) {
            BufferBuilder bufferBuilder = BATCH[index];
            BATCH[index] = null;
            WorldDrawing.draw(bufferBuilder.build(), (index & 1) != 0);
         }
      }
   }

   public static void close() {
      for (int index = 0; index < 4; index++) {
         BATCH[index] = null;
         if (MEMORY[index] != null) {
            MEMORY[index].close();
            MEMORY[index] = null;
         }
      }
   }

   public static void draw(EndCrystalModel endCrystalModel, EndCrystalRenderState endCrystalRenderState, PoseStack poseStack, CrystalChams crystalChams) {
      int filledColor2 = crystalChams.filledColor.getValue().getRGB();
      int outlineColor2 = crystalChams.outlineColor.getValue().getRGB();
      if (crystalChams.filled.getValue() && filledColor2 >>> 24 > 0) {
         VertexConsumer vertexConsumer = buffer(false, crystalChams.fillDepth());
         endCrystalModel.root().visit(poseStack, (fillPose, fillLayerName, fillCubeIndex, fillCube) -> {
            int layer2 = layer(fillLayerName);
            if (layer2 >= 0 && crystalChams.fill(layer2) && (layer2 != 3 || endCrystalRenderState.showsBottom)) {
               for (Polygon polygon : fillCube.polygons) {
                  for (Vertex vertex : polygon.vertices()) {
                     vertexConsumer.addVertex(fillPose, vertex.worldX(), vertex.worldY(), vertex.worldZ()).setColor(filledColor2);
                  }
               }
            }
         });
      }

      if (crystalChams.outline.getValue() && outlineColor2 >>> 24 > 0) {
         VertexConsumer vertexConsumer2 = buffer(true, crystalChams.lineDepth());
         endCrystalModel.root().visit(poseStack, (outlinePose, outlineLayerName, outlineCubeIndex, outlineCube) -> {
            int layer3 = layer(outlineLayerName);
            if (layer3 >= 0 && crystalChams.line(layer3) && (layer3 != 3 || endCrystalRenderState.showsBottom)) {
               edges(outlinePose, outlineCube, vertexConsumer2, outlineColor2, crystalChams.lineWidth.getValueFloat());
            }
         });
      }
   }

   private static int layer(String text) {
      if (text.endsWith("outer_glass")) {
         return 0;
      } else if (text.endsWith("inner_glass")) {
         return 1;
      } else if (text.endsWith("cube")) {
         return 2;
      } else {
         return text.endsWith("base") ? 3 : -1;
      }
   }

   private static void edges(Pose pose2, Cube cube, VertexConsumer vertexConsumer, int color, float lineWidth) {
      float minX2 = cube.minX / 16.0F;
      float maxX2 = cube.maxX / 16.0F;
      float minY2 = cube.minY / 16.0F;
      float maxY2 = cube.maxY / 16.0F;
      float minZ2 = cube.minZ / 16.0F;
      float maxZ2 = cube.maxZ / 16.0F;

      for (int index2 = 0; index2 < 2; index2++) {
         for (int index = 0; index < 2; index++) {
            WorldGeometry.line(
               pose2.pose(),
               vertexConsumer,
               minX2,
               index2 == 0 ? minY2 : maxY2,
               index == 0 ? minZ2 : maxZ2,
               maxX2,
               index2 == 0 ? minY2 : maxY2,
               index == 0 ? minZ2 : maxZ2,
               color,
               lineWidth
            );
            WorldGeometry.line(
               pose2.pose(),
               vertexConsumer,
               index2 == 0 ? minX2 : maxX2,
               minY2,
               index == 0 ? minZ2 : maxZ2,
               index2 == 0 ? minX2 : maxX2,
               maxY2,
               index == 0 ? minZ2 : maxZ2,
               color,
               lineWidth
            );
            WorldGeometry.line(
               pose2.pose(),
               vertexConsumer,
               index2 == 0 ? minX2 : maxX2,
               index == 0 ? minY2 : maxY2,
               minZ2,
               index2 == 0 ? minX2 : maxX2,
               index == 0 ? minY2 : maxY2,
               maxZ2,
               color,
               lineWidth
            );
         }
      }
   }
}
