package Evelyn.visual.ui;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public final class EvelynUiPolicy {
   public static final boolean TOUCH = packagedForTouch();

   private EvelynUiPolicy() {
   }

   private static boolean packagedForTouch() {
      try (InputStream inputStream = EvelynUiPolicy.class.getResourceAsStream("/evelyn-platform.txt")) {
         return inputStream != null && "android-arm64".equals(new String(inputStream.readAllBytes(), StandardCharsets.UTF_8).trim());
      } catch (IOException error) {
         return false;
      }
   }

   public static boolean singleColumn(float screenWidth) {
      return TOUCH || screenWidth < 348.0F;
   }

   public static boolean actionZone(float mouseX, float panelX, float panelWidth) {
      return mouseX >= panelX + panelWidth - 53.0F && mouseX < panelX + panelWidth;
   }

   public static double snap(double targetValue, double minValue, double maxValue, double stepSize) {
      if (targetValue <= minValue) {
         return minValue;
      } else {
         return targetValue >= maxValue ? maxValue : Math.min(maxValue, Math.max(minValue, minValue + Math.round((targetValue - minValue) / stepSize) * stepSize));
      }
   }

   public static boolean swipe(float deltaX, float deltaY) {
      return deltaY >= 14.0F && deltaY > Math.abs(deltaX) * 1.3F;
   }
}
