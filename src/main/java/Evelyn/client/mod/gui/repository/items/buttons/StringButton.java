package Evelyn.client.mod.gui.repository.items.buttons;

import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.render.ColorUtil;
import Evelyn.client.api.utils.render.Render2DUtil;
import Evelyn.client.mod.gui.repository.RepositoryGuiScreen;
import Evelyn.client.mod.gui.repository.RepositoryGuiStyle;
import Evelyn.client.mod.modules.settings.impl.StringSetting;
import com.mojang.blaze3d.platform.InputConstants;
import java.awt.Color;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.font.TextFieldHelper;

public class StringButton extends Button {
   private static final Timer idleTimer = new Timer();
   private static boolean idle;
   private final StringSetting setting;
   public boolean isListening;
   private String currentString = "";

   public StringButton(StringSetting setting) {
      super(setting.getName());
      this.setting = setting;
   }

   public static String removeLastChar(String str) {
      String output = "";
      if (str != null && !str.isEmpty()) {
         output = str.substring(0, str.length() - 1);
      }

      return output;
   }

   public static String getIdleSign() {
      if (idleTimer.passed(500L)) {
         idle = !idle;
         idleTimer.reset();
      }

      return idle ? "_" : "";
   }

   @Override
   public void drawScreen(GuiGraphicsExtractor context, int mouseX, int mouseY, float partialTicks) {
      Color color = RepositoryGuiStyle.getInstance().enableBGColor.getValue();
      boolean hovered = this.isHovering(mouseX, mouseY);
      int bg = this.getState()
         ? (hovered ? ColorUtil.injectAlpha(color, Math.min(255, color.getAlpha() + 40)).getRGB() : color.getRGB())
         : (hovered ? Button.hoverBGColor : Button.defaultBGColor);
      Render2DUtil.rect(
         context.pose(), this.x, this.y, this.x + this.width + 7.0F, this.y + this.height - 0.5F, bg
      );
      if (this.isListening) {
         this.drawString(
            this.currentString + getIdleSign(),
            this.x + 2.3F,
            this.y - 1.7F - RepositoryGuiScreen.getInstance().getTextOffset(),
            this.getState() ? Button.enableTextColor : Button.defaultTextColor
         );
      } else {
         this.drawString(
            this.setting.getName() + ": " + ChatFormatting.GRAY + this.setting.getValue(),
            this.x + 2.3F,
            this.y - 1.7F - RepositoryGuiScreen.getInstance().getTextOffset(),
            this.getState() ? Button.enableTextColor : Button.defaultTextColor
         );
      }
   }

   @Override
   public void mouseClicked(int mouseX, int mouseY, int mouseButton) {
      super.mouseClicked(mouseX, mouseY, mouseButton);
   }

   @Override
   public void onKeyTyped(char typedChar, int keyCode) {
      if (this.isListening) {
         this.setString(this.currentString + typedChar);
      }
   }

   @Override
   public void onKeyPressed(int key) {
      if (this.isListening) {
         switch (key) {
            case 86:
               if (InputConstants.isKeyDown(mc.getWindow(), 341)) {
                  this.setString(this.currentString + TextFieldHelper.getClipboardContents(mc));
               }
               break;
            case 256:
               this.isListening = false;
               break;
            case 257:
            case 335:
               this.enterString();
               break;
            case 259:
               this.setString(removeLastChar(this.currentString));
         }
      }
   }

   @Override
   public void update() {
      this.setHidden(!this.setting.isVisible());
   }

   private void enterString() {
      if (this.currentString.isEmpty()) {
         this.setting.setValue(this.setting.getDefaultValue());
      } else {
         this.setting.setValue(this.currentString);
      }

      this.onMouseClick();
   }

   @Override
   public void toggle() {
      this.setString(this.setting.getValue());
      this.isListening = !this.isListening;
   }

   @Override
   public boolean getState() {
      return !this.isListening;
   }

   public void setString(String newString) {
      this.currentString = newString;
   }
}
