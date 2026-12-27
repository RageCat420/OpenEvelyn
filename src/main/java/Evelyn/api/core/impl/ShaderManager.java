package Evelyn.api.core.impl;

import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.render.NativeCompositor;
import Evelyn.client.api.utils.render.NativeGuiPostState;
import Evelyn.client.api.utils.render.NativePostEffect;
import Evelyn.client.api.utils.render.NativeRectMask;
import Evelyn.client.api.utils.render.RenderTargetScope;
import Evelyn.client.core.impl.ShaderParams;
import Evelyn.client.mod.modules.impl.render.Ambience;
import Evelyn.client.mod.modules.impl.render.SkyPort;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import java.awt.Color;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;

public class ShaderManager implements Wrapper {
   static final Timer timer = new Timer();
   private static final List<ShaderManager.RenderTask> tasks = new ArrayList<>();
   public static NativePostEffect DEFAULT_OUTLINE;
   public static NativePostEffect PULSE_OUTLINE;
   public static NativePostEffect SMOKE_OUTLINE;
   public static NativePostEffect GRADIENT_OUTLINE;
   public static NativePostEffect SNOW_OUTLINE;
   public static NativePostEffect FLOW_OUTLINE;
   public static NativePostEffect RAINBOW_OUTLINE;
   public static NativePostEffect BLOOM_OUTLINE;
   public static NativePostEffect DEFAULT;
   public static NativePostEffect PULSE;
   public static NativePostEffect SMOKE;
   public static NativePostEffect GRADIENT;
   public static NativePostEffect SNOW;
   public static NativePostEffect FLOW;
   public static NativePostEffect RAINBOW;
   public static NativePostEffect CINE;
   public static NativePostEffect BLOOM;
   public static NativePostEffect CRYSTAL_GLOW;
   public static NativePostEffect NEON;
   public static NativePostEffect AURORA;
   public static NativePostEffect NEBULA;
   public static NativePostEffect SUNSET;
   public static NativePostEffect VORTEX;
   public static NativePostEffect WAVES;
   public static NativePostEffect CRYSTAL;
   public static NativePostEffect LOCAL;
   public static NativePostEffect INSANITY;
   public float time = 0.0F;
   private ShaderManager.MyFramebuffer shaderBuffer;

   public void renderShader(Runnable runnable, ShaderManager.Shader mode) {
      tasks.add(new ShaderManager.RenderTask(runnable, mode));
   }

   public void renderShaders() {
      tasks.forEach(t -> this.applyShader(t.task(), t.shader()));
      tasks.clear();
   }

   public void applyShaderRects(List<float[]> rects, ShaderManager.Shader mode, Matrix3x2fc matrices, ShaderParams customParams) {
      if (!this.fullNullCheck() && !rects.isEmpty()) {
         NativePostEffect effect = this.getShader(mode);
         this.setupShaderWithParams(mode, effect, customParams, false);
         Map<String, float[]> parameters = effect.snapshot();
         Matrix3x2f pose = new Matrix3x2f(matrices);
         int width = mc.getWindow().getGuiScaledWidth();
         int height = mc.getWindow().getGuiScaledHeight();
         float[] vertices = NativeRectMask.vertices(rects, pose, width, height);
         NativeGuiPostState.submit(0, 0, width, height, new Matrix3x2f(), () -> {
            this.ensureCaptureBuffer();
            NativeRectMask.draw(this.shaderBuffer, vertices);
            return effect.process(Map.of("bufIn", this.shaderBuffer), parameters);
         }, true);
      }
   }

   public void applyShaderRects(List<float[]> rects, ShaderManager.Shader mode, Matrix3x2fc matrices) {
      this.applyShaderRects(rects, mode, matrices, ShaderParams.defaults());
   }

   public void applyShader(Runnable runnable, ShaderManager.Shader mode) {
      this.applyShader(runnable, mode, null);
   }

