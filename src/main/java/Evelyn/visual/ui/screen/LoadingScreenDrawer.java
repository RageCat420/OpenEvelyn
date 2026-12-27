package Evelyn.visual.ui.screen;

import Evelyn.visual.module.MenuThemes;
import Evelyn.visual.render.SkijaUi;
import Evelyn.visual.ui.UiTheme;
import Evelyn.visual.ui.prism.PrismSurfaces;
import io.github.humbleui.skija.Canvas;

public final class LoadingScreenDrawer {
   private LoadingScreenDrawer() {
   }

   public static void draw(Canvas canvas, float var1, float var2, float var3) {
      if (!(var1 <= 0.0F) && !(var2 <= 0.0F)) {
         if (MenuThemes.prismForScreen()) {
            PrismSurfaces.loading(canvas, var1, var2, var3);
         } else {
            ScreenBackdrop.draw(canvas, var1, var2, 176);
            float var4 = var1 * 0.5F;
            float var5 = Math.min(38.0F, Math.max(26.0F, var1 * 0.05F));
            float var6 = var5 * 0.14F;
            float var7 = UiControls.brandWidth("Evelyn", var5, var6);
            float var8 = var2 * 0.5F - var5 * 1.1F - 26.0F;
            UiControls.brand(canvas, "Evelyn", var4 - var7 * 0.5F, var8, var5 * 1.1F, -854792, var5, var6);
            String text = "LOADING CLIENT RESOURCES";
            float var10 = 2.4F;
            float var11 = UiControls.brandWidth(text, 7.2F, var10);
            UiControls.brand(canvas, text, var4 - var11 * 0.5F, var8 + var5 * 1.1F + 10.0F, 12.0F, -6643024, 7.2F, var10);
            drawProgressBar(canvas, var1, var4, var8 + var5 * 1.1F + 40.0F, var3);
         }
      }
   }

   private static void drawProgressBar(Canvas canvas, float var1, float var2, float var3, float var4) {
      float var5 = Math.min(268.0F, Math.max(160.0F, var1 * 0.34F));
      float var6 = 4.0F;
      float var7 = var2 - var5 * 0.5F;
      float var8 = var6 * 0.5F;
      int var9 = UiTheme.accent();
      SkijaUi.rounded(canvas, var7, var3, var5, var6, var8, -937680335);
      if (var4 < 0.0F) {
         float var10 = var5 * 0.32F;
         float var11 = var5 - var10;
         float var12 = (float)(System.currentTimeMillis() % 1400L) / 1400.0F;
         float var13 = (float)(
            0.5
               - 0.5
                  * Math.cos(var12 * 3.141592653589793 * 2.0)
         );
         SkijaUi.rounded(canvas, var7 + var11 * var13, var3, var10, var6, var8, var9);
      } else {
         float var14 = Math.max(0.0F, Math.min(1.0F, var4));
         if (var14 > 0.0F) {
            SkijaUi.rounded(canvas, var7, var3, Math.max(var6, var5 * var14), var6, var8, var9);
         }

         String text2 = Math.round(var14 * 100.0F) + "%";
         float var16 = SkijaUi.textWidth(text2, 7.6F);
         SkijaUi.text(
            canvas,
            text2,
            var2 - var16 * 0.5F,
            var3 + 12.0F,
            12.0F,
            -6643024,
            7.6F
         );
      }
   }
}
