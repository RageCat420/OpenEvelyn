package Evelyn.client.api.utils.render;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.network.chat.Component;

public final class WorldTextRenderer {
   private static int batchDepth;

   private WorldTextRenderer() {
   }

   public static WorldTextRenderer.Batch batch() {
      batchDepth++;
      return new WorldTextRenderer.Batch();
   }

   public static void draw(PoseStack pose, String text, float x, float y, int color) {
      Minecraft.getInstance()
         .font
         .drawInBatch(text, x, y, color, true, pose.last().pose(), WorldTextRenderer.Buffers.TEXT, DisplayMode.SEE_THROUGH, 0, 15728880);
      if (batchDepth == 0) {
         WorldTextRenderer.Buffers.TEXT.endBatch();
      }
   }

   public static void draw(PoseStack pose, Component text, float x, float y, int color) {
      Minecraft.getInstance()
         .font
         .drawInBatch(text, x, y, color, true, pose.last().pose(), WorldTextRenderer.Buffers.TEXT, DisplayMode.SEE_THROUGH, 0, 15728880);
      if (batchDepth == 0) {
         WorldTextRenderer.Buffers.TEXT.endBatch();
      }
   }

   public static final class Batch implements AutoCloseable {
      private boolean closed;

      @Override
      public void close() {
         if (!this.closed) {
            this.closed = true;
            if (--WorldTextRenderer.batchDepth == 0) {
               WorldTextRenderer.Buffers.TEXT.endBatch();
            }
         }
      }
   }

   private static final class Buffers {
      private static final BufferSource TEXT = MultiBufferSource.immediate(new ByteBufferBuilder(4096));
   }
}
