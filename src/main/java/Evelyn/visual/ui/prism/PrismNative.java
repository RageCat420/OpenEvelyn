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

   public static int materialColor(int var0) {
      int var1 = var0 >> 16 & 0xFF;
      int var2 = var0 >> 8 & 0xFF;
      int var3 = var0 & 0xFF;
      int var4 = (var1 * 3 + var2 * 6 + var3) / 10;
      if (var4 <= 190 && Math.max(var1, Math.max(var2, var3)) - Math.min(var1, Math.min(var2, var3)) <= 64) {
         float var5 = Math.min(1.0F, var4 / 146.0F);
         int var6 = 16 + Math.round(72.0F * var5);
         int var7 = 15 + Math.round(58.0F * var5);
         int var8 = 33 + Math.round(74.0F * var5);
         return var0 & 0xFF000000 | var6 << 16 | var7 << 8 | var8;
      } else {
         return var0;
      }
   }

   private static int tint(int var0, int var1) {
      return (var1 & 0xFF) << 24 | var0 & 16777215;
   }

   public static void panel(GuiGraphicsExtractor graphics, int var1, int var2, int var3, int var4, int var5, boolean var6) {
      if (var3 >= 2 && var4 >= 2 && var5 > 0) {
         graphics.fillGradient(var1, var2, var1 + var3, var2 + var4, tint(var6 ? -6426396 : -7768933, var5), tint(var6 ? -5469697 : -10925200, var5));
         graphics.fillGradient(var1 + 1, var2 + 1, var1 + var3 - 1, var2 + var4 - 1, tint(-13621185, var5), tint(-15132116, var5));
         if (var6 && var3 > 8) {
            graphics.fill(var1 + 3, var2 + var4 - 2, var1 + var3 - 3, var2 + var4 - 1, tint(-6426396, var5));
         }
      }
   }

   public static void backdrop(GuiGraphicsExtractor graphics, int var1, int var2) {
      graphics.fillGradient(0, 0, var1, var2, -15330777, -15722459);

      for (int index2 = 0; index2 < 6; index2++) {
         for (int index = 0; index < 50; index++) {
            float var5 = index / 50.0F;
            float var6 = (index + 1) / 50.0F;
            int var7 = Math.round(var5 * var1);
            int var8 = Math.round(var6 * var1);
            int var9 = Math.round(var2 * (0.6F + 0.05F * index2 + 0.17F * (float)Math.sin(6.0F * var5 + index2 * 0.19F) - 0.35F * var5));
            if (var8 > var7) {
               graphics.fill(var7, var9, var8, var9 + 1, tint(index2 < 3 ? -4746771 : -7217962, 26 + index2 * 3));
            }
         }
      }
   }

   public static void track(GuiGraphicsExtractor graphics, int var1, int var2, int var3, int var4, boolean var5, boolean var6, int var7) {
      if (var3 >= 1 && var4 >= 1 && var7 > 0) {
         if (var5) {
            graphics.fillGradient(var1, var2, var1 + var3, var2 + var4, tint(var6 ? -5837083 : -6449740, var7), tint(var6 ? -5601575 : -10200721, var7));
         } else {
            panel(graphics, var1, var2, var3, var4, var7, false);
         }
      }
   }
}
