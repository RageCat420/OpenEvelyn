package Evelyn.visual.module;

import Evelyn.visual.i18n.TranslationKey;
import java.util.Locale;

public enum Category {
   COMBAT(true),
   MISC(true),
   RENDER(true),
   MOVEMENT(true),
   PLAYER(true),
   CLIENT(true),
   HUD(false);

   private final TranslationKey title;
   private final boolean guiVisible;

   Category(boolean guiVisible) {
      this.guiVisible = guiVisible;
      String text = this.name().toLowerCase(Locale.ROOT);
      String text2 = this.name().charAt(0) + text.substring(1);
      this.title = TranslationKey.of("setsuna.category." + text, text2);
   }

   public String displayName() {
      return this.title.get();
   }

   public boolean guiVisible() {
      return this.guiVisible;
   }

   public static int guiVisibleCount() {
      int count = 0;

      for (Category category2 : values()) {
         if (category2.guiVisible) {
            count++;
         }
      }

      return count;
   }
}
