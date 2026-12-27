package Evelyn.visual.ui.clickgui;

import Evelyn.visual.module.ModuleSearch;
import Evelyn.visual.render.SkijaUi;
import io.github.humbleui.skija.Canvas;
import io.github.humbleui.types.Rect;
import java.util.function.Consumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public final class ModuleSearchBox extends EditBox {
   private static final String HINT = "Search modules...";
   private static final int MARGIN = 8;
   private static final int HEIGHT = 20;
   private static final int PADDING = 5;
   private static final float TEXT_SIZE = 9.0F;
   private final boolean skija;
   private String query = "";
   private int highlightPos;

   public ModuleSearchBox(Font font, boolean skija, Consumer<String> onSearch) {
      super(font, 0, MARGIN, 144, HEIGHT, Component.literal(HINT));
      this.skija = skija;
      this.setMaxLength(128);
      this.setHint(Component.literal(HINT).withStyle(EditBox.SEARCH_HINT_STYLE));
      this.setResponder(value -> {
         String normalized = ModuleSearch.normalize(value);
         if (!normalized.equals(this.query)) {
            this.query = normalized;
            onSearch.accept(normalized);
         }
      });
   }

   public void place(int screenWidth) {
      this.setWidth(Math.min(144, Math.max(1, screenWidth - 2 * MARGIN)));
      this.setX(Math.max(0, screenWidth - this.getWidth() - MARGIN));
   }

   public boolean handleClick(Screen screen, MouseButtonEvent event, boolean doubleClick) {
      if (this.isMouseOver(event.x(), event.y())) {
         if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT && this.mouseClicked(event, doubleClick)) {
            screen.setFocused(this);
            screen.setDragging(true);
         } else if (event.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            this.setValue("");
         }
         return true;
      }
      if (screen.getFocused() == this) {
         screen.setFocused(null);
      }
      return false;
   }

   public boolean handleKey(Screen screen, KeyEvent event) {
      if (screen.getFocused() != this) {
         return false;
      }
      switch (event.key()) {
         case GLFW.GLFW_KEY_ESCAPE -> {
            this.setValue("");
            screen.setFocused(null);
         }
         case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_TAB -> screen.setFocused(null);
         default -> this.keyPressed(event);
      }
      return true;
   }

   @Override
   public void setHighlightPos(int position) {
      super.setHighlightPos(position);
      this.highlightPos = Math.clamp(position, 0, this.getValue().length());
   }

   @Override
   public void onClick(MouseButtonEvent event, boolean doubleClick) {
      if (!this.skija) {
         super.onClick(event, doubleClick);
      } else if (doubleClick) {
         this.moveCursorToStart(false);
         this.moveCursorToEnd(true);
      } else {
         this.moveCursorTo(this.cursorAt(event.x()), event.hasShiftDown());
      }
   }

   @Override
   protected void onDrag(MouseButtonEvent event, double dx, double dy) {
      if (this.skija) {
         this.moveCursorTo(this.cursorAt(event.x()), true);
      } else {
         super.onDrag(event, dx, dy);
      }
   }

   // The visual menus are composited by Skija after vanilla GUI extraction.
   public void draw(Canvas canvas, int accent) {
      float x = this.getX();
      float y = this.getY();
      float width = this.getWidth();
      SkijaUi.rounded(canvas, x, y, width, HEIGHT, 4.0F, this.isFocused() ? accent : 0xFF535365);
      SkijaUi.rounded(canvas, x + 1, y + 1, width - 2, HEIGHT - 2, 3.0F, 0xFF1C1C27);
      canvas.save();
      canvas.clipRect(Rect.makeXYWH(x + PADDING, y + 1, Math.max(0, width - 2 * PADDING), HEIGHT - 2));
      String text = this.getValue();
      float left = x + PADDING - this.textOffset();
      float cursor = left + measure(text.substring(0, this.getCursorPosition()));
      if (this.isFocused() && !this.getHighlighted().isEmpty()) {
         float anchor = left + measure(text.substring(0, this.highlightPos));
         SkijaUi.fill(canvas, Math.min(cursor, anchor), y + 4, Math.abs(anchor - cursor), HEIGHT - 8, 0xFF4E507C);
      }
      SkijaUi.textWithFallback(canvas, text.isEmpty() && !this.isFocused() ? HINT : text, left, y, HEIGHT,
         text.isEmpty() ? 0xFFA6A6B6 : 0xFFF1F1F6, TEXT_SIZE);
      if (this.isFocused()) {
         SkijaUi.fill(canvas, cursor, y + 4, 1, HEIGHT - 8, 0xFFF1F1F6);
      }
      canvas.restore();
   }

   private float textOffset() {
      return Math.max(0, measure(this.getValue().substring(0, this.getCursorPosition())) - (this.getWidth() - 2 * PADDING - 1));
   }

   private int cursorAt(double mouseX) {
      String text = this.getValue();
      double target = mouseX - this.getX() - PADDING + this.textOffset();
      float previous = 0.0F;
      for (int i = 0; i < text.length();) {
         int next = text.offsetByCodePoints(i, 1);
         float position = measure(text.substring(0, next));
         if (target < (previous + position) / 2.0F) {
            return i;
         }
         previous = position;
         i = next;
      }
      return text.length();
   }

   private static float measure(String text) {
      return SkijaUi.textWidthWithFallback(text, TEXT_SIZE);
   }
}
