package Evelyn.visual.mixin;

import Evelyn.visual.ui.prism.PrismNative;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.layouts.LayoutElement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSelectionList.class)
abstract class PrismListMixin {
   @Inject(method = "extractListBackground", at = @At("HEAD"), cancellable = true)
   private void prism$background(GuiGraphicsExtractor graphics, CallbackInfo callbackInfo) {
      if (PrismNative.widgets()) {
         AbstractSelectionList abstractSelectionList = (AbstractSelectionList)(Object)this;
         graphics.fillGradient(abstractSelectionList.getX(), abstractSelectionList.getY(), abstractSelectionList.getRight(), abstractSelectionList.getBottom(), -1608311499, -1843979991);
         callbackInfo.cancel();
      }
   }

   @Inject(method = "extractListSeparators", at = @At("HEAD"), cancellable = true)
   private void prism$edges(GuiGraphicsExtractor graphics, CallbackInfo callbackInfo) {
      if (PrismNative.widgets()) {
         AbstractSelectionList abstractSelectionList = (AbstractSelectionList)(Object)this;
         graphics.fill(abstractSelectionList.getX(), abstractSelectionList.getY() - 1, abstractSelectionList.getRight(), abstractSelectionList.getY(), -1332643670);
         graphics.fill(abstractSelectionList.getX(), abstractSelectionList.getBottom(), abstractSelectionList.getRight(), abstractSelectionList.getBottom() + 1, -1335517526);
         callbackInfo.cancel();
      }
   }

   @Inject(method = "extractItem", at = @At("HEAD"))
   private void prism$hover(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, @Coerce Object entry, CallbackInfo callbackInfo) {
      if (PrismNative.widgets() && ((GuiEventListener)entry).isMouseOver(mouseX, mouseY)) {
         LayoutElement layoutElement = (LayoutElement)entry;
         PrismNative.panel(graphics, layoutElement.getX(), layoutElement.getY(), layoutElement.getWidth(), layoutElement.getHeight(), 110, false);
      }
   }

   @Inject(method = "extractSelection", at = @At("HEAD"), cancellable = true)
   private void prism$selection(GuiGraphicsExtractor graphics, @Coerce Object entry, int color, CallbackInfo callbackInfo) {
      if (PrismNative.widgets()) {
         LayoutElement layoutElement = (LayoutElement)entry;
         PrismNative.panel(graphics, layoutElement.getX(), layoutElement.getY(), layoutElement.getWidth(), layoutElement.getHeight(), 238, color == -1);
         graphics.fill(layoutElement.getX() + 1, layoutElement.getY() + 2, layoutElement.getX() + 3, layoutElement.getY() + layoutElement.getHeight() - 2, -6426396);
         callbackInfo.cancel();
      }
   }
}
