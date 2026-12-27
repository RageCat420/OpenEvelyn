package Evelyn.visual.ui.hud;

import Evelyn.visual.event.events.Render2DEvent;
import Evelyn.visual.render.SkijaRenderer;
import Evelyn.visual.render.SkijaUi;
import Evelyn.visual.setting.settings.BooleanSetting;
import Evelyn.visual.setting.settings.ColorSetting;
import Evelyn.visual.setting.settings.DoubleSetting;
import Evelyn.visual.setting.settings.EnumSetting;
import Evelyn.visual.setting.settings.IntSetting;
import Evelyn.visual.setting.settings.StringSetting;
import Evelyn.visual.ui.clickgui.PopClickGuiScreen;
import Evelyn.visual.util.render.ColorUtils;
import io.github.humbleui.skija.Canvas;
import io.github.humbleui.skija.FilterTileMode;
import io.github.humbleui.skija.Image;
import io.github.humbleui.skija.ImageFilter;
import io.github.humbleui.skija.Paint;
import io.github.humbleui.skija.SamplingMode;
import io.github.humbleui.types.Rect;
import java.awt.Color;
import net.minecraft.resources.Identifier;

public final class WatermarkHUD extends EpsilonHudModule {
   private static final Identifier LOGO_TEXTURE = Identifier.fromNamespaceAndPath("setsuna", "textures/hud/watermark_logo.png");
   private static final Paint LOGO_PAINT = new Paint().setAntiAlias(true);
   public static final WatermarkHUD INSTANCE = new WatermarkHUD();
   public final DoubleSetting scale = this.add(
      new DoubleSetting(
         "Scale",
         1.0,
         0.65,
         3.2,
         0.05
      )
   );
   public final BooleanSetting devName = this.add(new BooleanSetting("Dev Name", false));
   public final StringSetting rename = this.add(new StringSetting("Rename", ""));
   public final ColorSetting textColor = this.add(new ColorSetting("Text Color", new Color(255, 255, 255), false));
   public final BooleanSetting firstCharacterRainbow = this.add(new BooleanSetting("First Character Rainbow", false));
   public final BooleanSetting logo = this.add(new BooleanSetting("Logo", false));
   public final BooleanSetting logoAntiAlias = this.add(new BooleanSetting("Logo Anti-Alias", true).visibleWhen(this.logo::get));
   public final BooleanSetting background = this.add(new BooleanSetting("Background", true));
   public final ColorSetting backgroundColor = this.add(
      new ColorSetting("Background Color", new Color(12, 16, 18, 174), true).visibleWhen(this.background::get)
   );
   public final BooleanSetting border = this.add(new BooleanSetting("Border", true));
   public final DoubleSetting borderRadius = this.add(
      new DoubleSetting(
            "Border Radius",
            4.0,
            0.0,
            14.0,
            0.5
         )
         .visibleWhen(() -> this.background.get() || this.border.get())
   );
   public final EnumSetting<HudRenderUtil.BorderMode> borderMode = this.add(
      new EnumSetting<>("Border Mode", HudRenderUtil.BorderMode.Single).visibleWhen(this.border::get)
   );
   public final ColorSetting borderColor = this.add(
      new ColorSetting("Border Color", new Color(75, 155, 255), false)
         .visibleWhen(() -> this.border.get() && this.borderMode.is(HudRenderUtil.BorderMode.Single))
   );
   public final ColorSetting borderStart = this.add(
      new ColorSetting("Border Start", new Color(66, 225, 255), false)
         .visibleWhen(() -> this.border.get() && this.borderMode.is(HudRenderUtil.BorderMode.Gradient))
   );
   public final ColorSetting borderEnd = this.add(
      new ColorSetting("Border End", new Color(126, 92, 255), false)
         .visibleWhen(() -> this.border.get() && this.borderMode.is(HudRenderUtil.BorderMode.Gradient))
   );
   public final BooleanSetting shadow = this.add(new BooleanSetting("Shadow", false));
   public final BooleanSetting glow = this.add(new BooleanSetting("Glow", false));
   public final IntSetting glowStrength = this.add(new IntSetting("Glow Strength", 8, 1, 10, 1).visibleWhen(this.glow::get));

