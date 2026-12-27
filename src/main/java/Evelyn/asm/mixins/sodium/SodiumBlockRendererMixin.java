package Evelyn.asm.mixins.sodium;

import Evelyn.client.mod.modules.impl.render.Xray;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(value = BlockRenderer.class, remap = false)
public abstract class SodiumBlockRendererMixin {
   @Inject(method = "renderModel", at = @At("HEAD"), cancellable = true)
   private void flower$filterBlocks(BlockStateModel model, BlockState state, BlockPos pos, BlockPos origin, CallbackInfo info) {
      if (Xray.shouldBlock(state)) {
         info.cancel();
      }
   }
}
