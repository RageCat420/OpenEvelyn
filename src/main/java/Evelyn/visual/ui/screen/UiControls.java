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

   static void shadow(Canvas canvas, UiControls.Box box, float radius) {
      SkijaUi.rounded(
         canvas,
         box.x() - 1.0F,
         box.y() + 3.0F,
         box.width() + 2.0F,
         box.height() + 4.0F,
         radius + 1.0F,
         1660944384
      );
   }

   static void surface(Canvas canvas, UiControls.Box box, int fillColor, int borderColor, float radius) {
      if (MenuThemes.prismForScreen()) {
         PrismStyle.glass(canvas, box.x(), box.y(), box.width(), box.height(), radius, -1.0F, -1.0F, 1.0F, false);
      } else {
         SkijaUi.rounded(canvas, box.x(), box.y(), box.width(), box.height(), radius, borderColor);
         SkijaUi.rounded(
            canvas,
            box.x() + 1.0F,
            box.y() + 1.0F,
            Math.max(0.0F, box.width() - 2.0F),
            Math.max(0.0F, box.height() - 2.0F),
            Math.max(0.0F, radius - 1.0F),
            fillColor
         );
         SkijaUi.rounded(canvas, box.x() + 2.0F, box.y() + 1.0F, Math.max(0.0F, box.width() - 4.0F), 1.0F, 0.5F, 520093695);
      }
   }

   static void card(Canvas canvas, UiControls.Box box, boolean hovered, boolean selected) {
      if (MenuThemes.prismForScreen()) {
         PrismSurfaces.field(canvas, box.x, box.y, box.width, box.height, selected, hovered);
      } else {
         int fillColor = selected ? UiTheme.withAlpha(UiTheme.accent(), 40) : (hovered ? -937680335 : -1726736346);
         int borderColor = selected ? UiTheme.withAlpha(UiTheme.accent(), 150) : (hovered ? 754974719 : 385875967);
         surface(canvas, box, fillColor, borderColor, 6.0F);
      }
   }

   static void disc(Canvas canvas, float x, float y, float diameter, int color) {
      SkijaUi.rounded(canvas, x, y, diameter, diameter, diameter * 0.5F, color);
   }

   static int onAccent(int color) {
      int red = color >> 16 & 0xFF;
      int green = color >> 8 & 0xFF;
      int blue = color & 0xFF;
      double luminance = (
            0.299 * red
               + 0.587 * green
               + 0.114 * blue
         )
         / 255.0;
      return luminance > 0.6 ? -16052716 : -854792;
   }

   static void brand(Canvas canvas, String text, float x, float y, float height, int color, float fontSize, float letterSpacing) {
      float cursorX = x;

      for (int index = 0; index < text.length(); index++) {
         String text2 = text.substring(index, index + 1);
         SkijaUi.boldText(canvas, text2, cursorX, y, height, color, fontSize);
         cursorX += SkijaUi.boldTextWidth(text2, fontSize) + letterSpacing;
      }
   }

   static float brandWidth(String text, float fontSize, float letterSpacing) {
      if (text != null && !text.isEmpty()) {
         float totalWidth = -letterSpacing;

         for (int index = 0; index < text.length(); index++) {
            totalWidth += SkijaUi.boldTextWidth(text.substring(index, index + 1), fontSize) + letterSpacing;
         }

         return totalWidth;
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

   static void button(Canvas canvas, UiControls.Box box, String text, boolean hovered, boolean enabled, UiControls.Tone tone) {
      int accent2 = UiTheme.accent();
      if (MenuThemes.prismForScreen()) {
         PrismStyle.glass(
            canvas, box.x, box.y, box.width, box.height, 3.0F, hovered ? box.x + box.width * 0.5F : -1.0F, hovered ? box.y : -1.0F, enabled ? 1.0F : 0.53F, false
         );
         if (enabled && (tone == UiControls.Tone.PRIMARY || tone == UiControls.Tone.DANGER)) {
            SkijaUi.rounded(canvas, box.x + 2.0F, box.y + 4.0F, 1.5F, box.height - 8.0F, 1.0F, tone == UiControls.Tone.DANGER ? -616535 : -6426396);
         }

         centeredText(canvas, text, box, enabled ? -593158 : -5726787, true);
      } else {
         int fillColor;
         int borderColor;
         int textColor;
         if (!enabled) {
            fillColor = 302912544;
            borderColor = 385875967;
            textColor = -10722190;
         } else if (tone == UiControls.Tone.PRIMARY) {
            fillColor = hovered ? accent2 : UiTheme.withAlpha(accent2, 205);
            borderColor = accent2;
            textColor = onAccent(accent2);
         } else if (tone == UiControls.Tone.DANGER) {
            fillColor = hovered ? -421506996 : 870338636;
            borderColor = hovered ? -2076596 : 1725976652;
            textColor = hovered ? -854792 : -1006174;
         } else {
            fillColor = hovered ? -937680335 : -1726736346;
            borderColor = hovered ? UiTheme.withAlpha(accent2, 130) : 754974719;
            textColor = -854792;
         }

         SkijaUi.rounded(canvas, box.x, box.y, box.width, box.height, 6.0F, borderColor);
         SkijaUi.rounded(canvas, box.x + 1.0F, box.y + 1.0F, Math.max(0.0F, box.width - 2.0F), Math.max(0.0F, box.height - 2.0F), Math.max(0.0F, 5.0F), fillColor);
         if (enabled && tone != UiControls.Tone.PRIMARY) {
            SkijaUi.rounded(canvas, box.x + 2.0F, box.y + 1.0F, Math.max(0.0F, box.width - 4.0F), 1.0F, 0.5F, 520093695);
         }

         centeredText(canvas, text, box, textColor, true);
      }
   }

   static void menuItem(Canvas canvas, UiControls.Box box2, String text2, boolean hovered, UiControls.Tone tone) {
      int accent2 = UiTheme.accent();
      boolean isDanger = tone == UiControls.Tone.DANGER;
      int fillColor = hovered ? -937680335 : -1726736346;
      int borderColor = hovered ? (isDanger ? -2076596 : UiTheme.withAlpha(accent2, 150)) : 385875967;
      surface(canvas, box2, fillColor, borderColor, 6.0F);
      if (hovered) {
         SkijaUi.rounded(
            canvas,
            box2.x() + 2.0F,
            box2.y() + 4.0F,
            3.0F,
            Math.max(0.0F, box2.height() - 8.0F),
            1.5F,
            isDanger ? -2076596 : accent2
         );
      }

      int textColor = isDanger ? (hovered ? -809309 : -3176829) : (hovered ? -854792 : -6643024);
      UiControls.Box box = new UiControls.Box(
         box2.x() + 16.0F, box2.y(), box2.width() - 20.0F, box2.height()
      );
      String text = ellipsize(text2, Math.max(0.0F, box.width()), true);
      SkijaUi.boldText(canvas, text, box.x(), box.y(), box.height(), textColor, 8.5F);
   }

   static void centeredText(Canvas canvas, String text3, UiControls.Box box, int color, boolean bold) {
      String text2 = ellipsize(text3, Math.max(0.0F, box.width - 8.0F), bold);
      float measuredWidth = bold ? SkijaUi.boldTextWidth(text2) : SkijaUi.textWidth(text2);
      float textX = box.x + Math.max(0.0F, (box.width - measuredWidth) * 0.5F);
      if (bold) {
         SkijaUi.boldText(canvas, text2, textX, box.y, box.height, color);
      } else {
         SkijaUi.text(canvas, text2, textX, box.y, box.height, color);
      }
   }

   static String ellipsize(String text, float maxWidth) {
      return ellipsize(text, maxWidth, false);
   }

   static String ellipsize(String text2, float maxWidth, boolean bold) {
      String text = Objects.requireNonNullElse(text2, "");
      if (maxWidth <= 0.0F) {
         return "";
      }

      if (measure(text, bold) <= maxWidth) {
         return text;
      }

      String text3 = "...";
      int count = text.length();

      while (count > 0 && measure(text.substring(0, count) + text3, bold) > maxWidth) {
         count = text.offsetByCodePoints(count, -1);
      }

      return count == 0 && measure(text3, bold) > maxWidth ? "" : text.substring(0, count) + text3;
   }

   static float clamp(float num, float min2, float max2) {
      return Math.max(min2, Math.min(max2, num));
   }

   private static float measure(String text, boolean bold) {
      return bold ? SkijaUi.boldTextWidth(text) : SkijaUi.textWidth(text);
   }

   record Box(float x, float y, float width, float height) {
      boolean contains(double pointX, double pointY) {
         return pointX >= this.x && pointX < this.x + this.width && pointY >= this.y && pointY < this.y + this.height;
      }

      UiControls.Box inset(float padding) {
         return new UiControls.Box(
            this.x + padding,
            this.y + padding,
            Math.max(0.0F, this.width - padding * 2.0F),
            Math.max(0.0F, this.height - padding * 2.0F)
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

      TextInput(int slotId) {
         this(slotId, false, codepoint -> true);
      }

      TextInput(int lengthLimit, boolean isPassword) {
         this(lengthLimit, isPassword, codepoint -> true);
      }

      TextInput(int x, boolean isPassword, IntPredicate intPredicate) {
         this.maxLength = Math.max(0, x);
         this.password = isPassword;
         this.characterFilter = intPredicate == null ? codepoint -> true : intPredicate;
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

      boolean click(double mouseX, double mouseY, boolean doubleClick) {
         if (!this.bounds.contains(mouseX, mouseY)) {
            this.blur();
            return false;
         }

         this.focused = true;
         if (doubleClick) {
            this.cursor = this.value.length();
            this.anchor = 0;
            return true;
         }

         String text2 = this.displayValue();
         float relativeX = (float)mouseX - this.bounds.x - 5.0F;
         int viewStart2 = this.viewStart;
         float bestDistance = Math.abs(relativeX);

         for (int index = this.viewStart; index <= text2.length(); index = nextIndex(text2, index)) {
            float inputTextWidth2 = inputTextWidth(text2.substring(this.viewStart, index));
            float distance = Math.abs(relativeX - inputTextWidth2);
            if (distance < bestDistance) {
               viewStart2 = index;
               bestDistance = distance;
            }

            if (inputTextWidth2 > this.bounds.width - 2.0F && inputTextWidth2 > relativeX || index == text2.length()) {
               break;
            }
         }

         this.cursor = Math.min(viewStart2, this.value.length());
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

            boolean shiftDown = keyEvent.hasShiftDown();
            if (keyEvent.key() == 263) {
               this.moveCursor(previousIndex(this.value, this.cursor), shiftDown);
               return true;
            }

            if (keyEvent.key() == 262) {
               this.moveCursor(nextIndex(this.value, this.cursor), shiftDown);
               return true;
            }

            if (keyEvent.key() == 268) {
               this.moveCursor(0, shiftDown);
               return true;
            }

            if (keyEvent.key() == 269) {
               this.moveCursor(this.value.length(), shiftDown);
               return true;
            }

            if (keyEvent.key() == 259) {
               if (!this.deleteSelection() && this.cursor > 0) {
                  int previousIndex2 = previousIndex(this.value, this.cursor);
                  this.value.delete(previousIndex2, this.cursor);
                  this.cursor = previousIndex2;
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

      void draw(Canvas canvas, int mouseX, int mouseY) {
         this.draw(canvas, mouseX, mouseY, UiTheme.accent(), -1726736346, 754974719);
      }

      void draw(Canvas canvas, int mouseX, int width2, int height2, int fillColor, int borderColor) {
         boolean contains2 = this.bounds.contains(mouseX, width2);
         int focused2 = this.focused ? height2 : (contains2 ? UiTheme.TEXT_FAINT : borderColor);
         if (MenuThemes.prismForScreen()) {
            PrismSurfaces.field(canvas, this.bounds.x, this.bounds.y, this.bounds.width, this.bounds.height, this.focused, contains2);
         } else {
            SkijaUi.rounded(canvas, this.bounds.x, this.bounds.y, this.bounds.width, this.bounds.height, 4.0F, focused2);
            SkijaUi.rounded(
               canvas,
               this.bounds.x + 1.0F,
               this.bounds.y + 1.0F,
               Math.max(0.0F, this.bounds.width - 2.0F),
               Math.max(0.0F, this.bounds.height - 2.0F),
               Math.max(0.0F, 3.0F),
               fillColor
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
            float textAreaWidth = Math.max(0.0F, this.bounds.width - 10.0F);
            this.keepCursorVisible(text2, textAreaWidth);
            int viewStart2 = this.viewStart;

            while (viewStart2 < text2.length()) {
               int nextIndex2 = nextIndex(text2, viewStart2);
               if (inputTextWidth(text2.substring(this.viewStart, nextIndex2)) > textAreaWidth) {
                  break;
               }

               viewStart2 = nextIndex2;
            }

            if (this.hasSelection()) {
               int visibleSelectionStart = Math.max(Math.min(this.cursor, this.anchor), this.viewStart);
               int visibleSelectionEnd = Math.min(Math.max(this.cursor, this.anchor), viewStart2);
               if (visibleSelectionStart < visibleSelectionEnd) {
                  float bounds2 = this.bounds.x + 5.0F + inputTextWidth(text2.substring(this.viewStart, visibleSelectionStart));
                  float inputTextWidth2 = inputTextWidth(text2.substring(visibleSelectionStart, visibleSelectionEnd));
                  SkijaUi.fill(canvas, bounds2, this.bounds.y + 4.0F, inputTextWidth2, Math.max(1.0F, this.bounds.height - 8.0F), UiTheme.withAlpha(height2, 48));
               }
            }

            SkijaUi.textWithFallback(canvas, text2.substring(this.viewStart, viewStart2), this.bounds.x + 5.0F, this.bounds.y, this.bounds.height, UiTheme.TEXT, 9.0F);
            if (this.focused && System.currentTimeMillis() / 500L % 2L == 0L) {
               int visibleCursor = Math.max(this.viewStart, Math.min(this.cursor, viewStart2));
               float bounds3 = this.bounds.x + 5.0F + inputTextWidth(text2.substring(this.viewStart, visibleCursor));
               SkijaUi.fill(canvas, bounds3, this.bounds.y + 4.0F, 1.0F, Math.max(1.0F, this.bounds.height - 8.0F), UiTheme.TEXT);
            }
         }
      }

      private void keepCursorVisible(String text2, float maxWidth) {
         this.viewStart = Math.max(0, Math.min(this.viewStart, Math.min(this.cursor, text2.length())));
         if (inputTextWidth(text2.substring(this.viewStart, this.cursor)) > maxWidth) {
            int cursor2 = this.cursor;

            while (cursor2 > 0) {
               int previousIndex2 = previousIndex(text2, cursor2);
               if (inputTextWidth(text2.substring(previousIndex2, this.cursor)) > maxWidth) {
                  break;
               }

               cursor2 = previousIndex2;
            }

            this.viewStart = cursor2;
         }

         while (this.cursor == text2.length() && this.viewStart > 0) {
            int previousIndex3 = previousIndex(text2, this.viewStart);
            if (inputTextWidth(text2.substring(previousIndex3, this.cursor)) > maxWidth) {
               break;
            }

            this.viewStart = previousIndex3;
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
            text2.codePoints().forEach(codePoint -> {
               if (builder.length() < count && !Character.isISOControl(codePoint) && this.characterFilter.test(codePoint)) {
                  String text3 = Character.toString(codePoint);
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

         int selectionStart = Math.min(this.cursor, this.anchor);
         int selectionEnd = Math.max(this.cursor, this.anchor);
         this.value.delete(selectionStart, selectionEnd);
         this.cursor = selectionStart;
         this.anchor = selectionStart;
         return true;
      }

      private void moveCursor(int position, boolean extendSelection) {
         this.cursor = Math.max(0, Math.min(this.value.length(), position));
         if (!extendSelection) {
            this.anchor = this.cursor;
         }
      }

      private static int previousIndex(CharSequence charSequence, int index) {
         if (index <= 0) {
            return 0;
         }

         char character = charSequence.charAt(index - 1);
         return Character.isLowSurrogate(character) && index > 1 && Character.isHighSurrogate(charSequence.charAt(index - 2)) ? index - 2 : index - 1;
      }

      private static int nextIndex(CharSequence charSequence, int index) {
         if (index >= charSequence.length()) {
            return charSequence.length();
         }

         char character = charSequence.charAt(index);
         return Character.isHighSurrogate(character) && index + 1 < charSequence.length() && Character.isLowSurrogate(charSequence.charAt(index + 1)) ? index + 2 : index + 1;
      }
   }

   enum Tone {
      NORMAL,
      PRIMARY,
      DANGER;
   }
}
