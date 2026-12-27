package Evelyn.visual.ui.screen;

import java.lang.ref.WeakReference;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.gui.screens.OutOfMemoryScreen;
import net.minecraft.client.gui.screens.Overlay;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientLevel;

public final class EscPages {
   private static final WeakReference<?> EMPTY = new WeakReference(null);
   private static WeakReference<?> world = EMPTY;
   private static WeakReference<?> page = EMPTY;
   private static WeakReference<?> reloadWorld = EMPTY;
   private static WeakReference<?> overlay = EMPTY;

   private EscPages() {
   }

   private static boolean boundary(Screen screen2) {
      if (screen2 != null
         && !(screen2 instanceof TitleScreen)
         && !(screen2 instanceof DisconnectedScreen)
         && !(screen2 instanceof DeathScreen)
         && !(screen2 instanceof ChatScreen)
         && !(screen2 instanceof AbstractContainerScreen)
         && !(screen2 instanceof LevelLoadingScreen)
         && !(screen2 instanceof ConnectScreen)
         && !(screen2 instanceof OutOfMemoryScreen)
         && !(screen2 instanceof ProgressScreen)) {
         String text = screen2.getClass().getName();
         return text.equals("Evelyn.visual.ui.screen.MainMenuScreen")
            || text.endsWith(".FlowerClientTitleScreen")
            || text.endsWith(".PhobosLoadingScreen");
      } else {
         return true;
      }
   }

   public static void change(ClientLevel level, Screen screen, Screen screen2) {
      if (level != null
         && !boundary(screen2)
         && (screen2 instanceof PauseScreen pauseScreen && pauseScreen.showsPauseMenu() || screen != null && page.get() == screen && world.get() == level)) {
         if (world.get() != level) {
            world = new WeakReference<>(level);
         }

         page = new WeakReference<>(screen2);
      } else {
         world = page = EMPTY;
      }
   }

   public static boolean contains(Screen screen2) {
      if (screen2 == null) {
         return false;
      }

      Minecraft client = Minecraft.getInstance();
      return client != null && client.level != null && client.screen == screen2 && (screen2 instanceof PauseScreen || screen2 == page.get() && client.level == world.get());
   }

   public static boolean active() {
      Minecraft client = Minecraft.getInstance();
      return client != null && contains(client.screen);
   }

   public static void overlayChanged(Overlay overlay2) {
      Minecraft client = Minecraft.getInstance();
      if (overlay2 instanceof LoadingOverlay && client != null && contains(client.screen)) {
         overlay = new WeakReference<>(overlay2);
         reloadWorld = new WeakReference<>(client.level);
      } else {
         overlay = reloadWorld = EMPTY;
      }
   }

   public static boolean reload() {
      Minecraft client = Minecraft.getInstance();
      return client != null
         && client.level != null
         && client.getOverlay() instanceof LoadingOverlay
         && (contains(client.screen) || client.screen == null && overlay.get() == client.getOverlay() && client.level == reloadWorld.get());
   }
}
