package Evelyn.client.mod.modules.impl.hud;

import Evelyn.client.api.utils.render.GuiQuadBatch;
import Evelyn.client.api.utils.render.GuiTextures;
import Evelyn.client.api.utils.skija.SkijaGlowRenderer;
import Evelyn.client.mod.modules.HudElement;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.awt.Color;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;

public class CircularStatusHud extends Module implements HudElement {
   public static CircularStatusHud INSTANCE;
   private float fadeAlpha = 1.0F;
   private long lastRenderTime = 0L;
   public final BooleanSetting hideVanillaCrosshair = this.add(new BooleanSetting("HideVanillaCrosshair", true));
   private final EnumSetting<CircularStatusHud.CrosshairMode> crosshairMode = this.add(
      new EnumSetting<>("CrosshairMode", CircularStatusHud.CrosshairMode.SolidCircle, () -> this.hideVanillaCrosshair.getValue())
   );
   private final SliderSetting crosshairSize = this.add(
      new SliderSetting(
         "CrosshairSize",
         4.0,
         1.0,
         20.0,
         0.5,
         () -> this.hideVanillaCrosshair.getValue() && this.crosshairMode.getValue() != CircularStatusHud.CrosshairMode.None
      )
   );
   private final ColorSetting crosshairColor = this.add(new ColorSetting("CrosshairColor", new Color(255, 255, 255, 255)));
   private final SliderSetting crosshairThick = this.add(
      new SliderSetting(
         "CrosshairThick",
         1.5,
         0.5,
         5.0,
         0.1,
         () -> this.hideVanillaCrosshair.getValue() && this.crosshairMode.getValue() == CircularStatusHud.CrosshairMode.Arcs
      )
   );
   private final SliderSetting crosshairGap = this.add(
      new SliderSetting(
         "CrosshairGap",
         30.0,
         0.0,
         80.0,
         1.0,
         () -> this.hideVanillaCrosshair.getValue() && this.crosshairMode.getValue() == CircularStatusHud.CrosshairMode.Arcs
      )
   );
   private final SliderSetting radius = this.add(
      new SliderSetting(
         "Radius",
         25.0,
         10.0,
         100.0,
         1.0
      )
   );
   private final SliderSetting sliderSetting = this.add(
      new SliderSetting(
         "Thickness",
         4.0,
         1.0,
         20.0,
         0.5
      )
   );
   private final SliderSetting gap = this.add(
      new SliderSetting(
         "GapDegree",
         10.0,
         0.0,
         30.0,
         1.0
      )
   );
   private final SliderSetting glow = this.add(
      new SliderSetting(
         "Glow",
         8.0,
         0.0,
         20.0,
         0.5
      )
   );
   private final SliderSetting sliderSetting2 = this.add(
      new SliderSetting(
         "GlowIntensity",
         2.0,
         1.0,
         5.0,
         1.0
      )
   );
   private final SliderSetting globalAlpha = this.add(
      new SliderSetting(
         "GlobalAlpha",
         1.0,
         0.1,
         1.0,
         0.01
      )
   );
   private final SliderSetting fadeRange = this.add(
      new SliderSetting(
            "FadeRange",
            20.0,
            0.0,
            120.0,
            1.0
         )
         .setSuffix("m")
   );
   private final ColorSetting bgColor = this.add(new ColorSetting("BgColor", new Color(40, 40, 40, 150)));
   private final ColorSetting healthColor = this.add(new ColorSetting("HealthColor", new Color(255, 50, 50, 255)));
   private final ColorSetting absorbColor = this.add(new ColorSetting("AbsorbColor", new Color(255, 200, 0, 255)));
   private final ColorSetting turtleColor = this.add(new ColorSetting("TurtleColor", new Color(0, 200, 150, 255)));

   public CircularStatusHud() {
      super("CircularStatus", Module.Category.HUD);
      this.setChinese("环形状态栏");
      INSTANCE = this;
   }

   public static boolean shouldHideVanillaCrosshair() {
      return INSTANCE != null && INSTANCE.isOn() && INSTANCE.hideVanillaCrosshair.getValue();
   }

