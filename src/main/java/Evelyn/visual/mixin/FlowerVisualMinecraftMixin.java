package Evelyn.visual.mixin;

import Evelyn.visual.accessor.MinecraftSessionAccessor;
import Evelyn.visual.event.EventBus;
import Evelyn.visual.event.events.TickEvent;
import Evelyn.visual.module.FlowerPortRuntime;
import Evelyn.visual.module.LocalVisualModules;
import Evelyn.visual.module.MenuThemes;
import Evelyn.visual.module.Module;
import Evelyn.visual.module.ModuleManager;
import Evelyn.visual.render.SkijaRenderer;
import Evelyn.visual.ui.SkijaScreen;
import Evelyn.visual.ui.clickgui.PopClickGuiScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class FlowerVisualMinecraftMixin implements MinecraftSessionAccessor {
   @Mutable
   @Final
   @Shadow
   private User user;

   @Override
   public void setsuna$setUser(User user2) {
      this.user = user2;
   }

   @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true, require = 1)
   private Screen flowerPort$route(Screen screen) {
      return FlowerPortRuntime.route(screen);
   }

   @Inject(method = "renderFrame(Z)V", at = @At("HEAD"), require = 1)
   private void flowerPort$beginVisualFrame(boolean var1, CallbackInfo callbackInfo) {
      MenuThemes.beginFrame();
   }

   @Inject(
      method = "renderFrame(Z)V",
      at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/RenderTarget;blitToScreen()V", shift = Shift.AFTER),
      require = 1
   )
   private void flowerPort$render(boolean var1, CallbackInfo callbackInfo) {
      Minecraft client = (Minecraft)(Object)this;
      if (client.getOverlay() instanceof LoadingOverlay) {
         if (MenuThemes.isScreenThemeSetsuna()) {
            SkijaRenderer.renderLoading(((LoadingOverlayAccessor)client.getOverlay()).setsuna$getCurrentProgress());
         }
      } else if (client.screen instanceof SkijaScreen skijaScreen) {
         if (skijaScreen instanceof PopClickGuiScreen) {
            SkijaRenderer.renderOverlay();
         }

         SkijaRenderer.render(skijaScreen);
      } else if (client.screen == null) {
         SkijaRenderer.renderOverlay();
      }
   }

   @Inject(method = "close", at = @At("HEAD"), require = 1)
   private void flowerPort$close(CallbackInfo callbackInfo) {
      SkijaRenderer.close();
   }

   @Inject(method = "tick", at = @At("HEAD"), require = 1)
   private void flowerPort$preTick(CallbackInfo callbackInfo) {
      ModuleManager.INSTANCE.init();

      MenuThemes.tick();

      for (Module module : ModuleManager.INSTANCE.modules()) {
         module.syncVisualState();
      }

      EventBus.INSTANCE.post(new TickEvent.Pre());
   }

   @Inject(method = "tick", at = @At("RETURN"), require = 1)
   private void flowerPort$postTick(CallbackInfo callbackInfo) {
      LocalVisualModules.tick((Minecraft)(Object)this);
      EventBus.INSTANCE.post(new TickEvent.Post());
   }
}
