package Evelyn.visual.util;

import java.util.Locale;

public final class StringUtil {
   private StringUtil() {
   }

   public static String slug(String text2) {
      String text = text2.toLowerCase(Locale.ROOT);
      StringBuilder builder = new StringBuilder(text.length());
      boolean var3 = false;

      for (int index = 0; index < text.length(); index++) {
         char var5 = text.charAt(index);
         if ((var5 < 'a' || var5 > 'z') && (var5 < '0' || var5 > '9')) {
            if (!var3) {
               builder.append('_');
               var3 = true;
            }
         } else {
            builder.append(var5);
            var3 = false;
         }
      }

      int var6 = 0;
      int count = builder.length();

      while (var6 < count && builder.charAt(var6) == '_') {
         var6++;
      }

      while (count > var6 && builder.charAt(count - 1) == '_') {
         count--;
      }

      return builder.substring(var6, count);
   }
}
