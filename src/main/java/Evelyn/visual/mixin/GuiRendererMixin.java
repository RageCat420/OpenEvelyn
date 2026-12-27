package Evelyn.visual.mixin;

import Evelyn.visual.event.EventBus;
import Evelyn.visual.event.events.VanillaHudRenderEvent;
import Evelyn.visual.module.MenuThemes;
import Evelyn.visual.render.OverlayGuiRenderer;
import Evelyn.visual.ui.clickgui.PopClickGuiScreen;
import Evelyn.visual.ui.hud.EpsilonHudModule;
import Evelyn.visual.ui.hud.HudEditorScreen;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderer.class)
public abstract class GuiRendererMixin {
   @Shadow
   @Final
   private BufferSource bufferSource;
   @Shadow
   @Final
   private SubmitNodeCollector submitNodeCollector;
   @Shadow
   @Final
   private FeatureRenderDispatcher featureRenderDispatcher;
   @Unique
   private GuiRenderState setsuna$overlayRenderState;
   @Unique
   private OverlayGuiRenderer setsuna$overlayRenderer;

   @Inject(method = "render", at = @At("TAIL"))
   private void setsuna$renderVanillaHud(GpuBufferSlice gpuBufferSlice, CallbackInfo callbackInfo) {
      if (MenuThemes.useSetsunaHud()) {
         if (((GuiRenderer)(Object)this).getClass() == GuiRenderer.class) {
            Minecraft client = Minecraft.getInstance();
            boolean instance = client.screen instanceof HudEditorScreen;
            boolean instance2 = client.screen instanceof PopClickGuiScreen;
            if (client.level != null && client.player != null && (client.screen == null || instance || instance2)) {
               if (this.setsuna$overlayRenderState == null || this.setsuna$overlayRenderer == null) {
                  this.setsuna$overlayRenderState = new GuiRenderState();
                  this.setsuna$overlayRenderer = new OverlayGuiRenderer(
                     this.setsuna$overlayRenderState, this.bufferSource, this.submitNodeCollector, this.featureRenderDispatcher
                  );
               }

               int mouseX = (int)client.mouseHandler.getScaledXPos(client.getWindow());
               int mouseY = (int)client.mouseHandler.getScaledYPos(client.getWindow());
               GuiGraphicsExtractor graphics = new GuiGraphicsExtractor(client, this.setsuna$overlayRenderState, mouseX, mouseY);

               try {
                  VanillaHudRenderEvent vanillaHudRenderEvent = new VanillaHudRenderEvent(
                     graphics, client.getDeltaTracker(), client.getWindow().getGuiScaledWidth(), client.getWindow().getGuiScaledHeight()
                  );
                  if (instance) {
                     EventBus.INSTANCE.postTo(vanillaHudRenderEvent, target -> target instanceof EpsilonHudModule);
                  } else {
                     EventBus.INSTANCE.post(vanillaHudRenderEvent);
                  }

                  this.setsuna$overlayRenderer.render(gpuBufferSlice);
               } finally {
                  this.setsuna$overlayRenderer.endFrame();
               }
            }
         }
      }
   }

   @Inject(method = "close", at = @At("TAIL"))
   private void setsuna$closeVanillaHudRenderer(CallbackInfo callbackInfo) {
      if (((GuiRenderer)(Object)this).getClass() == GuiRenderer.class) {
         if (this.setsuna$overlayRenderer != null) {
            this.setsuna$overlayRenderer.close();
            this.setsuna$overlayRenderer = null;
            this.setsuna$overlayRenderState = null;
         }
      }
   }
}
