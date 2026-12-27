package Evelyn.visual.ui.screen;

import Evelyn.visual.module.MenuThemes;
import Evelyn.visual.render.SkijaUi;
import Evelyn.visual.ui.UiTheme;
import Evelyn.visual.ui.prism.PrismSurfaces;
import io.github.humbleui.skija.Canvas;

public final class LoadingScreenDrawer {
   private LoadingScreenDrawer() {
   }

   public static void draw(Canvas canvas, float width, float height, float progress) {
      if (!(width <= 0.0F) && !(height <= 0.0F)) {
         if (MenuThemes.prismForScreen()) {
            PrismSurfaces.loading(canvas, width, height, progress);
         } else {
            ScreenBackdrop.draw(canvas, width, height, 176);
            float centerX = width * 0.5F;
            float titleFontSize = Math.min(38.0F, Math.max(26.0F, width * 0.05F));
            float titleSpacing = titleFontSize * 0.14F;
            float titleWidth = UiControls.brandWidth("Evelyn", titleFontSize, titleSpacing);
            float titleY = height * 0.5F - titleFontSize * 1.1F - 26.0F;
            UiControls.brand(canvas, "Evelyn", centerX - titleWidth * 0.5F, titleY, titleFontSize * 1.1F, -854792, titleFontSize, titleSpacing);
            String text = "LOADING CLIENT RESOURCES";
            float subtitleSpacing = 2.4F;
            float subtitleWidth = UiControls.brandWidth(text, 7.2F, subtitleSpacing);
            UiControls.brand(canvas, text, centerX - subtitleWidth * 0.5F, titleY + titleFontSize * 1.1F + 10.0F, 12.0F, -6643024, 7.2F, subtitleSpacing);
            drawProgressBar(canvas, width, centerX, titleY + titleFontSize * 1.1F + 40.0F, progress);
         }
      }
   }

   private static void drawProgressBar(Canvas canvas, float width, float centerX, float barY, float progress) {
      float barWidth = Math.min(268.0F, Math.max(160.0F, width * 0.34F));
      float barHeight = 4.0F;
      float barX = centerX - barWidth * 0.5F;
      float barRadius = barHeight * 0.5F;
      int accent2 = UiTheme.accent();
      SkijaUi.rounded(canvas, barX, barY, barWidth, barHeight, barRadius, -937680335);
      if (progress < 0.0F) {
         float segmentWidth = barWidth * 0.32F;
         float segmentTravel = barWidth - segmentWidth;
         float now = (float)(System.currentTimeMillis() % 1400L) / 1400.0F;
         float pulse = (float)(
            0.5
               - 0.5
                  * Math.cos(now * 3.141592653589793 * 2.0)
         );
         SkijaUi.rounded(canvas, barX + segmentTravel * pulse, barY, segmentWidth, barHeight, barRadius, accent2);
      } else {
         float progressFraction = Math.max(0.0F, Math.min(1.0F, progress));
         if (progressFraction > 0.0F) {
            SkijaUi.rounded(canvas, barX, barY, Math.max(barHeight, barWidth * progressFraction), barHeight, barRadius, accent2);
         }

         String text2 = Math.round(progressFraction * 100.0F) + "%";
         float percentWidth = SkijaUi.textWidth(text2, 7.6F);
         SkijaUi.text(
            canvas,
            text2,
            centerX - percentWidth * 0.5F,
            barY + 12.0F,
            12.0F,
            -6643024,
            7.6F
         );
      }
   }
}
