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
         float fontSize = 11.0F * scaleValue;
         float lineHeight = fontSize * 1.28F;
         float paddingX = 5.0F * scaleValue;
         float paddingY = 2.0F * scaleValue;
         String text = this.rename.get().trim();
         String text2 = text.isEmpty() ? "" : text + " 26.1";
         if (this.devName.get()) {
            text2 = text2 + (text2.isEmpty() ? "" : " / ") + "Flower";
         }

         String text3 = text2;
         boolean instance = this.logo.get() && this.mc.screen instanceof PopClickGuiScreen;
         SkijaRenderer.BorrowedImage borrowedImage = null;
         if (this.logo.get() && !instance) {
            try {
               borrowedImage = SkijaRenderer.borrowTexture(LOGO_TEXTURE);
            } catch (Throwable error) {
            }
         }

         try (SkijaRenderer.BorrowedImage borrowedImage2 = borrowedImage) {
            boolean present = borrowedImage2 != null;
            boolean hasLogo = present || instance;
            float logoSize = lineHeight;
            float logoGap = 3.0F * scaleValue;
            float logoOffset = hasLogo ? logoSize + logoGap : 0.0F;
            float totalWidth = SkijaUi.textWidthWithFallback(text3, fontSize) + paddingX * 2.0F + logoOffset;
            float totalHeight = lineHeight + paddingY * 2.0F;
            float panelX = this.renderX(event, totalWidth);
            float panelY = this.renderY(event, totalHeight);
            float textX = panelX + paddingX + logoOffset;
            Rect rect = Rect.makeXYWH(panelX + paddingX, panelY + paddingY, logoSize, logoSize);
            int argb2 = this.textColor.argb();
            int color = ColorUtils.rainbow(2600L, argb2 >>> 24 & 0xFF).getRGB();
            boolean firstCharRainbow = this.firstCharacterRainbow.get();
            boolean logoAntiAliasEnabled = this.logoAntiAlias.get();
            float borderRadiusValue = Math.min(this.borderRadius.get().floatValue() * scaleValue, totalHeight * 0.5F);
            this.updateBounds(totalWidth, totalHeight);
            if (this.background.get()) {
               HudRenderUtil.coloredSurface(event.canvas(), panelX, panelY, totalWidth, totalHeight, borderRadiusValue, this.backgroundColor.argb(), HudFusionManager.Edges.NONE);
            }

            if (this.border.get()) {
               HudRenderUtil.border(
                  event.canvas(),
                  panelX,
                  panelY,
                  totalWidth,
                  totalHeight,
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
               if (present) {
                  drawLogo(event.canvas(), borrowedImage2.image(), rect, logoAntiAliasEnabled);
               }

               drawWatermarkText(event.canvas(), text3, textX, panelY + paddingY, lineHeight, fontSize, argb2, color, firstCharRainbow, false);
            };
            if (this.glow.get()) {
               SkijaUi.glowLayer(event.canvas(), panelX, panelY, totalWidth, totalHeight, 4.0F * scaleValue, this.glowStrength.get(), action);
            }

            if (this.shadow.get()) {
               if (present) {
                  drawLogoShadow(event.canvas(), borrowedImage2.image(), rect, scaleValue, logoAntiAliasEnabled);
                  drawLogo(event.canvas(), borrowedImage2.image(), rect, logoAntiAliasEnabled);
               }

               drawWatermarkText(event.canvas(), text3, textX, panelY + paddingY, lineHeight, fontSize, argb2, color, firstCharRainbow, true);
            } else {
               action.run();
            }
         }
      }
   }

   private static void drawWatermarkText(
      Canvas canvas, String text, float x, float y, float lineHeight, float fontSize, int mainColor, int firstCharColor, boolean firstCharRainbow, boolean shadow
   ) {
      if (firstCharRainbow && !text.isEmpty()) {
         int splitIndex = text.offsetByCodePoints(0, 1);
         String text3 = text.substring(0, splitIndex);
         String text2 = text.substring(splitIndex);
         if (shadow) {
            SkijaUi.textShadowWithFallback(canvas, text3, x, y, lineHeight, firstCharColor, fontSize);
         } else {
            SkijaUi.textWithFallback(canvas, text3, x, y, lineHeight, firstCharColor, fontSize);
         }

         float restX = x + SkijaUi.textWidthWithFallback(text3, fontSize);
         if (shadow) {
            SkijaUi.textShadowWithFallback(canvas, text2, restX, y, lineHeight, mainColor, fontSize);
         } else {
            SkijaUi.textWithFallback(canvas, text2, restX, y, lineHeight, mainColor, fontSize);
         }
      } else {
         if (shadow) {
            SkijaUi.textShadowWithFallback(canvas, text, x, y, lineHeight, mainColor, fontSize);
         } else {
            SkijaUi.textWithFallback(canvas, text, x, y, lineHeight, mainColor, fontSize);
         }
      }
   }

   private static void drawLogo(Canvas canvas, Image image, Rect rect, boolean antiAlias) {
      Rect rect2 = Rect.makeXYWH(0.0F, 0.0F, image.getWidth(), image.getHeight());
      LOGO_PAINT.setAntiAlias(antiAlias).setColor(-1).setAlpha(255);
      if (!antiAlias) {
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

   private static void drawLogoShadow(Canvas canvas, Image image, Rect rect, float scaleFactor, boolean antiAlias) {
      float shadowOffset = Math.max(0.7F, scaleFactor);
      float shadowSigma = Math.max(0.35F, scaleFactor * 0.45F);
      Rect rect2 = Rect.makeXYWH(0.0F, 0.0F, image.getWidth(), image.getHeight());

      try {
         ImageFilter imageFilter = ImageFilter.makeDropShadowOnly(shadowOffset, shadowOffset, shadowSigma, shadowSigma, -1610612736);

         try {
            LOGO_PAINT.setAntiAlias(antiAlias).setImageFilter(imageFilter).setColor(-1).setAlpha(255);
            canvas.drawImageRect(image, rect2, rect, antiAlias ? SamplingMode.MITCHELL : SamplingMode.DEFAULT, LOGO_PAINT, true);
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
