package Evelyn.visual.ui.screen;

import Evelyn.visual.module.MenuThemes;
import Evelyn.visual.render.SkijaUi;
import Evelyn.visual.ui.UiTheme;
import Evelyn.visual.ui.prism.PrismStyle;
import Evelyn.visual.ui.prism.PrismSurfaces;
import io.github.humbleui.skija.Canvas;
import java.util.Objects;
import java.util.function.IntPredicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

final class UiControls {
   static final float RADIUS = 9.0F;
   static final float RADIUS_SMALL = 6.0F;
   static final int TEXT = -854792;
   static final int TEXT_MUTED = -6643024;
   static final int TEXT_FAINT = -10722190;
   static final int PANEL = -435417322;
   static final int CARD = -1726736346;
   static final int CARD_HOVER = -937680335;
   static final int STROKE = 385875967;
   static final int STROKE_STRONG = 754974719;
   static final int HIGHLIGHT = 520093695;
   static final int SHADOW = 1660944384;

   private UiControls() {
   }

   static void shadow(Canvas canvas, UiControls.Box box, float var2) {
      SkijaUi.rounded(
         canvas,
         box.x() - 1.0F,
         box.y() + 3.0F,
         box.width() + 2.0F,
         box.height() + 4.0F,
         var2 + 1.0F,
         1660944384
      );
   }

   static void surface(Canvas canvas, UiControls.Box box, int var2, int var3, float var4) {
      if (MenuThemes.prismForScreen()) {
         PrismStyle.glass(canvas, box.x(), box.y(), box.width(), box.height(), var4, -1.0F, -1.0F, 1.0F, false);
      } else {
         SkijaUi.rounded(canvas, box.x(), box.y(), box.width(), box.height(), var4, var3);
         SkijaUi.rounded(
            canvas,
            box.x() + 1.0F,
            box.y() + 1.0F,
            Math.max(0.0F, box.width() - 2.0F),
            Math.max(0.0F, box.height() - 2.0F),
            Math.max(0.0F, var4 - 1.0F),
            var2
         );
         SkijaUi.rounded(canvas, box.x() + 2.0F, box.y() + 1.0F, Math.max(0.0F, box.width() - 4.0F), 1.0F, 0.5F, 520093695);
      }
   }

   static void card(Canvas canvas, UiControls.Box box, boolean var2, boolean var3) {
      if (MenuThemes.prismForScreen()) {
         PrismSurfaces.field(canvas, box.x, box.y, box.width, box.height, var3, var2);
      } else {
         int var4 = var3 ? UiTheme.withAlpha(UiTheme.accent(), 40) : (var2 ? -937680335 : -1726736346);
         int var5 = var3 ? UiTheme.withAlpha(UiTheme.accent(), 150) : (var2 ? 754974719 : 385875967);
         surface(canvas, box, var4, var5, 6.0F);
      }
   }

   static void disc(Canvas canvas, float var1, float var2, float var3, int var4) {
      SkijaUi.rounded(canvas, var1, var2, var3, var3, var3 * 0.5F, var4);
   }

   static int onAccent(int var0) {
      int var1 = var0 >> 16 & 0xFF;
      int var2 = var0 >> 8 & 0xFF;
      int var3 = var0 & 0xFF;
      double var4 = (
            0.299 * var1
               + 0.587 * var2
               + 0.114 * var3
         )
         / 255.0;
      return var4 > 0.6 ? -16052716 : -854792;
   }

   static void brand(Canvas canvas, String text, float var2, float var3, float var4, int var5, float var6, float var7) {
      float var8 = var2;

      for (int index = 0; index < text.length(); index++) {
         String text2 = text.substring(index, index + 1);
         SkijaUi.boldText(canvas, text2, var8, var3, var4, var5, var6);
         var8 += SkijaUi.boldTextWidth(text2, var6) + var7;
      }
   }

   static float brandWidth(String text, float var1, float var2) {
      if (text != null && !text.isEmpty()) {
         float var3 = -var2;

         for (int index = 0; index < text.length(); index++) {
            var3 += SkijaUi.boldTextWidth(text.substring(index, index + 1), var1) + var2;
         }

         return var3;
      } else {
         return 0.0F;
      }
   }

   static void panel(Canvas canvas, UiControls.Box box) {
      shadow(canvas, box, 9.0F);
      surface(canvas, box, -435417322, 754974719, 9.0F);
   }

