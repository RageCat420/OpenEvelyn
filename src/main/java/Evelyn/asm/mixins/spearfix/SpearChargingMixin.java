package Evelyn.asm.mixins.spearfix;

import Evelyn.client.mod.spearfix.SpearFix;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class SpearChargingMixin {
   @Inject(method = "isUsingItem", at = @At("HEAD"), cancellable = true)
   private void spearfix$isUsingItem(CallbackInfoReturnable<Boolean> cir) {
      LivingEntity self = (LivingEntity)(Object)this;
      Minecraft mc = Minecraft.getInstance();
      if (self == mc.player) {
         ItemStack mainHand = self.getMainHandItem();
         if (SpearFix.isRemappedSpear(mainHand)) {
            if (mc.options.keyUse.isDown()) {
               cir.setReturnValue(true);
            }
         }
      }
   }
}
