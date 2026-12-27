package Evelyn.client.mod.gui.repository.items.buttons;

import Evelyn.client.api.utils.render.ColorUtil;
import Evelyn.client.api.utils.render.Render2DUtil;
import Evelyn.client.core.impl.CommandManager;
import Evelyn.client.mod.gui.repository.RepositoryGuiScreen;
import Evelyn.client.mod.gui.repository.RepositoryGuiStyle;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import java.awt.Color;
import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.io.IOException;
import java.util.Objects;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Matrix3x2fc;
import org.lwjgl.glfw.GLFW;

public class PickerButton extends Button {
   static Matrix3x2fc matrixStack;
   private final ColorSetting setting;
   boolean pickingColor;
   boolean pickingHue;
   boolean pickingAlpha;
   boolean open;
   float[] hsb = new float[]{
      1.0F, 1.0F, 1.0F, 1.0F
   };

   public PickerButton(ColorSetting setting) {
      super(setting.getName());
      this.setting = setting;
   }

   public static boolean mouseOver(int minX, int minY, int maxX, int maxY, int mX, int mY) {
      return mX >= minX && mY >= minY && mX <= maxX && mY <= maxY;
   }

   public static Color getColor(Color color, float alpha) {
      float red = color.getRed() / 255.0F;
      float green = color.getGreen() / 255.0F;
      float blue = color.getBlue() / 255.0F;
      return new Color(red, green, blue, alpha);
   }

   public static void drawPickerBase(int pickerX, int pickerY, int pickerWidth, int pickerHeight, float red, float green, float blue, float alpha) {
      int hue = new Color(red, green, blue, 1.0F).getRGB();
      Render2DUtil.horizontalGradient(matrixStack, pickerX, pickerY, pickerX + pickerWidth, pickerY + pickerHeight, -1, hue);
      Render2DUtil.verticalGradient(matrixStack, pickerX, pickerY, pickerX + pickerWidth, pickerY + pickerHeight, 0, -16777216);
   }

   public static void drawLeftGradientRect(int left, int top, int right, int bottom, int startColor, int endColor) {
      Render2DUtil.horizontalGradient(matrixStack, left, top, right, bottom, startColor, endColor);
   }

   public static void gradient(int minX, int minY, int maxX, int maxY, int startColor, int endColor, boolean left) {
      Render2DUtil.horizontalGradient(matrixStack, minX, minY, maxX, maxY, startColor, endColor);
   }

   public static int gradientColor(int color, int percentage) {
      int r = ((color & 0xFF0000) >> 16) * (100 + percentage) / 100;
      int g = ((color & 0xFF00) >> 8) * (100 + percentage) / 100;
      int b = (color & 0xFF) * (100 + percentage) / 100;
      return new Color(r, g, b).hashCode();
   }

   public static void drawGradientRect(float left, float top, float right, float bottom, int startColor, int endColor, boolean hovered) {
      if (hovered) {
         startColor = gradientColor(startColor, -20);
         endColor = gradientColor(endColor, -20);
      }

      Render2DUtil.verticalGradient(matrixStack, left, top, right, bottom, startColor, endColor);
   }

   public static String readClipboard() {
      try {
         return (String)Toolkit.getDefaultToolkit().getSystemClipboard().getData(DataFlavor.stringFlavor);
      } catch (UnsupportedFlavorException | IOException error) {
         return null;
      }
   }

   public static void drawOutlineRect(double left, double top, double right, double bottom, Color color, float lineWidth) {
      float x0 = (float)Math.min(left, right);
      float x1 = (float)Math.max(left, right);
      float y0 = (float)Math.min(top, bottom);
      float y1 = (float)Math.max(top, bottom);
      float thickness = Math.max(0.0F, lineWidth);
      Render2DUtil.rect(matrixStack, x0, y0, x1, y0 + thickness, color.getRGB());
      Render2DUtil.rect(matrixStack, x0, y1 - thickness, x1, y1, color.getRGB());
      Render2DUtil.rect(matrixStack, x0, y0 + thickness, x0 + thickness, y1 - thickness, color.getRGB());
      Render2DUtil.rect(matrixStack, x1 - thickness, y0 + thickness, x1, y1 - thickness, color.getRGB());
   }

