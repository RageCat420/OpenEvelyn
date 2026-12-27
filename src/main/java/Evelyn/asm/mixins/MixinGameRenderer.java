package Evelyn.asm.mixins;

import Evelyn.client.FlowerClient;
import Evelyn.client.api.utils.render.CrystalChamsRendering;
import Evelyn.client.api.utils.render.GuiBlurTarget;
import Evelyn.client.api.utils.render.LateMenuOverlay;
import Evelyn.client.api.utils.render.NativePostEffect;
import Evelyn.client.api.utils.render.NativeSurfaceProgram;
import Evelyn.client.api.utils.render.TextUtil;
import Evelyn.client.api.utils.render.WorldDrawing;
import Evelyn.client.core.impl.ModuleManager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.render.Ambience;
import Evelyn.client.mod.modules.impl.render.ShaderModule;
import Evelyn.client.mod.modules.impl.render.HighLight;
import Evelyn.client.mod.modules.impl.render.NoRender;
import Evelyn.visual.module.LocalVisualModules;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.Field;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class MixinGameRenderer {
   @Unique
   private static int alienRenderGuard = 0;
   @Unique
   private static Field flower$irisImmediateBypass;
   @Unique
   private static boolean flower$irisImmediateBypassResolved;
   @Shadow
   @Final
   Minecraft minecraft;

   @Inject(method = "extractGui", at = @At("TAIL"))
   private void lateMenuGeometry(DeltaTracker tracker, boolean renderLevel, boolean resourcesLoaded, CallbackInfo ci) {
      if (resourcesLoaded) {
         GameRenderer renderer = (GameRenderer)(Object)this;
         GuiGraphicsExtractor graphics = new GuiGraphicsExtractor(this.minecraft, renderer.getGameRenderState().guiRenderState, 0, 0);
         ((LateMenuOverlay)this.minecraft).flowerExtractMenuOverlay(graphics);
      }
   }

   @Inject(method = "render", at = @At("TAIL"))
   private void lateMenuEffects(DeltaTracker tracker, boolean advanceGameTime, CallbackInfo ci) {
      ((LateMenuOverlay)this.minecraft).flowerRenderMenuOverlay();
   }

   @Unique
   private static boolean flower$beginIrisImmediateBypass() {
      if (!flower$irisImmediateBypassResolved) {
         flower$irisImmediateBypassResolved = true;

         try {
            Class<?> immediateState = Class.forName("net.irisshaders.iris.vertices.ImmediateState");
            flower$irisImmediateBypass = immediateState.getField("bypass");
         } catch (ReflectiveOperationException | LinkageError ignored) {
            flower$irisImmediateBypass = null;
         }
      }

      if (flower$irisImmediateBypass == null) {
         return false;
      }

      try {
         boolean previous = flower$irisImmediateBypass.getBoolean(null);
         flower$irisImmediateBypass.setBoolean(null, true);
         return previous;
      } catch (IllegalAccessException ignored) {
         flower$irisImmediateBypass = null;
         return false;
      }
   }

   @Unique
   private static void flower$endIrisImmediateBypass(boolean previous) {
      if (flower$irisImmediateBypass != null) {
         try {
            flower$irisImmediateBypass.setBoolean(null, previous);
         } catch (IllegalAccessException ignored) {
            flower$irisImmediateBypass = null;
         }
      }
   }

   @Inject(method = "displayItemActivation", at = @At("HEAD"), cancellable = true)
   private void onShowFloatingItem(ItemStack floatingItem, CallbackInfo info) {
      if (floatingItem.getItem() == Items.TOTEM_OF_UNDYING && NoRender.INSTANCE != null && NoRender.INSTANCE.isOn() && NoRender.INSTANCE.totem.getValue()) {
         info.cancel();
      }
   }

   @Redirect(method = "renderLevel", at = @At(value = "INVOKE", target = "Ljava/lang/Math;max(FF)F"))
   private float flower$portalAndNauseaIntensity(float first, float second) {
      return NoRender.INSTANCE != null && NoRender.INSTANCE.isOn() && NoRender.INSTANCE.nausea.getValue() ? 0.0F : Math.max(first, second);
   }

   @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
   private void tiltViewWhenHurtHook(CameraRenderState cameraState, PoseStack matrices, CallbackInfo ci) {
      if (NoRender.INSTANCE != null && NoRender.INSTANCE.isOn() && NoRender.INSTANCE.hurtCam.getValue()) {
         ci.cancel();
      }
   }

   @Inject(method = "shouldRenderBlockOutline", at = @At("HEAD"), cancellable = true)
   public void hookOutline(CallbackInfoReturnable<Boolean> cir) {
      if (HighLight.INSTANCE != null && HighLight.INSTANCE.isOn()) {
         cir.setReturnValue(false);
      }
   }

   @Inject(
      method = "renderLevel",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/renderer/state/level/CameraRenderState;Lorg/joml/Matrix4fc;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lorg/joml/Vector4f;ZLnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;)V",
         shift = Shift.AFTER
      ),
      order = 900
   )
   private void renderInsanityWorldHook(DeltaTracker tickCounter, CallbackInfo ci) {
      if (FlowerClient.SHADER != null && Ambience.INSTANCE != null && Ambience.INSTANCE.shouldRenderInsanityShader()) {
         FlowerClient.SHADER.applyInsanityWorld();
      }
   }

   @Inject(
      method = "renderLevel",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/renderer/state/level/CameraRenderState;Lorg/joml/Matrix4fc;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lorg/joml/Vector4f;ZLnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;)V",
         shift = Shift.AFTER
      )
   )
   void render3dHook(DeltaTracker tickCounter, CallbackInfo ci) {
      if (alienRenderGuard < 500) {
         alienRenderGuard++;
         if (alienRenderGuard == 380) {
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

                  if (!bad) {
                  }
               } catch (Throwable t) {
                  bad = true;
               }
            }
         }
      }

      if (!Module.nullCheck()) {
         CameraRenderState cameraState = this.minecraft.gameRenderer.getGameRenderState().levelRenderState.cameraRenderState;
         PoseStack matrices = new PoseStack();
         matrices.mulPose(cameraState.viewRotationMatrix);
         TextUtil.lastProjMat.set(cameraState.projectionMatrix);
         TextUtil.lastModMat.set(RenderSystem.getModelViewMatrix());
         TextUtil.lastWorldSpaceMatrix.set(matrices.last().pose());
         if (FlowerClient.FPS != null) {
            FlowerClient.FPS.record();
         }

         if (FlowerClient.MODULE != null) {
            boolean previousIrisBypass = flower$beginIrisImmediateBypass();

            try {
               ModuleManager moduleManager = FlowerClient.MODULE;
               CrystalChamsRendering.flush();
               moduleManager.render3D(matrices);
            } finally {
               flower$endIrisImmediateBypass(previousIrisBypass);
            }
         } else {
            CrystalChamsRendering.flush();
            LocalVisualModules.render3D(matrices, this.minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(true));
         }
      }
   }

   @Inject(method = "getNightVisionScale", at = @At("HEAD"), cancellable = true)
   private static void getNightVisionStrengthHook(LivingEntity entity, float tickDelta, CallbackInfoReturnable<Float> cir) {
      MobEffectInstance statusEffectInstance = entity.getEffect(MobEffects.NIGHT_VISION);
      if (statusEffectInstance == null) {
         cir.setReturnValue(1.0F);
      }
   }

   @Inject(method = "renderLevel", at = @At("TAIL"))
   public void postRender3dHook(DeltaTracker tickCounter, CallbackInfo ci) {
      if (FlowerClient.SHADER != null) {
         FlowerClient.SHADER.renderShaders();
         if (ShaderModule.INSTANCE != null) {
            ShaderModule.INSTANCE.renderHands();
         }
      }
   }

   @Inject(method = "render", at = @At("TAIL"))
   private void flower$endOverlayFrame(DeltaTracker delta, boolean tick, CallbackInfo callback) {
      WorldDrawing.endFrame();
      NativePostEffect.endFrameAll();
      NativeSurfaceProgram.endFrameAll();
   }

   @Inject(method = "close", at = @At("HEAD"))
   private void flower$closePostEffects(CallbackInfo info) {
      CrystalChamsRendering.close();
      NativePostEffect.invalidateAll();
      NativeSurfaceProgram.invalidateAll();
      GuiBlurTarget.close();
   }
}
