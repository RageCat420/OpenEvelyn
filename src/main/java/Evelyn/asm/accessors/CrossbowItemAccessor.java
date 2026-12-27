package Evelyn.asm.accessors;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ChargedProjectiles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(CrossbowItem.class)
public interface CrossbowItemAccessor {
   @Invoker("getShootingPower")
   static float getSpeed(ChargedProjectiles itemStack) {
      throw new AssertionError();
   }

   @Invoker("tryLoadProjectiles")
   static boolean callLoadProjectiles(LivingEntity shooter, ItemStack crossbow) {
      throw new AssertionError();
   }
}
