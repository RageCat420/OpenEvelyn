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

   public static void draw(Canvas canvas, float var1, float var2, float var3, float var4, float var5) {
      if (canvas != null && !(var3 <= 4.0F) && !(var4 <= 3.0F)) {
         NetEaseMusicModule.ColorPreset colorPreset2 = NetEaseMusicModule.INSTANCE.colorPreset.get();
         int[] array = new int[]{colorPreset2.accent(), colorPreset2.secondary(), colorPreset2.surface(), colorPreset2.background()};
         float var8 = Math.min(2.0F, Math.max(0.5F, var3 * 0.01F));
         float count = Math.max(1.0F, (var3 - var8 * (array.length - 1)) / array.length);
         float var10 = Math.max(6.0F, Math.min(13.0F, var4 - 7.0F));
         float var11 = var2 + Math.max(2.0F, (var4 - var10) * 0.5F);

         for (int index = 0; index < array.length; index++) {
            float var13 = var1 + index * (count + var8);
            SkijaUi.rounded(
               canvas,
               var13,
               var11,
               count,
               var10,
               Math.min(3.0F, var10 * 0.35F),
               withAlpha(array[index], var5)
            );
            SkijaUi.outline(
               canvas,
               var13,
               var11,
               count,
               var10,
               Math.min(3.0F, var10 * 0.35F),
               0.45F,
               withAlpha(-1, var5 * 0.28F)
            );
         }
      }
   }

   private static int withAlpha(int var0, float var1) {
      int var2 = Math.round((var0 >>> 24 & 0xFF) * clamp(var1));
      return var2 << 24 | var0 & 16777215;
   }

   private static float clamp(float var0) {
      return Math.max(0.0F, Math.min(1.0F, var0));
   }
}
