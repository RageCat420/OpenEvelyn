package Evelyn.client.mod.modules.impl.hud;

import Evelyn.api.core.impl.FontManager;
import Evelyn.client.api.utils.render.TextUtil;
import Evelyn.client.mod.modules.HudElement;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class IrcChatHUD extends Module implements HudElement {
   public static IrcChatHUD INSTANCE;
   private static final int MAX_MESSAGES = 300;
   private static final int HEADER_HEIGHT = 18;
   private static final int PADDING_X = 6;
   private static final int PADDING_Y = 5;
   private static final int SCROLLBAR_WIDTH = 3;
   private static final List<String> messages = Collections.synchronizedList(new ArrayList<>());
   private int elementX = 8;
   private int elementY = 120;
   private HudElement.AlignMode alignMode = HudElement.AlignMode.LEFT;
   public final SliderSetting width = this.add(
      new SliderSetting(
         "Width",
         260.0,
         120.0,
         640.0,
         1.0
      )
   );
   public final SliderSetting height = this.add(
      new SliderSetting(
         "Height",
         120.0,
         50.0,
         360.0,
         1.0
      )
   );
   public final SliderSetting scroll = this.add(
      new SliderSetting(
         "Scroll",
         0.0,
         0.0,
         300.0,
         1.0
      )
   );
   private final BooleanSetting shadow = this.add(new BooleanSetting("Shadow", true));

   public IrcChatHUD() {
      super("IrcChatHUD", Module.Category.HUD);
      this.setChinese("IrcChatHUD");
      INSTANCE = this;
   }

   public static boolean routeMessage(String text) {
      if (INSTANCE != null && INSTANCE.isOn()) {
         INSTANCE.addMessage(text);
         return true;
      } else {
         return false;
      }
   }

   private void addMessage(String text) {
      if (text != null && !text.isBlank()) {
         synchronized (messages) {
            messages.add(text);

            while (messages.size() > 300) {
               messages.remove(0);
            }
         }

         this.scroll.setValue(0.0);
      }
   }

   public void scrollBy(double wheelAmount) {
      if (wheelAmount != 0.0) {
         int step = wheelAmount > 0.0 ? -3 : 3;
         this.scroll.setValue(this.scroll.getValue() + step);
      }
   }

   @Override
   public void onRender2D(GuiGraphicsExtractor drawContext, float tickDelta) {
      this.renderElement(drawContext, tickDelta);
   }

   @Override
   public String getElementName() {
      return this.getChinese() != null ? this.getChinese() : this.getName();
   }

   @Override
   public int getElementX() {
      return this.alignMode == HudElement.AlignMode.RIGHT ? this.elementX - this.getElementWidth() : this.elementX;
   }

   @Override
   public void setElementX(int x) {
      if (this.alignMode == HudElement.AlignMode.RIGHT) {
         this.elementX = x + this.getElementWidth();
      } else {
         this.elementX = x;
      }
   }

   @Override
   public int getElementY() {
      return this.elementY;
   }

   @Override
   public void setElementY(int y) {
      this.elementY = y;
   }

   @Override
   public int getElementWidth() {
      return this.width.getValueInt();
   }

   @Override
   public int getElementHeight() {
      return this.height.getValueInt();
   }

   @Override
   public boolean isElementVisible() {
      return this.isOn();
   }

   @Override
   public HudElement.AlignMode getAlignMode() {
      return this.alignMode;
   }

   @Override
   public void setAlignMode(HudElement.AlignMode mode) {
      if (mode != this.alignMode) {
         if (mode == HudElement.AlignMode.RIGHT && this.alignMode == HudElement.AlignMode.LEFT) {
            this.elementX = this.elementX + this.getElementWidth();
         } else if (mode == HudElement.AlignMode.LEFT && this.alignMode == HudElement.AlignMode.RIGHT) {
            this.elementX = this.elementX - this.getElementWidth();
         }

         this.alignMode = mode;
      }
   }

   @Override
   public int getRightAnchorX() {
      return this.alignMode == HudElement.AlignMode.RIGHT ? this.elementX : this.elementX + this.getElementWidth();
   }

   @Override
   public void setRightAnchorX(int rightX) {
      if (this.alignMode == HudElement.AlignMode.RIGHT) {
         this.elementX = rightX;
      } else {
         this.elementX = rightX - this.getElementWidth();
      }
   }

   @Override
   public void renderElement(GuiGraphicsExtractor context, float tickDelta) {
      if (this.isOn()) {
         int x = this.getElementX();
         int y = this.getElementY();
         int w = this.getElementWidth();
         int h = this.getElementHeight();
         int bodyY = y + 18;
         int bodyH = Math.max(0, h - 18);
         context.fill(x, y, x + w, y + 18, -1476395008);
         context.fill(x, bodyY, x + w, y + h, 1509949440);
         context.fill(x, y, x + w, y + 1, 687865855);
         context.fill(x, y + h - 1, x + w, y + h, 402653184);
         TextUtil.drawString(context, "IRC Chat", x + 6, y + 5, -1, this.shadow.getValue());
         List<String> wrapped = this.wrapMessages(Math.max(30, w - 12 - 3 - 4));
         int lineH = Math.max(9, (int)FontManager.getFontHeight() + 1);
         int viewportH = Math.max(0, bodyH - 10);
         int visibleLines = Math.max(1, viewportH / lineH);
         int maxOffset = Math.max(0, wrapped.size() - visibleLines);
         int offset = Math.min(this.scroll.getValueInt(), maxOffset);
         if (this.scroll.getValueInt() != offset) {
            this.scroll.setValue(offset);
         }

         int start = Math.max(0, wrapped.size() - visibleLines - offset);
         int end = Math.min(wrapped.size(), start + visibleLines);
         int textX = x + 6;
         int textY = bodyY + 5;
         context.enableScissor(x, bodyY, x + w, y + h);
         if (wrapped.isEmpty()) {
            TextUtil.drawString(context, "§7No IRC messages", textX, textY, -1, this.shadow.getValue());
         } else {
            for (int i = start; i < end; i++) {
               TextUtil.drawString(context, wrapped.get(i), textX, textY, -1, this.shadow.getValue());
               textY += lineH;
            }
         }

         context.disableScissor();
         this.renderScrollbar(context, x, bodyY, w, bodyH, visibleLines, wrapped.size(), offset, maxOffset);
      }
   }

   private List<String> wrapMessages(int maxWidth) {
      List<String> snapshot;
      synchronized (messages) {
         snapshot = new ArrayList<>(messages);
      }

      List<String> out = new ArrayList<>();

      for (String msg : snapshot) {
         out.addAll(this.wrapMessage(msg, maxWidth));
      }

      return out;
   }

   private List<String> wrapMessage(String text, int maxWidth) {
      List<String> out = new ArrayList<>();
      StringBuilder line = new StringBuilder();
      String activeColor = "";

      for (int i = 0; i < text.length(); i++) {
         char c = text.charAt(i);
         if (c == 167 && i + 1 < text.length()) {
            char code = text.charAt(++i);
            line.append(c).append(code);
            activeColor = "" + c + code;
         } else if (c == '\n') {
            this.appendWrappedLine(out, line);
            line = new StringBuilder(activeColor);
         } else {
            String candidate = line.toString() + c;
            if (FontManager.getWidth(candidate) > maxWidth && this.countVisibleChars(line) > 0) {
               this.appendWrappedLine(out, line);
               line = new StringBuilder(activeColor);
            }

            line.append(c);
         }
      }

      this.appendWrappedLine(out, line);
      return out;
   }

   private void appendWrappedLine(List<String> out, StringBuilder line) {
      if (line.length() == 0) {
         out.add("");
      } else {
         out.add(line.toString());
      }
   }

   private int countVisibleChars(StringBuilder line) {
      int count = 0;

      for (int i = 0; i < line.length(); i++) {
         if (line.charAt(i) == 167 && i + 1 < line.length()) {
            i++;
         } else {
            count++;
         }
      }

      return count;
   }

   private void renderScrollbar(GuiGraphicsExtractor context, int x, int bodyY, int w, int bodyH, int visibleLines, int totalLines, int offset, int maxOffset) {
      if (totalLines > visibleLines && bodyH > 18) {
         int trackX = x + w - 3 - 3;
         int trackY = bodyY + 5;
         int trackH = bodyH - 10;
         int thumbH = Math.max(12, Math.min(28, (int)(trackH * ((float)visibleLines / totalLines))));
         float progress = maxOffset <= 0 ? 1.0F : 1.0F - (float)offset / maxOffset;
         int thumbY = trackY + Math.round((trackH - thumbH) * progress);
         context.fill(trackX, thumbY, trackX + 3, thumbY + thumbH, -536870913);
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "IrcChatHUD";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.width == setting) {
         return "width";
      } else if (this.height == setting) {
         return "height";
      } else if (this.scroll == setting) {
         return "scroll";
      } else {
         return this.shadow == setting ? "shadow" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
