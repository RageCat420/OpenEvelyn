package Evelyn.visual.mixin;

import Evelyn.visual.module.MenuThemes;
import Evelyn.visual.ui.screen.MainMenuScreen;
import Evelyn.visual.ui.screen.TitleScreenMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen {
   protected TitleScreenMixin(Component component) {
      super(component);
   }

   @Inject(method = "init", at = @At("TAIL"))
   private void setsuna$replaceTitle(CallbackInfo callbackInfo) {
      if (MenuThemes.isMainMenuSetsuna()) {
         Minecraft client = Minecraft.getInstance();
         if (TitleScreenMode.isVanilla()) {
            int buttonWidth = Math.max(104, Math.min(138, Math.round(this.width * 0.16F)));
            byte buttonHeight = 27;
            int buttonX = Math.max(8, this.width - 28 - buttonWidth);
            int buttonY = Math.max(8, this.height - buttonHeight - 14);
            this.addRenderableWidget(Button.builder(Component.literal("EVELYN UI"), buttonWidget -> {
               TitleScreenMode.useSetsuna();
               client.setScreen(new MainMenuScreen());
            }).bounds(buttonX, buttonY, buttonWidth, buttonHeight).build());
         } else {
            client.setScreen(new MainMenuScreen());
         }
      }
   }
}
