package Evelyn.client.mod.modules.impl.hud;

import Evelyn.api.core.impl.FontManager;
import Evelyn.api.gui.fonts.FontRenderer;
import Evelyn.client.mod.modules.HudElement;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

public class PotionHud extends Module implements HudElement {
   public static PotionHud INSTANCE;
   private int elementX = 2;
   private int elementY = 130;
   private final BooleanSetting shadow = this.add(new BooleanSetting("Shadow", true));
   private final BooleanSetting showIcon = this.add(new BooleanSetting("ShowIcon", true));
   private final SliderSetting textSize = this.add(
      new SliderSetting(
         "TextSize",
         8.0,
         4.0,
         20.0,
         0.5
      )
   );
   private final SliderSetting iconOffset = this.add(
      new SliderSetting(
         "IconOffset",
         0.0,
         -10.0,
         10.0,
         0.1
      )
   );
   private final SliderSetting spacing = this.add(
      new SliderSetting(
         "Spacing",
         2.0,
         0.0,
         10.0,
         0.5
      )
   );
   private final BooleanSetting reverseOnRight = this.add(new BooleanSetting("ReverseOnRight", true));
   private final BooleanSetting rightAlign = this.add(new BooleanSetting("RightAlign", true));
   private final ColorSetting color = this.add(new ColorSetting("Color", new Color(208, 0, 0)));

   public PotionHud() {
      super("Potions", Module.Category.HUD);
      this.setChinese("药水效果");
      INSTANCE = this;
   }

   private static String formatDuration(MobEffectInstance pe) {
      if (pe.isInfiniteDuration()) {
         return "∞";
      }

      int d = pe.getDuration();
      return String.format("%d:%02d", d / 1200, d % 1200 / 20);
   }

   private FontRenderer getFontRenderer() {
      return FontManager.get(this.textSize.getValueFloat());
   }

   private float getFontHeight() {
      return this.getFontRenderer().getFontHeight();
   }

   private int getIconSize() {
      return Math.max((int)(this.getFontHeight() * 0.8F), 8);
   }

   private List<PotionHud.PotionLine> buildPotionLines() {
      List<PotionHud.PotionLine> lines = new ArrayList<>();
      if (mc.player == null) {
         return lines;
      }

      for (MobEffectInstance effect : mc.player.getActiveEffects()) {
         String name = ((MobEffect)effect.getEffect().value()).getDisplayName().getString();
         int amp = effect.getAmplifier() + 1;
         String duration = formatDuration(effect);
         String text = name + " " + amp + " §f" + duration;
         lines.add(new PotionHud.PotionLine(effect, text));
      }

      return lines;
   }

   private boolean isOnRightSide() {
      return mc != null && mc.getWindow() != null ? this.getElementX() > mc.getWindow().getGuiScaledWidth() / 2 : false;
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

   @Override
   public int getElementWidth() {
      List<PotionHud.PotionLine> lines = this.buildPotionLines();
      FontRenderer font = this.getFontRenderer();
      int iconPart = this.showIcon.getValue() ? this.getIconSize() + (int)this.spacing.getValue() : 0;
      int max = 50;

      for (PotionHud.PotionLine line : lines) {
         int w = (int)font.getWidth(line.text) + iconPart;
         if (w > max) {
            max = w;
         }
      }

      return max + 4;
   }

   @Override
   public int getElementHeight() {
      int count = Math.max(this.buildPotionLines().size(), 1);
      return (int)((this.getFontHeight() + 2.0F) * count);
   }

   @Override
   public boolean isElementVisible() {
      return this.isOn();
   }

   @Override
   public void renderElement(GuiGraphicsExtractor context, float tickDelta) {
      if (mc.player != null) {
         List<PotionHud.PotionLine> lines = this.buildPotionLines();
         if (!lines.isEmpty()) {
            FontRenderer font = this.getFontRenderer();
            float fontHeight = font.getFontHeight();
            int iconSize = this.getIconSize();
            float iconYOff = this.iconOffset.getValueFloat();
            int gap = (int)this.spacing.getValue();
            boolean reverse = this.reverseOnRight.getValue() && this.isOnRightSide();
            boolean alignRight = this.rightAlign.getValue() && this.isOnRightSide();
            int totalWidth = this.getElementWidth() - 4;
            float y = this.elementY;

            for (PotionHud.PotionLine line : lines) {
               int textWidth = (int)font.getWidth(line.text);
               int lineWidth = textWidth + (this.showIcon.getValue() ? iconSize + gap : 0);
               float baseX;
               if (alignRight) {
                  baseX = this.elementX + totalWidth - lineWidth;
               } else {
                  baseX = this.elementX;
               }

               float textX;
               float iconX;
               if (this.showIcon.getValue()) {
                  if (reverse) {
                     textX = baseX;
                     iconX = baseX + textWidth + gap;
                  } else {
                     iconX = baseX;
                     textX = baseX + iconSize + gap;
                  }
               } else {
                  textX = baseX;
                  iconX = baseX;
               }

               if (this.showIcon.getValue()) {
                  int iconY = (int)(y + (fontHeight - iconSize) / 2.0F + iconYOff);
                  context.blitSprite(RenderPipelines.GUI_TEXTURED, Gui.getMobEffectSprite(line.effect.getEffect()), (int)iconX, iconY, iconSize, iconSize);
               }

               font.drawString(
                  context.pose(),
                  line.text,
                  textX,
                  y,
                  this.color.getValue().getRed() / 255.0F,
                  this.color.getValue().getGreen() / 255.0F,
                  this.color.getValue().getBlue() / 255.0F,
                  this.color.getValue().getAlpha() / 255.0F,
                  this.shadow.getValue()
               );
               y += fontHeight + 2.0F;
            }
         }
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "PotionHud";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.shadow == setting) {
         return "shadow";
      } else if (this.showIcon == setting) {
         return "showIcon";
      } else if (this.textSize == setting) {
         return "textSize";
      } else if (this.iconOffset == setting) {
         return "iconOffset";
      } else if (this.spacing == setting) {
         return "spacing";
      } else if (this.reverseOnRight == setting) {
         return "reverseOnRight";
      } else if (this.rightAlign == setting) {
         return "rightAlign";
      } else {
         return this.color == setting ? "color" : super.flowerConfigSettingFieldId(setting);
      }
   }

   private static class PotionLine {
      private final MobEffectInstance effect;
      private final String text;

      private PotionLine(MobEffectInstance effect, String text) {
         this.effect = effect;
         this.text = text;
      }
   }
}
