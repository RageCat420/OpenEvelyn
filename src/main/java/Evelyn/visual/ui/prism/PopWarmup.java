package Evelyn.visual.ui.prism;

import Evelyn.visual.module.modules.ClickGui;
import Evelyn.visual.render.SkijaUi;
import Evelyn.visual.ui.EvelynUiPolicy;
import io.github.humbleui.skija.Canvas;
import io.github.humbleui.types.Rect;
import java.util.concurrent.CompletableFuture;

public final class PopWarmup {
   private static volatile CompletableFuture<Void> fonts;
   private static final long KEEP_NS = 90000000000L;
   private static long lastMenu;
   private static int lastW;
   private static int lastH;
   private static int stage;
   private static float lastScale;
   private static boolean lastLight;

   private PopWarmup() {
   }

   public static void schedule() {
      if (fonts == null) {
         synchronized (PopWarmup.class) {
            if (fonts == null) {
               fonts = CompletableFuture.runAsync(() -> SkijaUi.prepareTypefaces(), action -> {
                  Thread thread = new Thread(action, "Evelyn UI fonts");
                  thread.setDaemon(true);
                  thread.setPriority(4);
                  thread.start();
               });
            }
         }
      }
   }

   public static boolean scheduled() {
      return fonts != null;
   }

   public static boolean ready() {
      return stage >= 4;
   }

   public static void leftMenu() {
      lastMenu = System.nanoTime();
   }

   public static void release() {
      PrismStyle.releaseMenuLayers();
      stage = 0;
      lastH = 0;
      lastW = 0;
      lastMenu = 0L;
   }

   public static void idle(Canvas canvas, int width, int height) {
      if (width >= 32 && height >= 60) {
         schedule();
         if (fonts.isDone() && !fonts.isCompletedExceptionally()) {
            long now = System.nanoTime();
            if (lastMenu != 0L && now - lastMenu > 90000000000L) {
               PrismStyle.releaseMenuLayers();
               stage = 5;
               lastMenu = 0L;
            } else {
               ClickGui clickGui = ClickGui.INSTANCE;
               float guiScale2 = Math.max(0.65F, Math.min(1.25F, clickGui.guiScale.get().intValue() / 100.0F));
               boolean lightMode = clickGui.daylightMode.get();
               if (width != lastW || height != lastH || guiScale2 != lastScale || lightMode != lastLight) {
                  lastW = width;
                  lastH = height;
                  lastScale = guiScale2;
                  lastLight = lightMode;
                  stage = 0;
               }

               if (stage < 4) {
                  if (lastMenu == 0L) {
                     lastMenu = now;
                  }

                  int currentStage = stage++;
                  float scaledWidth = width / guiScale2;
                  float scaledHeight = height / guiScale2;
                  int save2 = canvas.save();

                  try {
                     canvas.scale(guiScale2, guiScale2);
                     canvas.clipRect(Rect.makeXYWH(0.0F, 0.0F, 0.0F, 0.0F));
                     float topInset = (scaledHeight < 220.0F ? 4 : 8) + (EvelynUiPolicy.TOUCH ? 27 : 21) + 6;
                     boolean isSingleColumn = EvelynUiPolicy.singleColumn(scaledWidth);
                     float panelWidth = isSingleColumn ? Math.max(1.0F, Math.min(370.0F, scaledWidth - 12.0F)) : Math.max(1.0F, Math.min(260.0F, (scaledWidth - 38.0F) * 0.47F));
                     float panelHeight = Math.min(isSingleColumn ? 430.0F : 400.0F, Math.max(1.0F, scaledHeight - topInset - 6.0F));
                     switch (currentStage) {
                        case 0:
                           SkijaUi.textWidth("参数设置", 6.0F);
                           SkijaUi.boldTextWidth("客户端", 9.0F);
                           break;
                        case 1:
                           PrismStyle.backdrop(canvas, scaledWidth, scaledHeight, 0.0F, 0.0F, true, lightMode);
                           break;
                        case 2:
                           PrismStyle.panelGlass(canvas, 0.0F, 0.0F, panelWidth, panelHeight, 9.0F, -1.0F, -1.0F, 1.0F, lightMode);
                           break;
                        default:
                           PrismStyle.panelGlass(canvas, 0.0F, 0.0F, panelWidth, panelHeight, 8.0F, -1.0F, -1.0F, 1.0F, lightMode);
                           PrismStyle.panelGlass(canvas, 0.0F, 0.0F, 28.0F, 28.0F, 6.0F, -1.0F, -1.0F, 1.0F, lightMode);
                     }
                  } finally {
                     canvas.restoreToCount(save2);
                  }
               }
            }
         }
      }
   }
}
