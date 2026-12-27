package Evelyn.asm.mixins;

import Evelyn.client.mod.modules.impl.misc.ShulkerViewer;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemContainerContents.class)
public abstract class MixinShulkerBoxBlock {
   @Inject(method = "addToTooltip", at = @At("HEAD"), cancellable = true)
   private void flower$replaceShulkerContents(
      TooltipContext context, Consumer<Component> consumer, TooltipFlag tooltipFlag, DataComponentGetter components, CallbackInfo info
   ) {
      ShulkerViewer module = ShulkerViewer.INSTANCE;
      if (module != null
         && module.isOn()
         && module.toolTips.getValue()
         && components instanceof ItemStack stack
         && stack.getItem() instanceof BlockItem item
         && item.getBlock() instanceof ShulkerBoxBlock) {
         info.cancel();
      }
   }
}
