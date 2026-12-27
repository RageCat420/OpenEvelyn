package Evelyn.client.navigation;

import Evelyn.client.api.utils.render.WorldDrawing;
import Evelyn.client.api.utils.render.WorldGeometry;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.awt.Color;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class FlightPathRenderer {
   public static int draw(PoseStack poseStack, List<NativeTerrain.Cell> list, int var2, Vec3 vec2, BlockPos pos, Color color2, Color color, float var7, boolean var8) {
      Minecraft client = Minecraft.getInstance();
      Vec3 vec3 = client.gameRenderer.getMainCamera().position();
      BufferBuilder bufferBuilder = Tesselator.getInstance().begin(Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH);
      int var12 = 0;
      int var13 = Math.max(0, var2 - 3);
      int count = Math.min(list.size() - 1, var13 + 128);
      int var15 = var13;

      while (var15 < count) {
         NativeTerrain.Cell cell2 = (NativeTerrain.Cell)list.get(var15);
         NativeTerrain.Cell cell = (NativeTerrain.Cell)list.get(var15 + 1);
         int var18 = var15 + 1;
         int var19 = cell.x() - cell2.x();
         int var20 = cell.y() - cell2.y();
         int var21 = cell.z() - cell2.z();

         while (var18 < count) {
            NativeTerrain.Cell cell3 = (NativeTerrain.Cell)list.get(var18 + 1);
            if (cell3.x() - cell.x() != var19 || cell3.y() - cell.y() != var20 || cell3.z() - cell.z() != var21) {
               break;
            }

            cell = cell3;
            var18++;
         }

         Vec3 vec4 = new Vec3(
            cell2.x() + 0.5,
            cell2.y() + 0.5,
            cell2.z() + 0.5
         );
         Vec3 vec = new Vec3(
            cell.x() + 0.5,
            cell.y() + 0.5,
            cell.z() + 0.5
         );
         double var24 = Math.min(vec4.distanceTo(vec3), vec.distanceTo(vec3));
         if (var24 < 128.0) {
            int var26 = (int)(
               color2.getAlpha()
                  * Math.max(
                     0.12,
                     1.0 - var24 / 128.0
                  )
            );
            line(poseStack, bufferBuilder, vec4, vec, vec3, new Color(color2.getRed(), color2.getGreen(), color2.getBlue(), var26).getRGB(), var7);
            var12++;
         }

         var15 = var18;
      }

      if (vec2 != null) {
         line(
            poseStack,
            bufferBuilder,
            client.player.position().add(0.0, 0.3, 0.0),
            vec2,
            vec3,
            color.getRGB(),
            var7 + 0.5F
         );
         var12++;
      }

      if (var8 && pos != null && Vec3.atCenterOf(pos).distanceTo(vec3) < 128.0) {
         WorldGeometry.outline(poseStack, bufferBuilder, new AABB(pos).move(vec3.reverse()), new Color(255, 207, 88, 220).getRGB(), var7);
         var12 += 12;
      }

      WorldDrawing.draw(bufferBuilder.build(), false);
      return var12;
   }

   private static void line(PoseStack poseStack, VertexConsumer vertexConsumer, Vec3 vec, Vec3 vec3, Vec3 vec2, int var5, float var6) {
      WorldGeometry.line(poseStack, vertexConsumer, vec.x - vec2.x, vec.y - vec2.y, vec.z - vec2.z, vec3.x - vec2.x, vec3.y - vec2.y, vec3.z - vec2.z, var5, var6);
   }
}