   @Override
   public void drawScreen(GuiGraphicsExtractor context, int mouseX, int mouseY, float partialTicks) {
      matrixStack = context.pose();
      Color color = RepositoryGuiStyle.getInstance().enableBGColor.getValue();
      boolean hovered = this.isHovering(mouseX, mouseY);
      int bg = this.getState()
         ? (hovered ? ColorUtil.injectAlpha(color, Math.min(255, color.getAlpha() + 40)).getRGB() : color.getRGB())
         : (hovered ? Button.hoverBGColor : Button.defaultBGColor);
      Render2DUtil.rect(
         context.pose(), this.x, this.y, this.x + this.width + 7.0F, this.y + this.height - 0.5F, bg
      );
      Render2DUtil.rect(
         matrixStack,
         this.x - 1.5F + this.width + 0.6F - 0.5F,
         this.y + 4.0F,
         this.x + this.width + 7.0F - 2.5F,
         this.y + this.height - 5.0F,
         ColorUtil.injectAlpha(this.setting.getValue(), 255).getRGB()
      );
      this.drawString(
         this.getName(),
         this.x + 2.3F,
         this.y - 1.7F - RepositoryGuiScreen.getInstance().getTextOffset(),
         Button.enableTextColor
      );
      if (this.open) {
         this.drawPicker(this.setting, (int)this.x, (int)this.y + this.height, (int)this.x, (int)this.y + 103, (int)this.x, (int)this.y + 95, mouseX, mouseY);
         this.drawString(
            "copy",
            this.x + 2.3F,
            this.y + 96.0F + this.height - RepositoryGuiScreen.getInstance().getTextOffset(),
            this.isInsideCopy(mouseX, mouseY) ? Button.enableTextColor : Button.defaultTextColor
         );
         this.drawString(
            "paste",
            this.x
               + this.width
               - 2.3F
               - this.getWidth("paste")
               + 11.7F
               - 4.6F,
            this.y + 96.0F + this.height - RepositoryGuiScreen.getInstance().getTextOffset(),
            this.isInsidePaste(mouseX, mouseY) ? Button.enableTextColor : Button.defaultTextColor
         );
         this.drawString(
            "sync",
            this.x + 2.3F,
            this.y + 96.0F + this.getFontHeight() + this.height - RepositoryGuiScreen.getInstance().getTextOffset(),
            this.setting.sync ? color.getRGB() : (this.isInsideRainbow(mouseX, mouseY) ? Button.enableTextColor : Button.defaultTextColor)
         );
      }
   }