   private WatermarkHUD() {
      super("Watermark HUD", 4, 4, 90.0F, 14.0F);
      this.setEnabled(true);
   }

   @Override
   protected void renderHud(Render2DEvent event) {
      if (!this.noPlayer()) {
         float scaleValue = this.scale.get().floatValue();
         float var3 = 11.0F * scaleValue;
         float var4 = var3 * 1.28F;
         float var5 = 5.0F * scaleValue;
         float var6 = 2.0F * scaleValue;
         String text = this.rename.get().trim();
         String text2 = text.isEmpty() ? "" : text + " 26.1";
         if (this.devName.get()) {
            text2 = text2 + (text2.isEmpty() ? "" : " / ") + "Flower";
         }

         String text3 = text2;
         boolean var10 = this.logo.get() && this.mc.screen instanceof PopClickGuiScreen;
         SkijaRenderer.BorrowedImage borrowedImage = null;
         if (this.logo.get() && !var10) {
            try {
               borrowedImage = SkijaRenderer.borrowTexture(LOGO_TEXTURE);
            } catch (Throwable error) {
            }
         }

         try (SkijaRenderer.BorrowedImage borrowedImage2 = borrowedImage) {
            boolean var13 = borrowedImage2 != null;
            boolean var14 = var13 || var10;
            float var15 = var4;
            float var16 = 3.0F * scaleValue;
            float var17 = var14 ? var15 + var16 : 0.0F;
            float var18 = SkijaUi.textWidthWithFallback(text3, var3) + var5 * 2.0F + var17;
            float var19 = var4 + var6 * 2.0F;
            float var20 = this.renderX(event, var18);
            float var21 = this.renderY(event, var19);
            float var22 = var20 + var5 + var17;
            Rect rect = Rect.makeXYWH(var20 + var5, var21 + var6, var15, var15);
            int var24 = this.textColor.argb();
            int var25 = ColorUtils.rainbow(2600L, var24 >>> 24 & 0xFF).getRGB();
            boolean var26 = this.firstCharacterRainbow.get();
            boolean var27 = this.logoAntiAlias.get();
            float borderRadiusValue = Math.min(this.borderRadius.get().floatValue() * scaleValue, var19 * 0.5F);
            this.updateBounds(var18, var19);
            if (this.background.get()) {
               HudRenderUtil.coloredSurface(event.canvas(), var20, var21, var18, var19, borderRadiusValue, this.backgroundColor.argb(), HudFusionManager.Edges.NONE);
            }

            if (this.border.get()) {
               HudRenderUtil.border(
                  event.canvas(),
                  var20,
                  var21,
                  var18,
                  var19,
                  borderRadiusValue,
                  1.2F * scaleValue,
                  1.0F,
                  this.borderMode.get(),
                  this.borderColor.argb(),
                  this.borderStart.argb(),
                  this.borderEnd.argb(),
                  255
               );
            }

            Runnable action = () -> {
               if (var13) {
                  drawLogo(event.canvas(), borrowedImage2.image(), rect, var27);
               }

               drawWatermarkText(event.canvas(), text3, var22, var21 + var6, var4, var3, var24, var25, var26, false);
            };
            if (this.glow.get()) {
               SkijaUi.glowLayer(event.canvas(), var20, var21, var18, var19, 4.0F * scaleValue, this.glowStrength.get(), action);
            }

            if (this.shadow.get()) {
               if (var13) {
                  drawLogoShadow(event.canvas(), borrowedImage2.image(), rect, scaleValue, var27);
                  drawLogo(event.canvas(), borrowedImage2.image(), rect, var27);
               }

               drawWatermarkText(event.canvas(), text3, var22, var21 + var6, var4, var3, var24, var25, var26, true);
            } else {
               action.run();
            }
         }
      }
   }

