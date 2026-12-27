package Evelyn.visual.ui.hud;

import Evelyn.visual.module.MenuThemes;
import Evelyn.visual.setting.settings.BooleanSetting;
import Evelyn.visual.ui.UiTheme;
import Evelyn.visual.ui.prism.PrismNative;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.numbers.NumberFormat;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

public final class ScoreboardHUD extends EpsilonHudModule {
   public static final ScoreboardHUD INSTANCE = new ScoreboardHUD();
   private static final int MAX_ROWS = 15;
   private static final float LINE_HEIGHT = 9.0F;
   private static final float HEADER_HEIGHT = 10.0F;
   public final BooleanSetting removeBackground = this.add(new BooleanSetting("Remove Background", true));

   private ScoreboardHUD() {
      super("Scoreboard HUD", 980, 330, 116.0F, 64.0F);
   }

   public boolean positionVanilla(GuiGraphicsExtractor graphics, Objective objective) {
      if (this.isEnabled() && objective != null) {
         Scoreboard scoreboard = objective.getScoreboard();
         NumberFormat numberFormat = objective.numberFormatOrDefault(StyledFormat.SIDEBAR_DEFAULT);
         List<PlayerScoreEntry> list = scoreboard.listPlayerScores(objective)
            .stream()
            .filter(playerScoreEntry -> !playerScoreEntry.isHidden())
            .sorted(Comparator.comparingInt(PlayerScoreEntry::value).reversed().thenComparing(PlayerScoreEntry::owner, String.CASE_INSENSITIVE_ORDER))
            .limit(15L)
            .toList();
         int maxWidth = this.mc.font.width(objective.getDisplayName());
         int colonWidth = this.mc.font.width(":");

         for (PlayerScoreEntry playerScoreEntry2 : list) {
            MutableComponent mutableComponent = PlayerTeam.formatNameForTeam(scoreboard.getPlayersTeam(playerScoreEntry2.owner()), playerScoreEntry2.ownerName());
            int scoreWidth = this.mc.font.width(playerScoreEntry2.formatValue(numberFormat));
            maxWidth = Math.max(maxWidth, this.mc.font.width(mutableComponent) + (scoreWidth > 0 ? colonWidth + scoreWidth : 0));
         }

         float panelWidth = maxWidth + 4.0F;
         float count2 = list.size() * 9.0F + 10.0F;
         float panelX = this.renderX(graphics.guiWidth(), panelWidth);
         float panelY = this.renderY(graphics.guiHeight(), count2);
         this.updateBounds(panelWidth, count2);
         int count = graphics.guiHeight() / 2 + list.size() * 9 / 3;
         float rightX = graphics.guiWidth() - maxWidth - 5.0F;
         float count3 = count - list.size() * 9.0F - 10.0F;
         if (MenuThemes.isPrism() && !this.removeBackground.get()) {
            PrismNative.panel(graphics, (int)panelX - 1, (int)panelY - 1, (int)panelWidth + 2, (int)count2 + 2, this.applyOpacity(-520093697) >>> 24, false);
         }

         graphics.pose().pushMatrix();
         graphics.pose().translate(panelX - rightX, panelY - count3);
         return true;
      } else {
         return false;
      }
   }

   public boolean shouldRemoveBackground() {
      return this.isEnabled() && this.removeBackground.get();
   }

   @Override
   public int editorColor() {
      return UiTheme.accent();
   }
}
