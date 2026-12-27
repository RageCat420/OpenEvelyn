package Evelyn.client.mod.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class FlowerClientLoadingScreen extends Screen {
   private static final int BAR_W = 320;
   private static final int BAR_H = 6;
   private static final long TOTAL_MS = 10000L;
   private long startTime = -1L;
   private float progress = 0.0F;
   private boolean transitioning = false;

   public FlowerClientLoadingScreen() {
      super(Component.literal("Loading"));
   }

   public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
      if (this.startTime < 0L) {
         this.startTime = System.currentTimeMillis();
      }

      long elapsed = System.currentTimeMillis() - this.startTime;
      float target = Math.min(1.0F, (float)elapsed / 10000.0F);
      this.progress = this.progress + (target - this.progress) * 0.08F;
      context.fillGradient(0, 0, this.width, this.height, -16119278, -15527136);
      int cx = this.width / 2;
      int cy = this.height / 2;
      context.centeredText(this.font, Component.literal("感谢名单"), cx, 16, -2039553);
      String owner = "NekoTeam";
      context.centeredText(this.font, Component.literal(owner), cx, cy - 8, -6710785);
      context.centeredText(this.font, Component.literal("此界面是混淆者为您做的感谢界面愿您2b2t游玩顺利"), cx, cy + 12, -5592406);
      String hint = "此界面仅你可见";
      int hintX = this.width - this.font.width(hint) - 8;
      context.text(this.font, Component.literal(hint), hintX, this.height - 32, -11184777);
      int barX = cx - 160;
      int barY = this.height - 14;
      context.fill(barX - 1, barY - 1, barX + 320 + 1, barY + 6 + 1, -15066578);
      context.fill(barX, barY, barX + 320, barY + 6, -15921894);
      int fillW = (int)(320.0F * this.progress);
      if (fillW > 0) {
         context.fillGradient(barX, barY, barX + fillW, barY + 6, -11184641, -6728193);
      }

      context.text(this.font, Component.literal((int)(this.progress * 100.0F) + "%"), barX, barY - 11, -10066262);
      super.extractRenderState(context, mouseX, mouseY, delta);
      if (!this.transitioning && this.progress >= 0.999F && elapsed >= 10000L) {
         this.transitioning = true;
         Minecraft mc = Minecraft.getInstance();
         mc.execute(() -> mc.setScreen(new FlowerClientTitleScreen()));
      }
   }

   public boolean shouldCloseOnEsc() {
      return false;
   }
}