   public void applyShader(Runnable runnable, ShaderManager.Shader mode, ShaderParams customParams) {
      if (!this.fullNullCheck()) {
         RenderSystem.assertOnRenderThread();
         this.ensureCaptureBuffer();
         NativePostEffect effect = this.getShader(mode);
         this.setupShaderWithParams(mode, effect, customParams == null ? ShaderParams.defaults() : customParams, false);
         RenderSystem.getDevice()
            .createCommandEncoder()
            .clearColorAndDepthTextures(
               this.shaderBuffer.getColorTexture(), 0, this.shaderBuffer.getDepthTexture(), 1.0
            );

         try (RenderTargetScope capture = new RenderTargetScope(this.shaderBuffer)) {
            runnable.run();
            mc.renderBuffers().bufferSource().endBatch();
         }

         RenderTarget output = effect.process(this.shaderBuffer);
         NativeCompositor.overlay(output, RenderTargetScope.color(), true);
      }
   }

   public void applyCrystalGlow(Runnable mask, float radius) {
      this.applyCrystalGlow(mask, radius, 1.0F);
   }

   public void applyCrystalGlow(Runnable mask, float radius, float strength) {
      this.applyCrystalGlow(mask, radius, strength, false);
   }

   public void applyCrystalGlow(Runnable mask, float radius, float strength, boolean preserveWorldDepth) {
      if (!this.fullNullCheck()) {
         RenderSystem.assertOnRenderThread();
         this.ensureCaptureBuffer();
         CRYSTAL_GLOW.setUniformValue("BlurRadius", Math.max(1.0F, Math.min(radius, 16.0F)));
         CRYSTAL_GLOW.setUniformValue("GlowStrength", Math.max(0.0F, strength));
         RenderSystem.getDevice()
            .createCommandEncoder()
            .clearColorAndDepthTextures(
               this.shaderBuffer.getColorTexture(), 0, this.shaderBuffer.getDepthTexture(), 1.0
            );
         if (preserveWorldDepth && RenderTargetScope.depth() != null) {
            RenderSystem.getDevice()
               .createCommandEncoder()
               .copyTextureToTexture(
                  RenderTargetScope.depth().texture(), this.shaderBuffer.getDepthTexture(), 0, 0, 0, 0, 0, this.shaderBuffer.width, this.shaderBuffer.height
               );
         }

         try (RenderTargetScope capture = new RenderTargetScope(this.shaderBuffer)) {
            mask.run();
            mc.renderBuffers().bufferSource().endBatch();
         }

         NativeCompositor.overlay(CRYSTAL_GLOW.process(this.shaderBuffer), RenderTargetScope.color(), true);
      }
   }

   public NativePostEffect getShader(@NotNull ShaderManager.Shader mode) {
      return switch (mode) {
         case Pulse -> PULSE;
         case Smoke -> SMOKE;
         case Gradient -> GRADIENT;
         case Snow -> SNOW;
         case Flow -> FLOW;
         case Rainbow -> RAINBOW;
         case Cine -> CINE;
         case Bloom -> BLOOM;
         case Neon -> NEON;
         case Aurora -> AURORA;
         case Nebula -> NEBULA;
         case Sunset -> SUNSET;
         case Vortex -> VORTEX;
         case Waves -> WAVES;
         case Crystal -> CRYSTAL;
         case Local -> LOCAL;
         case Insanity -> INSANITY;
         default -> DEFAULT;
      };
   }

   public NativePostEffect getShaderOutline(@NotNull ShaderManager.Shader mode) {
      return switch (mode) {
         case Pulse -> PULSE_OUTLINE;
         case Smoke -> SMOKE_OUTLINE;
         case Gradient -> GRADIENT_OUTLINE;
         case Snow -> SNOW_OUTLINE;
         case Flow -> FLOW_OUTLINE;
         case Rainbow -> RAINBOW_OUTLINE;
         default -> DEFAULT_OUTLINE;
         case Bloom -> BLOOM_OUTLINE;
      };
   }

