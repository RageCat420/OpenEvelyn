package Evelyn.visual.mixin;

import Evelyn.visual.module.MenuThemes;
import Evelyn.visual.ui.screen.MenuBackgroundSettings;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(OptionsScreen.class)
public abstract class OptionsScreenMixin extends Screen {
   @Unique
   private Button setsuna$resetBackground;

   protected OptionsScreenMixin(Component component) {
      super(component);
   }

   @Inject(method = "init", at = @At("TAIL"))
   private void setsuna$addBackgroundControls(CallbackInfo callbackInfo) {
      if (MenuThemes.isScreenThemeSetsuna()) {
         byte resetWidth = 68;
         byte importWidth = 112;
         byte buttonGap = 4;
         int totalWidth = importWidth + buttonGap + resetWidth;
         int importX = Math.max(8, this.width - totalWidth - 8);
         int width2 = this.width < 500 ? 32 : 8;
         this.addRenderableWidget(Button.builder(Component.literal("IMPORT IMAGE"), importButton -> {
            if (MenuBackgroundSettings.importImage()) {
               this.setsuna$resetBackground.active = true;
            }
         }).bounds(importX, width2, importWidth, 20).build());
         this.setsuna$resetBackground = (Button)this.addRenderableWidget(Button.builder(Component.literal("RESET"), button -> {
            if (MenuBackgroundSettings.reset()) {
               button.active = false;
            }
         }).bounds(importX + importWidth + buttonGap, width2, resetWidth, 20).build());
         this.setsuna$resetBackground.active = MenuBackgroundSettings.canReset();
      }
   }
}
