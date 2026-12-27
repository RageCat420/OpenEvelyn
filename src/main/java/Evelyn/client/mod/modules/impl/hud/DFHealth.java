package Evelyn.client.mod.modules.impl.hud;

import Evelyn.api.core.impl.FontManager;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.utils.player.InventoryView;
import Evelyn.client.api.utils.render.DisplayItem;
import Evelyn.client.api.utils.render.Render2DUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix3x2fStack;
import org.joml.Matrix3x2fc;

public class DFHealth extends Module {
   public static DFHealth INSTANCE;
   public final SliderSetting yOffset = this.add(
      new SliderSetting(
         "YOffset",
         -67.0,
         -300.0,
         300.0,
         1.0
      )
   );
   public final SliderSetting maxDisplay = this.add(
      new SliderSetting(
         "MaxDisplay",
         3.0,
         1.0,
         10.0,
         1.0
      )
   );
   public final BooleanSetting hideVanilla = this.add(new BooleanSetting("HideVanilla", true));
   public final BooleanSetting showArmor = this.add(new BooleanSetting("Armor", true).setParent());
   public final BooleanSetting showDurability = this.add(new BooleanSetting("Durability", false, () -> this.showArmor.isOpen()));
   public final SliderSetting armorScale = this.add(
      new SliderSetting(
         "ArmorScale",
         0.6,
         0.1,
         1.0,
         0.1,
         () -> this.showArmor.isOpen()
      )
   );
   public final SliderSetting armorXOffset = this.add(
      new SliderSetting(
         "ArmorX",
         68.0,
         0.0,
         110.0,
         1.0,
         () -> this.showArmor.isOpen()
      )
   );
   public final SliderSetting armorYOffset = this.add(
      new SliderSetting(
         "ArmorY",
         -12.0,
         -50.0,
         50.0,
         1.0,
         () -> this.showArmor.isOpen()
      )
   );
   public final BooleanSetting showGapple = this.add(new BooleanSetting("Gapple", true));
   private static final int PANEL_PADDING = 6;
   private static final int SELF_BASE_Y_OFFSET = 42;
   private static final float AVATAR_SIZE = 25.0F;
   private static final float DEFAULT_TEXT_SCALE = 1.0F;
   private static final float AVATAR_BAR_GAP = 8.0F;
   private static final float BAR_BORDER_OFFSET = 1.0F;
   private static final float INDEX_TEXT_Y_OFFSET = 2.0F;
   private static final float BAR_Y_OFFSET = 10.0F;
   private static final float BAR_WIDTH = 110.0F;
   private static final float BAR_HEIGHT = 3.0F;
   private static final int BAR_BORDER_THICKNESS = 1;
   private static final float HEALTH_TEXT_Y_OFFSET = -9.0F;
   private static final float NAME_Y_OFFSET = 4.0F;
   private static final int TEXT_MAX_LENGTH = 31;
   private static final int ARMOR_TOP_SLOT = 3;
   private static final Color HEALTH_TEXT_COLOR = new Color(255, 255, 255, 245);
   private static final Color NAME_TEXT_COLOR = new Color(255, 255, 255, 190);
   private static final Color BAR_FILL_COLOR = new Color(255, 255, 255, 255);
   private static final Color BAR_BACKGROUND_COLOR = new Color(40, 40, 40, 136);
   private static final Color BAR_BORDER_COLOR = new Color(0, 0, 0, 140);
   private static final int GAPPLE_BOX_X_OFFSET = 126;
   private static final int GAPPLE_BOX_Y_OFFSET = -13;
   private static final int GAPPLE_BOX_SIZE = 30;
   private static final float GAPPLE_BOX_CORNER_RADIUS = 4.0F;
   private static final float GAPPLE_ICON_SCALE = 1.7F;
   private static final Color GAPPLE_BOX_BACKGROUND_COLOR = new Color(0, 0, 0, 100);
   private static final Color GAPPLE_COUNT_TEXT_COLOR = new Color(255, 255, 255, 255);
   private static final DisplayItem GAPPLE_ITEM = new DisplayItem(Items.ENCHANTED_GOLDEN_APPLE);

   public DFHealth() {
      super("DFHealth", Module.Category.HUD);
      this.setChinese("三角洲血量");
      INSTANCE = this;
   }

   public static boolean shouldHideVanilla() {
      return INSTANCE != null && INSTANCE.isOn() && INSTANCE.hideVanilla.getValue();
   }