   static void section(Canvas canvas, UiControls.Box box) {
      surface(canvas, box, -1726736346, 385875967, 6.0F);
   }

   static void button(Canvas canvas, UiControls.Box box, String text, boolean var3, boolean var4, UiControls.Tone tone) {
      int var6 = UiTheme.accent();
      if (MenuThemes.prismForScreen()) {
         PrismStyle.glass(
            canvas, box.x, box.y, box.width, box.height, 3.0F, var3 ? box.x + box.width * 0.5F : -1.0F, var3 ? box.y : -1.0F, var4 ? 1.0F : 0.53F, false
         );
         if (var4 && (tone == UiControls.Tone.PRIMARY || tone == UiControls.Tone.DANGER)) {
            SkijaUi.rounded(canvas, box.x + 2.0F, box.y + 4.0F, 1.5F, box.height - 8.0F, 1.0F, tone == UiControls.Tone.DANGER ? -616535 : -6426396);
         }

         centeredText(canvas, text, box, var4 ? -593158 : -5726787, true);
      } else {
         int var7;
         int var8;
         int var9;
         if (!var4) {
            var7 = 302912544;
            var8 = 385875967;
            var9 = -10722190;
         } else if (tone == UiControls.Tone.PRIMARY) {
            var7 = var3 ? var6 : UiTheme.withAlpha(var6, 205);
            var8 = var6;
            var9 = onAccent(var6);
         } else if (tone == UiControls.Tone.DANGER) {
            var7 = var3 ? -421506996 : 870338636;
            var8 = var3 ? -2076596 : 1725976652;
            var9 = var3 ? -854792 : -1006174;
         } else {
            var7 = var3 ? -937680335 : -1726736346;
            var8 = var3 ? UiTheme.withAlpha(var6, 130) : 754974719;
            var9 = -854792;
         }

         SkijaUi.rounded(canvas, box.x, box.y, box.width, box.height, 6.0F, var8);
         SkijaUi.rounded(canvas, box.x + 1.0F, box.y + 1.0F, Math.max(0.0F, box.width - 2.0F), Math.max(0.0F, box.height - 2.0F), Math.max(0.0F, 5.0F), var7);
         if (var4 && tone != UiControls.Tone.PRIMARY) {
            SkijaUi.rounded(canvas, box.x + 2.0F, box.y + 1.0F, Math.max(0.0F, box.width - 4.0F), 1.0F, 0.5F, 520093695);
         }

         centeredText(canvas, text, box, var9, true);
      }
   }

   static void menuItem(Canvas canvas, UiControls.Box box2, String text2, boolean var3, UiControls.Tone tone) {
      int var5 = UiTheme.accent();
      boolean var6 = tone == UiControls.Tone.DANGER;
      int var7 = var3 ? -937680335 : -1726736346;
      int var8 = var3 ? (var6 ? -2076596 : UiTheme.withAlpha(var5, 150)) : 385875967;
      surface(canvas, box2, var7, var8, 6.0F);
      if (var3) {
         SkijaUi.rounded(
            canvas,
            box2.x() + 2.0F,
            box2.y() + 4.0F,
            3.0F,
            Math.max(0.0F, box2.height() - 8.0F),
            1.5F,
            var6 ? -2076596 : var5
         );
      }

      int var9 = var6 ? (var3 ? -809309 : -3176829) : (var3 ? -854792 : -6643024);
      UiControls.Box box = new UiControls.Box(
         box2.x() + 16.0F, box2.y(), box2.width() - 20.0F, box2.height()
      );
      String text = ellipsize(text2, Math.max(0.0F, box.width()), true);
      SkijaUi.boldText(canvas, text, box.x(), box.y(), box.height(), var9, 8.5F);
   }

   static void centeredText(Canvas canvas, String text3, UiControls.Box box, int var3, boolean var4) {
      String text2 = ellipsize(text3, Math.max(0.0F, box.width - 8.0F), var4);
      float var6 = var4 ? SkijaUi.boldTextWidth(text2) : SkijaUi.textWidth(text2);
      float var7 = box.x + Math.max(0.0F, (box.width - var6) * 0.5F);
      if (var4) {
         SkijaUi.boldText(canvas, text2, var7, box.y, box.height, var3);
      } else {
         SkijaUi.text(canvas, text2, var7, box.y, box.height, var3);
      }
   }

   static String ellipsize(String text, float var1) {
      return ellipsize(text, var1, false);
   }

