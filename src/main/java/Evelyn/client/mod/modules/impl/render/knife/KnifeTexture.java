package Evelyn.client.mod.modules.impl.render.knife;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.TextureFormat;
import net.minecraft.client.renderer.texture.AbstractTexture;

final class KnifeTexture extends AbstractTexture {
   KnifeTexture(String text, NativeImage[] array) {
      GpuDevice gpuDevice = RenderSystem.getDevice();
      int width = array[0].getWidth();
      int height = array[0].getHeight();
      this.texture = gpuDevice.createTexture(text, 5, TextureFormat.RGBA8, width, height, 1, array.length);
      this.textureView = gpuDevice.createTextureView(this.texture);
      this.sampler = RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR, true);
      CommandEncoder commandEncoder = gpuDevice.createCommandEncoder();

      for (int index = 0; index < array.length; index++) {
         commandEncoder.writeToTexture(this.texture, array[index], index, 0, 0, 0, array[index].getWidth(), array[index].getHeight(), 0, 0);
      }
   }
}
