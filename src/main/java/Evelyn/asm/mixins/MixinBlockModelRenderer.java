package Evelyn.asm.mixins;

import Evelyn.client.mod.modules.impl.render.Xray;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelBlockRenderer.class)
public abstract class MixinBlockModelRenderer {
   @Inject(method = "tesselateBlock", at = @At("HEAD"), cancellable = true)
   private void flower$filterBlocks(
      BlockQuadOutput output,
      float x,
      float y,
      float z,
      BlockAndTintGetter level,
      BlockPos pos,
      BlockState state,
      BlockStateModel model,
      long seed,
      CallbackInfo info
   ) {
      if (Xray.shouldBlock(state)) {
         info.cancel();
      }
   }

   @ModifyReturnValue(method = "shouldRenderFace", at = @At("RETURN"))
   private boolean flower$exposeOre(boolean original, BlockAndTintGetter level, BlockState state, Direction side, BlockPos neighbor) {
      Xray xray = Xray.INSTANCE;
      return xray != null && xray.isOn() ? xray.modifyDrawSide(state, level, neighbor.relative(side.getOpposite()), side, original) : original;
   }
}
