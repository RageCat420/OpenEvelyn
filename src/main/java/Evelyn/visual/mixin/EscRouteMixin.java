package Evelyn.visual.mixin;

import Evelyn.visual.ui.screen.EscPages;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Overlay;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class EscRouteMixin {
   @Inject(
      method = "setScreen",
      at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;screen:Lnet/minecraft/client/gui/screens/Screen;", opcode = 181),
      require = 1
   )
   private void evelyn$assign(Screen screen2, CallbackInfo callbackInfo) {
      Minecraft client2 = (Minecraft)(Object)this;
      EscPages.change(client2.level, client2.screen, screen2);
   }

   @Inject(method = "setOverlay", at = @At("HEAD"), require = 1)
   private void evelyn$overlay(Overlay overlay, CallbackInfo callbackInfo) {
      EscPages.overlayChanged(overlay);
   }
}
