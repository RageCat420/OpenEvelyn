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

   public static synchronized void add(int x, int y, int width, int height, String text, boolean hovered, boolean active, float alpha) {
      if (width > 0 && height > 0) {
         PENDING_BUTTONS.add(
            new VanillaButtonOverlay.ButtonState(
               x,
               y,
               width,
               height,
               text == null ? "" : text,
               hovered,
               active,
               Math.max(0.0F, Math.min(1.0F, alpha))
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
      float buttonX = buttonState.x;
      float buttonY = buttonState.y;
      float width2 = buttonState.width;
      float height2 = buttonState.height;
      float radius = Math.max(3.5F, Math.min(6.0F, height2 * 0.28F));
      int alpha255 = Math.round(buttonState.alpha * 255.0F);
      int outlineAlpha = buttonState.active ? (buttonState.hovered ? 235 : 118) : 42;
      if (MenuThemes.prismForScreen()) {
         float effectiveAlpha = buttonState.alpha * (buttonState.active ? 1.0F : 0.52F);
         PrismStyle.glass(
            canvas, buttonX, buttonY, width2, height2, radius, buttonState.hovered ? buttonX + width2 * 0.76F : -1.0F, buttonState.hovered ? buttonY + height2 * 0.3F : -1.0F, effectiveAlpha, false
         );
         float prismFontSize = Math.max(7.0F, Math.min(9.0F, height2 * 0.43F));
         String text = fit(buttonState.label, Math.max(1.0F, width2 - 13.0F), prismFontSize);
         SkijaUi.boldText(
            canvas,
            text,
            buttonX + (width2 - SkijaUi.boldTextWidth(text, prismFontSize)) * 0.5F,
            buttonY,
            height2,
            PrismStyle.alpha(buttonState.hovered ? -6426396 : -593158, effectiveAlpha),
            prismFontSize
         );
      } else {
         if (buttonState.active && buttonState.hovered) {
            SkijaUi.rounded(canvas, buttonX, buttonY, width2, height2, radius, UiTheme.withAlpha(-9257484, 38 * alpha255 / 255));
            SkijaUi.rounded(canvas, buttonX + 3.0F, buttonY + 5.0F, 3.0F, Math.max(1.0F, height2 - 10.0F), 1.5F, UiTheme.withAlpha(-9257484, 225 * alpha255 / 255));
            OUTLINE.setColor(UiTheme.withAlpha(-9257484, 115 * alpha255 / 255));
            canvas.drawLine(buttonX + radius, buttonY + height2 - 1.5F, buttonX + width2 - radius, buttonY + height2 - 1.5F, OUTLINE);
         }

         OUTLINE.setColor(UiTheme.withAlpha(-9257484, outlineAlpha * alpha255 / 255));
         canvas.drawRRect(RRect.makeXYWH(buttonX + 0.5F, buttonY + 0.5F, Math.max(0.0F, width2 - 1.0F), Math.max(0.0F, height2 - 1.0F), radius), OUTLINE);
         float fontSize = Math.max(7.0F, Math.min(9.0F, height2 * 0.43F));
         String text2 = fit(buttonState.label, Math.max(0.0F, width2 - 16.0F), fontSize);
         float textWidth = SkijaUi.boldTextWidth(text2, fontSize);
         int textColor = buttonState.active ? (buttonState.hovered ? -854792 : -6643024) : -10722190;
         SkijaUi.boldText(canvas, text2, buttonX + (width2 - textWidth) * 0.5F, buttonY, height2, UiTheme.withAlpha(textColor, alpha255), fontSize);
      }
   }

   private static String fit(String text, float maxWidth, float fontSize) {
      if (SkijaUi.boldTextWidth(text, fontSize) <= maxWidth) {
         return text;
      }

      String text2 = "...";
      int count = text.length();

      while (count > 0 && SkijaUi.boldTextWidth(text.substring(0, count) + text2, fontSize) > maxWidth) {
         count = text.offsetByCodePoints(count, -1);
      }

      return count == 0 ? "" : text.substring(0, count) + text2;
   }

   private record ButtonState(float x, float y, float width, float height, String label, boolean hovered, boolean active, float alpha) {
   }
}
