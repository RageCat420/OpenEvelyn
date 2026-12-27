package Evelyn.visual.util.render;

import java.awt.Color;
import net.minecraft.util.Mth;

public final class ColorUtils {
   private ColorUtils() {
   }

   public static Color interpolate(Color color2, Color color, float delta) {
      delta = Mth.clamp(delta, 0.0F, 1.0F);
      int red = Mth.clamp(Mth.lerpInt(delta, color2.getRed(), color.getRed()), 0, 255);
      int green = Mth.clamp(Mth.lerpInt(delta, color2.getGreen(), color.getGreen()), 0, 255);
      int blue = Mth.clamp(Mth.lerpInt(delta, color2.getBlue(), color.getBlue()), 0, 255);
      int alpha = Mth.clamp(Mth.lerpInt(delta, color2.getAlpha(), color.getAlpha()), 0, 255);
      return new Color(red, green, blue, alpha);
   }

   public static Color interpolateColor(Color color2, Color color, float delta) {
      return interpolate(color2, color, delta);
   }

   public static Color rainbow(long cycleMillis, int alpha) {
      float now = (float)(System.currentTimeMillis() % cycleMillis) / (float)cycleMillis;
      Color color = Color.getHSBColor(now, 0.9F, 1.0F);
      return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
   }
}
