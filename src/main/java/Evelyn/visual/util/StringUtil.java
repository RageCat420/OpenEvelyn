package Evelyn.visual.util;

import java.util.Locale;

public final class StringUtil {
   private StringUtil() {
   }

   public static String slug(String text2) {
      String text = text2.toLowerCase(Locale.ROOT);
      StringBuilder builder = new StringBuilder(text.length());
      boolean separatorAppended = false;

      for (int index = 0; index < text.length(); index++) {
         char character = text.charAt(index);
         if ((character < 'a' || character > 'z') && (character < '0' || character > '9')) {
            if (!separatorAppended) {
               builder.append('_');
               separatorAppended = true;
            }
         } else {
            builder.append(character);
            separatorAppended = false;
         }
      }

      int start = 0;
      int count = builder.length();

      while (start < count && builder.charAt(start) == '_') {
         start++;
      }

      while (count > start && builder.charAt(count - 1) == '_') {
         count--;
      }

      return builder.substring(start, count);
   }
}
