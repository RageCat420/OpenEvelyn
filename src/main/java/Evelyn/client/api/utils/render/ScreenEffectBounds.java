package Evelyn.client.api.utils.render;

import Evelyn.client.mod.modules.impl.render.Chams;
import Evelyn.client.mod.modules.impl.render.CrystalModel;
import com.mojang.blaze3d.systems.RenderPass;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public final class ScreenEffectBounds implements AutoCloseable {
   private static ScreenEffectBounds.Rect current;
   private static final Matrix4f viewProjection = new Matrix4f();
   private static final FrustumIntersection frustum = new FrustumIntersection();
   private static final Vector4f clip = new Vector4f();
   private static Vec3 cameraPosition = Vec3.ZERO;
   private static long frame = Long.MIN_VALUE;
   private static int padding = -1;
   private final ScreenEffectBounds.Rect previous;

   private ScreenEffectBounds(ScreenEffectBounds.Rect rect) {
      this.previous = current;
      current = rect;
   }

   public static ScreenEffectBounds full() {
      return new ScreenEffectBounds(null);
   }

   private static void prepare(int pixelPadding) {
      Minecraft mc = Minecraft.getInstance();
      if (frame != WorldDrawing.frame() || padding != pixelPadding) {
         frame = WorldDrawing.frame();
         padding = pixelPadding;
         CameraRenderState camera = mc.gameRenderer.getGameRenderState().levelRenderState.cameraRenderState;
         cameraPosition = mc.gameRenderer.getMainCamera().position();
         viewProjection.set(camera.projectionMatrix).mul(camera.viewRotationMatrix);
         float sx = 1.0F + 2.0F * pixelPadding / Math.max(1, mc.getWindow().getWidth());
         float sy = 1.0F + 2.0F * pixelPadding / Math.max(1, mc.getWindow().getHeight());
         frustum.set(
            new Matrix4f()
               .scaling(1.0F / sx, 1.0F / sy, 1.0F)
               .mul(viewProjection)
         );
      }
   }

   private static AABB bounds(Entity entity) {
      double expansion = 2.0;
      if (entity instanceof EndCrystal) {
         Chams chams = Chams.INSTANCE;
         CrystalModel model = CrystalModel.INSTANCE;
         double scale = (chams != null && chams.isOn() ? chams.crystalScale.getValue() : 1.0)
            * (model != null && model.isOn() ? model.scale.getValue() : 1.0);
         expansion = Math.max(2.0, 2.5 * scale);
      }

      return entity.getBoundingBox().inflate(expansion).expandTowards(entity.xOld - entity.getX(), entity.yOld - entity.getY(), entity.zOld - entity.getZ());
   }

   public static boolean visible(Entity entity, int pixelPadding) {
      prepare(pixelPadding);
      AABB b = bounds(entity);
      Vec3 c = cameraPosition;
      return frustum.testAab(
         (float)(b.minX - c.x), (float)(b.minY - c.y), (float)(b.minZ - c.z), (float)(b.maxX - c.x), (float)(b.maxY - c.y), (float)(b.maxZ - c.z)
      );
   }

   public static ScreenEffectBounds entities(List<? extends Entity> entities, int pixelPadding) {
      prepare(pixelPadding);
      Minecraft mc = Minecraft.getInstance();
      double width = mc.getWindow().getGuiScaledWidth();
      double height = mc.getWindow().getGuiScaledHeight();
      double x0 = width;
      double y0 = height;
      double x1 = 0.0;
      double y1 = 0.0;
      double pad = pixelPadding / mc.getWindow().getGuiScale();

      for (Entity entity : entities) {
         if (visible(entity, pixelPadding)) {
            AABB b = bounds(entity);
            Vec3 c = cameraPosition;
            int i = 0;

            while (i < 8) {
               clip.set(
                     (float)(((i & 1) == 0 ? b.minX : b.maxX) - c.x),
                     (float)(((i & 2) == 0 ? b.minY : b.maxY) - c.y),
                     (float)(((i & 4) == 0 ? b.minZ : b.maxZ) - c.z),
                     1.0F
                  )
                  .mul(viewProjection);
               if (Float.isFinite(clip.w) && !(clip.w <= 1e-06F) && !(clip.z < -clip.w)) {
                  double x = (clip.x / clip.w + 1.0F) * 0.5 * width;
                  double y = (1.0F - clip.y / clip.w) * 0.5 * height;
                  if (Double.isFinite(x) && Double.isFinite(y)) {
                     x0 = Math.min(x0, x);
                     y0 = Math.min(y0, y);
                     x1 = Math.max(x1, x);
                     y1 = Math.max(y1, y);
                     i++;
                     continue;
                  }

                  return full();
               }

               return full();
            }
         }
      }

      return new ScreenEffectBounds(
         new ScreenEffectBounds.Rect(
            Math.max(0.0, x0 - pad) / width,
            Math.max(0.0, y0 - pad) / height,
            Math.min(width, x1 + pad) / width,
            Math.min(height, y1 + pad) / height
         )
      );
   }

   public static void apply(RenderPass pass, int width, int height) {
      if (current != null) {
         int left = Math.max(0, (int)Math.floor(current.left * width));
         int bottom = Math.max(0, (int)Math.floor((1.0 - current.bottom) * height));
         int right = Math.min(width, (int)Math.ceil(current.right * width));
         int top = Math.min(height, (int)Math.ceil((1.0 - current.top) * height));
         pass.enableScissor(left, bottom, Math.max(0, right - left), Math.max(0, top - bottom));
      }
   }

   @Override
   public void close() {
      current = this.previous;
   }

   private record Rect(double left, double top, double right, double bottom) {
   }
}
