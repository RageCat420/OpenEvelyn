package Evelyn.client.api.utils.render;

import Evelyn.client.api.utils.Wrapper;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;

public final class DeathMarkerRenderer implements Wrapper {
   private static final Identifier CIRCLE = Identifier.fromNamespaceAndPath("flower", "textures/killeffect/yuanquan.png");
   private static final Identifier XINGYE = Identifier.fromNamespaceAndPath("flower", "textures/killeffect/xingye.png");
   private static final Identifier ARROW = Identifier.fromNamespaceAndPath("flower", "textures/killeffect/jiantou.png");

   private DeathMarkerRenderer() {
   }

   public static void render(
      PoseStack matrices, List<DeathMarkerStore.Marker> markers, DeathMarkerRenderer.Style style, double scale, boolean flash, boolean arrow
   ) {
      if (!markers.isEmpty() && (!flash || System.currentTimeMillis() / 200L % 2L == 0L)) {
         Camera camera = mc.gameRenderer.getMainCamera();
         float factor = (float)(0.0245 * scale);

         for (DeathMarkerStore.Marker marker : markers) {
            matrices.pushPose();

            try {
               matrices.translate(marker.x() - camera.position().x, marker.y() - camera.position().y, marker.z() - camera.position().z);
               matrices.mulPose(camera.rotation());
               matrices.scale(factor, factor, factor);
               drawTexture(
                  matrices,
                  -32.0F,
                  -32.0F,
                  64.0F,
                  64.0F,
                  style == DeathMarkerRenderer.Style.XingYe ? XINGYE : CIRCLE
               );
               if (arrow) {
                  drawTexture(
                     matrices,
                     -5.0F,
                     -5.0F,
                     64.0F,
                     64.0F,
                     ARROW
                  );
               }
            } finally {
               matrices.popPose();
            }
         }
      }
   }

   private static void drawTexture(PoseStack matrices, float x, float y, float width, float height, Identifier texture) {
      Matrix4f matrix = matrices.last().pose();
      BufferBuilder buffer = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      buffer.addVertex(matrix, x, y + height, 0.0F).setUv(0.0F, 0.0F).setColor(-1);
      buffer.addVertex(matrix, x + width, y + height, 0.0F).setUv(1.0F, 0.0F).setColor(-1);
      buffer.addVertex(matrix, x + width, y, 0.0F).setUv(1.0F, 1.0F).setColor(-1);
      buffer.addVertex(matrix, x, y, 0.0F).setUv(0.0F, 1.0F).setColor(-1);
      WorldDrawing.drawTexture(buffer.buildOrThrow(), texture, false);
   }

   public enum Style {
      Circle,
      XingYe;
   }
}
