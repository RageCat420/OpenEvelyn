package Evelyn.visual.util;

import com.mojang.blaze3d.platform.InputConstants.Type;

public final class KeyBindText {
   private KeyBindText() {
   }

   public static String of(int keyCode) {
      if (keyCode != -1 && keyCode != -1) {
         try {
            return Type.KEYSYM.getOrCreate(keyCode).getDisplayName().getString();
         } catch (Exception error) {
            return String.valueOf(keyCode);
         }
      } else {
         return "";
      }
   }
}
