package Evelyn.visual.ui.hud;

import Evelyn.visual.event.events.Render2DEvent;
import Evelyn.visual.render.SkijaUi;
import Evelyn.visual.setting.settings.BooleanSetting;
import Evelyn.visual.setting.settings.ColorSetting;
import Evelyn.visual.setting.settings.DoubleSetting;
import Evelyn.visual.setting.settings.EnumSetting;
import Evelyn.visual.setting.settings.IntSetting;
import Evelyn.visual.ui.UiTheme;
import io.github.humbleui.types.Rect;
import java.awt.Color;
import java.util.Locale;
import net.minecraft.world.level.Level;

public final class CoordinatesHUD extends EpsilonHudModule {
   public static final CoordinatesHUD INSTANCE = new CoordinatesHUD();
   private float fusionContentWidth = 132.0F;
   public final DoubleSetting scale = this.add(
      new DoubleSetting(
         "Scale",
         1.0,
         0.65,
         1.6,
         0.05
      )
   );
   public final IntSetting decimals = this.add(new IntSetting("Decimals", 0, 0, 2, 1));
   public final BooleanSetting dimensionCoordinates = this.add(new BooleanSetting("Dimension Coordinates", true));
   public final BooleanSetting background = this.add(new BooleanSetting("Background", false));
   public final ColorSetting backgroundColor = this.add(
      new ColorSetting("Background Color", new Color(UiTheme.withAlpha(UiTheme.SURFACE, 174), true), true).visibleWhen(this.background::get)
   );
   public final BooleanSetting blur = this.add(new BooleanSetting("Blur", false));
   public final IntSetting blurStrength = this.add(new IntSetting("Blur Strength", 6, 1, 16, 1).visibleWhen(this.blur::get));
   public final BooleanSetting border = this.add(new BooleanSetting("Border", true));
   public final DoubleSetting borderWidth = this.add(
      new DoubleSetting(
            "Border Width",
            1.2,
            0.5,
            4.0,
            0.1
         )
         .visibleWhen(this.border::get)
   );
   public final DoubleSetting borderRadius = this.add(
      new DoubleSetting(
            "Border Radius",
            4.0,
            0.0,
            14.0,
            0.5
         )
         .visibleWhen(() -> this.background.get() || this.border.get() || this.blur.get())
   );
   public final EnumSetting<HudRenderUtil.BorderMode> borderMode = this.add(
      new EnumSetting<>("Border Mode", HudRenderUtil.BorderMode.Single).visibleWhen(this.border::get)
   );
   public final ColorSetting borderColor = this.add(
      new ColorSetting("Border Color", new Color(UiTheme.accent(), true), false)
         .visibleWhen(() -> this.border.get() && this.borderMode.is(HudRenderUtil.BorderMode.Single))
   );
   public final ColorSetting borderStart = this.add(
      new ColorSetting("Border Start", new Color(64, 224, 255), false)
         .visibleWhen(() -> this.border.get() && this.borderMode.is(HudRenderUtil.BorderMode.Gradient))
   );
   public final ColorSetting borderEnd = this.add(
      new ColorSetting("Border End", new Color(130, 92, 255), false)
         .visibleWhen(() -> this.border.get() && this.borderMode.is(HudRenderUtil.BorderMode.Gradient))
   );
   public final BooleanSetting glow = this.add(new BooleanSetting("Glow", false));
   public final IntSetting glowStrength = this.add(new IntSetting("Glow Strength", 8, 1, 10, 1).visibleWhen(this.glow::get));

   private CoordinatesHUD() {
      super("Coordinates HUD", 8, 120, 132.0F, 31.0F);
   }

