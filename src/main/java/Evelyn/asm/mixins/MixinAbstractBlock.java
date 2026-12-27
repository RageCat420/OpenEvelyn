package Evelyn.asm.mixins;

import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.AmbientOcclusionEvent;
import Evelyn.client.mod.modules.impl.player.SpeedMine;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.class)
public abstract class MixinAbstractBlock {
   @Inject(method = "getShadeBrightness", at = @At("HEAD"), cancellable = true)
   private void onGetAmbientOcclusionLightLevel(BlockState state, BlockGetter world, BlockPos pos, CallbackInfoReturnable<Float> info) {
      AmbientOcclusionEvent event = FlowerClient.EVENT_BUS.post(AmbientOcclusionEvent.get());
      if (event.lightLevel != -1.0F) {
         info.setReturnValue(event.lightLevel);
      }
   }

   @Inject(method = "getCollisionShape", at = @At("HEAD"), cancellable = true)
   private void onComputeNextCollisionBox(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context, CallbackInfoReturnable<VoxelShape> cir) {
      SpeedMine instance = SpeedMine.INSTANCE;
      if (instance != null && instance.isOn()) {
         BlockPos miningPos = SpeedMine.getBreakPos();
         if (pos.equals(miningPos) && instance.noCollide.getValue() && SpeedMine.progress >= 1.0) {
            cir.setReturnValue(Shapes.empty());
         }
      }
   }
}
