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

   public static void idle(Canvas canvas, int var1, int var2) {
      if (var1 >= 32 && var2 >= 60) {
         schedule();
         if (fonts.isDone() && !fonts.isCompletedExceptionally()) {
            long var3 = System.nanoTime();
            if (lastMenu != 0L && var3 - lastMenu > 90000000000L) {
               PrismStyle.releaseMenuLayers();
               stage = 5;
               lastMenu = 0L;
            } else {
               ClickGui clickGui = ClickGui.INSTANCE;
               float var6 = Math.max(0.65F, Math.min(1.25F, clickGui.guiScale.get().intValue() / 100.0F));
               boolean var7 = clickGui.daylightMode.get();
               if (var1 != lastW || var2 != lastH || var6 != lastScale || var7 != lastLight) {
                  lastW = var1;
                  lastH = var2;
                  lastScale = var6;
                  lastLight = var7;
                  stage = 0;
               }

               if (stage < 4) {
                  if (lastMenu == 0L) {
                     lastMenu = var3;
                  }

                  int var8 = stage++;
                  float var9 = var1 / var6;
                  float var10 = var2 / var6;
                  int var11 = canvas.save();

                  try {
                     canvas.scale(var6, var6);
                     canvas.clipRect(Rect.makeXYWH(0.0F, 0.0F, 0.0F, 0.0F));
                     float var12 = (var10 < 220.0F ? 4 : 8) + (EvelynUiPolicy.TOUCH ? 27 : 21) + 6;
                     boolean var13 = EvelynUiPolicy.singleColumn(var9);
                     float var14 = var13 ? Math.max(1.0F, Math.min(370.0F, var9 - 12.0F)) : Math.max(1.0F, Math.min(260.0F, (var9 - 38.0F) * 0.47F));
                     float var15 = Math.min(var13 ? 430.0F : 400.0F, Math.max(1.0F, var10 - var12 - 6.0F));
                     switch (var8) {
                        case 0:
                           SkijaUi.textWidth("参数设置", 6.0F);
                           SkijaUi.boldTextWidth("客户端", 9.0F);
                           break;
                        case 1:
                           PrismStyle.backdrop(canvas, var9, var10, 0.0F, 0.0F, true, var7);
                           break;
                        case 2:
                           PrismStyle.panelGlass(canvas, 0.0F, 0.0F, var14, var15, 9.0F, -1.0F, -1.0F, 1.0F, var7);
                           break;
                        default:
                           PrismStyle.panelGlass(canvas, 0.0F, 0.0F, var14, var15, 8.0F, -1.0F, -1.0F, 1.0F, var7);
                           PrismStyle.panelGlass(canvas, 0.0F, 0.0F, 28.0F, 28.0F, 6.0F, -1.0F, -1.0F, 1.0F, var7);
                     }
                  } finally {
                     canvas.restoreToCount(var11);
                  }
               }
            }
         }
      }
   }
}
