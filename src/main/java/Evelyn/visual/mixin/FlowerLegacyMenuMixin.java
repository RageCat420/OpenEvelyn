package Evelyn.visual.mixin;

import Evelyn.client.mod.gui.repository.RepositoryGuiScreen;
import Evelyn.client.mod.modules.impl.client.ClickGui;
import Evelyn.client.mod.modules.impl.client.ClientSetting;
import Evelyn.visual.module.MenuThemes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class FlowerLegacyMenuMixin {
   @Shadow
   protected abstract void extractMenuBackground(GuiGraphicsExtractor graphics);

   @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true, require = 1)
   private void flowerPort$legacyBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo callbackInfo) {
      boolean instance = (Object)this instanceof RepositoryGuiScreen;
      if (instance || !MenuThemes.isScreenThemeSetsuna()) {
         Minecraft client = Minecraft.getInstance();
         if (instance || client.level != null) {
            callbackInfo.cancel();
            if (MenuThemes.claimBackground()) {
               if (client.level == null) {
                  graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), -16184558);
               } else if (ClientSetting.INSTANCE != null && ClientSetting.INSTANCE.darkening.getValue() && !((Object)this instanceof TitleScreen)) {
                  this.extractMenuBackground(graphics);
               }

               ClickGui clickGui = ClickGui.getInstance();
               if (clickGui != null && clickGui.repositoryStyle.tintColor.booleanValue) {
                  graphics.fillGradient(
                     0,
                     0,
                     graphics.guiWidth(),
                     graphics.guiHeight(),
                     clickGui.repositoryStyle.tintColor.getValue().getRGB(),
                     clickGui.repositoryStyle.tintEndColor.getValue().getRGB()
                  );
               }
            }
         }
      }
   }

   @Inject(method = "extractBackground", at = @At("TAIL"))
   private void flowerPort$disconnectReadability(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo callbackInfo) {
      if (!MenuThemes.isScreenThemeSetsuna() && (Object)this instanceof DisconnectedScreen) {
         graphics.fillGradient(0, 0, graphics.guiWidth(), graphics.guiHeight(), -1727591918, -1005517032);
      }
   }
}
