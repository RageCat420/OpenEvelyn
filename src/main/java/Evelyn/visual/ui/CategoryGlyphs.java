package Evelyn.visual.ui;

import Evelyn.visual.module.Category;

public final class CategoryGlyphs {
   public static final String CONFIG = "";

   private CategoryGlyphs() {
   }

   public static String forCategory(Category category2) {
      return switch (category2) {
         case COMBAT -> "";
         case MISC -> "";
         case HUD -> "";
         case RENDER -> "";
         case MOVEMENT -> "";
         case PLAYER -> "";
         case CLIENT -> "";
      };
   }
}
