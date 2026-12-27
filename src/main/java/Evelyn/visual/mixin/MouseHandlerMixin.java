package Evelyn.visual.mixin;

import Evelyn.visual.Setsuna;
import Evelyn.visual.event.EventBus;
import Evelyn.visual.event.events.MouseButtonEvent;
import Evelyn.visual.event.events.MouseScrollEvent;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
   @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
   private void setsuna$onButton(long var1, MouseButtonInfo mouseButtonInfo, int var4, CallbackInfo callbackInfo) {
      MouseHandler mouseHandler = (MouseHandler)(Object)this;
      Window window = Setsuna.mc().getWindow();
      double var8 = mouseHandler.xpos();
      double var10 = mouseHandler.ypos();
      MouseButtonEvent event = EventBus.INSTANCE
         .post(
            new MouseButtonEvent(
               mouseButtonInfo.button(), var4, mouseButtonInfo.modifiers(), MouseHandler.getScaledXPos(window, var8), MouseHandler.getScaledYPos(window, var10), var8, var10
            )
         );
      if (event.isCancelled()) {
         callbackInfo.cancel();
      }
   }

   @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
   private void setsuna$onScroll(long var1, double var3, double var5, CallbackInfo callbackInfo) {
      MouseHandler mouseHandler = (MouseHandler)(Object)this;
      Window window = Setsuna.mc().getWindow();
      double var10 = mouseHandler.xpos();
      double var12 = mouseHandler.ypos();
      MouseScrollEvent mouseScrollEvent = EventBus.INSTANCE
         .post(new MouseScrollEvent(var3, var5, MouseHandler.getScaledXPos(window, var10), MouseHandler.getScaledYPos(window, var12), var10, var12));
      if (mouseScrollEvent.isCancelled()) {
         callbackInfo.cancel();
      }
   }
}
