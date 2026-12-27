package Evelyn.visual.ui.screen;

import Evelyn.visual.render.SkijaRenderer;
import Evelyn.visual.render.SkijaUi;
import Evelyn.visual.ui.SkijaScreen;
import Evelyn.visual.ui.UiTheme;
import io.github.humbleui.skija.Canvas;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

abstract class AbstractSkijaScreen extends Screen implements SkijaScreen {
   protected int mouseX;
   protected int mouseY;
   private long transitionStartedAt = System.nanoTime();

   protected AbstractSkijaScreen(Component component) {
      super(component);
   }

   public final void extractBackground(GuiGraphicsExtractor graphics, int mouseX2, int mouseY2, float delta) {
   }

   public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX2, int mouseY2, float delta) {
      this.mouseX = mouseX2;
      this.mouseY = mouseY2;
      if (SkijaRenderer.hasFailed()) {
         graphics.fill(0, 0, this.width, this.height, -16250357);
         graphics.text(this.font, "Skija renderer failed - check latest.log", 8, 8, -985870, false);
      }
   }

   @Override
   public final void renderSkija(Canvas canvas) {
      SkijaUi.fill(canvas, 0.0F, 0.0F, this.width, this.height, this.backdropColor());
      this.drawScreen(canvas);
      int fadeAlpha = PageTransition.overlayAlpha(this.transitionStartedAt);
      if (fadeAlpha > 0) {
         SkijaUi.fill(canvas, 0.0F, 0.0F, this.width, this.height, fadeAlpha << 24);
      }
   }

   public void added() {
      super.added();
      this.transitionStartedAt = System.nanoTime();
   }

   protected int backdropColor() {
      return UiTheme.rgb(7, 9, 10);
   }

   protected abstract void drawScreen(Canvas canvas);

   public boolean isPauseScreen() {
      return false;
   }
}
