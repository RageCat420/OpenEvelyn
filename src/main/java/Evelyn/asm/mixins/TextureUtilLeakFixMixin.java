package Evelyn.asm.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.TextureUtil;
import java.nio.ByteBuffer;
import java.nio.channels.Channel;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.lwjgl.system.MemoryUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Environment(EnvType.CLIENT)
@Mixin(TextureUtil.class)
public class TextureUtilLeakFixMixin {
   @WrapOperation(
      method = "readResource",
      at = {
            @At(value = "INVOKE", target = "Ljava/nio/channels/FileChannel;read(Ljava/nio/ByteBuffer;)I"),
            @At(value = "INVOKE", target = "Ljava/nio/channels/ReadableByteChannel;read(Ljava/nio/ByteBuffer;)I")
      }
   )
   private static int memoryLeakFix$readResourceWithoutLeak(@Coerce Channel channel, ByteBuffer byteBuf, Operation<Integer> original) {
      try {
         return (Integer)original.call(new Object[]{channel, byteBuf});
      } catch (Exception e) {
         MemoryUtil.memFree(byteBuf);
         throw e;
      }
   }
}
