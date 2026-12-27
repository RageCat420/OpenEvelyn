package Evelyn.client.mod.modules.impl.misc.laugh;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryUtil;

final class LaughPicture {
   static final int LARGEST = 1280;
   private static final int LIMIT = 8192;

   private LaughPicture() {
   }

   static NativeImage read(Path path) throws IOException {
      if (Files.size(path) > 40000000L) {
         throw new IOException("文件超过 40 MB");
      }

      byte[] array2 = Files.readAllBytes(path);
      ByteBuffer byteBuffer = MemoryUtil.memAlloc(array2.length);
      ByteBuffer byteBuffer2 = null;

      try {
         byteBuffer.put(array2).flip();
         int[] array = new int[1];
         int[] array3 = new int[1];
         int[] array4 = new int[1];
         if (!STBImage.stbi_info_from_memory(byteBuffer, array, array3, array4)) {
            throw new IOException("不是能识别的图片");
         }

         if (array[0] <= 8192 && array3[0] <= 8192) {
            byteBuffer2 = STBImage.stbi_load_from_memory(byteBuffer, array, array3, array4, 4);
            if (byteBuffer2 == null) {
               throw new IOException("图片已损坏");
            } else {
               return shrink(byteBuffer2, array[0], array3[0]);
            }
         } else {
            throw new IOException("图片超过 8192 像素");
         }
      } finally {
         if (byteBuffer2 != null) {
            STBImage.stbi_image_free(byteBuffer2);
         }

         MemoryUtil.memFree(byteBuffer);
      }
   }

   private static NativeImage shrink(ByteBuffer byteBuffer, int srcWidth, int srcHeight) {
      double scale = Math.min(1.0, 1280.0 / Math.max(srcWidth, srcHeight));
      int dstWidth = Math.max(1, (int)Math.round(srcWidth * scale));
      int dstHeight = Math.max(1, (int)Math.round(srcHeight * scale));
      NativeImage nativeImage = new NativeImage(dstWidth, dstHeight, false);

      for (int index4 = 0; index4 < dstHeight; index4++) {
         int srcY0 = (int)((long)index4 * srcHeight / dstHeight);
         int srcY1 = Math.max(srcY0 + 1, (int)((long)(index4 + 1) * srcHeight / dstHeight));

         for (int index2 = 0; index2 < dstWidth; index2++) {
            int srcX0 = (int)((long)index2 * srcWidth / dstWidth);
            int srcX1 = Math.max(srcX0 + 1, (int)((long)(index2 + 1) * srcWidth / dstWidth));
            int redSum = 0;
            int greenSum = 0;
            int blueSum = 0;
            int alphaSum = 0;

            for (int index3 = srcY0; index3 < srcY1; index3++) {
               for (int index = srcX0; index < srcX1; index++) {
                  int pixelOffset = (index3 * srcWidth + index) * 4;
                  int alpha = byteBuffer.get(pixelOffset + 3) & 255;
                  redSum += (byteBuffer.get(pixelOffset) & 255) * alpha;
                  greenSum += (byteBuffer.get(pixelOffset + 1) & 255) * alpha;
                  blueSum += (byteBuffer.get(pixelOffset + 2) & 255) * alpha;
                  alphaSum += alpha;
               }
            }

            int sampleCount = (srcY1 - srcY0) * (srcX1 - srcX0);
            nativeImage.setPixelABGR(index2, index4, alphaSum == 0 ? 0 : alphaSum / sampleCount << 24 | blueSum / alphaSum << 16 | greenSum / alphaSum << 8 | redSum / alphaSum);
         }
      }

      return nativeImage;
   }

   static final class Smooth extends DynamicTexture {
      Smooth(Identifier id, NativeImage nativeImage) {
         super(id::toString, nativeImage);
         this.sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
      }
   }
}
