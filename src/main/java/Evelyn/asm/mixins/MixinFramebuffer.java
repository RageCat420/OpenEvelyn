package Evelyn.asm.mixins;

import Evelyn.api.utils.memory.FramebufferLeakTracker;
import com.mojang.blaze3d.pipeline.RenderTarget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RenderTarget.class)
public abstract class MixinFramebuffer {
   @Inject(method = "<init>", at = @At("RETURN"))
   private void flower$created(String label, boolean useDepth, CallbackInfo info) {
      FramebufferLeakTracker.INSTANCE.onFramebufferCreated((RenderTarget)(Object)this, true);
   }

   @Inject(method = "destroyBuffers", at = @At("HEAD"))
   private void flower$destroyed(CallbackInfo info) {
      FramebufferLeakTracker.INSTANCE.onFramebufferDeleted((RenderTarget)(Object)this);
   }

   @Inject(method = {"getColorTexture", "getColorTextureView", "getDepthTexture", "getDepthTextureView"}, at = @At("HEAD"))
   private void flower$textureAccess(CallbackInfoReturnable<?> info) {
      FramebufferLeakTracker.INSTANCE.onFramebufferAccessed((RenderTarget)(Object)this);
   }

   @Inject(method = {"blitToScreen", "blitAndBlendToTexture"}, at = @At("HEAD"))
   private void flower$presentAccess(CallbackInfo info) {
      FramebufferLeakTracker.INSTANCE.onFramebufferAccessed((RenderTarget)(Object)this);
   }

   @Inject(method = "createBuffers", at = @At("RETURN"))
   private void flower$allocated(int width, int height, CallbackInfo info) {
      FramebufferLeakTracker.INSTANCE.onFramebufferCreated((RenderTarget)(Object)this, true);
   }
}
