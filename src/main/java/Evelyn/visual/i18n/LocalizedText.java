package Evelyn.visual.i18n;

import Evelyn.visual.util.StringUtil;
import java.util.regex.Pattern;

public final class LocalizedText {
   private static final Pattern CAMEL_BOUNDARY = Pattern.compile("(?<=[a-z0-9])(?=[A-Z])");
   private static final Pattern ACRONYM_BOUNDARY = Pattern.compile("(?<=[A-Z])(?=[A-Z][a-z])");

   private LocalizedText() {
   }

   public static String setting(TranslationKey translationKey, String text, String text3) {
      if (text3 == null && translationKey != null && translationKey.exists()) {
         return translationKey.get();
      }

      String text2 = text3 == null ? text : text3;
      return shared("setting", text2);
   }

   public static String value(TranslationKey translationKey, String text) {
      return translationKey != null && translationKey.exists() ? translationKey.get() : shared("value", text);
   }

   public static String freeform(String text) {
      return translateTerms(text);
   }

   private static String shared(String text, String text2) {
      TranslationKey translationKey = TranslationKey.of("setsuna." + text + "." + StringUtil.slug(text2), text2);
      return translationKey.exists() ? translationKey.get() : translateTerms(text2);
   }

   static String translateTerms(String text) {
      String text2 = ACRONYM_BOUNDARY.matcher(CAMEL_BOUNDARY.matcher(text).replaceAll(" ")).replaceAll(" ");
      StringBuilder builder = new StringBuilder(text2.length());
      boolean translated = false;
      int termStart = 0;

      for (int index = 0; index <= text2.length(); index++) {
         boolean count = index == text2.length() || Character.isWhitespace(text2.charAt(index)) || text2.charAt(index) == '/' || text2.charAt(index) == '-';
         if (count) {
            if (termStart < index) {
               String text3 = text2.substring(termStart, index);
               String text4 = StringUtil.slug(text3);
               TranslationKey translationKey = text4.isEmpty() ? null : TranslationKey.of("setsuna.term." + text4, text3);
               if (translationKey != null && translationKey.exists()) {
                  builder.append(translationKey.get());
                  translated = true;
               } else {
                  builder.append(text3);
               }
            }

            if (index < text2.length()) {
               char character = text2.charAt(index);
               if (character == '/') {
                  builder.append(" / ");
               } else if (character == '-') {
                  builder.append('-');
               }
            }

            termStart = index + 1;
         }
      }

      return translated ? builder.toString() : text;
   }
}
