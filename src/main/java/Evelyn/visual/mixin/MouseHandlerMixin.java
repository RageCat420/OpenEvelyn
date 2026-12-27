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
   private void setsuna$onButton(long windowHandle, MouseButtonInfo mouseButtonInfo, int action, CallbackInfo callbackInfo) {
      MouseHandler mouseHandler = (MouseHandler)(Object)this;
      Window window = Setsuna.mc().getWindow();
      double xpos2 = mouseHandler.xpos();
      double ypos2 = mouseHandler.ypos();
      MouseButtonEvent event = EventBus.INSTANCE
         .post(
            new MouseButtonEvent(
               mouseButtonInfo.button(), action, mouseButtonInfo.modifiers(), MouseHandler.getScaledXPos(window, xpos2), MouseHandler.getScaledYPos(window, ypos2), xpos2, ypos2
            )
         );
      if (event.isCancelled()) {
         callbackInfo.cancel();
      }
   }

   @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
   private void setsuna$onScroll(long windowHandle, double xOffset, double yOffset, CallbackInfo callbackInfo) {
      MouseHandler mouseHandler = (MouseHandler)(Object)this;
      Window window = Setsuna.mc().getWindow();
      double xpos2 = mouseHandler.xpos();
      double ypos2 = mouseHandler.ypos();
      MouseScrollEvent mouseScrollEvent = EventBus.INSTANCE
         .post(new MouseScrollEvent(xOffset, yOffset, MouseHandler.getScaledXPos(window, xpos2), MouseHandler.getScaledYPos(window, ypos2), xpos2, ypos2));
      if (mouseScrollEvent.isCancelled()) {
         callbackInfo.cancel();
      }
   }
}