   @Override
   public void onRender2D(GuiGraphicsExtractor drawContext, float tickDelta) {
      if (mc.player != null && mc.level != null) {
         int selfBaseY = mc.getWindow().getGuiScaledHeight() - 42 + this.yOffset.getValueInt();
         List<AbstractClientPlayer> friends = new ArrayList<>();

         for (AbstractClientPlayer player : mc.level.players()) {
            if (player != null && player != mc.player && player.isAlive() && FlowerClient.FRIEND != null && FlowerClient.FRIEND.isFriend(player)) {
               friends.add(player);
            }
         }

         friends.sort(Comparator.comparingDouble(p -> mc.player.distanceTo(p)));
         int displayCount = Math.min(this.maxDisplay.getValueInt(), friends.size());

         for (int i = 0; i < displayCount; i++) {
            AbstractClientPlayer friend = friends.get(i);
            int entryY = selfBaseY - (displayCount - i) * 34;
            this.renderPlayerEntry(drawContext, friend, entryY, i + 2, false);
         }

         this.renderPlayerEntry(drawContext, mc.player, selfBaseY, 1, true);
      }
   }

   private void renderPlayerEntry(GuiGraphicsExtractor drawContext, AbstractClientPlayer player, int baseY, int indexNumber, boolean isSelf) {
      Matrix3x2fStack matrices = drawContext.pose();
      int avatarX = 7;
      int avatarY = baseY;
      int rectX = (int)(avatarX + 25.0F + 8.0F);
      int rectY = (int)(avatarY + 10.0F);
      this.drawPlayerFace(drawContext, player, avatarX, avatarY, 25.0F);
      this.drawScaledText(
         drawContext,
         String.valueOf(indexNumber),
         avatarX + 1.0F,
         avatarY + 2.0F,
         Color.WHITE,
         1.0F,
         true
      );
      this.drawOutline(matrices, rectX - 1, rectY - 1, 112.0F, 5.0F, 1, BAR_BORDER_COLOR);
      Render2DUtil.drawRect(matrices, rectX, rectY, 110.0F, 3.0F, BAR_BACKGROUND_COLOR);
      float realHealth = player.getHealth() + player.getAbsorptionAmount();
      float ratio = Math.max(0.0F, Math.min(realHealth / 20.0F, 1.0F));
      if (ratio > 0.0F) {
         Render2DUtil.drawRect(matrices, rectX, rectY, (int)(110.0F * ratio), 3.0F, BAR_FILL_COLOR);
      }

      this.drawScaledText(
         drawContext,
         this.format(realHealth) + "/20",
         rectX + 1.0F,
         rectY + -9.0F,
         HEALTH_TEXT_COLOR,
         1.0F,
         true
      );
      this.drawScaledText(
         drawContext,
         player.getName().getString(),
         rectX,
         rectY + 3.0F + 4.0F,
         NAME_TEXT_COLOR,
         1.0F,
         true
      );
      if (this.showArmor.getValue()) {
         this.renderArmor(drawContext, player, rectX + this.armorXOffset.getValueInt(), rectY + this.armorYOffset.getValueInt());
      }

      if (isSelf && this.showGapple.getValue()) {
         this.renderGappleBox(drawContext, rectX + 126, rectY + -13);
      }
   }

   private void renderGappleBox(GuiGraphicsExtractor drawContext, int x, int y) {
      Matrix3x2fStack matrices = drawContext.pose();
      Render2DUtil.drawRoundedRect(matrices, x, y, 30.0F, 30.0F, 4.0F, GAPPLE_BOX_BACKGROUND_COLOR);
      int gappleCount = this.countGapples();
      float scaledIconSize = 27.2F;
      float iconX = x + (30.0F - scaledIconSize) / 2.0F;
      float iconY = y + (30.0F - scaledIconSize) / 2.0F;
      matrices.pushMatrix();
      matrices.translate(iconX, iconY);
      matrices.scale(1.7F, 1.7F);
      drawContext.item(GAPPLE_ITEM.get(), 0, 0);
      matrices.popMatrix();
      if (gappleCount > 0) {
         String countText = String.valueOf(gappleCount);
         int textWidth = mc.font.width(countText);
         float textX = x + (30 - textWidth) / 2.0F;
         float textY = y - 10;
         this.drawScaledText(drawContext, countText, textX, textY, GAPPLE_COUNT_TEXT_COLOR, 1.0F, true);
      }
   }

   private int countGapples() {
      if (mc.player == null) {
         return 0;
      }

      int count = 0;

      for (int i = 0; i < mc.player.getInventory().getNonEquipmentItems().size(); i++) {
         ItemStack stack = (ItemStack)mc.player.getInventory().getNonEquipmentItems().get(i);
         if (stack.getItem() == Items.ENCHANTED_GOLDEN_APPLE) {
            count += stack.getCount();
         }
      }

      ItemStack offhand = mc.player.getOffhandItem();
      if (offhand.getItem() == Items.ENCHANTED_GOLDEN_APPLE) {
         count += offhand.getCount();
      }

      return count;
   }

