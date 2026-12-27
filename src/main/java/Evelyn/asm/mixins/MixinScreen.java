package Evelyn.asm.mixins;

import Evelyn.client.mod.modules.impl.client.ClickGui;
import Evelyn.client.mod.modules.impl.client.ClientSetting;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public class MixinScreen {
   @Shadow
   public int width;
   @Shadow
   public int height;
   @Shadow
   protected Minecraft minecraft;

   @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
   public void renderInGameBackgroundHook(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
      if (this.minecraft != null && this.minecraft.level != null) {
         ci.cancel();
         if (ClientSetting.INSTANCE != null && ClientSetting.INSTANCE.darkening.getValue() && !((Object)this instanceof TitleScreen)) {
            this.extractMenuBackground(context);
         }

         ClickGui clickGui = ClickGui.getInstance();
         if (this.minecraft.level != null && clickGui != null && clickGui.repositoryStyle.tintColor.booleanValue) {
            context.fillGradient(
               0, 0, this.width, this.height, clickGui.repositoryStyle.tintColor.getValue().getRGB(), clickGui.repositoryStyle.tintEndColor.getValue().getRGB()
            );
         }
      }
   }

   @Shadow
   protected void extractPanorama(GuiGraphicsExtractor context, float delta) {
   }

   @Shadow
   protected void extractMenuBackground(GuiGraphicsExtractor context) {
   }

   @Shadow
   public void onClose() {
   }

   @Shadow
   public ScreenRectangle getRectangle() {
      return null;
   }

   @Shadow
   protected <T extends GuiEventListener & Renderable & NarratableEntry> T addRenderableWidget(T drawableElement) {
      return null;
   }

   @WrapMethod(method = "extractBackground")
   private void flower$disconnectReadability(GuiGraphicsExtractor graphics, int x, int y, float delta, Operation<Void> original) {
      original.call(new Object[]{graphics, x, y, delta});
      if ((Object)this instanceof DisconnectedScreen) {
         graphics.fillGradient(0, 0, this.width, this.height, -1727591918, -1005517032);
      }
   }
}
