package Evelyn.asm.mixins;

import Evelyn.client.mod.modules.impl.player.FreeLook;
import Evelyn.client.mod.modules.impl.player.Freecam;
import Evelyn.client.mod.modules.impl.render.Zoom;
import Evelyn.client.mod.modules.impl.render.CameraModule;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(Camera.class)
public abstract class MixinCamera {
   @Shadow
   private boolean detached;
   @Shadow
   private boolean isPanoramicMode;
   @Shadow
   private float oldFovModifier;
   @Shadow
   private float fovModifier;
   @Shadow
   @Final
   private Minecraft minecraft;

   @Shadow
   protected abstract void setPosition(Vec3 vec);

   @Shadow
   private float modifyFovBasedOnDeathOrFluid(float tickDelta, float fov) {
      throw new AssertionError("Mixin shadow");
   }

   @Inject(method = "getMaxZoom", at = @At("HEAD"), cancellable = true)
   private void flower$clip(float distance, CallbackInfoReturnable<Float> callback) {
      CameraModule module = CameraModule.INSTANCE;
      if (module != null && module.isCameraClipOn()) {
         callback.setReturnValue((float)module.getClipDistance());
      }
   }

   @Inject(method = "alignWithEntity", at = @At("TAIL"))
   private void flower$freecamPosition(float partialTick, CallbackInfo callback) {
      if (Freecam.INSTANCE != null && Freecam.INSTANCE.isOn()) {
         this.detached = true;
         this.setPosition(new Vec3(Freecam.INSTANCE.getFakeX(), Freecam.INSTANCE.getFakeY(), Freecam.INSTANCE.getFakeZ()));
      }
   }

   @ModifyArgs(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setRotation(FF)V"))
   private void flower$rotation(Args args) {
      if (Freecam.INSTANCE != null && Freecam.INSTANCE.isOn()) {
         args.setAll(new Object[]{Freecam.INSTANCE.getFakeYaw(), Freecam.INSTANCE.getFakePitch()});
      } else if (FreeLook.INSTANCE != null && FreeLook.INSTANCE.isOn()) {
         args.setAll(new Object[]{FreeLook.INSTANCE.getFakeYaw(), FreeLook.INSTANCE.getFakePitch()});
      }
   }

   @ModifyArgs(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setPosition(DDD)V"))
   private void flower$motionPosition(Args args) {
      if (Freecam.INSTANCE != null && Freecam.INSTANCE.isOn()) {
         args.setAll(new Object[]{Freecam.INSTANCE.getFakeX(), Freecam.INSTANCE.getFakeY(), Freecam.INSTANCE.getFakeZ()});
      } else {
         CameraModule module = CameraModule.INSTANCE;
         if (module != null && module.isMotionCameraOn()) {
            args.setAll(new Object[]{module.getMotionFakeX(), module.getMotionFakeY(), module.getMotionFakeZ()});
         }
      }
   }

   @Inject(method = "calculateFov", at = @At("HEAD"), cancellable = true)
   private void flower$worldFov(float partialTick, CallbackInfoReturnable<Float> callback) {
      if (!this.isPanoramicMode) {
         CameraModule module = CameraModule.INSTANCE;
         boolean zoom = Zoom.INSTANCE != null && Zoom.on;
         if (module != null && module.isFovOn()) {
            float fov = module.fov.getValueFloat();
            callback.setReturnValue(zoom ? Mth.clamp(fov - (float)Zoom.INSTANCE.currentFov, 1.0F, 177.0F) : fov);
         } else if (zoom) {
            float fov = ((Integer)this.minecraft.options.fov().get()).intValue() * Mth.lerp(partialTick, this.oldFovModifier, this.fovModifier);
            fov = Mth.clamp(fov - (float)Zoom.INSTANCE.currentFov, 1.0F, 177.0F);
            callback.setReturnValue(this.modifyFovBasedOnDeathOrFluid(partialTick, fov));
         }
      }
   }

   @Inject(method = "calculateHudFov", at = @At("HEAD"), cancellable = true)
   private void flower$heldItemFov(float partialTick, CallbackInfoReturnable<Float> callback) {
      CameraModule module = CameraModule.INSTANCE;
      if (!this.isPanoramicMode && module != null && module.isFovOn()) {
         callback.setReturnValue(module.itemFov.getValueFloat());
      }
   }

   @ModifyArgs(method = "setupPerspective", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/Projection;setupPerspective(FFFFF)V"))
   private void flower$aspectRatio(Args args) {
      CameraModule module = CameraModule.INSTANCE;
      if (module != null && module.isAspectRatioOn()) {
         float height = (Float)args.get(4);
         args.set(3, height * Math.max(0.01F, module.ratio.getValueFloat()));
      }
   }
}