   private void renderArmor(GuiGraphicsExtractor drawContext, AbstractClientPlayer player, int x, int y) {
      Matrix3x2fStack matrices = drawContext.pose();
      float scale = this.armorScale.getValueFloat();
      matrices.pushMatrix();
      matrices.translate(x, y);
      matrices.scale(scale, scale);
      int xOffset = 0;

      for (int i = 3; i >= 0; i--) {
         ItemStack armorStack = InventoryView.armor(player.getInventory()).get(i);
         if (!armorStack.isEmpty()) {
            if (this.showDurability.getValue() && armorStack.isDamageableItem()) {
               int maxDamage = armorStack.getMaxDamage();
               int currentDamage = armorStack.getDamageValue();
               int durabilityPercent = (int)((float)(maxDamage - currentDamage) / maxDamage * 100.0F);
               Color durColor = this.getDurabilityColor(durabilityPercent);
               String durText = durabilityPercent + "%";
               matrices.pushMatrix();
               float textPaddingX = 8.0F - mc.font.width(durText) / 2.0F;
               matrices.translate(xOffset + textPaddingX, -9.5F);
               drawContext.text(mc.font, durText, 0, 0, durColor.getRGB(), true);
               matrices.popMatrix();
            }

            drawContext.item(armorStack, xOffset, 0);
            xOffset += 18;
         }
      }

      matrices.popMatrix();
   }

   private Color getDurabilityColor(int percent) {
      if (percent > 75) {
         return Color.GREEN;
      } else if (percent > 45) {
         return Color.YELLOW;
      } else {
         return percent > 20 ? Color.ORANGE : Color.RED;
      }
   }

   private String format(float health) {
      return health == (int)health ? String.valueOf((int)health) : String.format("%.1f", health);
   }

   private void drawOutline(Matrix3x2fc matrices, float x, float y, float width, float height, int thickness, Color color) {
      Render2DUtil.drawRect(matrices, x, y, width, thickness, color);
      Render2DUtil.drawRect(matrices, x, y + height - thickness, width, thickness, color);
      Render2DUtil.drawRect(matrices, x, y, thickness, height, color);
      Render2DUtil.drawRect(matrices, x + width - thickness, y, thickness, height, color);
   }

   private void drawScaledText(GuiGraphicsExtractor drawContext, String text, float x, float y, Color color, float scale, boolean shadow) {
      Matrix3x2fStack matrices = drawContext.pose();
      matrices.pushMatrix();
      matrices.translate(x, y);
      matrices.scale(scale, scale);
      if (FontManager.isCustom()) {
         FontManager.get()
            .drawString(
               matrices,
               text,
               0.0F,
               0.0F,
               color.getRed() / 255.0F,
               color.getGreen() / 255.0F,
               color.getBlue() / 255.0F,
               color.getAlpha() / 255.0F,
               shadow
            );
      } else {
         drawContext.text(mc.font, text, 0, 0, color.getRGB(), shadow);
      }

      matrices.popMatrix();
   }

   private void drawPlayerFace(GuiGraphicsExtractor drawContext, AbstractClientPlayer player, int x, int y, float size) {
      Identifier skin = player.getSkin().body().texturePath();
      Matrix3x2fStack matrices = drawContext.pose();
      float scale = size / 8.0F;
      matrices.pushMatrix();
      matrices.translate(x, y);
      matrices.scale(scale, scale);
      drawContext.blit(RenderPipelines.GUI_TEXTURED, skin, 0, 0, 8.0F, 8.0F, 8, 8, 64, 64);
      drawContext.blit(RenderPipelines.GUI_TEXTURED, skin, 0, 0, 40.0F, 8.0F, 8, 8, 64, 64);
      matrices.popMatrix();
   }

   @Override
   public String flowerConfigClassId() {
      return "DFHealth";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.yOffset == setting) {
         return "yOffset";
      } else if (this.maxDisplay == setting) {
         return "maxDisplay";
      } else if (this.hideVanilla == setting) {
         return "hideVanilla";
      } else if (this.showArmor == setting) {
         return "showArmor";
      } else if (this.showDurability == setting) {
         return "showDurability";
      } else if (this.armorScale == setting) {
         return "armorScale";
      } else if (this.armorXOffset == setting) {
         return "armorXOffset";
      } else if (this.armorYOffset == setting) {
         return "armorYOffset";
      } else {
         return this.showGapple == setting ? "showGapple" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
