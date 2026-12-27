package Evelyn.asm.mixins.spearfix;

import Evelyn.api.interfaces.SpearStabPacketMarker;
import Evelyn.client.mod.spearfix.SpearFix;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult.Type;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public class SpearAttackInputMixin {
   @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
   private void spearfix$onDoAttack(CallbackInfoReturnable<Boolean> cir) {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = mc.player;
      if (player != null && mc.screen == null) {
         if (mc.getConnection() != null) {
            ItemStack mainHand = player.getMainHandItem();
            if (SpearFix.isRemappedSpear(mainHand)) {
               if (!player.isUsingItem()) {
                  if (mc.hitResult == null || mc.hitResult.getType() == Type.MISS) {
                     ServerboundPlayerActionPacket packet = new ServerboundPlayerActionPacket(Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN);
                     ((SpearStabPacketMarker)packet).spearfix$markAsStab();
                     mc.getConnection().send(packet);
                     cir.setReturnValue(false);
                  }
               }
            }
         }
      }
   }
}
