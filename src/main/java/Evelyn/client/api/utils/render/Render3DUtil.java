package Evelyn.client.api.utils.render;

import Evelyn.client.FlowerClient;
import Evelyn.client.api.utils.Wrapper;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.mojang.math.Axis;
import java.awt.Color;
import java.util.ArrayList;
import net.minecraft.client.Camera;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class Render3DUtil implements Wrapper {
   private static Render3DUtil.BoxBatch activeBoxBatch;

   public static void endBuilding(BufferBuilder bb) {
      MeshData builtBuffer = bb.build();
      if (builtBuffer != null) {
         WorldDrawing.draw(builtBuffer, false);
      }
   }

   public static PoseStack matrixFrom(double x, double y, double z) {
      PoseStack matrices = new PoseStack();
      Camera camera = mc.gameRenderer.getMainCamera();
      matrices.mulPose(Axis.XP.rotationDegrees(camera.xRot()));
      matrices.mulPose(Axis.YP.rotationDegrees(camera.yRot() + 180.0F));
      matrices.translate(x - camera.position().x, y - camera.position().y, z - camera.position().z);
      return matrices;
   }

   public static void drawText3D(String text, Vec3 vec3d, Color color) {
      drawText3D(
         Component.nullToEmpty(text),
         vec3d.x,
         vec3d.y,
         vec3d.z,
         0.0,
         0.0,
         1.0,
         color.getRGB()
      );
   }

   public static void drawText3D(String text, Vec3 vec3d, int color) {
      drawText3D(
         Component.nullToEmpty(text),
         vec3d.x,
         vec3d.y,
         vec3d.z,
         0.0,
         0.0,
         1.0,
         color
      );
   }

   public static void drawText3D(Component text, Vec3 vec3d, double offX, double offY, double scale, Color color) {
      drawText3D(text, vec3d.x, vec3d.y, vec3d.z, offX, offY, scale, color.getRGB());
   }

   public static void drawText3D(Component text, double x, double y, double z, double offX, double offY, double scale, int color) {
      PoseStack matrices = matrixFrom(x, y, z);
      Camera camera = mc.gameRenderer.getMainCamera();
      matrices.mulPose(Axis.YP.rotationDegrees(-camera.yRot()));
      matrices.mulPose(Axis.XP.rotationDegrees(camera.xRot()));
      matrices.translate(offX, offY, 0.0);
      matrices.scale(-0.025F * (float)scale, -0.025F * (float)scale, 1.0F);
      int halfWidth = mc.font.width(text) / 2;
      WorldTextRenderer.draw(matrices, text, -halfWidth, 0.0F, color);
   }

   public static void drawFill(PoseStack matrixStack, AABB bb, Color fillColor) {
      draw3DBox(matrixStack, bb, fillColor, new Color(0, 0, 0, 0), false, true);
   }

   public static void drawBox(PoseStack matrixStack, AABB bb, Color outlineColor) {
      draw3DBox(matrixStack, bb, new Color(0, 0, 0, 0), outlineColor, true, false);
   }

   public static void drawBox(PoseStack matrixStack, AABB bb, Color outlineColor, float lineWidth) {
      draw3DBox(matrixStack, bb, new Color(0, 0, 0, 0), outlineColor, true, false, lineWidth);
   }

   public static void draw3DBox(PoseStack matrixStack, AABB box, Color fillColor, Color outlineColor) {
      draw3DBox(matrixStack, box, fillColor, outlineColor, true, true);
   }

   public static void draw3DBox(PoseStack matrixStack, AABB box, Color fillColor, Color outlineColor, boolean outline, boolean fill) {
      draw3DBox(matrixStack, box, fillColor, outlineColor, outline, fill, 1.5F);
   }

   public static Render3DUtil.BoxBatch boxBatch() {
      return new Render3DUtil.BoxBatch();
   }

   public static void draw3DBox(PoseStack matrixStack, AABB box, Color fillColor, Color outlineColor, boolean outline, boolean fill, float lineWidth) {
      box = box.move(mc.gameRenderer.getMainCamera().position().reverse());
      if (activeBoxBatch != null) {
         activeBoxBatch.add(matrixStack, box, fillColor, outlineColor, outline, fill, lineWidth);
      } else {
         if (outline && outlineColor.getAlpha() > 0 && lineWidth > 0.0F) {
            BufferBuilder buffer = Tesselator.getInstance().begin(Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH);
            WorldGeometry.outline(matrixStack, buffer, box, outlineColor.getRGB(), lineWidth);
            WorldDrawing.draw(buffer.build(), false);
         }

         if (fill && fillColor.getAlpha() > 0) {
            BufferBuilder buffer = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            WorldGeometry.box(matrixStack, buffer, box, fillColor.getRGB());
            WorldDrawing.draw(buffer.buildOrThrow(), false);
         }
      }
   }

   public static void drawFadeFill(PoseStack stack, AABB box, Color c, Color c1) {
      BufferBuilder buffer = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
      Matrix4f posMatrix = stack.last().pose();
      float minX = (float)(box.minX - mc.getEntityRenderDispatcher().camera.position().x());
      float minY = (float)(box.minY - mc.getEntityRenderDispatcher().camera.position().y());
      float minZ = (float)(box.minZ - mc.getEntityRenderDispatcher().camera.position().z());
      float maxX = (float)(box.maxX - mc.getEntityRenderDispatcher().camera.position().x());
      float maxY = (float)(box.maxY - mc.getEntityRenderDispatcher().camera.position().y());
      float maxZ = (float)(box.maxZ - mc.getEntityRenderDispatcher().camera.position().z());
      buffer.addVertex(posMatrix, minX, minY, minZ).setColor(c.getRGB());
      buffer.addVertex(posMatrix, maxX, minY, minZ).setColor(c.getRGB());
      buffer.addVertex(posMatrix, maxX, minY, maxZ).setColor(c.getRGB());
      buffer.addVertex(posMatrix, minX, minY, maxZ).setColor(c.getRGB());
      buffer.addVertex(posMatrix, minX, minY, minZ).setColor(c.getRGB());
      buffer.addVertex(posMatrix, minX, maxY, minZ).setColor(c1.getRGB());
      buffer.addVertex(posMatrix, maxX, maxY, minZ).setColor(c1.getRGB());
      buffer.addVertex(posMatrix, maxX, minY, minZ).setColor(c.getRGB());
      buffer.addVertex(posMatrix, maxX, minY, minZ).setColor(c.getRGB());
      buffer.addVertex(posMatrix, maxX, maxY, minZ).setColor(c1.getRGB());
      buffer.addVertex(posMatrix, maxX, maxY, maxZ).setColor(c1.getRGB());
      buffer.addVertex(posMatrix, maxX, minY, maxZ).setColor(c.getRGB());
      buffer.addVertex(posMatrix, minX, minY, maxZ).setColor(c.getRGB());
      buffer.addVertex(posMatrix, maxX, minY, maxZ).setColor(c.getRGB());
      buffer.addVertex(posMatrix, maxX, maxY, maxZ).setColor(c1.getRGB());
      buffer.addVertex(posMatrix, minX, maxY, maxZ).setColor(c1.getRGB());
      buffer.addVertex(posMatrix, minX, minY, minZ).setColor(c.getRGB());
      buffer.addVertex(posMatrix, minX, minY, maxZ).setColor(c.getRGB());
      buffer.addVertex(posMatrix, minX, maxY, maxZ).setColor(c1.getRGB());
      buffer.addVertex(posMatrix, minX, maxY, minZ).setColor(c1.getRGB());
      buffer.addVertex(posMatrix, minX, maxY, minZ).setColor(c1.getRGB());
      buffer.addVertex(posMatrix, minX, maxY, maxZ).setColor(c1.getRGB());
      buffer.addVertex(posMatrix, maxX, maxY, maxZ).setColor(c1.getRGB());
      buffer.addVertex(posMatrix, maxX, maxY, minZ).setColor(c1.getRGB());
      WorldDrawing.draw(buffer.buildOrThrow(), false);
   }

   public static void drawLine(Vec3 start, Vec3 end, Color color) {
      drawLine(start.x, start.y(), start.z, end.x(), end.y(), end.z(), color, 1.0F);
   }

   public static void drawLine(double x1, double y1, double z1, double x2, double y2, double z2, Color color, float width) {
      if (!(width <= 0.0F) && color.getAlpha() != 0 && (x1 != x2 || y1 != y2 || z1 != z2)) {
         PoseStack matrices = matrixFrom(x1, y1, z1);
         BufferBuilder buffer = Tesselator.getInstance().begin(Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH);
         vertexLine(
            matrices, buffer, 0.0, 0.0, 0.0, x2 - x1, y2 - y1, z2 - z1, color, width
         );
         WorldDrawing.draw(buffer.buildOrThrow(), true);
      }
   }

   public static void vertexLine(PoseStack matrices, VertexConsumer buffer, double x1, double y1, double z1, double x2, double y2, double z2, Color lineColor) {
      vertexLine(matrices, buffer, x1, y1, z1, x2, y2, z2, lineColor, 1.0F);
   }

   public static Vector3f getNormal(float x1, float y1, float z1, float x2, float y2, float z2) {
      float xNormal = x2 - x1;
      float yNormal = y2 - y1;
      float zNormal = z2 - z1;
      float normalSqrt = Mth.sqrt(xNormal * xNormal + yNormal * yNormal + zNormal * zNormal);
      return new Vector3f(xNormal / normalSqrt, yNormal / normalSqrt, zNormal / normalSqrt);
   }

   public static void drawTargetEsp(PoseStack stack, @NotNull Entity target, Color color) {
      ArrayList<Vec3> vecs = new ArrayList<>();
      ArrayList<Vec3> vecs1 = new ArrayList<>();
      ArrayList<Vec3> vecs2 = new ArrayList<>();
      double x = target.xo + (target.getX() - target.xo) * getTickDelta() - mc.getEntityRenderDispatcher().camera.position().x();
      double y = target.yo + (target.getY() - target.yo) * getTickDelta() - mc.getEntityRenderDispatcher().camera.position().y();
      double z = target.zo + (target.getZ() - target.zo) * getTickDelta() - mc.getEntityRenderDispatcher().camera.position().z();
      double height = target.getBbHeight();

      for (int i = 0; i <= 361; i++) {
         double v = Math.sin(Math.toRadians(i));
         double u = Math.cos(Math.toRadians(i));
         Vec3 vec = new Vec3((float)(u * 0.5), height, (float)(v * 0.5));
         vecs.add(vec);
         double v1 = Math.sin(Math.toRadians((i + 120) % 360));
         double u1 = Math.cos(Math.toRadians(i + 120) % 360.0);
         Vec3 vec1 = new Vec3((float)(u1 * 0.5), height, (float)(v1 * 0.5));
         vecs1.add(vec1);
         double v2 = Math.sin(Math.toRadians((i + 240) % 360));
         double u2 = Math.cos(Math.toRadians((i + 240) % 360));
         Vec3 vec2 = new Vec3((float)(u2 * 0.5), height, (float)(v2 * 0.5));
         vecs2.add(vec2);
         height -= 0.004000000189989805;
      }

      stack.pushPose();
      stack.translate(x, y, z);
      BufferBuilder bufferBuilder = Tesselator.getInstance().begin(Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
      Matrix4f matrix = stack.last().pose();

      for (int j = 0; j < vecs.size() - 1; j++) {
         float alpha = 1.0F
            - (j + (float)(System.currentTimeMillis() - FlowerClient.initTime) / 5.0F)
               % 360.0F
               / 60.0F;
         bufferBuilder.addVertex(matrix, (float)vecs.get(j).x, (float)vecs.get(j).y, (float)vecs.get(j).z)
            .setColor(
               ColorUtil.injectAlpha(
                     ColorUtil.pulseColor(color, (int)(j / 20.0F), 10, 1.0),
                     (int)(alpha * 255.0F)
                  )
                  .getRGB()
            );
         bufferBuilder.addVertex(matrix, (float)vecs.get(j + 1).x, (float)vecs.get(j + 1).y + 0.1F, (float)vecs.get(j + 1).z)
            .setColor(
               ColorUtil.injectAlpha(
                     ColorUtil.pulseColor(color, (int)(j / 20.0F), 10, 1.0),
                     (int)(alpha * 255.0F)
                  )
                  .getRGB()
            );
      }

      endBuilding(bufferBuilder);
      bufferBuilder = Tesselator.getInstance().begin(Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);

      for (int j = 0; j < vecs1.size() - 1; j++) {
         float alpha = 1.0F
            - (j + (float)(System.currentTimeMillis() - FlowerClient.initTime) / 5.0F)
               % 360.0F
               / 60.0F;
         bufferBuilder.addVertex(matrix, (float)vecs1.get(j).x, (float)vecs1.get(j).y, (float)vecs1.get(j).z)
            .setColor(
               ColorUtil.injectAlpha(
                     ColorUtil.pulseColor(color, (int)(j / 20.0F), 10, 1.0),
                     (int)(alpha * 255.0F)
                  )
                  .getRGB()
            );
         bufferBuilder.addVertex(matrix, (float)vecs1.get(j + 1).x, (float)vecs1.get(j + 1).y + 0.1F, (float)vecs1.get(j + 1).z)
            .setColor(
               ColorUtil.injectAlpha(
                     ColorUtil.pulseColor(color, (int)(j / 20.0F), 10, 1.0),
                     (int)(alpha * 255.0F)
                  )
                  .getRGB()
            );
      }

      endBuilding(bufferBuilder);
      bufferBuilder = Tesselator.getInstance().begin(Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);

      for (int j = 0; j < vecs2.size() - 1; j++) {
         float alpha = 1.0F
            - (j + (float)(System.currentTimeMillis() - FlowerClient.initTime) / 5.0F)
               % 360.0F
               / 60.0F;
         bufferBuilder.addVertex(matrix, (float)vecs2.get(j).x, (float)vecs2.get(j).y, (float)vecs2.get(j).z)
            .setColor(
               ColorUtil.injectAlpha(
                     ColorUtil.pulseColor(color, (int)(j / 20.0F), 10, 1.0),
                     (int)(alpha * 255.0F)
                  )
                  .getRGB()
            );
         bufferBuilder.addVertex(matrix, (float)vecs2.get(j + 1).x, (float)vecs2.get(j + 1).y + 0.1F, (float)vecs2.get(j + 1).z)
            .setColor(
               ColorUtil.injectAlpha(
                     ColorUtil.pulseColor(color, (int)(j / 20.0F), 10, 1.0),
                     (int)(alpha * 255.0F)
                  )
                  .getRGB()
            );
      }

      endBuilding(bufferBuilder);
      stack.translate(-x, -y, -z);
      stack.popPose();
   }

   public static float getTickDelta() {
      return mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
   }

   public static void vertexLine(
      PoseStack matrices, VertexConsumer buffer, double x1, double y1, double z1, double x2, double y2, double z2, Color lineColor, float width
   ) {
      WorldGeometry.line(matrices, buffer, x1, y1, z1, x2, y2, z2, lineColor.getRGB(), width);
   }

   public static final class BoxBatch implements AutoCloseable {
      private final Render3DUtil.BoxBatch previous = Render3DUtil.activeBoxBatch;
      private final ByteBufferBuilder lineMemory = new ByteBufferBuilder(65536);
      private final ByteBufferBuilder fillMemory = new ByteBufferBuilder(65536);
      private BufferBuilder lines;
      private BufferBuilder fills;
      private boolean closed;

      private BoxBatch() {
         Render3DUtil.activeBoxBatch = this;
      }

      private void add(PoseStack pose, AABB box, Color fill, Color outline, boolean drawLine, boolean drawFill, float width) {
         if (drawLine && outline.getAlpha() > 0 && width > 0.0F) {
            if (this.lines == null) {
               this.lines = new BufferBuilder(this.lineMemory, Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH);
            }

            WorldGeometry.outline(pose, this.lines, box, outline.getRGB(), width);
         }

         if (drawFill && fill.getAlpha() > 0) {
            if (this.fills == null) {
               this.fills = new BufferBuilder(this.fillMemory, Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            }

            WorldGeometry.box(pose, this.fills, box, fill.getRGB());
         }
      }

      @Override
      public void close() {
         if (!this.closed) {
            this.closed = true;
            Render3DUtil.activeBoxBatch = this.previous;

            try {
               if (this.fills != null) {
                  WorldDrawing.draw(this.fills.build(), false);
               }

               if (this.lines != null) {
                  WorldDrawing.draw(this.lines.build(), false);
               }
            } finally {
               this.lineMemory.close();
               this.fillMemory.close();
            }
         }
      }
   }
}
