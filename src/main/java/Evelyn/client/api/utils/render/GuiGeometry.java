package Evelyn.client.api.utils.render;

import java.util.Arrays;

public final class GuiGeometry {
   private GuiGeometry() {
   }

   public static float[] circle(float cx, float cy, float radius, int segments) {
      segments = Math.clamp(segments, 3, 512);
      float[] points = new float[segments * 2];

      for (int i = 0; i < segments; i++) {
         double angle = i * 3.141592653589793 * 2.0 / segments;
         points[i * 2] = cx + (float)Math.cos(angle) * radius;
         points[i * 2 + 1] = cy + (float)Math.sin(angle) * radius;
      }

      return points;
   }

   public static float[] roundedRectangle(float x, float y, float width, float height, float radius, int segmentsPerCorner) {
      float r = Math.clamp(radius, 0.0F, Math.max(0.0F, Math.min(width, height) / 2.0F));
      int segments = Math.clamp(segmentsPerCorner, 1, 128);
      float[] points = new float[8 * (segments + 1)];
      float[] centers = new float[]{x + width - r, y + r, x + width - r, y + height - r, x + r, y + height - r, x + r, y + r};
      int index = 0;

      for (int corner = 0; corner < 4; corner++) {
         for (int i = 0; i <= segments; i++) {
            double angle = (corner - 1) * 3.141592653589793 / 2.0
               + i * 3.141592653589793 / (2 * segments);
            points[index++] = centers[corner * 2] + (float)Math.cos(angle) * r;
            points[index++] = centers[corner * 2 + 1] + (float)Math.sin(angle) * r;
         }
      }

      return points;
   }

   public static float[] line(float x0, float y0, float x1, float y1, float width) {
      double length = Math.hypot(x1 - x0, y1 - y0);
      if (length != 0.0 && !(width <= 0.0F)) {
         float ox = (float)((y1 - y0) / length * width / 2.0);
         float oy = (float)((x1 - x0) / length * width / 2.0);
         return new float[]{x0 + ox, y0 - oy, x1 + ox, y1 - oy, x1 - ox, y1 + oy, x0 - ox, y0 + oy};
      } else {
         return new float[0];
      }
   }

   public static float[] fan(float[] perimeter, float cx, float cy) {
      int count = perimeter.length / 2;
      if (count < 3) {
         return new float[0];
      }

      float[] vertices = new float[count * 8];

      for (int i = 0; i < count; i++) {
         int next = (i + 1) % count;
         int offset = i * 8;
         vertices[offset] = cx;
         vertices[offset + 1] = cy;
         vertices[offset + 2] = perimeter[i * 2];
         vertices[offset + 3] = perimeter[i * 2 + 1];
         vertices[offset + 4] = vertices[offset + 6] = perimeter[next * 2];
         vertices[offset + 5] = vertices[offset + 7] = perimeter[next * 2 + 1];
      }

      return vertices;
   }

   public static float[] stroke(float[] perimeter, float width, boolean closed) {
      int count = perimeter.length / 2;
      int segments = closed ? count : Math.max(0, count - 1);
      float[] quads = new float[segments * 8];
      int written = 0;

      for (int i = 0; i < segments; i++) {
         int next = (i + 1) % count;
         float[] quad = line(perimeter[i * 2], perimeter[i * 2 + 1], perimeter[next * 2], perimeter[next * 2 + 1], width);
         if (quad.length != 0) {
            System.arraycopy(quad, 0, quads, written, 8);
            written += 8;
         }
      }

      return written == quads.length ? quads : Arrays.copyOf(quads, written);
   }
}
