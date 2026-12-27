package Evelyn.asm.mixins;

import Evelyn.client.mod.modules.impl.render.Xray;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.client.renderer.block.FluidRenderer.Output;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FluidRenderer.class)
public abstract class MixinFluidRenderer {
   @Inject(method = "tesselate", at = @At("HEAD"), cancellable = true)
   private void flower$filterFluids(BlockAndTintGetter level, BlockPos pos, Output output, BlockState state, FluidState fluid, CallbackInfo info) {
      if (Xray.shouldBlock(fluid.createLegacyBlock())) {
         info.cancel();
      }
   }
}
