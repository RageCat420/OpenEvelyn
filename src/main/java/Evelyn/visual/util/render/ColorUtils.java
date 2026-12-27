package Evelyn.visual.util.render;

import java.awt.Color;
import net.minecraft.util.Mth;

public final class ColorUtils {
   private ColorUtils() {
   }

   public static Color interpolate(Color color2, Color color, float var2) {
      var2 = Mth.clamp(var2, 0.0F, 1.0F);
      int var3 = Mth.clamp(Mth.lerpInt(var2, color2.getRed(), color.getRed()), 0, 255);
      int var4 = Mth.clamp(Mth.lerpInt(var2, color2.getGreen(), color.getGreen()), 0, 255);
      int var5 = Mth.clamp(Mth.lerpInt(var2, color2.getBlue(), color.getBlue()), 0, 255);
      int var6 = Mth.clamp(Mth.lerpInt(var2, color2.getAlpha(), color.getAlpha()), 0, 255);
      return new Color(var3, var4, var5, var6);
   }

   public static Color interpolateColor(Color color2, Color color, float var2) {
      return interpolate(color2, color, var2);
   }

   public static Color rainbow(long var0, int var2) {
      float var3 = (float)(System.currentTimeMillis() % var0) / (float)var0;
      Color color = Color.getHSBColor(var3, 0.9F, 1.0F);
      return new Color(color.getRed(), color.getGreen(), color.getBlue(), var2);
   }
}
