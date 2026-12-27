package Evelyn.visual.i18n;

import net.minecraft.client.resources.language.I18n;

public final class TranslationKey {
   private final String key;
   private final String fallback;

   private TranslationKey(String text, String text2) {
      this.key = text;
      this.fallback = text2;
   }

   public static TranslationKey of(String text, String text2) {
      return new TranslationKey(text, text2);
   }

   public String key() {
      return this.key;
   }

   public String get() {
      return I18n.exists(this.key) ? I18n.get(this.key, new Object[0]) : this.fallback;
   }

   public boolean exists() {
      return I18n.exists(this.key);
   }

   public TranslationKey child(String text2, String text) {
      return new TranslationKey(this.key + "." + text2, text);
   }
}
