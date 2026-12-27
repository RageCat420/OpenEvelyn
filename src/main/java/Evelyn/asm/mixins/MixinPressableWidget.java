package Evelyn.asm.mixins;

import Evelyn.asm.accessors.IClickableWidget;
import Evelyn.asm.accessors.ITitleScreenFade;
import Evelyn.client.mod.gui.FlowerClientTitleScreen;
import Evelyn.client.mod.gui.background.MainMenuModePreference;
import Evelyn.client.mod.gui.background.PhobosBackground;
import Evelyn.visual.module.MenuThemes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractButton.class)
public abstract class MixinPressableWidget {
   @Inject(method = "extractWidgetRenderState", at = @At("HEAD"), cancellable = true)
   private void lyrae$renderPhobosTitleButton(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
      if (!MenuThemes.isMainMenuSetsuna()) {
         Minecraft client = Minecraft.getInstance();
         if (client != null
            && client.level == null
            && client.screen != null
            && !(client.screen instanceof FlowerClientTitleScreen)
            && MainMenuModePreference.isPhobosSelected()) {
            ci.cancel();
            AbstractWidget self = (AbstractWidget)(Object)this;
            IClickableWidget accessor = (IClickableWidget)this;
            float alpha = accessor.flower$getAlpha() * this.lyrae$getScreenFadeAlpha(client.screen);
            PhobosBackground.getInstance().renderButton(context, self.getX(), self.getY(), self.getWidth(), self.getHeight(), alpha);
            Component message = self.getMessage();
            if (message != null && !message.getString().isEmpty() && !this.lyrae$isIconButton(self)) {
               int alphaByte = Mth.ceil(alpha * 255.0F);
               int textColor = accessor.flower$isActive() ? 16777215 : 10526880;
               int x = self.getX() + (self.getWidth() - client.font.width(message)) / 2;
               int y = self.getY() + (self.getHeight() - 8) / 2;
               int shadowColor = Math.min(alphaByte, 190) << 24;
               context.text(client.font, message, x + 1, y + 1, shadowColor, false);
               context.text(client.font, message, x - 1, y + 1, shadowColor, false);
               context.text(client.font, message, x, y, textColor | alphaByte << 24);
            }
         }
      }
   }

   private boolean lyrae$isIconButton(AbstractWidget widget) {
      return widget.getWidth() <= 24 && widget.getHeight() <= 24;
   }

   private float lyrae$getScreenFadeAlpha(Screen screen) {
      return screen instanceof TitleScreen titleScreen ? this.lyrae$getTitleFadeAlpha(titleScreen) : 1.0F;
   }

   private float lyrae$getTitleFadeAlpha(TitleScreen screen) {
      ITitleScreenFade fade = (ITitleScreenFade)screen;
      if (!fade.flower$getDoBackgroundFade()) {
         return 1.0F;
      }

      float progress = (float)(Util.getMillis() - fade.flower$getBackgroundFadeStart()) / 2000.0F;
      if (progress > 1.0F) {
         return 1.0F;
      }

      progress = Mth.clamp(progress, 0.0F, 1.0F);
      return Mth.clampedMap(progress, 0.5F, 1.0F, 0.0F, 1.0F);
   }
}
