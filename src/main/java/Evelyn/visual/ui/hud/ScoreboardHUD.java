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
         int var6 = this.mc.font.width(objective.getDisplayName());
         int var7 = this.mc.font.width(":");

         for (PlayerScoreEntry playerScoreEntry2 : list) {
            MutableComponent mutableComponent = PlayerTeam.formatNameForTeam(scoreboard.getPlayersTeam(playerScoreEntry2.owner()), playerScoreEntry2.ownerName());
            int var11 = this.mc.font.width(playerScoreEntry2.formatValue(numberFormat));
            var6 = Math.max(var6, this.mc.font.width(mutableComponent) + (var11 > 0 ? var7 + var11 : 0));
         }

         float var15 = var6 + 4.0F;
         float count2 = list.size() * 9.0F + 10.0F;
         float var17 = this.renderX(graphics.guiWidth(), var15);
         float var18 = this.renderY(graphics.guiHeight(), count2);
         this.updateBounds(var15, count2);
         int count = graphics.guiHeight() / 2 + list.size() * 9 / 3;
         float var13 = graphics.guiWidth() - var6 - 5.0F;
         float count3 = count - list.size() * 9.0F - 10.0F;
         if (MenuThemes.isPrism() && !this.removeBackground.get()) {
            PrismNative.panel(graphics, (int)var17 - 1, (int)var18 - 1, (int)var15 + 2, (int)count2 + 2, this.applyOpacity(-520093697) >>> 24, false);
         }

         graphics.pose().pushMatrix();
         graphics.pose().translate(var17 - var13, var18 - count3);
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