   @Override
   protected void renderHud(Render2DEvent event) {
      if (!this.noPlayer() && !Evelyn.client.mod.modules.impl.client.StreamerMode.isActive()) {
         float scaleValue = this.scale.get().floatValue();
         boolean matches = Level.NETHER.equals(this.mc.level.dimension());
         double x = this.mc.player.getX();
         double y = this.mc.player.getY();
         double z = this.mc.player.getZ();
         String text5 = "XYZ";
         String text4 = this.triple(x, y, z);
         String text3 = matches ? "OW" : "N";
         String text2 = matches
            ? this.pair(x * 8.0, z * 8.0)
            : this.pair(x / 8.0, z / 8.0);
         float labelFontSize = 6.8F * scaleValue;
         float valueFontSize = 8.2F * scaleValue;
         float labelGap = 3.0F * scaleValue;
         float lineHeight = 11.0F * scaleValue;
         float panelHeight = (this.dimensionCoordinates.get() ? 31.0F : 20.0F) * scaleValue;
         float mainRowWidth = SkijaUi.textWidth(text5, labelFontSize) + labelGap + SkijaUi.boldTextWidth(HudRenderUtil.stableDigits(text4), valueFontSize);
         this.fusionContentWidth = mainRowWidth + 12.0F * scaleValue;
         float contentWidth = mainRowWidth;
         if (this.dimensionCoordinates.get()) {
            contentWidth = Math.max(contentWidth, SkijaUi.textWidth(text3, labelFontSize) + labelGap + SkijaUi.boldTextWidth(HudRenderUtil.stableDigits(text2), valueFontSize));
         }

         float panelWidth = contentWidth + 12.0F * scaleValue;
         float panelX = this.renderX(event, panelWidth);
         float panelY = this.renderY(event, panelHeight);
         this.updateBounds(panelWidth, panelHeight);
         float borderRadiusValue = Math.min(this.borderRadius.get().floatValue() * scaleValue, panelHeight * 0.5F);
         if (!HudFusionManager.isFused(this, event)) {
            if (this.blur.get()) {
               HudRenderUtil.blur(event.canvas(), panelX, panelY, panelWidth, panelHeight, borderRadiusValue, this.blurStrength.get().intValue() * 0.55F);
            }

            if (this.background.get()) {
               HudRenderUtil.coloredSurface(event.canvas(), panelX, panelY, panelWidth, panelHeight, borderRadiusValue, this.backgroundColor.argb(), HudFusionManager.Edges.NONE);
            }

            if (this.border.get()) {
               HudRenderUtil.border(
                  event.canvas(),
                  panelX,
                  panelY,
                  panelWidth,
                  panelHeight,
                  borderRadiusValue,
                  this.borderWidth.get().floatValue() * scaleValue,
                  1.0F,
                  this.borderMode.get(),
                  this.borderColor.argb(),
                  this.borderStart.argb(),
                  this.borderEnd.argb(),
                  255
               );
            }
         }

         boolean fused = HudFusionManager.isFused(this, event);
         Rect rect = HudFusionManager.contentBounds(this, event);
         Runnable action = () -> {
            float labelX = rect.getLeft() + 5.0F * scaleValue;
            float valueX = labelX + SkijaUi.textWidth(text5, labelFontSize) + labelGap;
            float rowY = fused ? rect.getTop() : panelY + 4.0F * scaleValue;
            float rowHeight = fused ? rect.getHeight() : lineHeight;
            SkijaUi.text(event.canvas(), text5, labelX, rowY, rowHeight, UiTheme.TEXT_FAINT, labelFontSize);
            SkijaUi.boldText(event.canvas(), text4, valueX, rowY, rowHeight, UiTheme.TEXT, valueFontSize);
            if (this.dimensionCoordinates.get() && !fused) {
               float dimensionY = panelY + 15.0F * scaleValue;
               float dimensionX = labelX + SkijaUi.textWidth(text3, labelFontSize) + labelGap;
               SkijaUi.text(event.canvas(), text3, labelX, dimensionY, lineHeight, UiTheme.TEXT_FAINT, labelFontSize);
               SkijaUi.boldText(event.canvas(), text2, dimensionX, dimensionY, lineHeight, UiTheme.TEXT, valueFontSize);
            }
         };
         if (this.glow.get()) {
            SkijaUi.glowLayer(
               event.canvas(),
               rect.getLeft(),
               rect.getTop(),
               rect.getWidth(),
               rect.getHeight(),
               4.0F * scaleValue,
               this.glowStrength.get(),
               action
            );
         }

         action.run();
      }
   }

   private String triple(double x, double y, double z) {
      String text = "% ." + this.decimals.get() + "f  % ." + this.decimals.get() + "f  % ." + this.decimals.get() + "f";
      return String.format(Locale.ROOT, text, x, y, z).trim();
   }

   private String pair(double x, double z) {
      String text = "% ." + this.decimals.get() + "f  % ." + this.decimals.get() + "f";
      return String.format(Locale.ROOT, text, x, z).trim();
   }

   @Override
   public int editorColor() {
      return UiTheme.accent();
   }

   @Override
   public boolean supportsHudFusion() {
      return true;
   }

   @Override
   public boolean hudFusionBorderEnabled() {
      return this.border.get();
   }

   @Override
   public boolean hudFusionBackgroundEnabled() {
      return this.background.get();
   }

   @Override
   public HudFusionManager.FusionStyle hudFusionStyle() {
      float scaleValue = this.scale.get().floatValue();
      return new HudFusionManager.FusionStyle(
         this.background.get(),
         this.backgroundColor.argb(),
         this.blur.get(),
         this.blurStrength.get().intValue() * 0.55F,
         false,
         0.0F,
         this.border.get(),
         this.borderRadius.get().floatValue() * scaleValue,
         this.borderWidth.get().floatValue() * scaleValue,
         this.borderMode.get(),
         this.borderColor.argb(),
         this.borderStart.argb(),
         this.borderEnd.argb()
      );
   }

   @Override
   public float hudFusionContentHeight(float screenHeight) {
      return Math.min(this.hudHeight(screenHeight), 20.0F * this.scale.get().floatValue());
   }

   @Override
   public float hudFusionContentWidth(float screenWidth) {
      return Math.min(this.hudWidth(screenWidth), Math.max(4.0F, this.fusionContentWidth));
   }
}