   @Override
   public void onRender2D(GuiGraphicsExtractor drawContext, float tickDelta) {
      this.renderElement(drawContext, tickDelta);
   }

   @Override
   public void renderElement(GuiGraphicsExtractor context, float tickDelta) {
      if (mc.player != null && mc.getWindow() != null) {
         int centerX = mc.getWindow().getGuiScaledWidth() / 2;
         int centerY = mc.getWindow().getGuiScaledHeight() / 2;
         if (this.hideVanillaCrosshair.getValue() && this.crosshairMode.getValue() != CircularStatusHud.CrosshairMode.None) {
            float size = this.crosshairSize.getValueFloat();
            if (this.crosshairMode.getValue() == CircularStatusHud.CrosshairMode.Square) {
               float offset = size / 2.0F;
               context.fill(
                  (int)(centerX - offset), (int)(centerY - offset), (int)(centerX - offset + size), (int)(centerY - offset + size), this.crosshairColor.getValue().getRGB()
               );
            } else if (this.crosshairMode.getValue() == CircularStatusHud.CrosshairMode.SolidCircle) {
               float r = size / 4.0F;
               float thick = size / 2.0F;
               this.drawGlowArc(
                  context,
                  centerX,
                  centerY,
                  r,
                  thick,
                  0.0F,
                  360.0F,
                  this.crosshairColor.getValue(),
                  0.0F,
                  0,
                  1.0F
               );
            } else if (this.crosshairMode.getValue() == CircularStatusHud.CrosshairMode.Arcs) {
               float thick = this.crosshairThick.getValueFloat();
               float gapDeg = this.crosshairGap.getValueFloat();
               float sweep = 90.0F - gapDeg;
               if (sweep > 0.0F) {
                  float[] centers = new float[]{
                     0.0F, 90.0F, 180.0F, 270.0F
                  };

                  for (float cAngle : centers) {
                     float start = cAngle - sweep / 2.0F;
                     this.drawGlowArc(
                        context, centerX, centerY, size, thick, start, sweep, this.crosshairColor.getValue(), 0.0F, 0, 1.0F
                     );
                  }
               }
            }
         }

         long currentTime = System.currentTimeMillis();
         if (this.lastRenderTime == 0L) {
            this.lastRenderTime = currentTime;
         }

         long delta = currentTime - this.lastRenderTime;
         this.lastRenderTime = currentTime;
         float fadeSpeed = (float)delta / 300.0F;
         if (this.hasNearbyPlayer()) {
            this.fadeAlpha = Math.min(1.0F, this.fadeAlpha + fadeSpeed);
         } else {
            this.fadeAlpha = Math.max(0.0F, this.fadeAlpha - fadeSpeed);
         }

         if (!(this.fadeAlpha <= 0.0F)) {
            float gR = this.glow.getValueFloat();
            int gInt = this.sliderSetting2.getValueInt();
            float r = this.radius.getValueFloat();
            float t = this.sliderSetting.getValueFloat();
            float g = this.gap.getValueFloat();
            float maxSweep = 120.0F - g;
            float leftBgStart = 270.0F - g / 2.0F;
            float leftBgSweep = -maxSweep;
            int hpSteps = Math.round(mc.player.getHealth());
            float hpRatio = Mth.clamp(hpSteps / 20.0F, 0.0F, 1.0F);
            float leftSweep = -maxSweep * hpRatio;
            float rightBgStart = 30.0F - g / 2.0F;
            float rightBgSweep = -maxSweep;
            int abSteps = Math.round(mc.player.getAbsorptionAmount());
            float absorbRatio = Mth.clamp(abSteps / 16.0F, 0.0F, 1.0F);
            float rightSweep = -maxSweep * absorbRatio;
            float bottomBgStart = 30.0F + g / 2.0F;
            float bottomBgSweep = maxSweep;
            float turtleRatio = 0.0F;
            MobEffectInstance resistance = mc.player.getEffect(MobEffects.RESISTANCE);
            if (resistance != null && resistance.getAmplifier() >= 2) {
               int ticks = resistance.getDuration();
               int turtleSteps = Math.round(ticks / 400.0F * 100.0F);
               turtleRatio = Mth.clamp(turtleSteps / 100.0F, 0.0F, 1.0F);
            }

            float bottomSweep = maxSweep * turtleRatio;
            float currentGlobalAlpha = this.fadeAlpha * this.globalAlpha.getValueFloat();
            if (this.bgColor.getValue().getAlpha() > 0) {
               this.drawGlowArc(context, centerX, centerY, r, t, leftBgStart, leftBgSweep, this.bgColor.getValue(), gR, gInt, currentGlobalAlpha);
               this.drawGlowArc(context, centerX, centerY, r, t, rightBgStart, rightBgSweep, this.bgColor.getValue(), gR, gInt, currentGlobalAlpha);
               this.drawGlowArc(context, centerX, centerY, r, t, bottomBgStart, bottomBgSweep, this.bgColor.getValue(), gR, gInt, currentGlobalAlpha);
            }

            if (hpRatio > 0.0F) {
               this.drawGlowArc(context, centerX, centerY, r, t, leftBgStart, leftSweep, this.healthColor.getValue(), gR, gInt, currentGlobalAlpha);
            }

            if (absorbRatio > 0.0F) {
               this.drawGlowArc(context, centerX, centerY, r, t, rightBgStart, rightSweep, this.absorbColor.getValue(), gR, gInt, currentGlobalAlpha);
            }

            if (turtleRatio > 0.0F) {
               this.drawGlowArc(context, centerX, centerY, r, t, bottomBgStart, bottomSweep, this.turtleColor.getValue(), gR, gInt, currentGlobalAlpha);
            }
         }
      }
   }

