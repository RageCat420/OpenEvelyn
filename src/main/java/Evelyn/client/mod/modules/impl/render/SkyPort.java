package Evelyn.client.mod.modules.impl.render;

import Evelyn.client.api.utils.render.NativeCompositor;
import Evelyn.client.api.utils.render.NativePostEffect;
import Evelyn.client.api.utils.render.RenderTargetScope;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import java.awt.Color;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import org.joml.Vector3fc;

public final class SkyPort {
   public static BooleanSetting skyCamera;
   public static BooleanSetting localScreen;
   private static final Map<String, NativePostEffect> EFFECTS = new HashMap<>();
   private static final Set<String> BROKEN = new HashSet<>();
   private static TextureTarget capture;
   private static long lastNanos;
   private static double time;
   private static double realTime;

   private SkyPort() {
   }

   public static void install(Ambience ambience) {
      skyCamera = ambience.add(new BooleanSetting("SkyCamera", true, new SkyPort.Visible(ambience, false)));
      localScreen = ambience.add(new BooleanSetting("LocalFollowScreen", false, new SkyPort.Visible(ambience, true)));
   }

   static int spaceStyle(Ambience.SkyMode skyMode) {
      return switch (skyMode) {
         case Galaxy -> 0;
         case Supernova -> 1;
         case Eclipse -> 2;
         case Interstellar -> 3;
         default -> -1;
      };
   }

   static String effectFor(Ambience.SkyMode skyMode) {
      if (skyMode == Ambience.SkyMode.BlackHole) {
         return "sky_black_hole";
      } else if (skyMode == Ambience.SkyMode.Dusk) {
         return "sky_dusk_sky";
      } else if (spaceStyle(skyMode) >= 0) {
         return "sky_space";
      } else if (skyCamera == null || !skyCamera.getValue()) {
         return null;
      } else if (skyMode == Ambience.SkyMode.Cine) {
         return "sky_cine";
      } else if (skyMode == Ambience.SkyMode.Aurora) {
         return "sky_aurora";
      } else {
         return skyMode == Ambience.SkyMode.Local ? "sky_local" : null;
      }
   }

