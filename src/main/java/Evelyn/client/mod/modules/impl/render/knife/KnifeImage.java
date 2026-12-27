package Evelyn.client.mod.modules.impl.render.knife;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;

final class KnifeImage {
   final int width;
   final int height;
   final int[] pixels;

   KnifeImage(int x, int imageHeight, int[] array) {
      this.width = x;
      this.height = imageHeight;
      this.pixels = array;
   }

   static KnifeImage read(byte[] array, int maxSize) throws IOException {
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

      while (Math.max(knifeImage.width, knifeImage.height) > maxSize && knifeImage.width % 2 == 0 && knifeImage.height % 2 == 0) {
         knifeImage = knifeImage.half();
      }

      return knifeImage;
   }

   static KnifeImage plain(int color) {
      return new KnifeImage(1, 1, new int[]{color});
   }

   KnifeImage half() {
      int halfWidth = Math.max(1, this.width / 2);
      int halfHeight = Math.max(1, this.height / 2);
      int width2 = this.width > 1 ? 1 : 0;
      int height2 = this.height > 1 ? this.width : 0;
      int[] array = new int[halfWidth * halfHeight];

      for (int index2 = 0; index2 < halfHeight; index2++) {
         for (int index = 0; index < halfWidth; index++) {
            int sourceIndex = index2 * 2 * this.width + index * 2;
            int pixels2 = this.pixels[sourceIndex];
            int pixels3 = this.pixels[sourceIndex + width2];
            int pixels4 = this.pixels[sourceIndex + height2];
            int pixels5 = this.pixels[sourceIndex + height2 + width2];
            int redBlueSum = (pixels2 & 16711935) + (pixels3 & 16711935) + (pixels4 & 16711935) + (pixels5 & 16711935) + 131074;
            int greenAlphaSum = (pixels2 >>> 8 & 16711935) + (pixels3 >>> 8 & 16711935) + (pixels4 >>> 8 & 16711935) + (pixels5 >>> 8 & 16711935) + 131074;
            array[index2 * halfWidth + index] = redBlueSum >>> 2 & 16711935 | (greenAlphaSum >>> 2 & 16711935) << 8;
         }
      }

      return new KnifeImage(halfWidth, halfHeight, array);
   }

   KnifeImage resized(int newWidth, int newHeight) {
      int[] array = new int[newWidth * newHeight];

      for (int index = 0; index < newHeight; index++) {
         for (int index2 = 0; index2 < newWidth; index2++) {
            array[index * newWidth + index2] = this.pixels[index * this.height / newHeight * this.width + index2 * this.width / newWidth];
         }
      }

      return new KnifeImage(newWidth, newHeight, array);
   }

   static KnifeImage shine(KnifeImage knifeImage2, KnifeImage knifeImage) {
      int[] array = new int[knifeImage2.pixels.length];

      for (int index = 0; index < array.length; index++) {
         int mraPixel = knifeImage.pixels[index];
         int basePixel = knifeImage2.pixels[index];
         float mraRed = (mraPixel & 0xFF) / 255.0F;
         float inverseGreen = 1.0F - (mraPixel >>> 8 & 0xFF) / 255.0F;
         float mraBlue = (mraPixel >>> 16 & 0xFF) / 255.0F;
         int rgbResult = 0;

         for (byte index2 = 0; index2 < 24; index2 += 8) {
            float channelFactor = Math.min(1.0F, 0.2F + 1.5F * (basePixel >>> index2 & 0xFF) / 255.0F);
            rgbResult |= byteOf(1.0F + (channelFactor - 1.0F) * mraRed) << index2;
         }

         array[index] = byteOf(mraBlue * inverseGreen * (0.25F + 0.75F * mraRed)) << 24 | rgbResult;
      }

      return new KnifeImage(knifeImage2.width, knifeImage2.height, array);
   }

   void finish(KnifeImage knifeImage, boolean applyShading, boolean useOwnAlpha, boolean useMraAlpha, float alphaCutoff, boolean cutout) {
      for (int index = 0; index < this.pixels.length; index++) {
         int pixels2 = this.pixels[index];
         int outputAlpha = useMraAlpha ? knifeImage.pixels[index] >>> 24 : (useOwnAlpha ? pixels2 >>> 24 : 255);
         if (cutout) {
            outputAlpha = outputAlpha >= alphaCutoff * 255.0F ? 255 : 0;
         }

         if (applyShading && knifeImage != null) {
            float shadeFactor = 0.45F + 0.55F * (knifeImage.pixels[index] >>> 16 & 0xFF) / 255.0F;
            pixels2 = byteOf((pixels2 & 0xFF) / 255.0F * shadeFactor)
               | byteOf((pixels2 >>> 8 & 0xFF) / 255.0F * shadeFactor) << 8
               | byteOf((pixels2 >>> 16 & 0xFF) / 255.0F * shadeFactor) << 16;
         }

         this.pixels[index] = outputAlpha << 24 | pixels2 & 16777215;
      }
   }

   private static int byteOf(float normalized) {
      return normalized <= 0.0F ? 0 : (normalized >= 1.0F ? 255 : (int)(normalized * 255.0F + 0.5F));
   }

   NativeImage[] levels() {
      int levelCount = 1;

      while (levelCount < 6 && Math.min(this.width, this.height) >> levelCount >= 8) {
         levelCount++;
      }

      NativeImage[] array = new NativeImage[levelCount];
      KnifeImage knifeImage = this;

      for (int index = 0; index < levelCount; index++) {
         array[index] = new NativeImage(knifeImage.width, knifeImage.height, false);
         int y = 0;
         int pixelIndex = 0;

         while (y < knifeImage.height) {
            for (int index2 = 0; index2 < knifeImage.width; index2++) {
               array[index].setPixelABGR(index2, y, knifeImage.pixels[pixelIndex++]);
            }

            y++;
         }

         knifeImage = index + 1 < levelCount ? knifeImage.half() : knifeImage;
      }

      return array;
   }
}
