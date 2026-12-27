package Evelyn.asm.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import it.unimi.dsi.fastutil.longs.Long2FloatLinkedOpenHashMap;
import java.util.function.Supplier;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Biome.class)
public class BiomeTemperatureLeakFixMixin {
   private static ThreadLocal<Long2FloatLinkedOpenHashMap> memoryLeakFix$sharedTempCache;

   @WrapOperation(
      method = "<init>",
      at = @At(value = "INVOKE", target = "Ljava/lang/ThreadLocal;withInitial(Ljava/util/function/Supplier;)Ljava/lang/ThreadLocal;")
   )
   private ThreadLocal<Long2FloatLinkedOpenHashMap> memoryLeakFix$useStaticThreadLocal(
      Supplier<?> supplier, Operation<ThreadLocal<Long2FloatLinkedOpenHashMap>> original
   ) {
      if (memoryLeakFix$sharedTempCache == null) {
         memoryLeakFix$sharedTempCache = (ThreadLocal<Long2FloatLinkedOpenHashMap>)original.call(new Object[]{supplier});
      }

      return memoryLeakFix$sharedTempCache;
   }
}
