package Evelyn.visual.mixin;

import Evelyn.visual.event.EventBus;
import Evelyn.visual.event.events.CharInputEvent;
import Evelyn.visual.event.events.KeyInputEvent;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public class KeyboardHandlerMixin {
   @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
   private void setsuna$keyPress(long var1, int var3, KeyEvent keyEvent, CallbackInfo callbackInfo) {
      KeyInputEvent event = EventBus.INSTANCE.post(new KeyInputEvent(keyEvent.key(), keyEvent.scancode(), var3, keyEvent.modifiers()));
      if (event.isCancelled()) {
         callbackInfo.cancel();
      }
   }

   @Inject(method = "charTyped", at = @At("HEAD"), cancellable = true)
   private void setsuna$charTyped(long var1, CharacterEvent characterEvent, CallbackInfo callbackInfo) {
      CharInputEvent charInputEvent = EventBus.INSTANCE.post(new CharInputEvent(characterEvent.codepoint(), characterEvent.codepointAsString(), characterEvent.isAllowedChatCharacter()));
      if (charInputEvent.isCancelled()) {
         callbackInfo.cancel();
      }
   }
}
