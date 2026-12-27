package Evelyn.client.mod.gui.repository;

import Evelyn.api.core.impl.ShaderManager;
import Evelyn.client.api.utils.math.Easing;
import Evelyn.client.core.impl.ShaderParams;
import Evelyn.client.mod.modules.impl.client.ClickGui;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.awt.Color;
import java.util.function.BooleanSupplier;

public final class RepositoryGuiStyle {
   private final BooleanSupplier isOld = () -> true;
   public final EnumSetting<RepositoryGuiStyle.Decoration> decoration = this.add(new EnumSetting<>("Decoration", RepositoryGuiStyle.Decoration.Snow));
   public final SliderSetting decorationCount = this.add(
      new SliderSetting(
         "DecorCount",
         36.0,
         0.0,
         120.0,
         1.0,
         () -> !this.decoration.is(RepositoryGuiStyle.Decoration.Off)
      )
   );
   public final SliderSetting decorationSpeed = this.add(
      new SliderSetting(
         "DecorSpeed",
         1.0,
         0.2,
         4.0,
         0.1,
         () -> !this.decoration.is(RepositoryGuiStyle.Decoration.Off)
      )
   );
   public double alphaValue = 1.0;
   public final BooleanSetting autoSave = this.add(new BooleanSetting("RepoAutoSave", true, this.isOld));
   public final BooleanSetting font = this.add(new BooleanSetting("RepoFont", false, this.isOld));
   public final BooleanSetting shadow = this.add(new BooleanSetting("RepoShadow", true, this.isOld));
   public final BooleanSetting sound = this.add(new BooleanSetting("RepoSound", true, this.isOld).setParent());
   public final BooleanSetting guiSound = this.add(new BooleanSetting("RepoGuiSound", true, this.isOld));
   public final SliderSetting soundPitch = this.add(
      new SliderSetting(
         "RepoSoundPitch",
         1.0,
         0.0,
         2.0,
         0.1,
         () -> this.isOld.getAsBoolean() && this.sound.isOpen()
      )
   );
   public final SliderSetting maxHeight = this.add(
      new SliderSetting(
         "RepoMaxHeight",
         800.0,
         100.0,
         800.0,
         10.0,
         this.isOld
      )
   );
   public final SliderSetting height = this.add(new SliderSetting("RepoHeight", 2, 0, 7, this.isOld));
   public final SliderSetting textOffset = this.add(
      new SliderSetting(
         "RepoTextOffset",
         -1.0,
         -5.0,
         5.0,
         1.0,
         this.isOld
      )
   );
   public final SliderSetting titleOffset = this.add(
      new SliderSetting(
         "RepoTitleOffset",
         -2.0,
         -5.0,
         5.0,
         1.0,
         this.isOld
      )
   );
   public final BooleanSetting fade = this.add(new BooleanSetting("RepoFade", true, this.isOld).setParent());
   public final SliderSetting length = this.add(new SliderSetting("RepoLength", 103, 0, 1000, () -> this.isOld.getAsBoolean() && this.fade.isOpen()));
   public final EnumSetting<Easing> easing = this.add(new EnumSetting<>("RepoEasing", Easing.QuadInOut, () -> this.isOld.getAsBoolean() && this.fade.isOpen()));
   public final BooleanSetting blur = this.add(new BooleanSetting("RepoBlur", true, this.isOld).setParent());
   public final SliderSetting radius = this.add(
      new SliderSetting(
         "RepoRadius",
         44.6,
         0.0,
         100.0,
         () -> this.isOld.getAsBoolean() && this.blur.isOpen()
      )
   );
   public final BooleanSetting elements = this.add(new BooleanSetting("RepoElements", false, this.isOld).setParent().injectTask(this::toggleElementsGroup));
   public final BooleanSetting line = this.add(new BooleanSetting("RepoLine", true, () -> this.isOld.getAsBoolean() && this.elements.isOpen()));
   public final ColorSetting gear = this.add(
      new ColorSetting("RepoGear", new Color(115, 101, 159, 255), () -> this.isOld.getAsBoolean() && this.elements.isOpen()).injectBoolean(true)
   );
   public final ColorSetting bind = this.add(
      new ColorSetting("RepoBind", new Color(255, 255, 255, 255), () -> this.isOld.getAsBoolean() && this.elements.isOpen()).injectBoolean(false)
   );
   public final BooleanSetting colors = this.add(new BooleanSetting("RepoColors", false, this.isOld).setParent().injectTask(this::toggleColorsGroup));
   public final ColorSetting topBarColor = this.add(
      new ColorSetting("RepoTopBarColor", new Color(125, 125, 220, 255), () -> this.isOld.getAsBoolean() && this.colors.isOpen())
   );
   public final ColorSetting enableBGColor = this.add(
      new ColorSetting("RepoEnableBGColor", new Color(132, 129, 250, 255), () -> this.isOld.getAsBoolean() && this.colors.isOpen())
   );
   public final ColorSetting hoverBGColor = this.add(
      new ColorSetting("RepoHoverBGColor", new Color(132, 129, 250, 70), () -> this.isOld.getAsBoolean() && this.colors.isOpen())
   );
   public final ColorSetting defaultBGColor = this.add(
      new ColorSetting("RepoDefaultBGColor", new Color(0, 0, 0, 0), () -> this.isOld.getAsBoolean() && this.colors.isOpen())
   );
   public final ColorSetting defaultTextColor = this.add(
      new ColorSetting("RepoDefaultTextColor", new Color(255, 255, 255, 255), () -> this.isOld.getAsBoolean() && this.colors.isOpen())
   );
   public final ColorSetting enableTextColor = this.add(
      new ColorSetting("RepoEnableTextColor", new Color(255, 255, 255, 255), () -> this.isOld.getAsBoolean() && this.colors.isOpen())
   );
   public final ColorSetting panelBGColor = this.add(
      new ColorSetting("RepoPanelBGColor", new Color(15, 16, 22, 115), () -> this.isOld.getAsBoolean() && this.colors.isOpen()).injectBoolean(true)
   );
   public final ColorSetting tintColor = this.add(new ColorSetting("RepoTintColor", new Color(1436124399, true), this.isOld).injectBoolean(false));
   public final ColorSetting tintEndColor = this.add(
      new ColorSetting("RepoTintEndColor", new Color(1342374659, true), () -> this.isOld.getAsBoolean() && this.tintColor.booleanValue)
   );
   public final ColorSetting lineColor = this.add(
      new ColorSetting("RepoLineColor", new Color(145, 135, 225, 255), () -> this.isOld.getAsBoolean() && this.elements.isOpen())
   );
   public final BooleanSetting toggleShader = this.add(new BooleanSetting("RepoToggleShader", false, this.isOld).setParent());
   public final EnumSetting<ShaderManager.Shader> shaderMode = this.add(
      new EnumSetting<>("RepoShaderMode", ShaderManager.Shader.Flow, () -> this.isOld.getAsBoolean() && this.toggleShader.isOpen())
   );
   public final ColorSetting guiShaderColor = this.add(
      new ColorSetting("RepoShaderColor", new Color(255, 255, 255, 180), () -> this.isOld.getAsBoolean() && this.toggleShader.isOpen())
   );
   public final SliderSetting guiShaderSpeed = this.add(
      new SliderSetting(
         "RepoShaderSpeed",
         4.0,
         0.0,
         20.0,
         0.1,
         () -> this.isOld.getAsBoolean() && this.toggleShader.isOpen()
      )
   );
   public final SliderSetting guiShaderRadius = this.add(
      new SliderSetting(
         "RepoShaderRadius",
         2.0,
         0.0,
         6.0,
         () -> this.isOld.getAsBoolean() && this.toggleShader.isOpen()
      )
   );
   public final SliderSetting guiShaderSmoothness = this.add(
      new SliderSetting(
         "RepoShaderSmoothness",
         1.0,
         0.0,
         1.0,
         0.01,
         () -> this.isOld.getAsBoolean() && this.toggleShader.isOpen()
      )
   );
   public final SliderSetting guiShaderMaxSample = this.add(
      new SliderSetting(
         "RepoShaderMaxSample",
         10.0,
         0.0,
         20.0,
         () -> this.isOld.getAsBoolean() && this.toggleShader.isOpen()
      )
   );
   public final SliderSetting guiShaderDivider = this.add(
      new SliderSetting(
         "RepoShaderDivider",
         150.0,
         0.0,
         300.0,
         () -> this.isOld.getAsBoolean() && this.toggleShader.isOpen()
      )
   );
   public final SliderSetting guiShaderAlpha = this.add(
      new SliderSetting("RepoShaderAlpha", 255, 0, 255, () -> this.isOld.getAsBoolean() && this.toggleShader.isOpen())
   );
   public final ColorSetting guiShaderPulseColor = this.add(
      new ColorSetting("RepoShaderPulse", new Color(255, 255, 255), () -> this.isOld.getAsBoolean() && this.toggleShader.isOpen())
   );
   public final SliderSetting guiShaderPulseSpeed = this.add(
      new SliderSetting(
         "RepoShaderPulseSize",
         10.0,
         0.0,
         200.0,
         0.1,
         () -> this.isOld.getAsBoolean() && this.toggleShader.isOpen()
      )
   );
   public final ColorSetting guiShaderSmoke1 = this.add(
      new ColorSetting("RepoShaderColor1", new Color(255, 255, 255), () -> this.isOld.getAsBoolean() && this.toggleShader.isOpen())
   );
   public final ColorSetting guiShaderSmoke2 = this.add(
      new ColorSetting("RepoShaderColor2", new Color(255, 255, 255), () -> this.isOld.getAsBoolean() && this.toggleShader.isOpen())
   );
   public final ColorSetting guiShaderSmoke3 = this.add(
      new ColorSetting("RepoShaderColor3", new Color(255, 255, 255), () -> this.isOld.getAsBoolean() && this.toggleShader.isOpen())
   );
   public final ColorSetting guiShaderSmoke4 = this.add(
      new ColorSetting("RepoShaderColor4", new Color(255, 255, 255), () -> this.isOld.getAsBoolean() && this.toggleShader.isOpen())
   );
   public final SliderSetting guiShaderStep = this.add(
      new SliderSetting(
         "RepoShaderStep",
         0.5,
         0.0,
         4.0,
         0.009999999776482582,
         () -> this.isOld.getAsBoolean() && this.toggleShader.isOpen()
      )
   );
   public final SliderSetting guiShaderOctaves = this.add(
      new SliderSetting("RepoShaderOctaves", 10, 5, 30, () -> this.isOld.getAsBoolean() && this.toggleShader.isOpen())
   );
   public final BooleanSetting image = this.add(new BooleanSetting("RepoImage", false, this.isOld).setParent());
   public final EnumSetting<RepositoryGuiStyle.ImageMode> imageMode = this.add(
      new EnumSetting<>("RepoImageMode", RepositoryGuiStyle.ImageMode.biao1, () -> this.isOld.getAsBoolean() && this.image.isOpen())
   );
   public final SliderSetting imageScale = this.add(
      new SliderSetting(
         "RepoImageScale",
         160.0,
         50.0,
         400.0,
         1.0,
         () -> this.isOld.getAsBoolean() && this.image.isOpen()
      )
   );
   public final SliderSetting imageOffsetX = this.add(
      new SliderSetting(
         "RepoImageOffsetX",
         60.0,
         0.0,
         600.0,
         1.0,
         () -> this.isOld.getAsBoolean() && this.image.isOpen()
      )
   );
   public final SliderSetting imageOffsetY = this.add(
      new SliderSetting(
         "RepoImageOffsetY",
         60.0,
         0.0,
         600.0,
         1.0,
         () -> this.isOld.getAsBoolean() && this.image.isOpen()
      )
   );