   @Override
   public void mouseClicked(int mouseX, int mouseY, int mouseButton) {
      if (mouseButton == 0) {
         int pickerWidth = (int)(this.width + 7.4F);
         int pickerHeight = 78;
         int hueSliderWidth = pickerWidth + 3;
         int hueSliderHeight = 7;
         int alphaSliderHeight = 7;
         if (mouseOver((int)this.x, (int)this.y + 15, (int)this.x + pickerWidth, (int)this.y + 15 + pickerHeight, mouseX, mouseY)) {
            this.pickingColor = true;
         }

         if (mouseOver((int)this.x, (int)this.y + 103, (int)this.x + hueSliderWidth, (int)this.y + 103 + hueSliderHeight, mouseX, mouseY)) {
            this.pickingHue = true;
         }

         if (mouseOver((int)this.x, (int)this.y + 95, (int)this.x + pickerWidth, (int)this.y + 95 + alphaSliderHeight, mouseX, mouseY)) {
            this.pickingAlpha = true;
         }
      }

      if (this.isHovering(mouseX, mouseY)) {
         if (mouseButton == 1) {
            sound();
            this.open = !this.open;
         } else if (mouseButton == 0 && this.setting.injectBoolean) {
            sound();
            this.setting.booleanValue = !this.setting.booleanValue;
         }
      }

      if (mouseButton == 0 && this.isInsideRainbow(mouseX, mouseY) && this.open) {
         this.setting.sync = !this.setting.sync;
      }

      if (mouseButton == 0 && this.isInsideCopy(mouseX, mouseY) && this.open) {
         sound();
         String hex = String.format(
            "#%02x%02x%02x%02x",
            this.setting.getValue().getAlpha(),
            this.setting.getValue().getRed(),
            this.setting.getValue().getGreen(),
            this.setting.getValue().getBlue()
         );
         StringSelection selection = new StringSelection(hex);
         Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
         clipboard.setContents(selection, selection);
         CommandManager.sendMessage("Copied the color to your clipboard.");
      }

      if (mouseButton == 0 && this.isInsidePaste(mouseX, mouseY) && this.open) {
         try {
            if (readClipboard() != null) {
               if (Objects.requireNonNull(readClipboard()).startsWith("#")) {
                  String hex = Objects.requireNonNull(readClipboard());
                  int a = Integer.valueOf(hex.substring(1, 3), 16);
                  int r = Integer.valueOf(hex.substring(3, 5), 16);
                  int g = Integer.valueOf(hex.substring(5, 7), 16);
                  int b = Integer.valueOf(hex.substring(7, 9), 16);
                  this.setting.setValue(new Color(r, g, b, a));
               } else {
                  String[] colorArray = readClipboard().split(",");
                  this.setting.setValue(new Color(Integer.parseInt(colorArray[0]), Integer.parseInt(colorArray[1]), Integer.parseInt(colorArray[2])));
               }
            }
         } catch (Exception error) {
            error.printStackTrace();
            CommandManager.sendMessage("§4Bad color format! Use Hex (#FFFFFFFF)");
            this.setting.setValue(-1);
         }
      }
   }

   @Override
   public boolean getState() {
      return this.setting.booleanValue;
   }

   @Override
   public void update() {
      this.setHidden(!this.setting.isVisible());
   }

   @Override
   public void mouseReleased(int mouseX, int mouseY, int releaseButton) {
      this.pickingAlpha = false;
      this.pickingHue = false;
      this.pickingColor = false;
   }

   public boolean isInsideCopy(int mouseX, int mouseY) {
      return mouseOver(
         (int)((int)this.x + 2.3F),
         (int)(this.y + 96.0F + this.height - RepositoryGuiScreen.getInstance().getTextOffset()),
         (int)((int)this.x + 2.3F) + this.getWidth("copy"),
         (int)(this.y + 95.0F + this.height - RepositoryGuiScreen.getInstance().getTextOffset()) + this.getFontHeight(),
         mouseX,
         mouseY
      );
   }

   public boolean isInsideRainbow(int mouseX, int mouseY) {
      return mouseOver(
         (int)((int)this.x + 2.3F),
         (int)(this.y + 96.0F + this.height + this.getFontHeight() - RepositoryGuiScreen.getInstance().getTextOffset()),
         (int)((int)this.x + 2.3F) + this.getWidth("sync"),
         (int)(this.y + 95.0F + this.height + this.getFontHeight() - RepositoryGuiScreen.getInstance().getTextOffset())
            + this.getFontHeight(),
         mouseX,
         mouseY
      );
   }

   public boolean isInsidePaste(int mouseX, int mouseY) {
      return mouseOver(
         (int)(
            this.x
               + this.width
               - 2.3F
               - this.getWidth("paste")
               + 11.7F
               - 4.6F
         ),
         (int)(this.y + 96.0F + this.height - RepositoryGuiScreen.getInstance().getTextOffset()),
         (int)(
               this.x
                  + this.width
                  - 2.3F
                  - this.getWidth("paste")
                  + 11.7F
                  - 4.6F
            )
            + this.getWidth("paste"),
         (int)(this.y + 95.0F + this.height - RepositoryGuiScreen.getInstance().getTextOffset()) + this.getFontHeight(),
         mouseX,
         mouseY
      );
   }

