package Evelyn.asm.mixins;

import Evelyn.client.FlowerClient;
import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.core.impl.CommandManager;
import Evelyn.client.mod.modules.impl.client.ClientSetting;
import net.minecraft.ChatFormatting;
import net.minecraft.client.GameNarrator;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public class MixinKeyboard implements Wrapper {
   @Inject(method = "keyPress", at = @At("HEAD"))
   private void onKey(long windowPointer, int action, KeyEvent event, CallbackInfo ci) {
      int key = event.key();

      try {
         if (action == 1 && FlowerClient.MODULE != null) {
            FlowerClient.MODULE.onKeyPressed(key);
         }

         if (action == 0 && FlowerClient.MODULE != null) {
            FlowerClient.MODULE.onKeyReleased(key);
         }
      } catch (Throwable error) {
         error.printStackTrace();
         if (ClientSetting.INSTANCE != null && ClientSetting.INSTANCE.debug.getValue()) {
            CommandManager.sendMessage(ChatFormatting.DARK_RED + "[ERROR] onKey " + error.getMessage());
         }
      }
   }

   @Redirect(method = "keyPress", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/GameNarrator;isActive()Z"), require = 0)
   public boolean hook(GameNarrator instance) {
      return false;
   }
}
