package Evelyn.asm.mixins;

import Evelyn.client.api.utils.render.NativeGuiPostRenderer;
import Evelyn.client.api.utils.render.NativeGuiPostState;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderer.class)
public abstract class MixinGuiPostRenderer {
   @Shadow
   @Final
   @Mutable
   private Map<Class<?>, PictureInPictureRenderer<?>> pictureInPictureRenderers;
   @Shadow
   @Final
   private BufferSource bufferSource;
   @Unique
   private NativeGuiPostRenderer flower$postRenderer;

   @Inject(method = "<init>", at = @At("TAIL"))
   private void flower$registerPostRenderer(CallbackInfo info) {
      this.flower$postRenderer = new NativeGuiPostRenderer(this.bufferSource);
      this.pictureInPictureRenderers = new HashMap<>(this.pictureInPictureRenderers);
      this.pictureInPictureRenderers.put(NativeGuiPostState.class, this.flower$postRenderer);
   }

   @Inject(method = "endFrame", at = @At("TAIL"))
   private void flower$endPostFrame(CallbackInfo info) {
      this.flower$postRenderer.endFrame();
   }
}