   static String ellipsize(String text2, float var1, boolean var2) {
      String text = Objects.requireNonNullElse(text2, "");
      if (var1 <= 0.0F) {
         return "";
      }

      if (measure(text, var2) <= var1) {
         return text;
      }

      String text3 = "...";
      int count = text.length();

      while (count > 0 && measure(text.substring(0, count) + text3, var2) > var1) {
         count = text.offsetByCodePoints(count, -1);
      }

      return count == 0 && measure(text3, var2) > var1 ? "" : text.substring(0, count) + text3;
   }

   static float clamp(float var0, float var1, float var2) {
      return Math.max(var1, Math.min(var2, var0));
   }

   private static float measure(String text, boolean var1) {
      return var1 ? SkijaUi.boldTextWidth(text) : SkijaUi.textWidth(text);
   }

   record Box(float x, float y, float width, float height) {
      boolean contains(double var1, double var3) {
         return var1 >= this.x && var1 < this.x + this.width && var3 >= this.y && var3 < this.y + this.height;
      }

      UiControls.Box inset(float var1) {
         return new UiControls.Box(
            this.x + var1,
            this.y + var1,
            Math.max(0.0F, this.width - var1 * 2.0F),
            Math.max(0.0F, this.height - var1 * 2.0F)
         );
      }
   }

   static final class TextInput {
      private final int maxLength;
      private final boolean password;
      private final IntPredicate characterFilter;
      private final StringBuilder value = new StringBuilder();
      private UiControls.Box bounds = new UiControls.Box(0.0F, 0.0F, 0.0F, 0.0F);
      private String placeholder = "";
      private int cursor;
      private int anchor;
      private int viewStart;
      private boolean focused;

      TextInput(int var1) {
         this(var1, false, var0 -> true);
      }

      TextInput(int var1, boolean var2) {
         this(var1, var2, var0 -> true);
      }

      TextInput(int var1, boolean var2, IntPredicate intPredicate) {
         this.maxLength = Math.max(0, var1);
         this.password = var2;
         this.characterFilter = intPredicate == null ? var0 -> true : intPredicate;
      }

      void setBounds(UiControls.Box box) {
         this.bounds = box;
      }

      UiControls.Box bounds() {
         return this.bounds;
      }

      void setPlaceholder(String text2) {
         this.placeholder = Objects.requireNonNullElse(text2, "");
      }

      String text() {
         return this.value.toString();
      }

      void setText(String text2) {
         this.value.setLength(0);
         this.cursor = 0;
         this.anchor = 0;
         this.viewStart = 0;
         this.insertFiltered(Objects.requireNonNullElse(text2, ""));
         this.cursor = this.value.length();
         this.anchor = this.cursor;
      }

      void clear() {
         this.value.setLength(0);
         this.cursor = 0;
         this.anchor = 0;
         this.viewStart = 0;
      }

      boolean isFocused() {
         return this.focused;
      }

      void focus() {
         this.focused = true;
      }

      void blur() {
         this.focused = false;
         this.anchor = this.cursor;
      }

      boolean click(double var1, double var3, boolean var5) {
         if (!this.bounds.contains(var1, var3)) {
            this.blur();
            return false;
         }

         this.focused = true;
         if (var5) {
            this.cursor = this.value.length();
            this.anchor = 0;
            return true;
         }

         String text2 = this.displayValue();
         float var7 = (float)var1 - this.bounds.x - 5.0F;
         int var8 = this.viewStart;
         float var9 = Math.abs(var7);

         for (int index = this.viewStart; index <= text2.length(); index = nextIndex(text2, index)) {
            float var11 = inputTextWidth(text2.substring(this.viewStart, index));
            float var12 = Math.abs(var7 - var11);
            if (var12 < var9) {
               var8 = index;
               var9 = var12;
            }

            if (var11 > this.bounds.width - 2.0F && var11 > var7 || index == text2.length()) {
               break;
            }
         }

         this.cursor = Math.min(var8, this.value.length());
         this.anchor = this.cursor;
         return true;
      }

