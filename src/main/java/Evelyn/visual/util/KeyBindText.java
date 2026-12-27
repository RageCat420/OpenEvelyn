package Evelyn.visual.util;

import com.mojang.blaze3d.platform.InputConstants.Type;

public final class KeyBindText {
   private KeyBindText() {
   }

   public static String of(int var0) {
      if (var0 != -1 && var0 != -1) {
         try {
            return Type.KEYSYM.getOrCreate(var0).getDisplayName().getString();
         } catch (Exception error) {
            return String.valueOf(var0);
         }
      } else {
         return "";
      }
   }
}
