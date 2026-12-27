package Evelyn.visual.mixin;

import Evelyn.visual.render.SkijaRenderer;
import Evelyn.visual.ui.screen.VanillaScreenTheme;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class FlowerVisualGameRendererMixin {
   @Final
   @Shadow
   private Minecraft minecraft;

   @Inject(
      method = "render",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;render(Lcom/mojang/blaze3d/buffers/GpuBufferSlice;)V"),
      require = 1
   )
   private void flowerPort$backdrop(DeltaTracker deltaTracker, boolean renderWorld, CallbackInfo callbackInfo) {
      if (!VanillaScreenTheme.transparentPause(this.minecraft.screen) && VanillaScreenTheme.applies(this.minecraft.screen)) {
         SkijaRenderer.renderVanillaScreenTheme();
      }
   }
}
