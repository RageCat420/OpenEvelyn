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
         boolean var3 = Level.NETHER.equals(this.mc.level.dimension());
         double var4 = this.mc.player.getX();
         double var6 = this.mc.player.getY();
         double var8 = this.mc.player.getZ();
         String text5 = "XYZ";
         String text4 = this.triple(var4, var6, var8);
         String text3 = var3 ? "OW" : "N";
         String text2 = var3
            ? this.pair(var4 * 8.0, var8 * 8.0)
            : this.pair(var4 / 8.0, var8 / 8.0);
         float var14 = 6.8F * scaleValue;
         float var15 = 8.2F * scaleValue;
         float var16 = 3.0F * scaleValue;
         float var17 = 11.0F * scaleValue;
         float var18 = (this.dimensionCoordinates.get() ? 31.0F : 20.0F) * scaleValue;
         float var19 = SkijaUi.textWidth(text5, var14) + var16 + SkijaUi.boldTextWidth(HudRenderUtil.stableDigits(text4), var15);
         this.fusionContentWidth = var19 + 12.0F * scaleValue;
         float var20 = var19;
         if (this.dimensionCoordinates.get()) {
            var20 = Math.max(var20, SkijaUi.textWidth(text3, var14) + var16 + SkijaUi.boldTextWidth(HudRenderUtil.stableDigits(text2), var15));
         }

         float var21 = var20 + 12.0F * scaleValue;
         float var22 = this.renderX(event, var21);
         float var23 = this.renderY(event, var18);
         this.updateBounds(var21, var18);
         float borderRadiusValue = Math.min(this.borderRadius.get().floatValue() * scaleValue, var18 * 0.5F);
         if (!HudFusionManager.isFused(this, event)) {
            if (this.blur.get()) {
               HudRenderUtil.blur(event.canvas(), var22, var23, var21, var18, borderRadiusValue, this.blurStrength.get().intValue() * 0.55F);
            }

            if (this.background.get()) {
               HudRenderUtil.coloredSurface(event.canvas(), var22, var23, var21, var18, borderRadiusValue, this.backgroundColor.argb(), HudFusionManager.Edges.NONE);
            }

            if (this.border.get()) {
               HudRenderUtil.border(
                  event.canvas(),
                  var22,
                  var23,
                  var21,
                  var18,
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

         boolean var25 = HudFusionManager.isFused(this, event);
         Rect rect = HudFusionManager.contentBounds(this, event);
         Runnable action = () -> {
            float var14x = rect.getLeft() + 5.0F * scaleValue;
            float var15x = var14x + SkijaUi.textWidth(text5, var14) + var16;
            float var16x = var25 ? rect.getTop() : var23 + 4.0F * scaleValue;
            float var17x = var25 ? rect.getHeight() : var17;
            SkijaUi.text(event.canvas(), text5, var14x, var16x, var17x, UiTheme.TEXT_FAINT, var14);
            SkijaUi.boldText(event.canvas(), text4, var15x, var16x, var17x, UiTheme.TEXT, var15);
            if (this.dimensionCoordinates.get() && !var25) {
               float var18x = var23 + 15.0F * scaleValue;
               float var19x = var14x + SkijaUi.textWidth(text3, var14) + var16;
               SkijaUi.text(event.canvas(), text3, var14x, var18x, var17, UiTheme.TEXT_FAINT, var14);
               SkijaUi.boldText(event.canvas(), text2, var19x, var18x, var17, UiTheme.TEXT, var15);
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

   private String triple(double var1, double var3, double var5) {
      String text = "% ." + this.decimals.get() + "f  % ." + this.decimals.get() + "f  % ." + this.decimals.get() + "f";
      return String.format(Locale.ROOT, text, var1, var3, var5).trim();
   }

   private String pair(double var1, double var3) {
      String text = "% ." + this.decimals.get() + "f  % ." + this.decimals.get() + "f";
      return String.format(Locale.ROOT, text, var1, var3).trim();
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
   public float hudFusionContentHeight(float var1) {
      return Math.min(this.hudHeight(var1), 20.0F * this.scale.get().floatValue());
   }

   @Override
   public float hudFusionContentWidth(float var1) {
      return Math.min(this.hudWidth(var1), Math.max(4.0F, this.fusionContentWidth));
   }
}
