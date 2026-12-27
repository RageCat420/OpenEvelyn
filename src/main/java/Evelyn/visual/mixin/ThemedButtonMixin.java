package Evelyn.visual.mixin;

import Evelyn.visual.module.MenuThemes;
import Evelyn.visual.ui.screen.VanillaButtonOverlay;
import Evelyn.visual.ui.screen.VanillaScreenTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractButton.class)
public abstract class ThemedButtonMixin extends AbstractWidget {
   protected ThemedButtonMixin(int var1, int var2, int var3, int var4, Component component) {
      super(var1, var2, var3, var4, component);
   }

   @Inject(method = "extractWidgetRenderState", at = @At("HEAD"), cancellable = true)
   private void setsuna$drawThemedButton(GuiGraphicsExtractor graphics, int var2, int var3, float var4, CallbackInfo callbackInfo) {
      if (!MenuThemes.prismForScreen()) {
         if (VanillaScreenTheme.canReplaceVanillaButtons(Minecraft.getInstance().screen)) {
            VanillaButtonOverlay.add(
               this.getX(), this.getY(), this.width, this.height, this.getMessage().getString(), this.isHoveredOrFocused(), this.active, this.getAlpha()
            );
            this.handleCursor(graphics);
            callbackInfo.cancel();
         }
      }
   }
}
