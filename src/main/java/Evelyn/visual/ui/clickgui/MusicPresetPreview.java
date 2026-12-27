package Evelyn.visual.ui.clickgui;

import Evelyn.visual.module.modules.player.NetEaseMusicModule;
import Evelyn.visual.render.SkijaUi;
import Evelyn.visual.setting.Setting;
import io.github.humbleui.skija.Canvas;

public final class MusicPresetPreview {
   public static final float EXTRA_HEIGHT = 23.0F;

   private MusicPresetPreview() {
   }

   public static boolean matches(Setting<?> setting) {
      return setting == NetEaseMusicModule.INSTANCE.colorPreset;
   }

   public static void draw(Canvas canvas, float time, float x, float width, float unit, float offsetY) {
      if (canvas != null && !(width <= 4.0F) && !(unit <= 3.0F)) {
         NetEaseMusicModule.ColorPreset colorPreset2 = NetEaseMusicModule.INSTANCE.colorPreset.get();
         int[] array = new int[]{colorPreset2.accent(), colorPreset2.secondary(), colorPreset2.surface(), colorPreset2.background()};
         float gap = Math.min(2.0F, Math.max(0.5F, width * 0.01F));
         float count = Math.max(1.0F, (width - gap * (array.length - 1)) / array.length);
         float barHeight = Math.max(6.0F, Math.min(13.0F, unit - 7.0F));
         float barY = x + Math.max(2.0F, (unit - barHeight) * 0.5F);

         for (int index = 0; index < array.length; index++) {
            float barX = time + index * (count + gap);
            SkijaUi.rounded(
               canvas,
               barX,
               barY,
               count,
               barHeight,
               Math.min(3.0F, barHeight * 0.35F),
               withAlpha(array[index], offsetY)
            );
            SkijaUi.outline(
               canvas,
               barX,
               barY,
               count,
               barHeight,
               Math.min(3.0F, barHeight * 0.35F),
               0.45F,
               withAlpha(-1, offsetY * 0.28F)
            );
         }
      }
   }

   private static int withAlpha(int color, float alpha) {
      int newAlpha = Math.round((color >>> 24 & 0xFF) * clamp(alpha));
      return newAlpha << 24 | color & 16777215;
   }

   private static float clamp(float raw) {
      return Math.max(0.0F, Math.min(1.0F, raw));
   }
}
