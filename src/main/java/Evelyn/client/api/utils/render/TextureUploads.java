package Evelyn.client.api.utils.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

public final class TextureUploads {
   private TextureUploads() {
   }

   public static void registerLinear(Identifier id, NativeImage pixels, Runnable ready) {
      Runnable upload = () -> {
         DynamicTexture texture = null;

         try {
            texture = new TextureUploads.LinearTexture(id, pixels);
            Minecraft.getInstance().getTextureManager().register(id, texture);
            ready.run();
         } catch (Throwable failure) {
            if (texture != null) {
               texture.close();
            } else {
               pixels.close();
            }

            throw failure;
         }
      };
      if (RenderSystem.isOnRenderThread()) {
         upload.run();
      } else {
         Minecraft.getInstance().execute(upload);
      }
   }

   private static final class LinearTexture extends DynamicTexture {
      private LinearTexture(Identifier id, NativeImage pixels) {
         super(id::toString, pixels);
         this.sampler = RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR);
      }
   }
}