   @Override
   public int getHeight() {
      return this.open ? super.getHeight() + 119 : super.getHeight();
   }

   public void drawPicker(
      ColorSetting setting, int pickerX, int pickerY, int hueSliderX, int hueSliderY, int alphaSliderX, int alphaSliderY, int mouseX, int mouseY
   ) {
      int pickerWidth = (int)(this.width + 7.4F);
      int pickerHeight = 78;
      int hueSliderHeight = 7;
      int alphaSliderHeight = 7;
      if (this.pickingColor
         && (
            GLFW.glfwGetMouseButton(mc.getWindow().handle(), 0) != 1
               || !mouseOver(pickerX, pickerY, pickerX + pickerWidth, pickerY + pickerHeight, mouseX, mouseY)
         )) {
         this.pickingColor = false;
      }

      if (!this.pickingColor) {
         this.hsb = Color.RGBtoHSB(setting.getValue().getRed(), setting.getValue().getGreen(), setting.getValue().getBlue(), null);
      }

      float[] color = new float[]{this.hsb[0], this.hsb[1], this.hsb[2], setting.getValue().getAlpha() / 255.0F};
      if (this.pickingHue
         && (
            GLFW.glfwGetMouseButton(mc.getWindow().handle(), 0) != 1
               || !mouseOver(hueSliderX, hueSliderY, hueSliderX + pickerWidth, hueSliderY + hueSliderHeight, mouseX, mouseY)
         )) {
         this.pickingHue = false;
      }

      if (this.pickingAlpha
         && (
            GLFW.glfwGetMouseButton(mc.getWindow().handle(), 0) != 1
               || !mouseOver(alphaSliderX, alphaSliderY, alphaSliderX + pickerWidth, alphaSliderY + alphaSliderHeight, mouseX, mouseY)
         )) {
         this.pickingAlpha = false;
      }

      if (this.pickingHue) {
         float restrictedX = Math.min(Math.max(hueSliderX, mouseX), hueSliderX + pickerWidth);
         color[0] = (restrictedX - hueSliderX) / pickerWidth;
      }

      if (this.pickingAlpha) {
         float restrictedX = Math.min(Math.max(alphaSliderX, mouseX), alphaSliderX + pickerWidth);
         color[3] = 1.0F - (restrictedX - alphaSliderX) / pickerWidth;
      }

      if (this.pickingColor) {
         float restrictedX = Math.min(Math.max(pickerX, mouseX), pickerX + pickerWidth);
         float restrictedY = Math.min(Math.max(pickerY, mouseY), pickerY + pickerHeight);
         color[1] = (restrictedX - pickerX) / pickerWidth;
         color[2] = 1.0F - (restrictedY - pickerY) / pickerHeight;
      }

      int selectedColor = Color.HSBtoRGB(color[0], 1.0F, 1.0F);
      float selectedRed = (selectedColor >> 16 & 0xFF) / 255.0F;
      float selectedGreen = (selectedColor >> 8 & 0xFF) / 255.0F;
      float selectedBlue = (selectedColor & 0xFF) / 255.0F;
      drawPickerBase(pickerX, pickerY, pickerWidth, pickerHeight, selectedRed, selectedGreen, selectedBlue, color[3]);
      this.drawHueSlider(hueSliderX, hueSliderY, pickerWidth, hueSliderHeight, color[0]);
      int cursorX = (int)(pickerX + color[1] * pickerWidth);
      int cursorY = (int)(pickerY + pickerHeight - color[2] * pickerHeight);
      setting.setValue(getColor(new Color(Color.HSBtoRGB(color[0], color[1], color[2])), color[3]));
      Render2DUtil.arrow(matrixStack, cursorX, cursorY, setting.getValue());
      this.drawAlphaSlider(alphaSliderX, alphaSliderY, pickerWidth - 1, alphaSliderHeight, selectedRed, selectedGreen, selectedBlue, color[3]);
   }

