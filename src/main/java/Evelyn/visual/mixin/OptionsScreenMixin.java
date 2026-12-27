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
         byte var2 = 68;
         byte var3 = 112;
         byte var4 = 4;
         int var5 = var3 + var4 + var2;
         int var6 = Math.max(8, this.width - var5 - 8);
         int var7 = this.width < 500 ? 32 : 8;
         this.addRenderableWidget(Button.builder(Component.literal("IMPORT IMAGE"), var1x -> {
            if (MenuBackgroundSettings.importImage()) {
               this.setsuna$resetBackground.active = true;
            }
         }).bounds(var6, var7, var3, 20).build());
         this.setsuna$resetBackground = (Button)this.addRenderableWidget(Button.builder(Component.literal("RESET"), button -> {
            if (MenuBackgroundSettings.reset()) {
               button.active = false;
            }
         }).bounds(var6 + var3 + var4, var7, var2, 20).build());
         this.setsuna$resetBackground.active = MenuBackgroundSettings.canReset();
      }
   }
}
