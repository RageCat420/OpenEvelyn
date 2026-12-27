package Evelyn.client.mod.modules.impl.hud;

import Evelyn.api.core.impl.FontManager;
import Evelyn.client.api.utils.render.Render2DUtil;
import Evelyn.client.mod.modules.HudElement;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.awt.Color;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Matrix3x2fStack;

public class DFTitle extends Module implements HudElement {
   public static DFTitle INSTANCE;
   private int elementX = 10;
   private int elementY = 8;
   public final EnumSetting<DFTitle.Mode> mode = this.add(new EnumSetting<>("Mode", DFTitle.Mode.Normal));
   public final SliderSetting paddingY = this.add(
      new SliderSetting(
         "HeightAdjust",
         0.0,
         -10.0,
         10.0,
         0.5
      )
   );
   public final SliderSetting textYOffset = this.add(
      new SliderSetting(
         "TextYOffset",
         3.0,
         -10.0,
         10.0,
         0.5
      )
   );
   private static final int BACKGROUND_ALPHA = 29;
   private static final float HORIZONTAL_PADDING = 8.0F;
   private static final boolean SHADOW = false;

   public DFTitle() {
      super("DFTitle", Module.Category.HUD);
      this.setChinese("三角洲标题");
      INSTANCE = this;
   }

   @Override
   public String getElementName() {
      return this.getChinese() != null ? this.getChinese() : this.getName();
   }

   @Override
   public int getElementX() {
      return this.elementX;
   }

   @Override
   public void setElementX(int x) {
      this.elementX = x;
   }

   @Override
   public int getElementY() {
      return this.elementY;
   }

   @Override
   public void setElementY(int y) {
      this.elementY = y;
   }

   private String getModeText() {
      return switch ((DFTitle.Mode)this.mode.getValue()) {
         case Normal -> "常规";
         case Medium -> "机密";
         case Hard -> "绝密";
      };
   }

   private Color getModeColor() {
      return switch ((DFTitle.Mode)this.mode.getValue()) {
         case Hard -> new Color(255, 0, 0, 255);
         default -> Color.WHITE;
      };
   }

   @Override
   public int getElementWidth() {
      float textWidth = FontManager.getWidth(this.getModeText());
      return (int)(textWidth + 16.0F);
   }

   @Override
   public int getElementHeight() {
      float textHeight = FontManager.getFontHeight();
      return (int)(textHeight + this.paddingY.getValueFloat() * 2.0F);
   }

   @Override
   public boolean isElementVisible() {
      return this.isOn();
   }

   @Override
   public void onRender2D(GuiGraphicsExtractor drawContext, float tickDelta) {
      this.renderElement(drawContext, tickDelta);
   }

   @Override
   public void renderElement(GuiGraphicsExtractor drawContext, float tickDelta) {
      if (mc.player != null && mc.level != null) {
         String displayString = this.getModeText();
         Color textColor = this.getModeColor();
         float rectWidth = this.getElementWidth();
         float rectHeight = this.getElementHeight();
         float x = this.elementX;
         float y = this.elementY;
         Matrix3x2fStack matrices = drawContext.pose();
         Render2DUtil.drawRect(matrices, x, y, rectWidth, rectHeight, new Color(0, 0, 0, 29));
         float textX = x + 8.0F;
         float textY = y + this.paddingY.getValueFloat() + this.textYOffset.getValueFloat();
         this.drawText(drawContext, displayString, textX, textY, textColor, false);
      }
   }

   private void drawText(GuiGraphicsExtractor drawContext, String text, float x, float y, Color color, boolean shadow) {
      Matrix3x2fStack matrices = drawContext.pose();
      if (FontManager.isCustom()) {
         FontManager.get()
            .drawString(
               matrices,
               text,
               x,
               y,
               color.getRed() / 255.0F,
               color.getGreen() / 255.0F,
               color.getBlue() / 255.0F,
               color.getAlpha() / 255.0F,
               shadow
            );
      } else {
         drawContext.text(mc.font, text, (int)x, (int)y, color.getRGB(), shadow);
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "DFTitle";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.mode == setting) {
         return "mode";
      } else if (this.paddingY == setting) {
         return "paddingY";
      } else {
         return this.textYOffset == setting ? "textYOffset" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum Mode {
      Normal,
      Medium,
      Hard;
   }
}
