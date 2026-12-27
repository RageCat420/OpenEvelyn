package Evelyn.client.mod.modules.impl.hud;

import Evelyn.api.core.impl.FontManager;
import Evelyn.api.gui.fonts.FontRenderer;
import Evelyn.client.api.utils.render.DisplayItem;
import Evelyn.client.api.utils.render.Render2DUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.awt.Color;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix3x2fStack;

public class DFWeapon extends Module {
   public static DFWeapon INSTANCE;
   public final SliderSetting xOffset = this.add(
      new SliderSetting(
         "XOffset",
         -16.0,
         -400.0,
         400.0,
         1.0
      )
   );
   public final SliderSetting yOffset = this.add(
      new SliderSetting(
         "YOffset",
         -52.0,
         -400.0,
         400.0,
         1.0
      )
   );
   public final SliderSetting iconX = this.add(
      new SliderSetting(
         "IconX",
         46.0,
         0.0,
         120.0,
         1.0
      )
   );
   public final SliderSetting iconY = this.add(
      new SliderSetting(
         "IconY",
         17.0,
         0.0,
         80.0,
         1.0
      )
   );
   public final SliderSetting leftCountY = this.add(
      new SliderSetting(
         "LeftCountY",
         0.0,
         -20.0,
         20.0,
         1.0
      )
   );
   public final SliderSetting rightCountY = this.add(
      new SliderSetting(
         "RightCountY",
         0.0,
         -20.0,
         20.0,
         1.0
      )
   );
   private static final float PANEL_WIDTH = 118.0F;
   private static final float PANEL_HEIGHT = 34.0F;
   private static final float CORNER_RADIUS = 2.5F;
   private static final Color BACKGROUND_COLOR = new Color(1593835520, true);
   private static final String WEAPON_NAME = "EndCrystal";
   private static final Color LABEL_COLOR = new Color(-1426063361, true);
   private static final Color HOTBAR_COUNT_COLOR = new Color(-1, true);
   private static final Color TOTAL_COUNT_COLOR = new Color(-1090519041, true);
   private static final boolean TEXT_SHADOW = true;
   private static final float LABEL_X_OFFSET = 3.0F;
   private static final float LABEL_Y_OFFSET = 3.0F;
   private static final float ICON_SCALE = 1.75F;
   private static final float COUNT_RIGHT_PADDING = 6.0F;
   private static final float COUNT_BASELINE_OFFSET = 2.0F;
   private static final float LABEL_FONT_SIZE = 8.0F;
   private static final float BIG_COUNT_FONT_SIZE = 18.0F;
   private static final float SMALL_COUNT_FONT_SIZE = 9.0F;
   private static final float COUNT_GAP = 1.0F;
   private static final DisplayItem ICON_ITEM = new DisplayItem(Items.END_CRYSTAL);

   public DFWeapon() {
      super("DFWeapon", Module.Category.HUD);
      this.setChinese("三角洲武器");
      INSTANCE = this;
   }

   @Override
   public void onRender2D(GuiGraphicsExtractor drawContext, float tickDelta) {
      if (mc.player != null && mc.level != null) {
         Matrix3x2fStack matrices = drawContext.pose();
         float screenWidth = mc.getWindow().getGuiScaledWidth();
         float screenHeight = mc.getWindow().getGuiScaledHeight();
         float x = screenWidth - 118.0F + this.xOffset.getValueFloat();
         float y = screenHeight - 34.0F + this.yOffset.getValueFloat();
         Render2DUtil.drawRoundedRect(matrices, x, y, 118.0F, 34.0F, 2.5F, BACKGROUND_COLOR);
         int hotbarCrystalCount = this.countHotbarCrystals();
         int totalCrystalCount = this.countTotalCrystals();
         this.drawIcon(drawContext, x, y);
         this.drawLabel(drawContext, x, y);
         this.drawCounts(drawContext, x, y, hotbarCrystalCount, totalCrystalCount);
      }
   }

