package Evelyn.client.mod.modules.impl.render.knife;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;

final class KnifeImage {
   final int width;
   final int height;
   final int[] pixels;

   KnifeImage(int var1, int var2, int[] array) {
      this.width = var1;
      this.height = var2;
      this.pixels = array;
   }

   static KnifeImage read(byte[] array, int var1) throws IOException {
      NativeImage nativeImage = NativeImage.read(array);

      KnifeImage knifeImage;
      try {
         knifeImage = new KnifeImage(nativeImage.getWidth(), nativeImage.getHeight(), nativeImage.getPixelsABGR());
      } catch (Throwable error) {
         if (nativeImage != null) {
            try {
               nativeImage.close();
            } catch (Throwable error2) {
               error.addSuppressed(error2);
            }
         }

         throw error;
      }

      if (nativeImage != null) {
         nativeImage.close();
      }

      while (Math.max(knifeImage.width, knifeImage.height) > var1 && knifeImage.width % 2 == 0 && knifeImage.height % 2 == 0) {
         knifeImage = knifeImage.half();
      }

      return knifeImage;
   }

   static KnifeImage plain(int var0) {
      return new KnifeImage(1, 1, new int[]{var0});
   }

   KnifeImage half() {
      int var1 = Math.max(1, this.width / 2);
      int var2 = Math.max(1, this.height / 2);
      int var3 = this.width > 1 ? 1 : 0;
      int var4 = this.height > 1 ? this.width : 0;
      int[] array = new int[var1 * var2];

      for (int index2 = 0; index2 < var2; index2++) {
         for (int index = 0; index < var1; index++) {
            int var8 = index2 * 2 * this.width + index * 2;
            int var9 = this.pixels[var8];
            int var10 = this.pixels[var8 + var3];
            int var11 = this.pixels[var8 + var4];
            int var12 = this.pixels[var8 + var4 + var3];
            int var13 = (var9 & 16711935) + (var10 & 16711935) + (var11 & 16711935) + (var12 & 16711935) + 131074;
            int var14 = (var9 >>> 8 & 16711935) + (var10 >>> 8 & 16711935) + (var11 >>> 8 & 16711935) + (var12 >>> 8 & 16711935) + 131074;
            array[index2 * var1 + index] = var13 >>> 2 & 16711935 | (var14 >>> 2 & 16711935) << 8;
         }
      }

      return new KnifeImage(var1, var2, array);
   }

   KnifeImage resized(int var1, int var2) {
      int[] array = new int[var1 * var2];

      for (int index = 0; index < var2; index++) {
         for (int index2 = 0; index2 < var1; index2++) {
            array[index * var1 + index2] = this.pixels[index * this.height / var2 * this.width + index2 * this.width / var1];
         }
      }

      return new KnifeImage(var1, var2, array);
   }

   static KnifeImage shine(KnifeImage knifeImage2, KnifeImage knifeImage) {
      int[] array = new int[knifeImage2.pixels.length];

      for (int index = 0; index < array.length; index++) {
         int var4 = knifeImage.pixels[index];
         int var5 = knifeImage2.pixels[index];
         float var6 = (var4 & 0xFF) / 255.0F;
         float var7 = 1.0F - (var4 >>> 8 & 0xFF) / 255.0F;
         float var8 = (var4 >>> 16 & 0xFF) / 255.0F;
         int var9 = 0;

         for (byte var10 = 0; var10 < 24; var10 += 8) {
            float var11 = Math.min(1.0F, 0.2F + 1.5F * (var5 >>> var10 & 0xFF) / 255.0F);
            var9 |= byteOf(1.0F + (var11 - 1.0F) * var6) << var10;
         }

         array[index] = byteOf(var8 * var7 * (0.25F + 0.75F * var6)) << 24 | var9;
      }

      return new KnifeImage(knifeImage2.width, knifeImage2.height, array);
   }

   void finish(KnifeImage knifeImage, boolean var2, boolean var3, boolean var4, float var5, boolean var6) {
      for (int index = 0; index < this.pixels.length; index++) {
         int var8 = this.pixels[index];
         int var9 = var4 ? knifeImage.pixels[index] >>> 24 : (var3 ? var8 >>> 24 : 255);
         if (var6) {
            var9 = var9 >= var5 * 255.0F ? 255 : 0;
         }

         if (var2 && knifeImage != null) {
            float var10 = 0.45F + 0.55F * (knifeImage.pixels[index] >>> 16 & 0xFF) / 255.0F;
            var8 = byteOf((var8 & 0xFF) / 255.0F * var10)
               | byteOf((var8 >>> 8 & 0xFF) / 255.0F * var10) << 8
               | byteOf((var8 >>> 16 & 0xFF) / 255.0F * var10) << 16;
         }

         this.pixels[index] = var9 << 24 | var8 & 16777215;
      }
   }

   private static int byteOf(float var0) {
      return var0 <= 0.0F ? 0 : (var0 >= 1.0F ? 255 : (int)(var0 * 255.0F + 0.5F));
   }

   NativeImage[] levels() {
      int var1 = 1;

      while (var1 < 6 && Math.min(this.width, this.height) >> var1 >= 8) {
         var1++;
      }

      NativeImage[] array = new NativeImage[var1];
      KnifeImage knifeImage = this;

      for (int index = 0; index < var1; index++) {
         array[index] = new NativeImage(knifeImage.width, knifeImage.height, false);
         int var5 = 0;
         int var6 = 0;

         while (var5 < knifeImage.height) {
            for (int index2 = 0; index2 < knifeImage.width; index2++) {
               array[index].setPixelABGR(index2, var5, knifeImage.pixels[var6++]);
            }

            var5++;
         }

         knifeImage = index + 1 < var1 ? knifeImage.half() : knifeImage;
      }

      return array;
   }
}
