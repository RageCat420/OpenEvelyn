package Evelyn.asm.mixins;

import Evelyn.client.api.utils.render.SimpleItemModel;
import Evelyn.client.mod.modules.impl.render.NoRender;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemModelResolver.class)
public abstract class MixinItemRenderer {
   @Inject(method = "updateForTopItem", at = @At("TAIL"))
   private void flower$flattenDroppedItem(
      ItemStackRenderState output, ItemStack stack, ItemDisplayContext context, Level level, ItemOwner owner, int seed, CallbackInfo info
   ) {
      NoRender noRender = NoRender.INSTANCE;
      if (noRender != null
         && noRender.isOn()
         && noRender.fastItem.getValue()
         && !noRender.renderSidesOfItems.getValue()
         && context == ItemDisplayContext.GROUND
         && !output.isEmpty()
         && SimpleItemModel.isFlat(output)) {
         SimpleItemModel.flatten(output);
      }
   }
}