   private void drawIcon(GuiGraphicsExtractor drawContext, float x, float y) {
      Matrix3x2fStack matrices = drawContext.pose();
      float scaledSize = 28.0F;
      float drawX = x + this.iconX.getValueFloat() - scaledSize / 2.0F;
      float drawY = y + this.iconY.getValueFloat() - scaledSize / 2.0F;
      matrices.pushMatrix();
      matrices.translate(drawX, drawY);
      matrices.scale(1.75F, 1.75F);
      drawContext.item(ICON_ITEM.get(), 0, 0);
      matrices.popMatrix();
   }

   private void drawLabel(GuiGraphicsExtractor drawContext, float x, float y) {
      FontRenderer font = FontManager.get(8.0F);
      float textX = x + 3.0F;
      float textY = y + 34.0F - font.getFontHeight("EndCrystal") - 3.0F;
      this.drawText(drawContext, font, "EndCrystal", textX, textY, LABEL_COLOR, true);
   }

   private void drawCounts(GuiGraphicsExtractor drawContext, float x, float y, int hotbarCount, int totalCount) {
      FontRenderer bigFont = FontManager.get(18.0F);
      FontRenderer smallFont = FontManager.get(9.0F);
      String bigText = String.valueOf(hotbarCount);
      String smallText = "/" + totalCount;
      float bigWidth = bigFont.getWidth(bigText);
      float smallWidth = smallFont.getWidth(smallText);
      float bigHeight = bigFont.getFontHeight(bigText);
      float smallHeight = smallFont.getFontHeight(smallText);
      float totalWidth = bigWidth + 1.0F + smallWidth;
      float baselineBottom = y - 2.0F;
      float startX = x + 118.0F - 6.0F - totalWidth;
      float bigY = baselineBottom - bigHeight + this.leftCountY.getValueFloat();
      float smallY = baselineBottom - smallHeight + this.rightCountY.getValueFloat();
      this.drawText(drawContext, bigFont, bigText, startX, bigY, HOTBAR_COUNT_COLOR, true);
      this.drawText(drawContext, smallFont, smallText, startX + bigWidth + 1.0F, smallY, TOTAL_COUNT_COLOR, true);
   }

   private void drawText(GuiGraphicsExtractor drawContext, FontRenderer font, String text, float x, float y, Color color, boolean shadow) {
      Matrix3x2fStack matrices = drawContext.pose();
      font.drawString(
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
   }

   private int countHotbarCrystals() {
      if (mc.player == null) {
         return 0;
      }

      int count = 0;

      for (int i = 0; i < 9; i++) {
         ItemStack stack = mc.player.getInventory().getItem(i);
         if (stack.getItem() == Items.END_CRYSTAL) {
            count += stack.getCount();
         }
      }

      return count;
   }

   private int countTotalCrystals() {
      if (mc.player == null) {
         return 0;
      }

      int count = 0;

      for (int i = 0; i < mc.player.getInventory().getNonEquipmentItems().size(); i++) {
         ItemStack stack = (ItemStack)mc.player.getInventory().getNonEquipmentItems().get(i);
         if (stack.getItem() == Items.END_CRYSTAL) {
            count += stack.getCount();
         }
      }

      ItemStack offhand = mc.player.getOffhandItem();
      if (offhand.getItem() == Items.END_CRYSTAL) {
         count += offhand.getCount();
      }

      return count;
   }

   @Override
   public String flowerConfigClassId() {
      return "DFWeapon";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.xOffset == setting) {
         return "xOffset";
      } else if (this.yOffset == setting) {
         return "yOffset";
      } else if (this.iconX == setting) {
         return "iconX";
      } else if (this.iconY == setting) {
         return "iconY";
      } else if (this.leftCountY == setting) {
         return "leftCountY";
      } else {
         return this.rightCountY == setting ? "rightCountY" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
