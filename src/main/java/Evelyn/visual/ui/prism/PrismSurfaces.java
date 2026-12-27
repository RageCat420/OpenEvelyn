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

   public static void field(Canvas canvas, float var1, float var2, float var3, float var4, boolean var5, boolean var6) {
      PrismStyle.glass(canvas, var1, var2, var3, var4, 3.0F, var6 ? var1 + var3 * 0.6F : -1.0F, var6 ? var2 : -1.0F, 1.0F, false);
      if (var5) {
         SkijaUi.rounded(canvas, var1 + 3.0F, var2 + var4 - 2.0F, var3 - 6.0F, 1.0F, 0.5F, -6426396);
      }
   }

   public static void hud(Canvas canvas, float var1, float var2, float var3, float var4, float var5, int var6) {
      float var7 = (var6 >>> 24) / 255.0F;
      if (!(var7 <= 0.0F) && !(var3 < 2.0F) && !(var4 < 2.0F)) {
         PrismStyle.glass(canvas, var1, var2, var3, var4, var5, -1.0F, -1.0F, var7, false);
         if (var3 > 3.0F && var4 > 3.0F) {
            SkijaUi.rounded(canvas, var1 + 1.0F, var2 + 1.0F, var3 - 2.0F, var4 - 2.0F, Math.max(0.0F, var5 - 1.0F), PrismStyle.alpha(var6, 0.2F * var7));
         }
      }
   }

   public static void loading(Canvas canvas, float var1, float var2, float var3) {
      if (!(var1 <= 0.0F) && !(var2 <= 0.0F)) {
         PrismStyle.backdrop(canvas, var1, var2, var1 * 0.52F, var2 * 0.44F, false, false);
         float var4 = Math.min(1.75F, Math.min(var1 / 294.0F, var2 / 160.0F));
         float var5 = 224.0F * var4;
         float var6 = 82.0F * var4;
         float var7 = (var1 - var5) * 0.5F;
         float var8 = (var2 - var6) * 0.5F;
         PrismStyle.glass(canvas, var7, var8, var5, var6, 9.0F * var4, -1.0F, -1.0F, 1.0F, false);
         PrismStyle.emblem(canvas, var7 + 27.0F * var4, var8 + 28.0F * var4, 12.0F * var4);
         SkijaUi.boldText(canvas, "Evelyn", var7 + 48.0F * var4, var8 + 10.0F * var4, 24.0F * var4, -593158, 17.0F * var4);
         SkijaUi.text(canvas, "棱光  /  正在载入资源", var7 + 49.0F * var4, var8 + 33.0F * var4, 13.0F * var4, -3488804, 8.0F * var4);
         float var9 = var7 + 16.0F * var4;
         float var10 = var5 - 32.0F * var4;
         float var11 = var8 + 58.0F * var4;
         SkijaUi.rounded(canvas, var9, var11, var10, 3.0F * var4, 1.5F * var4, -12041378);
         boolean var12 = Float.isFinite(var3) && var3 >= 0.0F;
         float var13 = var12 ? PrismStyle.clip(var3) : 0.22F;
         float var14 = var12 ? 0.0F : (0.5F + 0.5F * (float)Math.sin(PrismStyle.phase() * 9.0F)) * (1.0F - var13) * var10;
         if (var13 > 0.0F) {
            SkijaUi.gradient(canvas, var9 + var14, var11, var10 * var13, 3.0F * var4, -5469697, -6426396, false, 1.5F * var4);
         }

         String text2 = var12 ? Math.round(var13 * 100.0F) + "%" : "准备中";
         SkijaUi.text(canvas, text2, var7 + var5 - 16.0F * var4 - SkijaUi.textWidth(text2, 7.0F * var4), var11 + 4.0F * var4, 12.0F * var4, -6426396, 7.0F * var4);
      }
   }
}
