package Evelyn.client.mod.modules.impl.render;

import Evelyn.api.core.impl.ShaderManager;
import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.PreRender2DEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.awt.Color;

public class Ambience extends Module {
   public static Ambience INSTANCE;
   public final ColorSetting filter = this.add(new ColorSetting("Filter", new Color(255, 255, 255, 20)).injectBoolean(false));
   public final ColorSetting worldColor = this.add(new ColorSetting("WorldColor", new Color(-1, true)).injectBoolean(true));
   public final BooleanSetting customTime = this.add(new BooleanSetting("CustomTime", false).setParent());
   public final SliderSetting time = this.add(new SliderSetting("Time", 0, 0, 24000, this.customTime::isOpen));
   public final ColorSetting fog = this.add(new ColorSetting("FogColor", new Color(13401557)).injectBoolean(false));
   public final ColorSetting sky = this.add(new ColorSetting("SkyColor", new Color(0)).injectBoolean(false));
   public final ColorSetting cloud = this.add(new ColorSetting("CloudColor", new Color(0)).injectBoolean(false));
   public final ColorSetting dimensionColor = this.add(new ColorSetting("DimensionColor", new Color(0)).injectBoolean(false));
   public final EnumSetting<Ambience.SkyMode> skyMode = this.add(new EnumSetting<>("SkyMode", Ambience.SkyMode.Off));
   public final SliderSetting skySpeed = this.add(
      new SliderSetting(
         "SkySpeed",
         4.0,
         0.0,
         20.0,
         0.1,
         () -> this.skyMode.getValue() != Ambience.SkyMode.Off
      )
   );
   public final ColorSetting skyShaderColor = this.add(
      new ColorSetting(
         "SkyShaderColor",
         new Color(255, 255, 255, 200),
         () -> this.skyMode.getValue() != Ambience.SkyMode.Off && this.skyMode.getValue() != Ambience.SkyMode.Insanity
      )
   );
   public final ColorSetting skyBackgroundColor = this.add(
      new ColorSetting("SkyBackground", new Color(16, 24, 48, 255), () -> this.skyMode.getValue() == Ambience.SkyMode.Local)
   );
   public final ColorSetting insanityTint = this.add(new ColorSetting("InsanityTint", new Color(92, 39, 47, 255), this::isInsanityMode));
   public final ColorSetting insanityHorizon = this.add(new ColorSetting("InsanityHorizon", new Color(118, 67, 61, 255), this::isInsanityMode));
   public final ColorSetting insanityCloud = this.add(new ColorSetting("InsanityCloud", new Color(20, 16, 23, 255), this::isInsanityMode));
   public final SliderSetting insanityIntensity = this.add(
      new SliderSetting(
         "InsanityIntensity",
         0.85,
         0.0,
         1.0,
         0.01,
         this::isInsanityMode
      )
   );
   public final SliderSetting insanityDesaturation = this.add(
      new SliderSetting(
         "InsanityDesaturation",
         0.68,
         0.0,
         1.0,
         0.01,
         this::isInsanityMode
      )
   );
   public final SliderSetting insanityContrast = this.add(
      new SliderSetting(
         "InsanityContrast",
         1.25,
         0.5,
         2.0,
         0.01,
         this::isInsanityMode
      )
   );
   public final SliderSetting insanityNoise = this.add(
      new SliderSetting(
         "InsanityNoise",
         0.0,
         0.0,
         1.0,
         0.01,
         this::isInsanityMode
      )
   );
   public final SliderSetting insanityVignette = this.add(
      new SliderSetting(
         "InsanityVignette",
         0.0,
         0.0,
         1.0,
         0.01,
         this::isInsanityMode
      )
   );
   public final SliderSetting insanityDistortion = this.add(
      new SliderSetting(
         "InsanityDistortion",
         0.0,
         0.0,
         1.0,
         0.01,
         this::isInsanityMode
      )
   );
   public final SliderSetting insanityPulse = this.add(
      new SliderSetting(
         "InsanityPulse",
         0.0,
         0.0,
         1.0,
         0.01,
         this::isInsanityMode
      )
   );
   public final BooleanSetting insanityFog = this.add(new BooleanSetting("InsanityFog", true, this::isInsanityMode));
   public final ColorSetting insanityFogColor = this.add(
      new ColorSetting("InsanityFogColor", new Color(46, 33, 38, 255), () -> this.isInsanityMode() && this.insanityFog.getValue())
   );
   public final SliderSetting insanityFogStart = this.add(
      new SliderSetting(
         "InsanityFogStart",
         18.0,
         0.0,
         256.0,
         1.0,
         () -> this.isInsanityMode() && this.insanityFog.getValue()
      )
   );
   public final SliderSetting insanityFogEnd = this.add(
      new SliderSetting(
         "InsanityFogEnd",
         120.0,
         1.0,
         512.0,
         1.0,
         () -> this.isInsanityMode() && this.insanityFog.getValue()
      )
   );
   public final BooleanSetting fogDistance = this.add(new BooleanSetting("FogDistance", false).setParent());
   public final SliderSetting fogStart = this.add(new SliderSetting("FogStart", 50, 0, 1000, this.fogDistance::isOpen));
   public final SliderSetting fogEnd = this.add(new SliderSetting("FogEnd", 100, 0, 1000, this.fogDistance::isOpen));
   public final BooleanSetting fullBright = this.add(new BooleanSetting("FullBright", false));
   public final BooleanSetting customLuminance = this.add(new BooleanSetting("CustomLuminance", false).setParent().injectTask(() -> {
      if (!nullCheck()) {
         mc.levelRenderer.allChanged();
      }
   }));
   public final SliderSetting luminance = this.add(new SliderSetting("Luminance", 15, 0, 15, this.customLuminance::isOpen).injectTask(() -> {
      if (!nullCheck() && this.customLuminance.getValue()) {
         mc.levelRenderer.allChanged();
      }
   }));
   public final BooleanSetting customWeather = this.add(new BooleanSetting("CustomWeather", false).setParent());
   public final EnumSetting<Ambience.WeatherType> weatherType = this.add(
      new EnumSetting<>("WeatherType", Ambience.WeatherType.CLEAR, this.customWeather::isOpen)
   );
   public final SliderSetting weatherIntensity = this.add(
      new SliderSetting(
         "Intensity",
         1.0,
         0.0,
         1.0,
         () -> this.customWeather.isOpen() && this.weatherType.getValue() != Ambience.WeatherType.CLEAR
      )
   );
   public final BooleanSetting weatherPenetrate = this.add(
      new BooleanSetting("Penetrate", false, () -> this.customWeather.isOpen() && this.weatherType.getValue() != Ambience.WeatherType.CLEAR)
   );
   private float savedRainLevel;
   private float savedThunderLevel;