   private void drawGlowArc(
      GuiGraphicsExtractor context,
      float centerX,
      float centerY,
      float radius,
      float thickness,
      float startAngle,
      float sweepAngle,
      Color color,
      float glowRad,
      int glowIntensity,
      float alphaMultiplier
   ) {
      if (!(Math.abs(sweepAngle) < 0.1F)) {
         if (!SkijaGlowRenderer.isAvailable()) {
            this.drawArc(context, centerX, centerY, radius, thickness, startAngle, sweepAngle, color, alphaMultiplier);
         } else {
            Color pureColor = new Color(color.getRed(), color.getGreen(), color.getBlue(), 255);
            Identifier tex = SkijaGlowRenderer.createArcTexture(radius, thickness, startAngle, sweepAngle, pureColor, glowRad, glowIntensity);
            if (!SkijaGlowRenderer.isTextureReady(tex)) {
               this.drawArc(context, centerX, centerY, radius, thickness, startAngle, sweepAngle, color, alphaMultiplier);
            } else {
               int[] size = SkijaGlowRenderer.getTextureSize(tex);
               if (size == null) {
                  this.drawArc(context, centerX, centerY, radius, thickness, startAngle, sweepAngle, color, alphaMultiplier);
               } else {
                  int texWidth = size[0];
                  int texHeight = size[1];
                  double scale = mc.getWindow().getGuiScale();
                  float displayWidth = (float)(texWidth / scale);
                  float displayHeight = (float)(texHeight / scale);
                  float drawX = centerX - displayWidth / 2.0F;
                  float drawY = centerY - displayHeight / 2.0F;
                  float finalAlpha = color.getAlpha() / 255.0F * alphaMultiplier;
                  GuiTextures.draw(
                     context,
                     tex,
                     (int)drawX,
                     (int)drawY,
                     (int)displayWidth,
                     (int)displayHeight,
                     Math.clamp(Math.round(finalAlpha * 255.0F), 0, 255) << 24 | 16777215
                  );
               }
            }
         }
      }
   }

