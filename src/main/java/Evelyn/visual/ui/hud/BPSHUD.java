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

public final class BPSHUD extends EpsilonHudModule {
   public static final BPSHUD INSTANCE = new BPSHUD();
   private static final float BASE_WIDTH = 64.0F;
   private float fusionContentWidth = 64.0F;
   public final DoubleSetting scale = this.add(
      new DoubleSetting(
         "Scale",
         1.0,
         0.65,
         1.6,
         0.05
      )
   );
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
      new ColorSetting("Border Color", new Color(UiTheme.INFO, true), false)
         .visibleWhen(() -> this.border.get() && this.borderMode.is(HudRenderUtil.BorderMode.Single))
   );
   public final ColorSetting borderStart = this.add(
      new ColorSetting("Border Start", new Color(82, 226, 190), false)
         .visibleWhen(() -> this.border.get() && this.borderMode.is(HudRenderUtil.BorderMode.Gradient))
   );
   public final ColorSetting borderEnd = this.add(
      new ColorSetting("Border End", new Color(72, 148, 255), false)
         .visibleWhen(() -> this.border.get() && this.borderMode.is(HudRenderUtil.BorderMode.Gradient))
   );
   public final BooleanSetting glow = this.add(new BooleanSetting("Glow", false));
   public final IntSetting glowStrength = this.add(new IntSetting("Glow Strength", 8, 1, 10, 1).visibleWhen(this.glow::get));
   public final BooleanSetting smooth = this.add(new BooleanSetting("Smooth", true));
   private double lastX;
   private double lastZ;
   private int lastTick;
   private long lastFrameNanos;
   private float targetSpeed;
   private float displayed;
   private boolean initialized;

   private BPSHUD() {
      super("BPS HUD", 8, 95, 64.0F, 20.0F);
   }

   @Override
   protected void onEnable() {
      this.resetTracking();
   }

   @Override
   protected void onDisable() {
      this.resetTracking();
   }

   @Override
   protected void renderHud(Render2DEvent event) {
      if (this.noPlayer()) {
         this.resetTracking();
      } else {
         this.sampleSpeed();
         this.updateDisplayed();
         float scaleValue = this.scale.get().floatValue();
         String text2 = String.format(Locale.ROOT, "%.1f", this.displayed);
         float var4 = 6.8F * scaleValue;
         float var5 = 8.2F * scaleValue;
         float var6 = 20.0F * scaleValue;
         this.fusionContentWidth = 12.0F * scaleValue
            + SkijaUi.textWidth("BPS", var4)
            + SkijaUi.boldTextWidth(HudRenderUtil.stableDigits(text2), var5);
         float var7 = Math.max(64.0F * scaleValue, this.fusionContentWidth);
         float var8 = this.renderX(event, var7);
         float var9 = this.renderY(event, var6);
         this.updateBounds(var7, var6);
         float borderRadiusValue = Math.min(this.borderRadius.get().floatValue() * scaleValue, var6 * 0.5F);
         if (!HudFusionManager.isFused(this, event)) {
            if (this.blur.get()) {
               HudRenderUtil.blur(event.canvas(), var8, var9, var7, var6, borderRadiusValue, this.blurStrength.get().intValue() * 0.55F);
            }

            if (this.background.get()) {
               HudRenderUtil.coloredSurface(event.canvas(), var8, var9, var7, var6, borderRadiusValue, this.backgroundColor.argb(), HudFusionManager.Edges.NONE);
            }

            if (this.border.get()) {
               HudRenderUtil.border(
                  event.canvas(),
                  var8,
                  var9,
                  var7,
                  var6,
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

         Rect rect = HudFusionManager.contentBounds(this, event);
         float var12 = rect.getLeft() + 5.0F * scaleValue;
         float var13 = var12 + SkijaUi.textWidth("BPS", var4) + 3.0F * scaleValue;
         Runnable action = () -> {
            SkijaUi.text(event.canvas(), "BPS", var12, rect.getTop(), rect.getHeight(), UiTheme.TEXT_FAINT, var4);
            SkijaUi.boldText(event.canvas(), text2, var13, rect.getTop(), rect.getHeight(), UiTheme.TEXT, var5);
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

   private void sampleSpeed() {
      int var1 = this.mc.player.tickCount;
      if (!this.initialized || var1 != this.lastTick) {
         double var2 = this.mc.player.getX();
         double var4 = this.mc.player.getZ();
         if (!this.initialized) {
            this.initialized = true;
            this.lastX = var2;
            this.lastZ = var4;
            this.lastTick = var1;
         } else if (var1 < this.lastTick) {
            this.lastX = var2;
            this.lastZ = var4;
            this.lastTick = var1;
            this.targetSpeed = 0.0F;
         } else {
            int var6 = Math.max(1, var1 - this.lastTick);
            this.targetSpeed = HudRenderUtil.clamp(
               (float)(Math.hypot(var2 - this.lastX, var4 - this.lastZ) * 20.0 / var6),
               0.0F,
               60.0F
            );
            this.lastX = var2;
            this.lastZ = var4;
            this.lastTick = var1;
         }
      }
   }

   private void updateDisplayed() {
      long var1 = System.nanoTime();
      if (this.lastFrameNanos == 0L) {
         this.lastFrameNanos = var1;
         this.displayed = this.targetSpeed;
      } else {
         float var3 = Math.min(
            0.1F, Math.max(0.0F, (float)(var1 - this.lastFrameNanos) / 1e+09F)
         );
         this.lastFrameNanos = var1;
         float var4 = this.smooth.get()
            ? 1.0F - (float)Math.exp(-11.0F * var3)
            : 1.0F;
         this.displayed = this.displayed + (this.targetSpeed - this.displayed) * var4;
         if (Math.abs(this.targetSpeed - this.displayed) < 0.001F) {
            this.displayed = this.targetSpeed;
         }
      }
   }

   private void resetTracking() {
      this.initialized = false;
      this.targetSpeed = 0.0F;
      this.displayed = 0.0F;
      this.lastTick = 0;
      this.lastFrameNanos = 0L;
   }

   @Override
   public int editorColor() {
      return UiTheme.INFO;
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
   public float hudFusionContentWidth(float var1) {
      return Math.min(this.hudWidth(var1), Math.max(4.0F, this.fusionContentWidth));
   }
}
