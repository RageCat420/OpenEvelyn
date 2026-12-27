package Evelyn.client.api.utils.render;

import java.util.Arrays;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;

public final class GuiQuadBatch {
   private float[] coordinates = new float[128];
   private int[] colors = new int[64];
   private int count;

   public GuiQuadBatch vertex(Matrix3x2fc pose, float x, float y) {
      if (this.count == this.colors.length) {
         this.coordinates = Arrays.copyOf(this.coordinates, this.coordinates.length * 2);
         this.colors = Arrays.copyOf(this.colors, this.colors.length * 2);
      }

      this.coordinates[this.count * 2] = pose.m00() * x + pose.m10() * y + pose.m20();
      this.coordinates[this.count * 2 + 1] = pose.m01() * x + pose.m11() * y + pose.m21();
      this.colors[this.count++] = -1;
      return this;
   }

   public GuiQuadBatch color(int argb) {
      if (this.count == 0) {
         throw new IllegalStateException("No vertex to color");
      }

      this.colors[this.count - 1] = argb;
      return this;
   }

   public GuiQuadBatch color(int r, int g, int b, int a) {
      return this.color(Math.clamp(a, 0, 255) << 24 | Math.clamp(r, 0, 255) << 16 | Math.clamp(g, 0, 255) << 8 | Math.clamp(b, 0, 255));
   }

   public GuiQuadBatch color(float r, float g, float b, float a) {
      return this.color(
         Math.round(r * 255.0F),
         Math.round(g * 255.0F),
         Math.round(b * 255.0F),
         Math.round(a * 255.0F)
      );
   }

   public void submit() {
      if (this.count % 4 != 0) {
         throw new IllegalStateException("Incomplete GUI quad");
      }

      GuiDrawing.submit(new Matrix3x2f(), Arrays.copyOf(this.coordinates, this.count * 2), Arrays.copyOf(this.colors, this.count));
      this.count = 0;
   }
}
