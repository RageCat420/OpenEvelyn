package Evelyn.asm.mixins;

import Evelyn.client.api.utils.render.GuiDrawing;
import Evelyn.client.mod.modules.impl.misc.ShulkerViewer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import org.joml.Matrix3x2fStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GuiGraphicsExtractor.class)
public class MixinDrawContext {
   @Unique
   private static final ItemStack[] ITEMS = new ItemStack[27];
   @Final
   @Shadow
   private Matrix3x2fStack pose;

   @Inject(method = "pose", at = @At("RETURN"))
   private void bindFlowerGui(CallbackInfoReturnable<Matrix3x2fStack> cir) {
      GuiDrawing.bind((GuiGraphicsExtractor)(Object)this);
   }

   @Inject(method = "itemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V", at = @At("TAIL"))
   public void onDrawItem(Font textRenderer, ItemStack stack, int x, int y, String countOverride, CallbackInfo ci) {
      ShulkerViewer viewer = ShulkerViewer.INSTANCE;
      if (viewer != null
         && viewer.isOn()
         && viewer.icon.getValue()
         && stack.getItem() instanceof BlockItem blockItem
         && blockItem.getBlock() instanceof ShulkerBoxBlock) {
         ShulkerViewer.getItemsInContainerItem(stack, ITEMS);

         for (ItemStack itemStack : ITEMS) {
            if (!itemStack.isEmpty()) {
               this.pose.pushMatrix();
               this.pose.scale(0.5F, 0.5F);
               this.item(itemStack, x * 2 + 20, y * 2 + 20);
               this.pose.popMatrix();
               return;
            }
         }
      }
   }

   @Shadow
   public void item(ItemStack item, int x, int y) {
   }
}
