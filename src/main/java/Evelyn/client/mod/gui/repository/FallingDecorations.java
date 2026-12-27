package Evelyn.client.mod.gui.repository;

import Evelyn.client.api.utils.render.GuiQuadBatch;
import java.util.ArrayList;
import java.util.Random;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Matrix3x2fc;

final class FallingDecorations {
   private final ArrayList<FallingDecorations.Particle> particles = new ArrayList<>();
   private final Random random = new Random();
   private long lastFrame;
   private RepositoryGuiStyle.Decoration previous;

   void render(GuiGraphicsExtractor context, int width, int height, float alpha) {
      RepositoryGuiStyle style = RepositoryGuiStyle.getInstance();
      RepositoryGuiStyle.Decoration mode = style.decoration.getValue();
      if (mode != RepositoryGuiStyle.Decoration.Off && !(alpha <= 0.0F)) {
         if (mode != this.previous) {
            this.particles.clear();
            this.previous = mode;
         }

         int count = style.decorationCount.getValueInt();

         while (this.particles.size() < count) {
            this.particles.add(this.create(width, height, mode, true));
         }

         while (this.particles.size() > count) {
            this.particles.removeLast();
         }

         long now = System.nanoTime();
         float dt = this.lastFrame == 0L
            ? 0.016666668F
            : Math.min(0.05F, (float)(now - this.lastFrame) / 1e+09F);
         this.lastFrame = now;
         float speed = style.decorationSpeed.getValueFloat();
         GuiQuadBatch batch = new GuiQuadBatch();
         Matrix3x2fc pose = context.pose();

         for (int i = 0; i < this.particles.size(); i++) {
            FallingDecorations.Particle p = this.particles.get(i);
            p.phase = p.phase + dt * p.spin;
            p.x = (float)(p.x + Math.sin(p.phase) * dt * 10.0 * speed);
            p.y = p.y + dt * p.fall * speed;
            if (p.y > height + 12 || p.x < -20.0F || p.x > width + 20) {
               p = this.create(width, height, mode, false);
               this.particles.set(i, p);
            }

            int a = Math.clamp((int)(alpha * 190.0F), 0, 255);
            int color = a << 24 | (p.kind == 2 ? 16758486 : (p.kind == 1 ? 13285631 : 15268095));
            if (p.kind == 0) {
               for (int arm = 0; arm < 3; arm++) {
                  double angle = p.phase + arm * 3.141592653589793 / 3.0;
                  float dx = (float)Math.cos(angle) * p.size;
                  float dy = (float)Math.sin(angle) * p.size;
                  line(batch, pose, p.x - dx, p.y - dy, p.x + dx, p.y + dy, 0.45F, color);
               }
            } else if (p.kind == 1) {
               quad(batch, pose, p.x, p.y, 0.0F, p.size * 0.6F, p.size * 0.6F, color);
            } else {
               quad(batch, pose, p.x, p.y, p.phase, p.size, p.size * 0.48F, color);
               quad(
                  batch,
                  pose,
                  p.x - 0.3F,
                  p.y - 0.3F,
                  p.phase,
                  p.size * 0.55F,
                  p.size * 0.15F,
                  a << 24 | 16770285
               );
            }
         }

         if (!this.particles.isEmpty()) {
            batch.submit();
         }
      } else {
         this.particles.clear();
         this.lastFrame = 0L;
      }
   }

   private FallingDecorations.Particle create(int width, int height, RepositoryGuiStyle.Decoration mode, boolean initial) {
      FallingDecorations.Particle p = new FallingDecorations.Particle();

      p.kind = switch (mode) {
         case Snow -> 0;
         case Particle -> 1;
         case Sakura -> 2;
         default -> this.random.nextInt(3);
      };
      p.x = this.random.nextFloat() * Math.max(width, 1);
      p.y = initial
         ? this.random.nextFloat() * Math.max(height, 1)
         : -12.0F - this.random.nextFloat() * 35.0F;
      p.size = 1.8F + this.random.nextFloat() * 2.8F;
      p.phase = this.random.nextFloat() * 6.283F;
      p.fall = 18.0F + this.random.nextFloat() * 25.0F;
      p.spin = 0.5F + this.random.nextFloat() * 1.5F;
      return p;
   }

   private static void quad(GuiQuadBatch b, Matrix3x2fc m, float x, float y, float angle, float rx, float ry, int color) {
      float c = (float)Math.cos(angle);
      float s = (float)Math.sin(angle);
      b.vertex(m, x - c * rx, y - s * rx)
         .color(color)
         .vertex(m, x - s * ry, y + c * ry)
         .color(color)
         .vertex(m, x + c * rx, y + s * rx)
         .color(color)
         .vertex(m, x + s * ry, y - c * ry)
         .color(color);
   }

   private static void line(GuiQuadBatch b, Matrix3x2fc m, float x1, float y1, float x2, float y2, float half, int color) {
      float dx = x2 - x1;
      float dy = y2 - y1;
      float len = (float)Math.hypot(dx, dy);
      if (!(len < 0.001F)) {
         float nx = -dy / len * half;
         float ny = dx / len * half;
         b.vertex(m, x1 + nx, y1 + ny)
            .color(color)
            .vertex(m, x1 - nx, y1 - ny)
            .color(color)
            .vertex(m, x2 - nx, y2 - ny)
            .color(color)
            .vertex(m, x2 + nx, y2 + ny)
            .color(color);
      }
   }

   private static final class Particle {
      float x;
      float y;
      float size;
      float phase;
      float fall;
      float spin;
      int kind;
   }
}
