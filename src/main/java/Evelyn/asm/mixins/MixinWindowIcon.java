package Evelyn.asm.mixins;

import com.mojang.blaze3d.platform.IconSet;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import java.io.InputStream;
import java.nio.ByteBuffer;
import net.minecraft.server.packs.PackResources;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWImage;
import org.lwjgl.glfw.GLFWImage.Buffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Window.class)
public abstract class MixinWindowIcon {
   @Shadow
   @Final
   private long handle;

   @Inject(method = "setIcon(Lnet/minecraft/server/packs/PackResources;Lcom/mojang/blaze3d/platform/IconSet;)V", at = @At("HEAD"), cancellable = true)
   private void flower$setCustomIcon(PackResources resourcePack, IconSet icons, CallbackInfo ci) {
      try {
         this.flower$setIconFromResource("/assets/minecraft/textures/icon.png");
         ci.cancel();
      } catch (Throwable throwable) {
         throwable.printStackTrace();
      }
   }

   @Unique
   private void flower$setIconFromResource(String path) throws Exception {
      InputStream inputStream = MixinWindowIcon.class.getResourceAsStream(path);
      if (inputStream == null) {
         throw new IllegalStateException("Window icon not found: " + path);
      }

      NativeImage nativeImage = NativeImage.read(inputStream);

      try {
         int width = nativeImage.getWidth();
         int height = nativeImage.getHeight();
         ByteBuffer byteBuffer = MemoryUtil.memAlloc(width * height * 4);

         try {
            byteBuffer.asIntBuffer().put(nativeImage.getPixelsABGR());
            MemoryStack memoryStack = MemoryStack.stackPush();

            try {
               Buffer iconBuffer = GLFWImage.malloc(1, memoryStack);
               iconBuffer.position(0);
               iconBuffer.width(width);
               iconBuffer.height(height);
               iconBuffer.pixels(byteBuffer);
               iconBuffer.position(0);
               GLFW.glfwSetWindowIcon(this.handle, iconBuffer);
            } catch (Throwable error) {
               if (memoryStack != null) {
                  try {
                     memoryStack.close();
                  } catch (Throwable error2) {
                     error.addSuppressed(error2);
                  }
               }

               throw error;
            }

            if (memoryStack != null) {
               memoryStack.close();
            }
         } finally {
            MemoryUtil.memFree(byteBuffer);
         }
      } finally {
         nativeImage.close();
         inputStream.close();
      }
   }
}
