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

   public static boolean singleColumn(float var0) {
      return TOUCH || var0 < 348.0F;
   }

   public static boolean actionZone(float var0, float var1, float var2) {
      return var0 >= var1 + var2 - 53.0F && var0 < var1 + var2;
   }

   public static double snap(double var0, double var2, double var4, double var6) {
      if (var0 <= var2) {
         return var2;
      } else {
         return var0 >= var4 ? var4 : Math.min(var4, Math.max(var2, var2 + Math.round((var0 - var2) / var6) * var6));
      }
   }

   public static boolean swipe(float var0, float var1) {
      return var1 >= 14.0F && var1 > Math.abs(var0) * 1.3F;
   }
}