   public static boolean apply(Runnable action) {
      Ambience ambience = Ambience.INSTANCE;
      Minecraft client = Minecraft.getInstance();
      if (ambience != null && ambience.shouldRenderSkyShader() && client.level != null && client.player != null) {
         String text = effectFor(ambience.skyMode.getValue());
         if (text != null && !BROKEN.contains(text)) {
            RenderSystem.assertOnRenderThread();
            RenderTarget renderTarget2 = client.getMainRenderTarget();
            int targetWidth = Math.max(1, renderTarget2.width);
            int targetHeight = Math.max(1, renderTarget2.height);
            if (capture == null) {
               capture = new TextureTarget("Evelyn sky capture", targetWidth, targetHeight, true);
            } else if (capture.width != targetWidth || capture.height != targetHeight) {
               capture.resize(targetWidth, targetHeight);
            }

            RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(capture.getColorTexture(), -16777216, capture.getDepthTexture(), 1.0);

            try (RenderTargetScope renderTargetScope = new RenderTargetScope(capture)) {
               action.run();
            }

            try {
               NativePostEffect nativePostEffect = EFFECTS.get(text);
               if (nativePostEffect == null) {
                  nativePostEffect = NativePostEffect.of(text);
                  EFFECTS.put(text, nativePostEffect);
               }

               tick(ambience.skySpeed.getValueFloat());
               setUniforms(nativePostEffect, ambience, client, targetWidth, targetHeight);
               RenderTarget renderTarget = nativePostEffect.process(capture);
               NativeCompositor.copy(renderTarget, renderTarget2);
               return true;
            } catch (RuntimeException error) {
               BROKEN.add(text);
               System.err.println("[Evelyn] sky style " + text + " disabled: " + error);
               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static void tick(float speed) {
      long now = System.nanoTime();
      double deltaSeconds = lastNanos == 0L ? 0.0 : Math.max(0.0, Math.min(0.1, (now - lastNanos) / 1.0E9));
      lastNanos = now;
      realTime += deltaSeconds;
      time = time + deltaSeconds * Math.max(0.0F, Math.min(20.0F, speed)) * 0.8;
   }

   private static void setUniforms(NativePostEffect nativePostEffect, Ambience ambience, Minecraft client, int width, int height) {
      Color color2 = ambience.skyShaderColor.getValue();
      Color color3 = ambience.skyBackgroundColor.getValue();
      float tintRed = color2.getRed() / 255.0F;
      float tintGreen = color2.getGreen() / 255.0F;
      float tintBlue = color2.getBlue() / 255.0F;
      float tintAlpha = color2.getAlpha() / 255.0F;
      Camera camera = client.gameRenderer.getMainCamera();
      Vector3fc vector3fc3 = camera.forwardVector();
      Vector3fc vector3fc2 = camera.upVector();
      Vector3fc vector3fc = camera.leftVector();
      float focalLength = Math.abs(client.gameRenderer.getGameRenderState().levelRenderState.cameraRenderState.projectionMatrix.m11());
      if (!(focalLength > 0.01F) || !Float.isFinite(focalLength)) {
         focalLength = (float)(1.0 / Math.tan(Math.toRadians(Math.max(1.0F, camera.getFov())) * 0.5));
      }

      nativePostEffect.setUniformValue("u_Resolution", width, height);
      nativePostEffect.setUniformValue("resolution", width, height);
      int skyMode2 = spaceStyle(ambience.skyMode.getValue());
      nativePostEffect.setUniformValue("u_Style", Math.max(0, skyMode2));
      nativePostEffect.setUniformValue("u_Time", (float)(skyMode2 >= 0 ? time * 1.25 : time));
      nativePostEffect.setUniformValue("time", (float)time);
      nativePostEffect.setUniformValue("u_RealTime", (float)realTime);
      nativePostEffect.setUniformValue("mixFactor", tintAlpha);
      nativePostEffect.setUniformValue("u_Mix", tintAlpha);
      nativePostEffect.setUniformValue("u_Color", tintRed, tintGreen, tintBlue, 1.0F);
      nativePostEffect.setUniformValue("color", tintRed, tintGreen, tintBlue);
      nativePostEffect.setUniformValue("u_Tint", tintRed, tintGreen, tintBlue);
      nativePostEffect.setUniformValue("u_BackgroundColor", color3.getRed() / 255.0F, color3.getGreen() / 255.0F, color3.getBlue() / 255.0F, color3.getAlpha() / 255.0F);
      nativePostEffect.setUniformValue("u_Scale", 1.0F);
      nativePostEffect.setUniformValue("u_SkyMode", 1.0F);
      nativePostEffect.setUniformValue("u_Mouse", 0.0F, 0.0F);
      nativePostEffect.setUniformValue("u_Fixed", localScreen != null && localScreen.getValue() ? 0.0F : 1.0F);
      nativePostEffect.setUniformValue("u_Forward", vector3fc3.x(), vector3fc3.y(), vector3fc3.z());
      nativePostEffect.setUniformValue("u_Up", vector3fc2.x(), vector3fc2.y(), vector3fc2.z());
      nativePostEffect.setUniformValue("u_Left", vector3fc.x(), vector3fc.y(), vector3fc.z());
      nativePostEffect.setUniformValue("u_Focal", focalLength);
      nativePostEffect.setUniformValue("minAlpha", 0.0F);
      nativePostEffect.setUniformValue("radius", 1.0F);
      nativePostEffect.setUniformValue("quality", 1.0F);
      nativePostEffect.setUniformValue("divider", 1.0F);
      nativePostEffect.setUniformValue("maxSample", 1.0F);
   }

   public static final class Visible implements BooleanSupplier {
      private final Ambience ambience;
      private final boolean localOnly;

      public Visible(Ambience ambience2, boolean localScreenOnly) {
         this.ambience = ambience2;
         this.localOnly = localScreenOnly;
      }

      @Override
      public boolean getAsBoolean() {
         Ambience.SkyMode skyMode2 = this.ambience.skyMode.getValue();
         return this.localOnly
            ? skyMode2 == Ambience.SkyMode.Local && SkyPort.skyCamera != null && SkyPort.skyCamera.getValue()
            : skyMode2 == Ambience.SkyMode.Cine || skyMode2 == Ambience.SkyMode.Aurora || skyMode2 == Ambience.SkyMode.Local;
      }
   }
}
