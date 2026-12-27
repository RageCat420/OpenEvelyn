package Evelyn.client.mod.gui;

import Evelyn.client.mod.gui.background.PhobosBackground;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class PhobosLoadingScreen extends Screen {
   private static final long FADE_IN_MS = 450L;
   private static final long HOLD_END_MS = 2200L;
   private static final long TOTAL_MS = 3200L;
   private static boolean initialized;
   private final long startNanos = System.nanoTime();
   private float alpha;

   public PhobosLoadingScreen() {
      super(Component.literal(""));
      initialized = true;
   }

   public static boolean isInitialized() {
      return initialized;
   }

   public static void reset() {
      initialized = false;
   }

   public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
      long elapsed = (System.nanoTime() - this.startNanos) / 1000000L;
      if (elapsed < 450L) {
         this.alpha = this.easeOutCubic((float)elapsed / 450.0F);
      } else if (elapsed < 2200L) {
         this.alpha = 1.0F;
      } else {
         this.alpha = 1.0F - this.easeInOutCubic((float)(elapsed - 2200L) / 1000.0F);
      }

      PhobosBackground.getInstance().renderLoading(context, this.alpha);
      if (elapsed >= 3200L) {
         this.finish();
      }
   }

   private float easeOutCubic(float progress) {
      float t = Math.max(0.0F, Math.min(1.0F, progress));
      float inverse = 1.0F - t;
      return 1.0F - inverse * inverse * inverse;
   }

   private float easeInOutCubic(float progress) {
      float t = Math.max(0.0F, Math.min(1.0F, progress));
      return t < 0.5F
         ? 4.0F * t * t * t
         : 1.0F
            - (float)Math.pow(-2.0F * t + 2.0F, 3.0)
               / 2.0F;
   }

   private void finish() {
      if (this.minecraft != null && !(this.minecraft.screen instanceof FlowerClientTitleScreen)) {
         this.minecraft.setScreen(new FlowerClientTitleScreen());
      }
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      double mouseX = event.x();
      double mouseY = event.y();
      int button = event.button();
      this.finish();
      return true;
   }

   public boolean keyPressed(KeyEvent event) {
      int keyCode = event.key();
      int scanCode = event.scancode();
      int modifiers = event.modifiers();
      if (keyCode != 256 && keyCode != 32 && keyCode != 257) {
         return super.keyPressed(event);
      }

      this.finish();
      return true;
   }

   public boolean shouldCloseOnEsc() {
      return false;
   }
}
