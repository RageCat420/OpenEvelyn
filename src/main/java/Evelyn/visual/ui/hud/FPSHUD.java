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

public final class FPSHUD extends EpsilonHudModule {
   public static final FPSHUD INSTANCE = new FPSHUD();
   private static final float BASE_WIDTH = 64.0F;
   private float fusionContentWidth = 58.0F;
   public final DoubleSetting scale = this.add(
      new DoubleSetting(
         "Scale",
         1.0,
         0.65,
         1.6,
         0.05
      )
   );
   public final BooleanSetting background = this.add(new BooleanSetting("Background", true));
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

   private FPSHUD() {
      super("FPS HUD", 8, 70, 58.0F, 20.0F);
   }

   @Override
   protected void renderHud(Render2DEvent event) {
      if (!this.noPlayer()) {
         float scaleValue = this.scale.get().floatValue();
         String text2 = Integer.toString(this.mc.getFps());
         float labelFontSize = 6.8F * scaleValue;
         float valueFontSize = 8.2F * scaleValue;
         float panelHeight = 20.0F * scaleValue;
         this.fusionContentWidth = 12.0F * scaleValue
            + SkijaUi.textWidth("FPS", labelFontSize)
            + SkijaUi.boldTextWidth(HudRenderUtil.stableDigits(text2), valueFontSize);
         float panelWidth = Math.max(64.0F * scaleValue, this.fusionContentWidth);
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
               this.drawBorder(event, panelX, panelY, panelWidth, panelHeight, scaleValue, HudFusionManager.Edges.NONE);
            }
         }

         Rect rect = HudFusionManager.contentBounds(this, event);
         float labelX = rect.getLeft() + 5.0F * scaleValue;
         float valueX = labelX + SkijaUi.textWidth("FPS", labelFontSize) + 3.0F * scaleValue;
         Runnable action = () -> {
            SkijaUi.text(event.canvas(), "FPS", labelX, rect.getTop(), rect.getHeight(), UiTheme.TEXT_FAINT, labelFontSize);
            SkijaUi.boldText(event.canvas(), text2, valueX, rect.getTop(), rect.getHeight(), UiTheme.TEXT, valueFontSize);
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

   private void drawBorder(Render2DEvent event, float x, float y, float width, float height, float scale, HudFusionManager.Edges edges) {
      HudRenderUtil.border(
         event.canvas(),
         x,
         y,
         width,
         height,
         Math.min(this.borderRadius.get().floatValue() * scale, height * 0.5F),
         this.borderWidth.get().floatValue() * scale,
         1.0F,
         this.borderMode.get(),
         this.borderColor.argb(),
         this.borderStart.argb(),
         this.borderEnd.argb(),
         255,
         edges
      );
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
   public float hudFusionContentWidth(float screenWidth) {
      return Math.min(this.hudWidth(screenWidth), Math.max(4.0F, this.fusionContentWidth));
   }

   @Override
   public int editorColor() {
      return UiTheme.accent();
   }
}
