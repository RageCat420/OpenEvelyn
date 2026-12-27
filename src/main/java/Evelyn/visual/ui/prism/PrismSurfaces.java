package Evelyn.visual.ui.prism;

import Evelyn.visual.render.SkijaUi;
import io.github.humbleui.skija.Canvas;

public final class PrismSurfaces {
   private PrismSurfaces() {
   }

   public static String hint(String text) {
      if ("Offline username".equals(text)) {
         return "离线用户名";
      } else if ("Minecraft access token".equals(text)) {
         return "输入 Minecraft 访问令牌";
      } else {
         return "Search...".equals(text) ? "搜索歌曲或歌手" : text;
      }
   }

   public static void field(Canvas canvas, float x, float y, float width, float height, boolean focused, boolean hovered) {
      PrismStyle.glass(canvas, x, y, width, height, 3.0F, hovered ? x + width * 0.6F : -1.0F, hovered ? y : -1.0F, 1.0F, false);
      if (focused) {
         SkijaUi.rounded(canvas, x + 3.0F, y + height - 2.0F, width - 6.0F, 1.0F, 0.5F, -6426396);
      }
   }

   public static void hud(Canvas canvas, float x, float y, float width, float height, float radius, int color) {
      float alpha = (color >>> 24) / 255.0F;
      if (!(alpha <= 0.0F) && !(width < 2.0F) && !(height < 2.0F)) {
         PrismStyle.glass(canvas, x, y, width, height, radius, -1.0F, -1.0F, alpha, false);
         if (width > 3.0F && height > 3.0F) {
            SkijaUi.rounded(canvas, x + 1.0F, y + 1.0F, width - 2.0F, height - 2.0F, Math.max(0.0F, radius - 1.0F), PrismStyle.alpha(color, 0.2F * alpha));
         }
      }
   }

   public static void loading(Canvas canvas, float width, float height, float progress) {
      if (!(width <= 0.0F) && !(height <= 0.0F)) {
         PrismStyle.backdrop(canvas, width, height, width * 0.52F, height * 0.44F, false, false);
         float scale = Math.min(1.75F, Math.min(width / 294.0F, height / 160.0F));
         float boxWidth = 224.0F * scale;
         float boxHeight = 82.0F * scale;
         float boxX = (width - boxWidth) * 0.5F;
         float boxY = (height - boxHeight) * 0.5F;
         PrismStyle.glass(canvas, boxX, boxY, boxWidth, boxHeight, 9.0F * scale, -1.0F, -1.0F, 1.0F, false);
         PrismStyle.emblem(canvas, boxX + 27.0F * scale, boxY + 28.0F * scale, 12.0F * scale);
         SkijaUi.boldText(canvas, "Evelyn", boxX + 48.0F * scale, boxY + 10.0F * scale, 24.0F * scale, -593158, 17.0F * scale);
         SkijaUi.text(canvas, "棱光  /  正在载入资源", boxX + 49.0F * scale, boxY + 33.0F * scale, 13.0F * scale, -3488804, 8.0F * scale);
         float barX = boxX + 16.0F * scale;
         float barWidth = boxWidth - 32.0F * scale;
         float barY = boxY + 58.0F * scale;
         SkijaUi.rounded(canvas, barX, barY, barWidth, 3.0F * scale, 1.5F * scale, -12041378);
         boolean finite = Float.isFinite(progress) && progress >= 0.0F;
         float fill = finite ? PrismStyle.clip(progress) : 0.22F;
         float slideX = finite ? 0.0F : (0.5F + 0.5F * (float)Math.sin(PrismStyle.phase() * 9.0F)) * (1.0F - fill) * barWidth;
         if (fill > 0.0F) {
            SkijaUi.gradient(canvas, barX + slideX, barY, barWidth * fill, 3.0F * scale, -5469697, -6426396, false, 1.5F * scale);
         }

         String text2 = finite ? Math.round(fill * 100.0F) + "%" : "准备中";
         SkijaUi.text(canvas, text2, boxX + boxWidth - 16.0F * scale - SkijaUi.textWidth(text2, 7.0F * scale), barY + 4.0F * scale, 12.0F * scale, -6426396, 7.0F * scale);
      }
   }
}
