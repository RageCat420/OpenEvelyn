package Evelyn.client.api.utils.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class WorldGeometry {
   private static final int[][] FACES = new int[][]{{0, 1, 5, 4}, {2, 6, 7, 3}, {0, 2, 3, 1}, {4, 5, 7, 6}, {0, 4, 6, 2}, {1, 3, 7, 5}};

   private WorldGeometry() {
   }

   public static void box(PoseStack pose, VertexConsumer vertices, AABB box, int color) {
      for (int[] face : FACES) {
         for (int corner : face) {
            vertices.addVertex(
                  pose.last().pose(),
                  (float)((corner & 1) == 0 ? box.minX : box.maxX),
                  (float)((corner & 2) == 0 ? box.minY : box.maxY),
                  (float)((corner & 4) == 0 ? box.minZ : box.maxZ)
               )
               .setColor(color);
         }
      }
   }

   public static void outline(PoseStack pose, VertexConsumer vertices, AABB box, int color, float width) {
      double[] x = new double[]{box.minX, box.maxX};
      double[] y = new double[]{box.minY, box.maxY};
      double[] z = new double[]{box.minZ, box.maxZ};

      for (int a = 0; a < 2; a++) {
         for (int b = 0; b < 2; b++) {
            line(pose, vertices, x[0], y[a], z[b], x[1], y[a], z[b], color, width);
            line(pose, vertices, x[a], y[0], z[b], x[a], y[1], z[b], color, width);
            line(pose, vertices, x[a], y[b], z[0], x[a], y[b], z[1], color, width);
         }
      }
   }

   public static void line(PoseStack pose, VertexConsumer vertices, double x1, double y1, double z1, double x2, double y2, double z2, int color, float width) {
      Vector3f direction = new Vector3f((float)(x2 - x1), (float)(y2 - y1), (float)(z2 - z1));
      if (direction.lengthSquared() != 0.0F && !(width <= 0.0F)) {
         direction.normalize();
         vertices.addVertex(pose.last().pose(), (float)x1, (float)y1, (float)z1).setColor(color).setNormal(pose.last(), direction).setLineWidth(width);
         vertices.addVertex(pose.last().pose(), (float)x2, (float)y2, (float)z2).setColor(color).setNormal(pose.last(), direction).setLineWidth(width);
      }
   }

   public static void line(Matrix4f pose, VertexConsumer vertices, float x1, float y1, float z1, float x2, float y2, float z2, int color, float width) {
      float dx = x2 - x1;
      float dy = y2 - y1;
      float dz = z2 - z1;
      if ((dx != 0.0F || dy != 0.0F || dz != 0.0F) && !(width <= 0.0F)) {
         float nx = pose.m00() * dx + pose.m10() * dy + pose.m20() * dz;
         float ny = pose.m01() * dx + pose.m11() * dy + pose.m21() * dz;
         float nz = pose.m02() * dx + pose.m12() * dy + pose.m22() * dz;
         float length = nx * nx + ny * ny + nz * nz;
         if (!(length <= 0.0F)) {
            float inverse = (float)(1.0 / Math.sqrt(length));
            nx *= inverse;
            ny *= inverse;
            nz *= inverse;
            vertices.addVertex(pose, x1, y1, z1).setColor(color).setNormal(nx, ny, nz).setLineWidth(width);
            vertices.addVertex(pose, x2, y2, z2).setColor(color).setNormal(nx, ny, nz).setLineWidth(width);
         }
      }
   }
}
