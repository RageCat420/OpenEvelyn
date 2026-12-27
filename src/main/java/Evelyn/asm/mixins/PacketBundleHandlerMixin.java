package Evelyn.asm.mixins;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(targets = "net.minecraft.network.protocol.BundlerInfo$1$1", remap = false)
public class PacketBundleHandlerMixin {
   @ModifyConstant(method = "addPacket", constant = @Constant(intValue = 4096))
   private int bypassBundleLimit(int originalLimit) {
      return Integer.MAX_VALUE;
   }
}