   public void setupShader(ShaderManager.Shader shader, NativePostEffect effect) {
      this.setupShaderWithParams(shader, effect, ShaderParams.defaults(), false);
   }

   public void setupShaderWithCustomParams(ShaderManager.Shader shader, NativePostEffect effect, ShaderParams params) {
      this.setupShaderWithParams(shader, effect, params, false);
   }

   public void applySky(Runnable runnable) {
      if (!SkyPort.apply(runnable)) {
         Ambience module = Ambience.INSTANCE;
         if (module != null && module.shouldRenderSkyShader() && !this.fullNullCheck()) {
            this.ensureCaptureBuffer();
            ShaderManager.Shader mode = module.getSkyShader();
            if (mode == null) {
               mode = ShaderManager.Shader.Flow;
            }

            NativePostEffect effect = this.getShader(mode);
            this.setupSkyShader(mode, effect, module);
            RenderSystem.getDevice()
               .createCommandEncoder()
               .clearColorAndDepthTextures(
                  this.shaderBuffer.getColorTexture(), -16777216, this.shaderBuffer.getDepthTexture(), 1.0
               );

            try (RenderTargetScope capture = new RenderTargetScope(this.shaderBuffer)) {
               runnable.run();
            }

            RenderTarget output = effect.process(this.shaderBuffer);
            NativeCompositor.copy(output, mc.getMainRenderTarget());
         }
      }
   }

   public void applyInsanityWorld() {
      Ambience module = Ambience.INSTANCE;
      if (module != null && module.shouldRenderInsanityShader() && !this.fullNullCheck()) {
         this.time = (float)timer.getMs() / 5.0F * module.skySpeed.getValueFloat() * 0.004F;
         this.setupInsanityShader(INSANITY, module);
         RenderTarget output = INSANITY.process(mc.getMainRenderTarget());
         NativeCompositor.copy(output, mc.getMainRenderTarget());
      }
   }

