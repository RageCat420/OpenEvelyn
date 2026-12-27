package Evelyn.asm.mixins;

import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.BlockActivateEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.BlockStateBase;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockStateBase.class)
public abstract class MixinBlockState {
   @Inject(method = "useWithoutItem", at = @At("HEAD"))
   private void flower$blockActivated(Level level, Player player, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> info) {
      BlockState state = (BlockState)(Object)this;
      if (FlowerClient.MODULE == null && FlowerClient.PLAYER != null && level.isClientSide()
         && player == Minecraft.getInstance().player && state.is(Blocks.ENDER_CHEST)) {
         FlowerClient.PLAYER.expectEnderChest();
      }
      FlowerClient.EVENT_BUS.post(BlockActivateEvent.get(state));
   }
}
