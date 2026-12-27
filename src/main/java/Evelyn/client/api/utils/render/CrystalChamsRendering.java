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

   private static VertexConsumer buffer(boolean var0, boolean var1) {
      int var2 = (var0 ? 2 : 0) + (var1 ? 1 : 0);
      if (BATCH[var2] == null) {
         if (MEMORY[var2] == null) {
            MEMORY[var2] = new ByteBufferBuilder(65536);
         }

         BATCH[var2] = new BufferBuilder(
            MEMORY[var2], var0 ? Mode.LINES : Mode.QUADS, var0 ? DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH : DefaultVertexFormat.POSITION_COLOR
         );
      }

      return BATCH[var2];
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
      int var4 = crystalChams.filledColor.getValue().getRGB();
      int var5 = crystalChams.outlineColor.getValue().getRGB();
      if (crystalChams.filled.getValue() && var4 >>> 24 > 0) {
         VertexConsumer vertexConsumer = buffer(false, crystalChams.fillDepth());
         endCrystalModel.root().visit(poseStack, (var4x, var5x, var6x, var7x) -> {
            int var8 = layer(var5x);
            if (var8 >= 0 && crystalChams.fill(var8) && (var8 != 3 || endCrystalRenderState.showsBottom)) {
               for (Polygon polygon : var7x.polygons) {
                  for (Vertex vertex : polygon.vertices()) {
                     vertexConsumer.addVertex(var4x, vertex.worldX(), vertex.worldY(), vertex.worldZ()).setColor(var4);
                  }
               }
            }
         });
      }

      if (crystalChams.outline.getValue() && var5 >>> 24 > 0) {
         VertexConsumer vertexConsumer2 = buffer(true, crystalChams.lineDepth());
         endCrystalModel.root().visit(poseStack, (var4x, var5x, var6x, var7x) -> {
            int var8 = layer(var5x);
            if (var8 >= 0 && crystalChams.line(var8) && (var8 != 3 || endCrystalRenderState.showsBottom)) {
               edges(var4x, var7x, vertexConsumer2, var5, crystalChams.lineWidth.getValueFloat());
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

   private static void edges(Pose pose2, Cube cube, VertexConsumer vertexConsumer, int var3, float var4) {
      float var5 = cube.minX / 16.0F;
      float var6 = cube.maxX / 16.0F;
      float var7 = cube.minY / 16.0F;
      float var8 = cube.maxY / 16.0F;
      float var9 = cube.minZ / 16.0F;
      float var10 = cube.maxZ / 16.0F;

      for (int index2 = 0; index2 < 2; index2++) {
         for (int index = 0; index < 2; index++) {
            WorldGeometry.line(
               pose2.pose(),
               vertexConsumer,
               var5,
               index2 == 0 ? var7 : var8,
               index == 0 ? var9 : var10,
               var6,
               index2 == 0 ? var7 : var8,
               index == 0 ? var9 : var10,
               var3,
               var4
            );
            WorldGeometry.line(
               pose2.pose(),
               vertexConsumer,
               index2 == 0 ? var5 : var6,
               var7,
               index == 0 ? var9 : var10,
               index2 == 0 ? var5 : var6,
               var8,
               index == 0 ? var9 : var10,
               var3,
               var4
            );
            WorldGeometry.line(
               pose2.pose(),
               vertexConsumer,
               index2 == 0 ? var5 : var6,
               index == 0 ? var7 : var8,
               var9,
               index2 == 0 ? var5 : var6,
               index == 0 ? var7 : var8,
               var10,
               var3,
               var4
            );
         }
      }
   }
}