   public Ambience() {
      super("Ambience", "Custom ambience", Module.Category.Render);
      this.setChinese("自定义环境");
      INSTANCE = this;
      SkyPort.install(this);
   }

   @EventListener
   public void onRender2D(PreRender2DEvent event) {
      if (this.filter.booleanValue) {
         event.drawContext.fill(0, 0, mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight(), this.filter.getValue().getRGB());
      }
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (this.customWeather.getValue() && !nullCheck()) {
         this.applyWeather();
      }
   }

   @Override
   public void onEnable() {
      if (!nullCheck()) {
         this.savedRainLevel = mc.level.getRainLevel(1.0F);
         this.savedThunderLevel = mc.level.getThunderLevel(1.0F);
         if (this.customWeather.getValue()) {
            this.applyWeather();
         }

         if (this.customLuminance.getValue()) {
            mc.levelRenderer.allChanged();
         }
      }
   }

   @Override
   public void onDisable() {
      if (!nullCheck()) {
         this.restoreWeather();
         if (this.customLuminance.getValue()) {
            mc.levelRenderer.allChanged();
         }
      }
   }

   private void applyWeather() {
      float intensity = (float)this.weatherIntensity.getValue();
      switch ((Ambience.WeatherType)this.weatherType.getValue()) {
         case CLEAR:
            mc.level.setRainLevel(0.0F);
            mc.level.setThunderLevel(0.0F);
            break;
         case RAIN:
            mc.level.setRainLevel(intensity);
            mc.level.setThunderLevel(0.0F);
            break;
         case SNOW:
            mc.level.setRainLevel(intensity);
            mc.level.setThunderLevel(0.0F);
            break;
         case STORM:
            mc.level.setRainLevel(intensity);
            mc.level.setThunderLevel(intensity);
      }
   }

   private void restoreWeather() {
      mc.level.setRainLevel(this.savedRainLevel);
      mc.level.setThunderLevel(this.savedThunderLevel);
   }

   public boolean shouldPenetrate() {
      return this.isEnabled() && this.customWeather.getValue() && this.weatherPenetrate.getValue() && this.weatherType.getValue() != Ambience.WeatherType.CLEAR;
   }