   private void drawArc(
      GuiGraphicsExtractor context,
      float centerX,
      float centerY,
      float radius,
      float thickness,
      float startAngle,
      float sweepAngle,
      Color color,
      float alphaMultiplier
   ) {
      float alpha = Mth.clamp(color.getAlpha() / 255.0F * alphaMultiplier, 0.0F, 1.0F);
      if (!(alpha <= 0.01F)) {
         int argb = (int)(alpha * 255.0F) << 24 | color.getRGB() & 16777215;
         float outer = Math.max(0.5F, radius + thickness / 2.0F);
         float inner = Math.max(0.0F, radius - thickness / 2.0F);
         int segments = Math.max(8, (int)(Math.abs(sweepAngle) / 4.0F));
         GuiQuadBatch vertices = new GuiQuadBatch();

         for (int i = 0; i < segments; i++) {
            double a = Math.toRadians(startAngle + sweepAngle * i / segments);
            double b = Math.toRadians(startAngle + sweepAngle * (i + 1) / segments);
            vertices.vertex(context.pose(), centerX + (float)Math.cos(a) * outer, centerY + (float)Math.sin(a) * outer).color(argb);
            vertices.vertex(context.pose(), centerX + (float)Math.cos(b) * outer, centerY + (float)Math.sin(b) * outer).color(argb);
            vertices.vertex(context.pose(), centerX + (float)Math.cos(b) * inner, centerY + (float)Math.sin(b) * inner).color(argb);
            vertices.vertex(context.pose(), centerX + (float)Math.cos(a) * inner, centerY + (float)Math.sin(a) * inner).color(argb);
         }

         vertices.submit();
      }
   }

   private boolean hasNearbyPlayer() {
      if (mc.level != null && mc.player != null) {
         float range = this.fadeRange.getValueFloat();
         if (range <= 0.0F) {
            return true;
         }

         float rangeSq = range * range;

         for (Player player : mc.level.players()) {
            if (player != mc.player && player.isAlive() && player.distanceToSqr(mc.player) <= rangeSq) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   @Override
   public String getElementName() {
      return this.getChinese() != null ? this.getChinese() : this.getName();
   }

   @Override
   public int getElementX() {
      return mc.getWindow() == null ? 0 : mc.getWindow().getGuiScaledWidth() / 2 - this.getElementWidth() / 2;
   }

   @Override
   public void setElementX(int x) {
   }

   @Override
   public int getElementY() {
      return mc.getWindow() == null ? 0 : mc.getWindow().getGuiScaledHeight() / 2 - this.getElementHeight() / 2;
   }

   @Override
   public void setElementY(int y) {
   }

   @Override
   public int getElementWidth() {
      return (int)(this.radius.getValueFloat() * 2.0F);
   }

   @Override
   public int getElementHeight() {
      return (int)(this.radius.getValueFloat() * 2.0F);
   }

   @Override
   public boolean isElementVisible() {
      return this.isOn();
   }

   @Override
   public String flowerConfigClassId() {
      return "CircularStatusHud";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.hideVanillaCrosshair == setting) {
         return "hideVanillaCrosshair";
      } else if (this.crosshairMode == setting) {
         return "crosshairMode";
      } else if (this.crosshairSize == setting) {
         return "crosshairSize";
      } else if (this.crosshairColor == setting) {
         return "crosshairColor";
      } else if (this.crosshairThick == setting) {
         return "crosshairThick";
      } else if (this.crosshairGap == setting) {
         return "crosshairGap";
      } else if (this.radius == setting) {
         return "radius";
      } else if (this.sliderSetting == setting) {
         return "thickness";
      } else if (this.gap == setting) {
         return "gap";
      } else if (this.glow == setting) {
         return "glow";
      } else if (this.sliderSetting2 == setting) {
         return "glowIntensity";
      } else if (this.globalAlpha == setting) {
         return "globalAlpha";
      } else if (this.fadeRange == setting) {
         return "fadeRange";
      } else if (this.bgColor == setting) {
         return "bgColor";
      } else if (this.healthColor == setting) {
         return "healthColor";
      } else if (this.absorbColor == setting) {
         return "absorbColor";
      } else {
         return this.turtleColor == setting ? "turtleColor" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum CrosshairMode {
      None,
      Square,
      Arcs,
      SolidCircle;
   }
}
