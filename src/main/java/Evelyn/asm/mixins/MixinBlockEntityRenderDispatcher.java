package Evelyn.asm.mixins;

import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.RenderBlockEntityEvent;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockEntityRenderDispatcher.class)
public abstract class MixinBlockEntityRenderDispatcher {
   @Inject(method = "tryExtractRenderState", at = @At("HEAD"), cancellable = true)
   private void filterBlockEntity(BlockEntity entity, float partialTick, CrumblingOverlay breaking, CallbackInfoReturnable<BlockEntityRenderState> cir) {
      if (FlowerClient.EVENT_BUS.post(RenderBlockEntityEvent.get(entity)).isCancelled()) {
         cir.setReturnValue(null);
      }
   }
}