   public Ambience.WeatherType getWeatherType() {
      return this.weatherType.getValue();
   }

   public float getWeatherIntensity() {
      return (float)this.weatherIntensity.getValue();
   }

   public boolean shouldRenderSkyShader() {
      return this.isOn() && this.skyMode.getValue() != Ambience.SkyMode.Off && this.skyMode.getValue() != Ambience.SkyMode.Insanity;
   }

   public boolean shouldRenderInsanityShader() {
      return this.isOn() && this.isInsanityMode();
   }

   public ShaderManager.Shader getSkyShader() {
      return switch ((Ambience.SkyMode)this.skyMode.getValue()) {
         case Cine -> ShaderManager.Shader.Cine;
         case Aurora -> ShaderManager.Shader.Aurora;
         case Local -> ShaderManager.Shader.Local;
         case Insanity -> ShaderManager.Shader.Insanity;
         default -> ShaderManager.Shader.Cine;
      };
   }

   public boolean isInsanityMode() {
      return this.skyMode.getValue() == Ambience.SkyMode.Insanity;
   }

   public boolean shouldApplyInsanityFog() {
      return this.isOn() && this.isInsanityMode() && this.insanityFog.getValue();
   }

   @Override
   public String flowerConfigClassId() {
      return "Ambience";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.filter == setting) {
         return "filter";
      } else if (this.worldColor == setting) {
         return "worldColor";
      } else if (this.customTime == setting) {
         return "customTime";
      } else if (this.time == setting) {
         return "time";
      } else if (this.fog == setting) {
         return "fog";
      } else if (this.sky == setting) {
         return "sky";
      } else if (this.cloud == setting) {
         return "cloud";
      } else if (this.dimensionColor == setting) {
         return "dimensionColor";
      } else if (this.skyMode == setting) {
         return "skyMode";
      } else if (this.skySpeed == setting) {
         return "skySpeed";
      } else if (this.skyShaderColor == setting) {
         return "skyShaderColor";
      } else if (this.skyBackgroundColor == setting) {
         return "skyBackgroundColor";
      } else if (this.insanityTint == setting) {
         return "insanityTint";
      } else if (this.insanityHorizon == setting) {
         return "insanityHorizon";
      } else if (this.insanityCloud == setting) {
         return "insanityCloud";
      } else if (this.insanityIntensity == setting) {
         return "insanityIntensity";
      } else if (this.insanityDesaturation == setting) {
         return "insanityDesaturation";
      } else if (this.insanityContrast == setting) {
         return "insanityContrast";
      } else if (this.insanityNoise == setting) {
         return "insanityNoise";
      } else if (this.insanityVignette == setting) {
         return "insanityVignette";
      } else if (this.insanityDistortion == setting) {
         return "insanityDistortion";
      } else if (this.insanityPulse == setting) {
         return "insanityPulse";
      } else if (this.insanityFog == setting) {
         return "insanityFog";
      } else if (this.insanityFogColor == setting) {
         return "insanityFogColor";
      } else if (this.insanityFogStart == setting) {
         return "insanityFogStart";
      } else if (this.insanityFogEnd == setting) {
         return "insanityFogEnd";
      } else if (this.fogDistance == setting) {
         return "fogDistance";
      } else if (this.fogStart == setting) {
         return "fogStart";
      } else if (this.fogEnd == setting) {
         return "fogEnd";
      } else if (this.fullBright == setting) {
         return "fullBright";
      } else if (this.customLuminance == setting) {
         return "customLuminance";
      } else if (this.luminance == setting) {
         return "luminance";
      } else if (this.customWeather == setting) {
         return "customWeather";
      } else if (this.weatherType == setting) {
         return "weatherType";
      } else if (this.weatherIntensity == setting) {
         return "weatherIntensity";
      } else {
         return this.weatherPenetrate == setting ? "weatherPenetrate" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum SkyMode {
      Off,
      Cine,
      Aurora,
      Local,
      Insanity,
      BlackHole,
      Dusk,
      Galaxy,
      Supernova,
      Eclipse,
      Interstellar;
   }

   public enum WeatherType {
      CLEAR("晴天"),
      RAIN("雨天"),
      SNOW("雪天"),
      STORM("雷暴");

      private final String chinese;

      WeatherType(String chinese) {
         this.chinese = chinese;
      }

      @Override
      public String toString() {
         return this.chinese;
      }
   }
}
