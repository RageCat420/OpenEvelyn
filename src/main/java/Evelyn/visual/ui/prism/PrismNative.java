package Evelyn.visual.ui.prism;

import Evelyn.visual.module.MenuThemes;
import Evelyn.visual.ui.screen.VanillaScreenTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

public final class PrismNative {
   private PrismNative() {
   }

   public static boolean widgets() {
      Minecraft client = Minecraft.getInstance();
      if (client != null && MenuThemes.prismForScreen()) {
         Screen screen2 = client.screen;
         return legacy(screen2) || VanillaScreenTheme.applies(screen2);
      } else {
         return false;
      }
   }

   public static boolean legacy(Screen screen) {
      if (screen == null) {
         return false;
      }

      String text = screen.getClass().getName();
      return text.equals("Evelyn.client.mod.gui.accounts.MinecraftTokenAccountsScreen")
         || text.equals("Evelyn.client.mod.gui.music.MusicPlayerScreen")
         || text.equals("Evelyn.client.features.construction.ConstructionScreen")
         || text.equals("Evelyn.client.mod.gui.windows.WindowsScreen")
         || text.equals("Evelyn.client.proxy.ZenithChoiceScreen")
         || text.equals("Evelyn.client.proxy.ZenithStatusScreen");
   }

   public static int materialColor(int color) {
      int red = color >> 16 & 0xFF;
      int green = color >> 8 & 0xFF;
      int blue = color & 0xFF;
      int luminance = (red * 3 + green * 6 + blue) / 10;
      if (luminance <= 190 && Math.max(red, Math.max(green, blue)) - Math.min(red, Math.min(green, blue)) <= 64) {
         float luminanceFactor = Math.min(1.0F, luminance / 146.0F);
         int materialRed = 16 + Math.round(72.0F * luminanceFactor);
         int materialGreen = 15 + Math.round(58.0F * luminanceFactor);
         int materialBlue = 33 + Math.round(74.0F * luminanceFactor);
         return color & 0xFF000000 | materialRed << 16 | materialGreen << 8 | materialBlue;
      } else {
         return color;
      }
   }

   private static int tint(int color, int alpha) {
      return (alpha & 0xFF) << 24 | color & 16777215;
   }

   public static void panel(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int alpha, boolean highlighted) {
      if (width >= 2 && height >= 2 && alpha > 0) {
         graphics.fillGradient(x, y, x + width, y + height, tint(highlighted ? -6426396 : -7768933, alpha), tint(highlighted ? -5469697 : -10925200, alpha));
         graphics.fillGradient(x + 1, y + 1, x + width - 1, y + height - 1, tint(-13621185, alpha), tint(-15132116, alpha));
         if (highlighted && width > 8) {
            graphics.fill(x + 3, y + height - 2, x + width - 3, y + height - 1, tint(-6426396, alpha));
         }
      }
   }

   public static void backdrop(GuiGraphicsExtractor graphics, int width, int height) {
      graphics.fillGradient(0, 0, width, height, -15330777, -15722459);

      for (int index2 = 0; index2 < 6; index2++) {
         for (int index = 0; index < 50; index++) {
            float startT = index / 50.0F;
            float endT = (index + 1) / 50.0F;
            int x0 = Math.round(startT * width);
            int x1 = Math.round(endT * width);
            int y = Math.round(height * (0.6F + 0.05F * index2 + 0.17F * (float)Math.sin(6.0F * startT + index2 * 0.19F) - 0.35F * startT));
            if (x1 > x0) {
               graphics.fill(x0, y, x1, y + 1, tint(index2 < 3 ? -4746771 : -7217962, 26 + index2 * 3));
            }
         }
      }
   }

   public static void track(GuiGraphicsExtractor graphics, int x, int y, int width, int height, boolean filled, boolean highlighted, int alpha) {
      if (width >= 1 && height >= 1 && alpha > 0) {
         if (filled) {
            graphics.fillGradient(x, y, x + width, y + height, tint(highlighted ? -5837083 : -6449740, alpha), tint(highlighted ? -5601575 : -10200721, alpha));
         } else {
            panel(graphics, x, y, width, height, alpha, false);
         }
      }
   }
}
