package Evelyn.asm.mixins;

import Evelyn.client.api.utils.platform.PlatformCompat;
import Evelyn.client.mod.gui.background.ImageBackground;
import Evelyn.client.mod.gui.background.PhobosBackground;
import Evelyn.client.mod.gui.background.ShaderBackground;
import Evelyn.client.mod.modules.impl.client.ClientSetting;
import Evelyn.visual.module.MenuThemes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class MixinScreenBackground {
   @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
   private void lyrae$replaceBackground(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
      if (!MenuThemes.isMainMenuSetsuna()) {
         if (!PlatformCompat.usesReducedModuleSet()) {
            if (Minecraft.getInstance().level == null) {
               Screen self = (Screen)(Object)this;
               if (!(self instanceof ProgressScreen) && !(self instanceof LevelLoadingScreen) && !(self instanceof ConnectScreen)) {
                  ClientSetting.MainMenuBg mode = ClientSetting.INSTANCE == null
                     ? ClientSetting.DEFAULT_MAIN_MENU_BG
                     : ClientSetting.INSTANCE.mainMenuBg.getValue();
                  if (mode == ClientSetting.MainMenuBg.IMAGE) {
                     ImageBackground bg = ImageBackground.getInstance();
                     int width = context.guiWidth();
                     int height = context.guiHeight();
                     bg.render(context, width, height);
                     ci.cancel();
                  } else if (mode == ClientSetting.MainMenuBg.PHOBOS) {
                     PhobosBackground phobos = PhobosBackground.getInstance();
                     phobos.renderMenu(context);
                     if (!phobos.isFailed()) {
                        ci.cancel();
                        return;
                     }

                     ShaderBackground.getInstance().init();
                     ShaderBackground.getInstance().render(context);
                     ci.cancel();
                  } else {
                     ShaderBackground.getInstance().init();
                     ShaderBackground.getInstance().render(context);
                     ci.cancel();
                  }
               }
            }
         }
      }
   }
}
