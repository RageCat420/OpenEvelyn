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

   private static NativeImage shrink(ByteBuffer byteBuffer, int var1, int var2) {
      double var3 = Math.min(1.0, 1280.0 / Math.max(var1, var2));
      int var5 = Math.max(1, (int)Math.round(var1 * var3));
      int var6 = Math.max(1, (int)Math.round(var2 * var3));
      NativeImage nativeImage = new NativeImage(var5, var6, false);

      for (int index4 = 0; index4 < var6; index4++) {
         int var9 = (int)((long)index4 * var2 / var6);
         int var10 = Math.max(var9 + 1, (int)((long)(index4 + 1) * var2 / var6));

         for (int index2 = 0; index2 < var5; index2++) {
            int var12 = (int)((long)index2 * var1 / var5);
            int var13 = Math.max(var12 + 1, (int)((long)(index2 + 1) * var1 / var5));
            int var14 = 0;
            int var15 = 0;
            int var16 = 0;
            int var17 = 0;

            for (int index3 = var9; index3 < var10; index3++) {
               for (int index = var12; index < var13; index++) {
                  int var20 = (index3 * var1 + index) * 4;
                  int var21 = byteBuffer.get(var20 + 3) & 255;
                  var14 += (byteBuffer.get(var20) & 255) * var21;
                  var15 += (byteBuffer.get(var20 + 1) & 255) * var21;
                  var16 += (byteBuffer.get(var20 + 2) & 255) * var21;
                  var17 += var21;
               }
            }

            int var22 = (var10 - var9) * (var13 - var12);
            nativeImage.setPixelABGR(index2, index4, var17 == 0 ? 0 : var17 / var22 << 24 | var16 / var17 << 16 | var15 / var17 << 8 | var14 / var17);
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
