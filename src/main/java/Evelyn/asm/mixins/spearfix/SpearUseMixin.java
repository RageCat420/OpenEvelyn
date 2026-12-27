package Evelyn.asm.mixins.spearfix;

import Evelyn.client.mod.spearfix.SpearFix;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public class SpearUseMixin {
   @Inject(method = "getUseDuration", at = @At("HEAD"), cancellable = true)
   private void spearfix$getMaxUseTime(LivingEntity user, CallbackInfoReturnable<Integer> cir) {
      ItemStack self = (ItemStack)(Object)this;
      if (SpearFix.isRemappedSpear(self)) {
         cir.setReturnValue(72000);
      }
   }
}