   private <T extends Setting> T add(T setting) {
      ClickGui.getInstance().addSetting(setting);
      return setting;
   }

   public static RepositoryGuiStyle getInstance() {
      return ClickGui.getInstance().repositoryStyle;
   }

   public void toggleElementsGroup() {
      this.elements.setValueWithoutTask(false);
      this.elements.setOpen(!this.elements.isOpen());
   }

   public void toggleColorsGroup() {
      this.colors.setValueWithoutTask(false);
      this.colors.setOpen(!this.colors.isOpen());
   }

   public ShaderParams buildGuiShaderParams() {
      final RepositoryGuiStyle self = this;
      return new ShaderParams() {
         @Override
         public float getSpeed() {
            return self.guiShaderSpeed.getValueFloat();
         }

         @Override
         public Color getFillColor() {
            return self.guiShaderColor.getValue();
         }

         @Override
         public float getMaxSample() {
            return self.guiShaderMaxSample.getValueFloat();
         }

         @Override
         public float getDivider() {
            return self.guiShaderDivider.getValueFloat();
         }

         @Override
         public float getRadius() {
            return self.guiShaderRadius.getValueFloat();
         }

         @Override
         public float getSmoothness() {
            return self.guiShaderSmoothness.getValueFloat();
         }

         @Override
         public float getAlpha() {
            return self.guiShaderAlpha.getValueFloat();
         }

         @Override
         public Color getPulseColor() {
            return self.guiShaderPulseColor.getValue();
         }

         @Override
         public float getPulseSpeed() {
            return self.guiShaderPulseSpeed.getValueFloat();
         }

         @Override
         public Color getSmoke1() {
            return self.guiShaderSmoke1.getValue();
         }

         @Override
         public Color getSmoke2() {
            return self.guiShaderSmoke2.getValue();
         }

         @Override
         public Color getSmoke3() {
            return self.guiShaderSmoke3.getValue();
         }

         @Override
         public Color getSmoke4() {
            return self.guiShaderSmoke4.getValue();
         }

         @Override
         public float getStep() {
            return self.guiShaderStep.getValueFloat();
         }

         @Override
         public int getOctaves() {
            return self.guiShaderOctaves.getValueInt();
         }
      };
   }

   public enum Decoration {
      Off,
      Snow,
      Particle,
      Sakura,
      Mixed;
   }

   public enum ImageMode {
      biao1,
      biao2,
      biao3,
      love,
      cat;

      public String getPath() {
         return switch (this) {
            case biao1 -> "alienclient:textures/biao1.png";
            case biao2 -> "alienclient:textures/biao2.png";
            case biao3 -> "alienclient:textures/biao3.png";
            case love -> "alienclient:textures/love.png";
            case cat -> "alienclient:textures/cat.png";
         };
      }
   }
}
