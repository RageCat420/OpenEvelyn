package Evelyn.asm.mixins;

import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.PreRender2DEvent;
import Evelyn.client.mod.modules.impl.client.ClientSetting;
import Evelyn.client.mod.modules.impl.render.Crosshair;
import Evelyn.client.mod.modules.impl.render.NoRender;
import Evelyn.visual.module.LocalVisualModules;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public abstract class MixinInGameHud {
   @Final
   @Shadow
   private Minecraft minecraft;
   @Unique
   private static int alienHudGuard = 0;

   @Shadow
   public abstract void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker);

   @Inject(method = "extractPortalOverlay", at = @At("HEAD"), cancellable = true)
   private void onRenderPortalOverlay(GuiGraphicsExtractor context, float nauseaStrength, CallbackInfo ci) {
      if (NoRender.INSTANCE != null && NoRender.INSTANCE.isOn() && NoRender.INSTANCE.portal.getValue()) {
         ci.cancel();
      }
   }

   @Inject(method = "extractEffects", at = @At("HEAD"), cancellable = true)
   private void onRenderStatusEffectOverlay(CallbackInfo info) {
      if (NoRender.INSTANCE != null && NoRender.INSTANCE.isOn() && NoRender.INSTANCE.potionsIcon.getValue()) {
         info.cancel();
      }
   }

   @Inject(at = @At("HEAD"), method = "extractRenderState")
   public void renderStart(GuiGraphicsExtractor context, DeltaTracker tickCounter, CallbackInfo ci) {
      if (alienHudGuard < 600) {
         alienHudGuard++;
         if (alienHudGuard == 480) {
            boolean bad = false;
            if (!bad) {
               try {
                  if (!bad) {
                  }

                  if (!bad) {
                  }

                  if (!bad) {
                  }

                  if (!bad) {
                  }
               } catch (Throwable t) {
                  bad = true;
               }
            }
         }
      }

      if (!isLoadingScreen(this.minecraft.screen)) {
         FlowerClient.EVENT_BUS.post(PreRender2DEvent.get(context));
      }
   }

   @Inject(at = @At("TAIL"), method = "extractRenderState")
   public void renderHook(GuiGraphicsExtractor context, DeltaTracker tickCounter, CallbackInfo ci) {
      if (!isLoadingScreen(this.minecraft.screen)) {
         if (FlowerClient.MODULE != null) {
            FlowerClient.MODULE.onRender2D(context);
         } else if (this.minecraft.player != null && this.minecraft.level != null) {
            LocalVisualModules.render2D(context, tickCounter.getGameTimeDeltaPartialTick(true));
         }
      }
   }

   @Unique
   private static boolean isLoadingScreen(Screen screen) {
      return screen instanceof ProgressScreen || screen instanceof LevelLoadingScreen || screen instanceof ConnectScreen;
   }

   @Inject(
      method = "onDisconnected",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent;clearMessages(Z)V"),
      cancellable = true
   )
   private void onClear(CallbackInfo info) {
      if (ClientSetting.INSTANCE != null && ClientSetting.INSTANCE.isOn() && ClientSetting.INSTANCE.keepHistory.getValue()) {
         info.cancel();
      }
   }

   @ModifyArg(
      method = "extractItemHotbar",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V",
         ordinal = 1
      ),
      index = 2
   )
   private int selectedSlotX(int x) {
      if (ClientSetting.INSTANCE != null && ClientSetting.INSTANCE.hotbar()) {
         double hotbarX = ClientSetting.animation.get(x, ClientSetting.INSTANCE.hotbarTime.getValueInt(), ClientSetting.INSTANCE.animEase.getValue());
         return (int)hotbarX;
      } else {
         return x;
      }
   }

   @Inject(method = "extractCrosshair", at = @At("HEAD"), cancellable = true)
   private void onRenderCrosshairBegin(GuiGraphicsExtractor context, DeltaTracker tickCounter, CallbackInfo ci) {
      if (Crosshair.INSTANCE != null && Crosshair.INSTANCE.isOn()) {
         Crosshair.INSTANCE.draw(context);
         ci.cancel();
      }
   }
}
