package Evelyn.client.api.utils.render;

import Evelyn.client.api.utils.Wrapper;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.awt.Color;
import net.minecraft.world.entity.Entity;

public class JelloUtil implements Wrapper {
   private static float prevCircleStep;
   private static float circleStep;

   public static void drawJello(PoseStack matrix, Entity target, Color color) {
      double cs = prevCircleStep + (circleStep - prevCircleStep) * mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
      double prevSinAnim = absSinAnimation(cs - 0.44999998807907104);
      double sinAnim = absSinAnimation(cs);
      double x = target.xo
         + (target.getX() - target.xo) * mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)
         - mc.getEntityRenderDispatcher().camera.position().x();
      double y = target.yo
         + (target.getY() - target.yo) * mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)
         - mc.getEntityRenderDispatcher().camera.position().y()
         + prevSinAnim * target.getBbHeight();
      double z = target.zo
         + (target.getZ() - target.zo) * mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)
         - mc.getEntityRenderDispatcher().camera.position().z();
      double nextY = target.yo
         + (target.getY() - target.yo) * mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)
         - mc.getEntityRenderDispatcher().camera.position().y()
         + sinAnim * target.getBbHeight();
      matrix.pushPose();
      Tesselator tessellator = Tesselator.getInstance();
      BufferBuilder bufferBuilder = tessellator.begin(Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);

      for (int i = 0; i <= 30; i++) {
         float cos = (float)(
            x
               + Math.cos(i * 6.28 / 30.0)
                  * (target.getBoundingBox().maxX - target.getBoundingBox().minX + (target.getBoundingBox().maxZ - target.getBoundingBox().minZ))
                  * 0.5
         );
         float sin = (float)(
            z
               + Math.sin(i * 6.28 / 30.0)
                  * (target.getBoundingBox().maxX - target.getBoundingBox().minX + (target.getBoundingBox().maxZ - target.getBoundingBox().minZ))
                  * 0.5
         );
         bufferBuilder.addVertex(matrix.last().pose(), cos, (float)nextY, sin).setColor(color.getRGB());
         bufferBuilder.addVertex(matrix.last().pose(), cos, (float)y, sin).setColor(ColorUtil.injectAlpha(color, 0).getRGB());
      }

      WorldDrawing.draw(bufferBuilder.build(), false);
      matrix.popPose();
   }

   public static void updateJello() {
      prevCircleStep = circleStep;
      circleStep = circleStep + 0.15F;
   }

   private static double absSinAnimation(double input) {
      return Math.abs(1.0 + Math.sin(input)) / 2.0;
   }
}