   private void setupSkyShader(ShaderManager.Shader shader, NativePostEffect effect, Ambience module) {
      if (module != null) {
         Color color = module.skyShaderColor.getValue();
         Color background = module.skyBackgroundColor.getValue();
         this.time = (float)timer.getMs() / 5.0F * module.skySpeed.getValueFloat() * 0.004F;
         float alpha = color.getAlpha() / 255.0F;
         if (shader == ShaderManager.Shader.Cine) {
            effect.setUniformValue("mixFactor", alpha);
            effect.setUniformValue(
               "u_Color",
               color.getRed() / 255.0F,
               color.getGreen() / 255.0F,
               color.getBlue() / 255.0F,
               1.0F
            );
            effect.setUniformValue("u_Resolution", mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
            effect.setUniformValue("u_Mouse", 0.0F, 0.0F);
            effect.setUniformValue("u_Scale", 1.0F);
            effect.setUniformValue("u_Time", this.time);
         } else if (shader == ShaderManager.Shader.Aurora) {
            effect.setUniformValue("mixFactor", alpha);
            effect.setUniformValue(
               "u_Color",
               color.getRed() / 255.0F,
               color.getGreen() / 255.0F,
               color.getBlue() / 255.0F,
               1.0F
            );
            effect.setUniformValue("u_Resolution", mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
            effect.setUniformValue("u_Mouse", 0.0F, 0.0F);
            effect.setUniformValue("u_Scale", 1.0F);
            effect.setUniformValue("u_Time", this.time);
         } else if (shader == ShaderManager.Shader.Local) {
            effect.setUniformValue("mixFactor", alpha);
            effect.setUniformValue(
               "u_Color",
               color.getRed() / 255.0F,
               color.getGreen() / 255.0F,
               color.getBlue() / 255.0F,
               1.0F
            );
            effect.setUniformValue(
               "u_BackgroundColor",
               background.getRed() / 255.0F,
               background.getGreen() / 255.0F,
               background.getBlue() / 255.0F,
               background.getAlpha() / 255.0F
            );
            effect.setUniformValue("u_Resolution", mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
            effect.setUniformValue("u_Mouse", 0.0F, 0.0F);
            effect.setUniformValue("u_Scale", 1.0F);
            effect.setUniformValue("u_Time", this.time);
         } else if (shader == ShaderManager.Shader.Insanity) {
            this.setupInsanityShader(effect, module);
         }
      }
   }

   private void setupInsanityShader(NativePostEffect effect, Ambience module) {
      if (effect != null && module != null) {
         Color tint = module.insanityTint.getValue();
         Color horizon = module.insanityHorizon.getValue();
         Color cloud = module.insanityCloud.getValue();
         effect.setUniformValue("u_Resolution", mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
         effect.setUniformValue(
            "u_Tint",
            tint.getRed() / 255.0F,
            tint.getGreen() / 255.0F,
            tint.getBlue() / 255.0F
         );
         effect.setUniformValue(
            "u_Horizon",
            horizon.getRed() / 255.0F,
            horizon.getGreen() / 255.0F,
            horizon.getBlue() / 255.0F
         );
         effect.setUniformValue(
            "u_Cloud",
            cloud.getRed() / 255.0F,
            cloud.getGreen() / 255.0F,
            cloud.getBlue() / 255.0F
         );
         effect.setUniformValue("u_Intensity", module.insanityIntensity.getValueFloat());
         effect.setUniformValue("u_Desaturation", module.insanityDesaturation.getValueFloat());
         effect.setUniformValue("u_Contrast", module.insanityContrast.getValueFloat());
         effect.setUniformValue("u_Noise", module.insanityNoise.getValueFloat());
         effect.setUniformValue("u_Vignette", module.insanityVignette.getValueFloat());
         effect.setUniformValue("u_Distortion", module.insanityDistortion.getValueFloat());
         effect.setUniformValue("u_Pulse", module.insanityPulse.getValueFloat());
         effect.setUniformValue("u_Time", this.time);
      }
   }

   private void setupShaderWithParams(ShaderManager.Shader shader, NativePostEffect effect, ShaderParams p, boolean skyMode) {
      if (p != null) {
         Color color = p.getFillColor();
         this.time = (float)timer.getMs() / 5.0F * p.getSpeed() * 0.004F;
         if (shader == ShaderManager.Shader.Rainbow) {
            effect.setUniformValue("alpha2", color.getAlpha() / 255.0F);
            effect.setUniformValue("radius", p.getRadius());
            effect.setUniformValue("quality", p.getSmoothness());
            effect.setUniformValue("divider", p.getDivider());
            effect.setUniformValue("maxSample", p.getMaxSample());
            effect.setUniformValue("resolution", mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
            effect.setUniformValue("time", this.time);
         } else if (shader == ShaderManager.Shader.Gradient) {
            effect.setUniformValue("alpha2", color.getAlpha() / 255.0F);
            effect.setUniformValue(
               "rgb",
               p.getSmoke1().getRed() / 255.0F,
               p.getSmoke1().getGreen() / 255.0F,
               p.getSmoke1().getBlue() / 255.0F
            );
            effect.setUniformValue(
               "rgb1",
               p.getSmoke2().getRed() / 255.0F,
               p.getSmoke2().getGreen() / 255.0F,
               p.getSmoke2().getBlue() / 255.0F
            );
            effect.setUniformValue(
               "rgb2",
               p.getSmoke3().getRed() / 255.0F,
               p.getSmoke3().getGreen() / 255.0F,
               p.getSmoke3().getBlue() / 255.0F
            );
            effect.setUniformValue(
               "rgb3",
               p.getSmoke4().getRed() / 255.0F,
               p.getSmoke4().getGreen() / 255.0F,
               p.getSmoke4().getBlue() / 255.0F
            );
            effect.setUniformValue("step", p.getStep() * 300.0F);
            effect.setUniformValue("radius", p.getRadius());
            effect.setUniformValue("quality", p.getSmoothness());
            effect.setUniformValue("divider", p.getDivider());
            effect.setUniformValue("maxSample", p.getMaxSample());
            effect.setUniformValue("resolution", mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
            effect.setUniformValue("time", this.time * 300.0F);
         } else if (shader == ShaderManager.Shader.Smoke) {
            effect.setUniformValue("alpha1", color.getAlpha() / 255.0F);
            effect.setUniformValue("radius", p.getRadius());
            effect.setUniformValue("quality", p.getSmoothness());
            effect.setUniformValue("divider", p.getDivider());
            effect.setUniformValue("maxSample", p.getMaxSample());
            effect.setUniformValue(
               "first",
               p.getSmoke1().getRed() / 255.0F,
               p.getSmoke1().getGreen() / 255.0F,
               p.getSmoke1().getBlue() / 255.0F,
               p.getSmoke1().getAlpha() / 255.0F
            );
            effect.setUniformValue(
               "second",
               p.getSmoke2().getRed() / 255.0F,
               p.getSmoke2().getGreen() / 255.0F,
               p.getSmoke2().getBlue() / 255.0F
            );
            effect.setUniformValue(
               "third",
               p.getSmoke3().getRed() / 255.0F,
               p.getSmoke3().getGreen() / 255.0F,
               p.getSmoke3().getBlue() / 255.0F
            );
            effect.setUniformValue("oct", p.getOctaves());
            effect.setUniformValue("resolution", mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
            effect.setUniformValue("time", this.time);
         } else if (shader == ShaderManager.Shader.Solid) {
            effect.setUniformValue("mixFactor", color.getAlpha() / 255.0F);
            effect.setUniformValue("minAlpha", p.getAlpha() / 255.0F);
            effect.setUniformValue("radius", p.getRadius());
            effect.setUniformValue("quality", p.getSmoothness());
            effect.setUniformValue("divider", p.getDivider());
            effect.setUniformValue("maxSample", p.getMaxSample());
            effect.setUniformValue(
               "color",
               color.getRed() / 255.0F,
               color.getGreen() / 255.0F,
               color.getBlue() / 255.0F
            );
            effect.setUniformValue("resolution", mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
         } else if (shader == ShaderManager.Shader.Pulse) {
            effect.setUniformValue("mixFactor", color.getAlpha() / 255.0F);
            effect.setUniformValue("minAlpha", p.getAlpha() / 255.0F);
            effect.setUniformValue("radius", p.getRadius());
            effect.setUniformValue("quality", p.getSmoothness());
            effect.setUniformValue("divider", p.getDivider());
            effect.setUniformValue("maxSample", p.getMaxSample());
            effect.setUniformValue(
               "color",
               color.getRed() / 255.0F,
               color.getGreen() / 255.0F,
               color.getBlue() / 255.0F
            );
            Color pulse = p.getPulseColor();
            effect.setUniformValue(
               "color2",
               pulse.getRed() / 255.0F,
               pulse.getGreen() / 255.0F,
               pulse.getBlue() / 255.0F
            );
            effect.setUniformValue("time", this.time);
            effect.setUniformValue("size", p.getPulseSpeed());
            effect.setUniformValue("resolution", mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
         } else if (shader == ShaderManager.Shader.Snow) {
            effect.setUniformValue(
               "color",
               color.getRed() / 255.0F,
               color.getGreen() / 255.0F,
               color.getBlue() / 255.0F,
               color.getAlpha() / 255.0F
            );
            effect.setUniformValue("radius", p.getRadius());
            effect.setUniformValue("quality", p.getSmoothness());
            effect.setUniformValue("divider", p.getDivider());
            effect.setUniformValue("maxSample", p.getMaxSample());
            effect.setUniformValue("resolution", mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
            effect.setUniformValue("time", this.time);
         } else if (shader == ShaderManager.Shader.Flow) {
            effect.setUniformValue("mixFactor", color.getAlpha() / 255.0F);
            effect.setUniformValue("radius", p.getRadius());
            effect.setUniformValue("quality", p.getSmoothness());
            effect.setUniformValue("divider", p.getDivider());
            effect.setUniformValue("maxSample", p.getMaxSample());
            effect.setUniformValue("resolution", mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
            effect.setUniformValue("time", this.time);
         } else if (shader == ShaderManager.Shader.Cine) {
            effect.setUniformValue("mixFactor", color.getAlpha() / 255.0F);
            effect.setUniformValue(
               "u_Color",
               color.getRed() / 255.0F,
               color.getGreen() / 255.0F,
               color.getBlue() / 255.0F,
               1.0F
            );
            effect.setUniformValue("u_Resolution", mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
            if (skyMode) {
               effect.setUniformValue("u_Mouse", 0.0F, 0.0F);
               effect.setUniformValue("u_Scale", 1.0F);
            }

            effect.setUniformValue("u_Time", this.time);
         } else if (shader == ShaderManager.Shader.Bloom) {
            RenderTarget framebuffer = mc.getMainRenderTarget();
            effect.setUniformValue("resolution", Math.max(framebuffer.width, 1), Math.max(framebuffer.height, 1));
            effect.setUniformValue("u_Width", Math.max(1, Math.round(p.getRadius())));
            effect.setUniformValue("u_FastLines", 0.0F);
            effect.setUniformValue("u_ShapeMode", p.isOuterGlowOnly() ? 0.0F : 2.0F);
            effect.setUniformValue("u_OuterOnly", p.isOuterGlowOnly() ? 1.0F : 0.0F);
            effect.setUniformValue("u_GlowMultiplier", p.getSmoothness());
            effect.setUniformValue("u_GlowQuality", (int)p.getMaxSample());
            effect.setUniformValue(
               "u_FillColor",
               color.getRed() / 255.0F,
               color.getGreen() / 255.0F,
               color.getBlue() / 255.0F,
               color.getAlpha() / 255.0F
            );
            effect.setUniformValue(
               "u_OutlineColor",
               color.getRed() / 255.0F,
               color.getGreen() / 255.0F,
               color.getBlue() / 255.0F,
               color.getAlpha() / 255.0F
            );
         } else if (shader == ShaderManager.Shader.Neon) {
            effect.setUniformValue(
               "color",
               color.getRed() / 255.0F,
               color.getGreen() / 255.0F,
               color.getBlue() / 255.0F
            );
            effect.setUniformValue("bodyAlpha", color.getAlpha() / 255.0F);
            effect.setUniformValue("glowAlpha", p.getAlpha() / 255.0F);
            effect.setUniformValue("radius", p.getRadius());
            effect.setUniformValue("softness", p.getSmoothness());
         } else if (shader == ShaderManager.Shader.Insanity) {
            this.setupInsanityShader(effect, Ambience.INSTANCE);
         } else if (shader == ShaderManager.Shader.Aurora
            || shader == ShaderManager.Shader.Nebula
            || shader == ShaderManager.Shader.Sunset
            || shader == ShaderManager.Shader.Vortex
            || shader == ShaderManager.Shader.Waves
            || shader == ShaderManager.Shader.Crystal
            || shader == ShaderManager.Shader.Local) {
            effect.setUniformValue("mixFactor", color.getAlpha() / 255.0F);
            effect.setUniformValue("minAlpha", p.getAlpha() / 255.0F);
            effect.setUniformValue("radius", p.getRadius());
            effect.setUniformValue("quality", p.getSmoothness());
            effect.setUniformValue("divider", p.getDivider());
            effect.setUniformValue("maxSample", p.getMaxSample());
            effect.setUniformValue(
               "color",
               color.getRed() / 255.0F,
               color.getGreen() / 255.0F,
               color.getBlue() / 255.0F
            );
            effect.setUniformValue("resolution", mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
            effect.setUniformValue("time", this.time);
         }
      }
   }

   public void reloadShaders() {
      Set<NativePostEffect> previous = Collections.newSetFromMap(new IdentityHashMap<>());

      for (Field field : ShaderManager.class.getDeclaredFields()) {
         if (field.getType() == NativePostEffect.class) {
            try {
               NativePostEffect effect = (NativePostEffect)field.get(null);
               if (effect != null) {
                  previous.add(effect);
               }
            } catch (IllegalAccessException e) {
               throw new IllegalStateException(e);
            }
         }
      }

      previous.forEach(NativePostEffect::close);
      DEFAULT = NativePostEffect.of("outline");
      PULSE = NativePostEffect.of("pulse");
      SMOKE = NativePostEffect.of("smoke");
      GRADIENT = NativePostEffect.of("gradient");
      SNOW = NativePostEffect.of("snow");
      FLOW = NativePostEffect.of("flow");
      RAINBOW = NativePostEffect.of("rainbow");
      CINE = NativePostEffect.of("cine");
      BLOOM = NativePostEffect.of("bloom");
      CRYSTAL_GLOW = NativePostEffect.of("flower_chams_glow");
      NEON = NativePostEffect.of("neon");
      AURORA = NativePostEffect.of("aurora");
      NEBULA = NativePostEffect.of("nebula");
      SUNSET = NativePostEffect.of("sunset");
      VORTEX = NativePostEffect.of("vortex");
      WAVES = NativePostEffect.of("waves");
      CRYSTAL = NativePostEffect.of("crystal");
      LOCAL = NativePostEffect.of("local");
      INSANITY = NativePostEffect.of("insanity");
      DEFAULT_OUTLINE = NativePostEffect.of("outline");
      PULSE_OUTLINE = NativePostEffect.of("pulse");
      SMOKE_OUTLINE = NativePostEffect.of("smoke");
      GRADIENT_OUTLINE = NativePostEffect.of("gradient");
      SNOW_OUTLINE = NativePostEffect.of("snow");
      FLOW_OUTLINE = NativePostEffect.of("flow");
      RAINBOW_OUTLINE = NativePostEffect.of("rainbow");
      BLOOM_OUTLINE = NativePostEffect.of("bloom");
   }

   public boolean fullNullCheck() {
      if (mc.getMainRenderTarget() == null) {
         return true;
      }

      if (DEFAULT == null) {
         this.reloadShaders();
      }

      return false;
   }

   private void ensureCaptureBuffer() {
      RenderTarget main = mc.getMainRenderTarget();
      if (this.shaderBuffer == null) {
         this.shaderBuffer = new ShaderManager.MyFramebuffer(main.width, main.height);
      } else if (this.shaderBuffer.width != main.width || this.shaderBuffer.height != main.height) {
         this.shaderBuffer.resize(main.width, main.height);
      }
   }

   public static class MyFramebuffer extends RenderTarget {
      public MyFramebuffer(int width, int height) {
         super("FlowerClient shader capture", true);
         RenderSystem.assertOnRenderThread();
         this.createBuffers(Math.max(width, 1), Math.max(height, 1));
      }
   }

   public record RenderTask(Runnable task, ShaderManager.Shader shader) {
   }

   public enum Shader {
      Solid,
      Pulse,
      Smoke,
      Gradient,
      Snow,
      Flow,
      Rainbow,
      Cine,
      Bloom,
      Neon,
      Aurora,
      Nebula,
      Sunset,
      Vortex,
      Waves,
      Crystal,
      Local,
      Insanity;
   }
}