   public void drawHueSlider(int x, int y, int width, int height, float hue) {
      int step = 0;
      if (height > width) {
         Render2DUtil.rect(matrixStack, x, y, x + width, y + 4, -65536);
         y += 4;

         for (int colorIndex = 0; colorIndex < 6; colorIndex++) {
            int previousStep = Color.HSBtoRGB(step / 6.0F, 1.0F, 1.0F);
            int nextStep = Color.HSBtoRGB((step + 1) / 6.0F, 1.0F, 1.0F);
            drawGradientRect(
               x,
               y + step * (height / 6.0F),
               x + width,
               y + (step + 1) * (height / 6.0F),
               previousStep,
               nextStep,
               false
            );
            step++;
         }

         int sliderMinY = (int)(y + height * hue) - 4;
         Render2DUtil.rect(matrixStack, x, sliderMinY - 1, x + width, sliderMinY + 1, -1);
         drawOutlineRect(x, sliderMinY - 1, x + width, sliderMinY + 1, Color.BLACK, 1.0F);
      } else {
         for (int colorIndex = 0; colorIndex < 6; colorIndex++) {
            int previousStep = Color.HSBtoRGB(step / 6.0F, 1.0F, 1.0F);
            int nextStep = Color.HSBtoRGB((step + 1) / 6.0F, 1.0F, 1.0F);
            gradient(x + step * (width / 6), y, x + (step + 1) * (width / 6) + 3, y + height, previousStep, nextStep, true);
            step++;
         }

         int sliderMinX = (int)(x + width * hue);
         Render2DUtil.rect(matrixStack, sliderMinX - 1, y - 1.2F, sliderMinX + 1, y + height + 1.2F, -1);
         drawOutlineRect(
            sliderMinX - 1.2,
            y - 1.2,
            sliderMinX + 1.2,
            y + height + 1.2,
            Color.BLACK,
            0.1F
         );
      }
   }

   public void drawAlphaSlider(int x, int y, int width, int height, float red, float green, float blue, float alpha) {
      boolean left = true;
      int checkerBoardSquareSize = height / 2;

      for (int squareIndex = -checkerBoardSquareSize; squareIndex < width; squareIndex += checkerBoardSquareSize) {
         if (!left) {
            Render2DUtil.rect(matrixStack, x + squareIndex, y, x + squareIndex + checkerBoardSquareSize, y + height, -1);
            Render2DUtil.rect(matrixStack, x + squareIndex, y + checkerBoardSquareSize, x + squareIndex + checkerBoardSquareSize, y + height, -7303024);
            if (squareIndex < width - checkerBoardSquareSize) {
               int minX = x + squareIndex + checkerBoardSquareSize;
               int maxX = Math.min(x + width, x + squareIndex + checkerBoardSquareSize * 2);
               Render2DUtil.rect(matrixStack, minX, y, maxX, y + height, -7303024);
               Render2DUtil.rect(matrixStack, minX, y + checkerBoardSquareSize, maxX, y + height, -1);
            }
         }

         left = !left;
      }

      drawLeftGradientRect(x, y, x + width, y + height, new Color(red, green, blue, 1.0F).getRGB(), 0);
      int sliderMinX = (int)(x + width - width * alpha);
      Render2DUtil.rect(matrixStack, sliderMinX - 1, y - 1.2F, sliderMinX + 1, y + height + 1.2F, -1);
      drawOutlineRect(
         sliderMinX - 1.2,
         y - 1.2,
         sliderMinX + 1.2,
         y + height + 1.2,
         Color.BLACK,
         0.1F
      );
   }
}