   private static void drawWatermarkText(
      Canvas canvas, String text, float var2, float var3, float var4, float var5, int var6, int var7, boolean var8, boolean var9
   ) {
      if (var8 && !text.isEmpty()) {
         int var10 = text.offsetByCodePoints(0, 1);
         String text3 = text.substring(0, var10);
         String text2 = text.substring(var10);
         if (var9) {
            SkijaUi.textShadowWithFallback(canvas, text3, var2, var3, var4, var7, var5);
         } else {
            SkijaUi.textWithFallback(canvas, text3, var2, var3, var4, var7, var5);
         }

         float var13 = var2 + SkijaUi.textWidthWithFallback(text3, var5);
         if (var9) {
            SkijaUi.textShadowWithFallback(canvas, text2, var13, var3, var4, var6, var5);
         } else {
            SkijaUi.textWithFallback(canvas, text2, var13, var3, var4, var6, var5);
         }
      } else {
         if (var9) {
            SkijaUi.textShadowWithFallback(canvas, text, var2, var3, var4, var6, var5);
         } else {
            SkijaUi.textWithFallback(canvas, text, var2, var3, var4, var6, var5);
         }
      }
   }

   private static void drawLogo(Canvas canvas, Image image, Rect rect, boolean var3) {
      Rect rect2 = Rect.makeXYWH(0.0F, 0.0F, image.getWidth(), image.getHeight());
      LOGO_PAINT.setAntiAlias(var3).setColor(-1).setAlpha(255);
      if (!var3) {
         LOGO_PAINT.setImageFilter(null);
         canvas.drawImageRect(image, rect2, rect, SamplingMode.DEFAULT, LOGO_PAINT, true);
      } else {
         try {
            ImageFilter imageFilter = ImageFilter.makeBlur(0.32F, 0.32F, FilterTileMode.DECAL);

            try {
               LOGO_PAINT.setImageFilter(imageFilter);
               canvas.drawImageRect(image, rect2, rect, SamplingMode.MITCHELL, LOGO_PAINT, true);
            } catch (Throwable error2) {
               if (imageFilter != null) {
                  try {
                     imageFilter.close();
                  } catch (Throwable error) {
                     error2.addSuppressed(error);
                  }
               }

               throw error2;
            }

            if (imageFilter != null) {
               imageFilter.close();
            }
         } finally {
            LOGO_PAINT.setImageFilter(null).setAlpha(255);
         }
      }
   }

   private static void drawLogoShadow(Canvas canvas, Image image, Rect rect, float var3, boolean var4) {
      float var5 = Math.max(0.7F, var3);
      float var6 = Math.max(0.35F, var3 * 0.45F);
      Rect rect2 = Rect.makeXYWH(0.0F, 0.0F, image.getWidth(), image.getHeight());

      try {
         ImageFilter imageFilter = ImageFilter.makeDropShadowOnly(var5, var5, var6, var6, -1610612736);

         try {
            LOGO_PAINT.setAntiAlias(var4).setImageFilter(imageFilter).setColor(-1).setAlpha(255);
            canvas.drawImageRect(image, rect2, rect, var4 ? SamplingMode.MITCHELL : SamplingMode.DEFAULT, LOGO_PAINT, true);
         } catch (Throwable error) {
            if (imageFilter != null) {
               try {
                  imageFilter.close();
               } catch (Throwable error2) {
                  error.addSuppressed(error2);
               }
            }

            throw error;
         }

         if (imageFilter != null) {
            imageFilter.close();
         }
      } finally {
         LOGO_PAINT.setImageFilter(null).setAlpha(255);
      }
   }

   @Override
   public int editorColor() {
      return this.textColor.argb();
   }
}
