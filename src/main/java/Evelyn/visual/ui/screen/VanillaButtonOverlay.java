package Evelyn.visual.ui.screen;

import Evelyn.visual.module.MenuThemes;
import Evelyn.visual.render.SkijaUi;
import Evelyn.visual.ui.SkijaScreen;
import Evelyn.visual.ui.UiTheme;
import Evelyn.visual.ui.prism.PrismStyle;
import io.github.humbleui.skija.Canvas;
import io.github.humbleui.skija.Paint;
import io.github.humbleui.skija.PaintMode;
import io.github.humbleui.types.RRect;
import java.util.ArrayList;
import java.util.List;

public final class VanillaButtonOverlay implements SkijaScreen {
   public static final VanillaButtonOverlay INSTANCE = new VanillaButtonOverlay();
   private static final int BLUE = -9257484;
   private static final Paint OUTLINE = new Paint().setAntiAlias(true).setMode(PaintMode.STROKE).setStrokeWidth(1.0F);
   private static final List<VanillaButtonOverlay.ButtonState> PENDING_BUTTONS = new ArrayList<>();
   private static volatile List<VanillaButtonOverlay.ButtonState> renderedButtons = List.of();

   private VanillaButtonOverlay() {
   }

   public static synchronized void beginFrame() {
      PENDING_BUTTONS.clear();
   }

   public static synchronized void add(int var0, int var1, int var2, int var3, String text, boolean var5, boolean var6, float var7) {
      if (var2 > 0 && var3 > 0) {
         PENDING_BUTTONS.add(
            new VanillaButtonOverlay.ButtonState(
               var0,
               var1,
               var2,
               var3,
               text == null ? "" : text,
               var5,
               var6,
               Math.max(0.0F, Math.min(1.0F, var7))
            )
         );
      }
   }

   public static synchronized void endFrame() {
      renderedButtons = List.copyOf(PENDING_BUTTONS);
   }

   @Override
   public void renderSkija(Canvas canvas) {
      for (VanillaButtonOverlay.ButtonState buttonState : renderedButtons) {
         drawButton(canvas, buttonState);
      }
   }

   private static void drawButton(Canvas canvas, VanillaButtonOverlay.ButtonState buttonState) {
      float var2 = buttonState.x;
      float var3 = buttonState.y;
      float var4 = buttonState.width;
      float var5 = buttonState.height;
      float var6 = Math.max(3.5F, Math.min(6.0F, var5 * 0.28F));
      int var7 = Math.round(buttonState.alpha * 255.0F);
      int var8 = buttonState.active ? (buttonState.hovered ? 235 : 118) : 42;
      if (MenuThemes.prismForScreen()) {
         float var13 = buttonState.alpha * (buttonState.active ? 1.0F : 0.52F);
         PrismStyle.glass(
            canvas, var2, var3, var4, var5, var6, buttonState.hovered ? var2 + var4 * 0.76F : -1.0F, buttonState.hovered ? var3 + var5 * 0.3F : -1.0F, var13, false
         );
         float var14 = Math.max(7.0F, Math.min(9.0F, var5 * 0.43F));
         String text = fit(buttonState.label, Math.max(1.0F, var4 - 13.0F), var14);
         SkijaUi.boldText(
            canvas,
            text,
            var2 + (var4 - SkijaUi.boldTextWidth(text, var14)) * 0.5F,
            var3,
            var5,
            PrismStyle.alpha(buttonState.hovered ? -6426396 : -593158, var13),
            var14
         );
      } else {
         if (buttonState.active && buttonState.hovered) {
            SkijaUi.rounded(canvas, var2, var3, var4, var5, var6, UiTheme.withAlpha(-9257484, 38 * var7 / 255));
            SkijaUi.rounded(canvas, var2 + 3.0F, var3 + 5.0F, 3.0F, Math.max(1.0F, var5 - 10.0F), 1.5F, UiTheme.withAlpha(-9257484, 225 * var7 / 255));
            OUTLINE.setColor(UiTheme.withAlpha(-9257484, 115 * var7 / 255));
            canvas.drawLine(var2 + var6, var3 + var5 - 1.5F, var2 + var4 - var6, var3 + var5 - 1.5F, OUTLINE);
         }

         OUTLINE.setColor(UiTheme.withAlpha(-9257484, var8 * var7 / 255));
         canvas.drawRRect(RRect.makeXYWH(var2 + 0.5F, var3 + 0.5F, Math.max(0.0F, var4 - 1.0F), Math.max(0.0F, var5 - 1.0F), var6), OUTLINE);
         float var9 = Math.max(7.0F, Math.min(9.0F, var5 * 0.43F));
         String text2 = fit(buttonState.label, Math.max(0.0F, var4 - 16.0F), var9);
         float var11 = SkijaUi.boldTextWidth(text2, var9);
         int var12 = buttonState.active ? (buttonState.hovered ? -854792 : -6643024) : -10722190;
         SkijaUi.boldText(canvas, text2, var2 + (var4 - var11) * 0.5F, var3, var5, UiTheme.withAlpha(var12, var7), var9);
      }
   }

   private static String fit(String text, float var1, float var2) {
      if (SkijaUi.boldTextWidth(text, var2) <= var1) {
         return text;
      }

      String text2 = "...";
      int count = text.length();

      while (count > 0 && SkijaUi.boldTextWidth(text.substring(0, count) + text2, var2) > var1) {
         count = text.offsetByCodePoints(count, -1);
      }

      return count == 0 ? "" : text.substring(0, count) + text2;
   }

   private record ButtonState(float x, float y, float width, float height, String label, boolean hovered, boolean active, float alpha) {
   }
}