      boolean keyPressed(KeyEvent keyEvent, Minecraft client) {
         if (!this.focused) {
            return false;
         }

         if (keyEvent.isEscape()) {
            this.blur();
            return true;
         }

         if (keyEvent.isSelectAll()) {
            this.anchor = 0;
            this.cursor = this.value.length();
            return true;
         }

         if (keyEvent.isCopy()) {
            if (this.hasSelection()) {
               client.keyboardHandler.setClipboard(this.selectedText());
            }

            return true;
         } else if (keyEvent.isCut()) {
            if (this.hasSelection()) {
               client.keyboardHandler.setClipboard(this.selectedText());
               this.deleteSelection();
            }

            return true;
         } else {
            if (keyEvent.isPaste()) {
               this.replaceSelection(client.keyboardHandler.getClipboard());
               return true;
            }

            boolean var3 = keyEvent.hasShiftDown();
            if (keyEvent.key() == 263) {
               this.moveCursor(previousIndex(this.value, this.cursor), var3);
               return true;
            }

            if (keyEvent.key() == 262) {
               this.moveCursor(nextIndex(this.value, this.cursor), var3);
               return true;
            }

            if (keyEvent.key() == 268) {
               this.moveCursor(0, var3);
               return true;
            }

            if (keyEvent.key() == 269) {
               this.moveCursor(this.value.length(), var3);
               return true;
            }

            if (keyEvent.key() == 259) {
               if (!this.deleteSelection() && this.cursor > 0) {
                  int var4 = previousIndex(this.value, this.cursor);
                  this.value.delete(var4, this.cursor);
                  this.cursor = var4;
                  this.anchor = this.cursor;
               }

               return true;
            } else if (keyEvent.key() == 261) {
               if (!this.deleteSelection() && this.cursor < this.value.length()) {
                  this.value.delete(this.cursor, nextIndex(this.value, this.cursor));
                  this.anchor = this.cursor;
               }

               return true;
            } else {
               return false;
            }
         }
      }

      boolean charTyped(CharacterEvent characterEvent) {
         if (this.focused && characterEvent.isAllowedChatCharacter() && this.characterFilter.test(characterEvent.codepoint())) {
            this.replaceSelection(characterEvent.codepointAsString());
            return true;
         } else {
            return false;
         }
      }

      void draw(Canvas canvas, int var2, int var3) {
         this.draw(canvas, var2, var3, UiTheme.accent(), -1726736346, 754974719);
      }

      void draw(Canvas canvas, int var2, int var3, int var4, int var5, int var6) {
         boolean var7 = this.bounds.contains(var2, var3);
         int var8 = this.focused ? var4 : (var7 ? UiTheme.TEXT_FAINT : var6);
         if (MenuThemes.prismForScreen()) {
            PrismSurfaces.field(canvas, this.bounds.x, this.bounds.y, this.bounds.width, this.bounds.height, this.focused, var7);
         } else {
            SkijaUi.rounded(canvas, this.bounds.x, this.bounds.y, this.bounds.width, this.bounds.height, 4.0F, var8);
            SkijaUi.rounded(
               canvas,
               this.bounds.x + 1.0F,
               this.bounds.y + 1.0F,
               Math.max(0.0F, this.bounds.width - 2.0F),
               Math.max(0.0F, this.bounds.height - 2.0F),
               Math.max(0.0F, 3.0F),
               var5
            );
         }

         if (this.value.isEmpty() && !this.focused) {
            SkijaUi.textWithFallback(
               canvas,
               UiControls.ellipsize(
                  MenuThemes.prismForScreen() ? PrismSurfaces.hint(this.placeholder) : this.placeholder, Math.max(0.0F, this.bounds.width - 10.0F)
               ),
               this.bounds.x + 5.0F,
               this.bounds.y,
               this.bounds.height,
               MenuThemes.prismForScreen() ? -3488804 : UiTheme.TEXT_FAINT,
               9.0F
            );
         } else {
            String text2 = this.displayValue();
            float var10 = Math.max(0.0F, this.bounds.width - 10.0F);
            this.keepCursorVisible(text2, var10);
            int var11 = this.viewStart;

            while (var11 < text2.length()) {
               int var12 = nextIndex(text2, var11);
               if (inputTextWidth(text2.substring(this.viewStart, var12)) > var10) {
                  break;
               }

               var11 = var12;
            }

            if (this.hasSelection()) {
               int var16 = Math.max(Math.min(this.cursor, this.anchor), this.viewStart);
               int var13 = Math.min(Math.max(this.cursor, this.anchor), var11);
               if (var16 < var13) {
                  float var14 = this.bounds.x + 5.0F + inputTextWidth(text2.substring(this.viewStart, var16));
                  float var15 = inputTextWidth(text2.substring(var16, var13));
                  SkijaUi.fill(canvas, var14, this.bounds.y + 4.0F, var15, Math.max(1.0F, this.bounds.height - 8.0F), UiTheme.withAlpha(var4, 48));
               }
            }

            SkijaUi.textWithFallback(canvas, text2.substring(this.viewStart, var11), this.bounds.x + 5.0F, this.bounds.y, this.bounds.height, UiTheme.TEXT, 9.0F);
            if (this.focused && System.currentTimeMillis() / 500L % 2L == 0L) {
               int var17 = Math.max(this.viewStart, Math.min(this.cursor, var11));
               float var18 = this.bounds.x + 5.0F + inputTextWidth(text2.substring(this.viewStart, var17));
               SkijaUi.fill(canvas, var18, this.bounds.y + 4.0F, 1.0F, Math.max(1.0F, this.bounds.height - 8.0F), UiTheme.TEXT);
            }
         }
      }

