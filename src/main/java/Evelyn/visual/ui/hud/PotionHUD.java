package Evelyn.visual.ui.hud;

import Evelyn.visual.event.Listen;
import Evelyn.visual.event.events.VanillaHudRenderEvent;
import Evelyn.visual.module.MenuThemes;
import Evelyn.visual.setting.settings.BooleanSetting;
import Evelyn.visual.setting.settings.DoubleSetting;
import Evelyn.visual.ui.prism.PrismNative;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

public final class PotionHUD extends EpsilonHudModule {
   public static final PotionHUD INSTANCE = new PotionHUD();
   private static final int PANEL_COLOR = -771093747;
   private static final int ROW_HEIGHT = 22;
   private static final int ROW_GAP = 2;
   private static final int ICON_SIZE = 16;
   private static final int ICON_X = 5;
   private static final int TEXT_X = 25;
   private static final int MAX_TEXT_WIDTH = 108;
   private static final int MIN_WIDTH = 118;
   private static final int RIGHT_PADDING = 6;
   public final DoubleSetting scale = this.add(
      new DoubleSetting(
         "Scale",
         1.0,
         0.7,
         1.8,
         0.05
      )
   );
   public final BooleanSetting hideAmbient = this.add(new BooleanSetting("Hide Ambient", false));

   private PotionHUD() {
      super("Potion HUD", 1000, 300, 118.0F, 22.0F);
   }

   @Listen
   private void onVanillaHud(VanillaHudRenderEvent vanillaHudRenderEvent) {
      if (!this.noPlayer()) {
         List<PotionHUD.EffectRow> list = this.collectRows();
         if (list.isEmpty()) {
            float scaleValue2 = this.scale.get().floatValue();
            this.updateBounds(118.0F * scaleValue2, 22.0F * scaleValue2);
         } else {
            int maxTextWidth = 0;

            for (PotionHUD.EffectRow effectRow : list) {
               maxTextWidth = Math.max(maxTextWidth, this.mc.font.width(effectRow.name()));
               maxTextWidth = Math.max(maxTextWidth, this.mc.font.width(effectRow.duration()));
            }

            int panelWidth = Math.max(118, 25 + Math.min(108, maxTextWidth) + 6);
            int count = list.size() * 22 + (list.size() - 1) * 2;
            float scaleValue = this.scale.get().floatValue();
            float scaledWidth = panelWidth * scaleValue;
            float scaledHeight = count * scaleValue;
            float panelX = Math.round(this.renderX(vanillaHudRenderEvent.width(), scaledWidth));
            float panelY = Math.round(this.renderY(vanillaHudRenderEvent.height(), scaledHeight));
            this.updateBounds(scaledWidth, scaledHeight);
            GuiGraphicsExtractor graphics2 = vanillaHudRenderEvent.graphics();
            graphics2.pose().pushMatrix();
            graphics2.pose().translate(panelX, panelY);
            graphics2.pose().scale(scaleValue, scaleValue);

            for (int index = 0; index < list.size(); index++) {
               PotionHUD.EffectRow effectRow2 = (PotionHUD.EffectRow)list.get(index);
               int rowY = index * 24;
               if (MenuThemes.isPrism()) {
                  PrismNative.panel(graphics2, 0, rowY, panelWidth, 22, this.applyOpacity(-771093747) >>> 24, false);
               } else {
                  graphics2.fill(0, rowY, panelWidth, rowY + 22, this.applyOpacity(-771093747));
               }

               graphics2.fill(0, rowY, 2, rowY + 22, this.applyOpacity(effectRow2.color()));
               graphics2.blitSprite(RenderPipelines.GUI_TEXTURED, effectRow2.icon(), 5, rowY + 3, 16, 16);
               String text3 = this.fit(effectRow2.name(), 108);
               String text2 = this.fit(effectRow2.duration(), 108);
               graphics2.text(this.mc.font, text3, 25, rowY + 2, this.applyOpacity(-986637), false);
               graphics2.text(this.mc.font, text2, 25, rowY + 11, this.applyOpacity(-6446166), false);
            }

            graphics2.pose().popMatrix();
         }
      }
   }

   private List<PotionHUD.EffectRow> collectRows() {
      ArrayList list = new ArrayList();

      for (MobEffectInstance effect : this.mc.player.getActiveEffects()) {
         if (!this.hideAmbient.get() || !effect.isAmbient()) {
            Holder holder = effect.getEffect();
            String text2 = ((MobEffect)holder.value()).getDisplayName().getString() + roman(effect.getAmplifier() + 1);
            String text = effect.isInfiniteDuration() ? "Infinite" : formatDuration(effect.getDuration());
            int color = 0xFF000000 | ((MobEffect)holder.value()).getColor() & 16777215;
            list.add(new PotionHUD.EffectRow(text2, text, color, icon(holder)));
         }
      }

      list.sort(Comparator.comparing(PotionHUD.EffectRow::name, String.CASE_INSENSITIVE_ORDER));
      return list;
   }

   private static Identifier icon(Holder<MobEffect> holder) {
      return Gui.getMobEffectSprite(holder);
   }

   private String fit(String text, int maxWidth) {
      if (this.mc.font.width(text) <= maxWidth) {
         return text;
      }

      String text2 = "...";
      int availableWidth = Math.max(0, maxWidth - this.mc.font.width(text2));
      return this.mc.font.plainSubstrByWidth(text, availableWidth) + text2;
   }

   private static String formatDuration(int ticks) {
      int totalSeconds = Math.max(0, ticks / 20);
      return String.format(Locale.ROOT, "%d:%02d", totalSeconds / 60, totalSeconds % 60);
   }

   private static String roman(int level) {
      if (level <= 1) {
         return "";
      }

      return " " + switch (level) {
         case 2 -> "II";
         case 3 -> "III";
         case 4 -> "IV";
         case 5 -> "V";
         case 6 -> "VI";
         case 7 -> "VII";
         case 8 -> "VIII";
         case 9 -> "IX";
         case 10 -> "X";
         default -> Integer.toString(level);
      };
   }

   @Override
   protected boolean usesSharedOpacityLayer() {
      return false;
   }

   @Override
   public int editorColor() {
      return -7546369;
   }

   private record EffectRow(String name, String duration, int color, Identifier icon) {
   }
}
