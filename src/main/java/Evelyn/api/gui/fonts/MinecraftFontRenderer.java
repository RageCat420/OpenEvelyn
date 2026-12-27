package Evelyn.api.gui.fonts;

import Evelyn.client.mod.modules.impl.client.Fonts;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;

public final class MinecraftFontRenderer extends FontRenderer {
   private final float scale;
   private final boolean offset;

   public MinecraftFontRenderer(float size, boolean offset) {
      super(size);
      this.scale = Math.max(0.01F, size / 8.0F);
      this.offset = offset;
   }

   @Override
   public void drawString(PoseStack stack, String text, float x, float y, float r, float g, float b, float a, boolean shadow) {
      Minecraft mc = Minecraft.getInstance();
      if (text != null && !text.isEmpty() && mc.font != null && !(a <= 0.0F)) {
         int color = channel(a) << 24 | channel(r) << 16 | channel(g) << 8 | channel(b);
         if (this.offset && Fonts.INSTANCE != null) {
            x += Fonts.INSTANCE.translate.getValueFloat();
            y += Fonts.INSTANCE.shift.getValueFloat();
         }

         stack.pushPose();

         try {
            stack.translate(x, y, 0.0F);
            stack.scale(this.scale, this.scale, 1.0F);
            float lineY = 0.0F;

            for (String line : text.split("\n", -1)) {
               mc.font
                  .drawInBatch(
                     line,
                     0.0F,
                     lineY,
                     color,
                     shadow,
                     stack.last().pose(),
                     MinecraftFontRenderer.Buffers.TEXT,
                     DisplayMode.NORMAL,
                     0,
                     15728880
                  );
               lineY += 9.0F;
            }

            MinecraftFontRenderer.Buffers.TEXT.endBatch();
         } finally {
            stack.popPose();
         }
      }
   }

   private static int channel(float normalized) {
      return Math.min(255, Math.max(0, Math.round(normalized * 255.0F)));
   }

   @Override
   protected boolean useGuiOffsets() {
      return this.offset;
   }

   @Override
   public void drawString(PoseStack stack, String text, double x, double y, Color color) {
      this.drawString(stack, text, x, y, color.getRGB(), false);
   }

   @Override
   public void drawString(PoseStack stack, String text, double x, double y, Color color, boolean shadow) {
      this.drawString(stack, text, x, y, color.getRGB(), shadow);
   }

   @Override
   public void drawStringWithShadow(PoseStack stack, String text, double x, double y, Color color) {
      this.drawString(stack, text, x, y, color.getRGB(), true);
   }

   @Override
   public float getWidth(String text) {
      if (text != null && !text.isEmpty()) {
         Minecraft mc = Minecraft.getInstance();
         float width = 0.0F;

         for (String line : text.split("\n", -1)) {
            String plain = stripControlCodes(line);
            width = Math.max(width, mc.font == null ? plain.codePointCount(0, plain.length()) * 6.0F : mc.font.width(line));
         }

         return width * this.scale;
      } else {
         return 0.0F;
      }
   }

   @Override
   public float getStringHeight(String text) {
      int lines = text == null ? 1 : text.split("\n", -1).length;
      return this.getFontHeight() * lines;
   }

   @Override
   public float getFontHeight() {
      Minecraft mc = Minecraft.getInstance();
      return (mc.font == null ? 9 : 9) * this.scale;
   }

   @Override
   public void close() {
   }

   private static final class Buffers {
      private static final BufferSource TEXT = MultiBufferSource.immediate(new ByteBufferBuilder(4096));
   }
}
