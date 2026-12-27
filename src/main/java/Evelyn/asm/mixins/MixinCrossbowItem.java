package Evelyn.asm.mixins;

import Evelyn.asm.accessors.CrossbowItemAccessor;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CrossbowItem.class)
public class MixinCrossbowItem {
   @Inject(method = "onUseTick", at = @At("TAIL"))
   private void onUsageTick(Level world, LivingEntity user, ItemStack stack, int remainingUseTicks, CallbackInfo ci) {
      if (!world.isClientSide()) {
         float f = (float)(stack.getUseDuration(user) - remainingUseTicks) / CrossbowItem.getChargeDuration(stack, user);
         if (f >= 1.0F && !CrossbowItem.isCharged(stack)) {
            CrossbowItemAccessor.callLoadProjectiles(user, stack);
         }
      }
   }
}
