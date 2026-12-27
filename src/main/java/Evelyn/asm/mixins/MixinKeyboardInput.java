package Evelyn.asm.mixins;

import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.KeyboardInputEvent;
import Evelyn.client.api.utils.player.InputCompatibility;
import Evelyn.client.navigation.FlightHooks;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public class MixinKeyboardInput {
   @Inject(method = "tick", at = @At("TAIL"))
   private void keyInput(CallbackInfo ci) {
      InputCompatibility.refresh((KeyboardInput)(Object)this);
      KeyboardInputEvent event = KeyboardInputEvent.get();
      FlowerClient.EVENT_BUS.post(event);
      FlightHooks.inputTick((ClientInput)(Object)this);
   }
}