      private void keepCursorVisible(String text2, float var2) {
         this.viewStart = Math.max(0, Math.min(this.viewStart, Math.min(this.cursor, text2.length())));
         if (inputTextWidth(text2.substring(this.viewStart, this.cursor)) > var2) {
            int var3 = this.cursor;

            while (var3 > 0) {
               int var4 = previousIndex(text2, var3);
               if (inputTextWidth(text2.substring(var4, this.cursor)) > var2) {
                  break;
               }

               var3 = var4;
            }

            this.viewStart = var3;
         }

         while (this.cursor == text2.length() && this.viewStart > 0) {
            int var5 = previousIndex(text2, this.viewStart);
            if (inputTextWidth(text2.substring(var5, this.cursor)) > var2) {
               break;
            }

            this.viewStart = var5;
         }
      }

      private String displayValue() {
         return this.password ? "*".repeat(this.value.length()) : this.value.toString();
      }

      private static float inputTextWidth(String text2) {
         return SkijaUi.textWidthWithFallback(text2, 9.0F);
      }

      private void replaceSelection(String text2) {
         this.deleteSelection();
         this.insertFiltered(Objects.requireNonNullElse(text2, ""));
         this.anchor = this.cursor;
      }

      private void insertFiltered(String text2) {
         int count = this.maxLength - this.value.length();
         if (count > 0 && !text2.isEmpty()) {
            StringBuilder builder = new StringBuilder(Math.min(count, text2.length()));
            text2.codePoints().forEach(var3x -> {
               if (builder.length() < count && !Character.isISOControl(var3x) && this.characterFilter.test(var3x)) {
                  String text3 = Character.toString(var3x);
                  if (builder.length() + text3.length() <= count) {
                     builder.append(text3);
                  }
               }
            });
            this.value.insert(this.cursor, builder);
            this.cursor = this.cursor + builder.length();
         }
      }

      private boolean hasSelection() {
         return this.cursor != this.anchor;
      }

      private String selectedText() {
         return this.value.substring(Math.min(this.cursor, this.anchor), Math.max(this.cursor, this.anchor));
      }

      private boolean deleteSelection() {
         if (!this.hasSelection()) {
            return false;
         }

         int var1 = Math.min(this.cursor, this.anchor);
         int var2 = Math.max(this.cursor, this.anchor);
         this.value.delete(var1, var2);
         this.cursor = var1;
         this.anchor = var1;
         return true;
      }

      private void moveCursor(int var1, boolean var2) {
         this.cursor = Math.max(0, Math.min(this.value.length(), var1));
         if (!var2) {
            this.anchor = this.cursor;
         }
      }

      private static int previousIndex(CharSequence charSequence, int var1) {
         if (var1 <= 0) {
            return 0;
         }

         char var2 = charSequence.charAt(var1 - 1);
         return Character.isLowSurrogate(var2) && var1 > 1 && Character.isHighSurrogate(charSequence.charAt(var1 - 2)) ? var1 - 2 : var1 - 1;
      }

      private static int nextIndex(CharSequence charSequence, int var1) {
         if (var1 >= charSequence.length()) {
            return charSequence.length();
         }

         char var2 = charSequence.charAt(var1);
         return Character.isHighSurrogate(var2) && var1 + 1 < charSequence.length() && Character.isLowSurrogate(charSequence.charAt(var1 + 1)) ? var1 + 2 : var1 + 1;
      }
   }

   enum Tone {
      NORMAL,
      PRIMARY,
      DANGER;
   }
}
