package Evelyn.asm.mixins;

import Evelyn.client.mod.modules.impl.render.Xray;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.impl.client.indigo.renderer.render.AltModelBlockRendererImpl;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = AltModelBlockRendererImpl.class, remap = false)
public abstract class MixinAbstractBlockRenderContext {
   @Shadow
   private BlockAndTintGetter level;
   @Shadow
   private BlockPos pos;
   @Shadow
   private BlockState blockState;

   @Inject(method = "tesselateBlock", at = @At("HEAD"), cancellable = true)
   private void flower$filterBlocks(
      QuadEmitter output,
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

   @ModifyReturnValue(method = "shouldCullFace", at = @At("RETURN"))
   private boolean flower$exposeOre(boolean cull, Direction side) {
      Xray xray = Xray.INSTANCE;
      return xray != null && xray.isOn() ? !xray.modifyDrawSide(this.blockState, this.level, this.pos, side, !cull) : cull;
   }
}
