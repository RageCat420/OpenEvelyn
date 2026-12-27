package Evelyn.visual.ui.screen;

import Evelyn.visual.module.MenuThemes;
import Evelyn.visual.render.SkijaRenderer;
import Evelyn.visual.ui.prism.PrismNative;
import Evelyn.visual.ui.prism.PrismStyle;
import io.github.humbleui.skija.Canvas;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;

public final class VanillaScreenTheme {
   private static Screen transitionScreen;
   private static long transitionStartedAt;
   private static volatile Screen lastRenderedScreen;
   private static volatile long lastRenderedAt;

   private VanillaScreenTheme() {
   }

   public static boolean applies(Screen screen) {
      if (screen != null && MenuThemes.isScreenThemeSetsuna()) {
         String text = screen.getClass().getPackageName();
         return !MenuThemes.prismForScreen()
               || !PrismNative.legacy(screen)
                  && !text.startsWith("net.minecraft.client.gui.screens.packs")
                  && !(screen instanceof PauseScreen)
                  && !(screen instanceof ConfirmScreen)
                  && !(screen instanceof DisconnectedScreen)
            ? text.startsWith("net.minecraft.client.gui.screens.worldselection")
               || text.startsWith("net.minecraft.client.gui.screens.multiplayer")
               || text.startsWith("net.minecraft.client.gui.screens.options")
            : true;
      } else {
         return false;
      }
   }

   public static void beginFrame(Screen screen) {
      if (transitionScreen != screen) {
         transitionScreen = screen;
         transitionStartedAt = System.nanoTime();
      }
   }

   public static void drawSkijaBackdrop(Canvas canvas, float width, float height, float pointerX, float pointerY) {
      lastRenderedScreen = Minecraft.getInstance().screen;
      lastRenderedAt = System.nanoTime();
      if (MenuThemes.prismForScreen()) {
         PrismStyle.backdrop(canvas, width, height, pointerX, pointerY, false, false);
      } else {
         ScreenBackdrop.drawMainMenu(canvas, width, height, (float)(System.nanoTime() & 9007199254740991L) / 1.0E9F, pointerX, pointerY, 48);
      }

      VanillaButtonOverlay.INSTANCE.renderSkija(canvas);
   }

   public static boolean canReplaceVanillaButtons(Screen screen) {
      return !transparentPause(screen)
         && applies(screen)
         && !SkijaRenderer.hasFailed()
         && lastRenderedScreen == screen
         && System.nanoTime() - lastRenderedAt < 1000000000L;
   }

   public static void drawFallback(GuiGraphicsExtractor graphics) {
      if (MenuThemes.prismForScreen()) {
         PrismNative.backdrop(graphics, graphics.guiWidth(), graphics.guiHeight());
      } else {
         graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), -16316150);
      }
   }

   public static void drawTransition(GuiGraphicsExtractor graphics) {
      if (!transparentPause(Minecraft.getInstance().screen)) {
         int alpha = PageTransition.overlayAlpha(transitionStartedAt);
         if (alpha > 0) {
            graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), alpha << 24);
         }
      }
   }

   public static boolean transparentPause(Screen screen) {
      return EscPages.contains(screen);
   }
}
