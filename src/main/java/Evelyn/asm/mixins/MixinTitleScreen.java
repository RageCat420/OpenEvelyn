package Evelyn.asm.mixins;

import Evelyn.client.api.utils.platform.PlatformCompat;
import Evelyn.client.mod.gui.FlowerClientTitleScreen;
import Evelyn.client.mod.gui.PhobosLoadingScreen;
import Evelyn.client.mod.gui.background.MainMenuModePreference;
import Evelyn.visual.module.MenuThemes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public class MixinTitleScreen {
   @Inject(method = "init", at = @At("HEAD"), cancellable = true)
   private void replaceTitleScreen(CallbackInfo ci) {
      if (!MenuThemes.isMainMenuSetsuna()) {
         if (!PlatformCompat.usesReducedModuleSet()) {
            Minecraft mc = Minecraft.getInstance();
            if (!((Object)this instanceof FlowerClientTitleScreen)) {
               if (MainMenuModePreference.isPhobosSelected() && !PhobosLoadingScreen.isInitialized()) {
                  mc.setScreen(new PhobosLoadingScreen());
               } else {
                  mc.setScreen(new FlowerClientTitleScreen());
               }

               ci.cancel();
            }
         }
      }
   }
}
