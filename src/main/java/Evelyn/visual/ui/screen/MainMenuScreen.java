package Evelyn.visual.ui.screen;

import Evelyn.visual.module.MenuThemes;
import Evelyn.visual.module.ModuleManager;
import Evelyn.visual.module.modules.ClickGui;
import Evelyn.visual.render.SkijaUi;
import Evelyn.visual.ui.EvelynUiPolicy;
import Evelyn.visual.ui.UiTheme;
import Evelyn.visual.ui.prism.PrismStyle;
import io.github.humbleui.skija.Canvas;
import io.github.humbleui.skija.Paint;
import io.github.humbleui.skija.PaintMode;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class MainMenuScreen extends AbstractSkijaScreen {
   private static final float DIVIDER_ANGLE = 8.0F;
   private static final float IDLE_RADIUS = 11.0F;
   private static final float OPEN_RADIUS = 47.0F;
   private static final float SWITCH_RADIUS = 6.8F;
   private static final float BACKGROUND_DURATION = 0.7F;
   private static final float DOT_GROW_START = 0.58F;
   private static final float DOT_GROW_DURATION = 0.28F;
   private static final float DOT_SETTLE_START = 0.86F;
   private static final float DOT_SETTLE_DURATION = 0.28F;
   private static final float LINE_START = 1.08F;
   private static final float LINE_DURATION = 0.55F;
   private static final float CONTENT_START = 1.34F;
   private static final float CONTENT_DURATION = 0.4F;
   private static final float ENTRANCE_COMPLETE = 1.74F;
   private static final int UTILITY_SETTINGS = 0;
   private static final int UTILITY_QUIT = 1;
   private static final int UTILITY_ALT = 2;
   private static final Paint LINE_PAINT = new Paint().setAntiAlias(true);
   private static final Paint RING_PAINT = new Paint().setAntiAlias(true).setMode(PaintMode.STROKE);
   private float singleHover;
   private float multiHover;
   private float centerOpen;
   private float quitHover;
   private float settingsHover;
   private float altHover;
   private float switchHover;
   private float singlePress;
   private float multiPress;
   private float quitPress;
   private float settingsPress;
   private float altPress;
   private float switchPress;
   private long openedAt = System.nanoTime();
   private long lastFrame = this.openedAt;
   private boolean entrancePlayed;
   private Runnable pendingAction;
   private long pendingActionAt;
   private int prismFocus;

   public MainMenuScreen() {
      super(Component.literal("Evelyn"));
   }

   protected void init() {
      long var1 = System.nanoTime();
      this.openedAt = this.entrancePlayed ? var1 - 1740000000L : var1;
      this.lastFrame = var1;
      this.pendingAction = null;
      this.singleHover = 0.0F;
      this.multiHover = 0.0F;
      this.centerOpen = 0.0F;
      this.quitHover = 0.0F;
      this.settingsHover = 0.0F;
      this.altHover = 0.0F;
      this.switchHover = 0.0F;
      this.singlePress = 0.0F;
      this.multiPress = 0.0F;
      this.quitPress = 0.0F;
      this.settingsPress = 0.0F;
      this.altPress = 0.0F;
      this.switchPress = 0.0F;
   }

   @Override
   protected void drawScreen(Canvas canvas) {
      if (MenuThemes.isPrismHome()) {
         PrismStyle.home(canvas, this.width, this.height, this.mouseX, this.mouseY, this.prismFocus);
      } else {
         long var2 = System.nanoTime();
         float var4 = this.frameDelta(var2);
         MainMenuScreen.Entrance entrance2 = this.entrance(var2);
         if (entrance2.complete()) {
            this.entrancePlayed = true;
         }

         MainMenuScreen.Layout layout2 = this.layout();
         this.updateMotion(layout2, var4, entrance2.interactive());
         canvas.drawColor(-16777216);
         if (entrance2.background() > 0.0F) {
            int var7 = canvas.saveLayerAlpha(null, Math.round(255.0F * entrance2.background()));
            ScreenBackdrop.drawMainMenu(
               canvas,
               this.width,
               this.height,
               EvelynUiPolicy.TOUCH ? 0.0F : (float)(var2 % 3600000000000L) / 1.0E9F,
               EvelynUiPolicy.TOUCH ? this.width * 0.5F : this.mouseX,
               EvelynUiPolicy.TOUCH ? this.height * 0.5F : this.mouseY,
               48
            );
            canvas.restoreToCount(var7);
         }

         this.drawFields(canvas, layout2, entrance2.content());
         this.drawSilk(canvas, layout2, var2);
         this.drawDivider(canvas, layout2, entrance2.lines());
         this.drawDestinations(canvas, layout2, entrance2.content(), (float)var2 / 1.0E9F);
         this.drawCenterControl(canvas, layout2, entrance2.dotAlpha(), entrance2.dotScale(), entrance2.content());
         this.drawBrand(canvas, entrance2.content());
         if (this.pendingAction != null && var2 >= this.pendingActionAt) {
            Runnable action = this.pendingAction;
            this.pendingAction = null;
            action.run();
         }
      }
   }

   private void drawFields(Canvas canvas, MainMenuScreen.Layout layout2, float var3) {
      float var4 = layout2.extent();
      int var5 = UiTheme.withAlpha(
         UiTheme.accent(), Math.round((5.0F + this.singleHover * 18.0F) * var3)
      );
      int var6 = UiTheme.withAlpha(-940963, Math.round((4.0F + this.multiHover * 16.0F) * var3));
      int var7 = canvas.save();

      try {
         canvas.translate(layout2.centerX(), layout2.centerY());
         canvas.rotate(8.0F);
         SkijaUi.fill(canvas, -var4, -var4, var4, var4 * 2.0F, var5);
         SkijaUi.fill(canvas, 0.0F, -var4, var4, var4 * 2.0F, var6);
      } finally {
         canvas.restoreToCount(var7);
      }
   }

   private void drawDivider(Canvas canvas, MainMenuScreen.Layout layout2, float var3) {
      if (!(var3 <= 0.0F)) {
         int var4 = canvas.save();

         try {
            canvas.translate(layout2.centerX(), layout2.centerY());
            canvas.rotate(8.0F);
            float var5 = lerp(8.25F, 45.5F, smooth(this.centerOpen));
            float var6 = lerp(var5, layout2.extent(), var3);
            LINE_PAINT.setStrokeWidth(4.0F).setColor(UiTheme.withAlpha(-1, Math.round(18.0F * var3)));
            canvas.drawLine(0.0F, -var5, 0.0F, -var6, LINE_PAINT);
            canvas.drawLine(0.0F, var5, 0.0F, var6, LINE_PAINT);
            LINE_PAINT.setStrokeWidth(1.25F).setColor(UiTheme.withAlpha(-1, Math.round(218.0F * var3)));
            canvas.drawLine(0.0F, -var5, 0.0F, -var6, LINE_PAINT);
            canvas.drawLine(0.0F, var5, 0.0F, var6, LINE_PAINT);
         } finally {
            canvas.restoreToCount(var4);
         }
      }
   }

   private void drawDestinations(Canvas canvas, MainMenuScreen.Layout layout2, float var3, float var4) {
      float var5 = 0.5F + 0.5F * (float)Math.sin(var4 * 6.0F);
      this.drawDestination(
         canvas,
         "SINGLE PLAYER",
         layout2.leftLabelX(),
         layout2.centerY(),
         -1.0F,
         this.singleHover,
         this.singlePress,
         UiTheme.accent(),
         var3,
         var5
      );
      this.drawDestination(
         canvas, "MULTI PLAYER", layout2.rightLabelX(), layout2.centerY(), 1.0F, this.multiHover, this.multiPress, -940963, var3, var5
      );
   }

   private void drawDestination(Canvas canvas, String text, float var3, float var4, float var5, float var6, float var7, int var8, float var9, float var10) {
      float var11 = this.width < 520 ? 12.0F : 17.0F;
      float var12 = SkijaUi.boldTextWidth(text, var11);
      float var13 = var3
         - var12 * 0.5F
         + var5 * (var6 * 5.0F - var7 * 2.0F);
      float var14 = var4 - 17.0F + var7 * 1.5F;
      int var15 = mix(-3748148, -1, var6);
      float var16 = smooth(var6) * var9;
      float var17 = (var12 + 46.0F) * var16;
      float var18 = 38.0F;
      if (var17 > 0.5F) {
         float var19 = var3 - var17 * 0.5F;
         float var20 = var4 - var18 * 0.5F;
         int var21 = Math.round((112.0F + var10 * 34.0F) * var16);
         SkijaUi.rounded(canvas, var19, var20, var17, var18, 2.0F, UiTheme.argb(var21, 0, 0, 0));
         float var22 = var16 * (0.28F + var10 * 0.42F);
         SkijaUi.fill(canvas, var19, var20, var17, 1.0F, alpha(var8, var22));
         SkijaUi.fill(canvas, var19, var20 + var18 - 1.0F, var17, 1.0F, alpha(var8, var22));
      }

      SkijaUi.boldText(
         canvas,
         text,
         var13,
         var14,
         24.0F,
         alpha(var15, var9 * (0.72F + var6 * 0.28F)),
         var11
      );
      float var23 = 34.0F + var6 * 36.0F;
      float var24 = var3 - var23 * 0.5F;
      SkijaUi.rounded(
         canvas,
         var24,
         var14 + 29.0F,
         var23,
         1.5F,
         0.75F,
         alpha(var8, var9 * (0.32F + var6 * 0.68F))
      );
   }

   private void drawCenterControl(Canvas canvas, MainMenuScreen.Layout layout2, float var3, float var4, float var5) {
      float var6 = smooth(this.centerOpen) * var5;
      float var7 = lerp(11.0F, 47.0F, var6);
      float var8 = layout2.centerX();
      float var9 = layout2.centerY();
      float var10 = lerp(11.0F * var4, 33.84F, var6);
      int var11 = Math.round(255.0F * var3 * (1.0F - var6));
      if (var11 > 0) {
         SkijaUi.rounded(
            canvas,
            var8 - var10,
            var9 - var10,
            var10 * 2.0F,
            var10 * 2.0F,
            var10,
            UiTheme.argb(var11, 255, 255, 255)
         );
      }

      if (var6 > 0.01F) {
         RING_PAINT.setStrokeWidth(lerp(1.0F, 2.2F, var6))
            .setColor(UiTheme.withAlpha(-1, Math.round(235.0F * var6)));
         canvas.drawCircle(var8, var9, var7, RING_PAINT);
         float var12 = clamp(
            (var6 - 0.38F) / 0.62F, 0.0F, 1.0F
         );
         this.drawUtilityDividers(canvas, var8, var9, var7, var12);
         this.drawUtility(canvas, "ALT", var8, var9 - var7 * 0.52F, this.altHover, this.altPress, -2903041, var12);
         this.drawUtility(
            canvas,
            "QUIT",
            var8 - var7 * 0.45F,
            var9 + var7 * 0.28F,
            this.quitHover,
            this.quitPress,
            -1939100,
            var12
         );
         this.drawUtility(
            canvas,
            "SETTINGS",
            var8 + var7 * 0.45F,
            var9 + var7 * 0.28F,
            this.settingsHover,
            this.settingsPress,
            UiTheme.accent(),
            var12
         );
         this.drawSwitchControl(canvas, var8, var9, var12);
      }
   }

   private void drawUtilityDividers(Canvas canvas, float var2, float var3, float var4, float var5) {
      LINE_PAINT.setStrokeWidth(0.8F).setColor(alpha(-1191182337, var5));

      for (float var9 : new float[]{-30.0F, 90.0F, 210.0F}) {
         double var10 = Math.toRadians(var9);
         float var12 = (float)Math.cos(var10);
         float var13 = (float)Math.sin(var10);
         float var14 = 8.8F;
         canvas.drawLine(
            var2 + var12 * var14,
            var3 + var13 * var14,
            var2 + var12 * (var4 - 1.5F),
            var3 + var13 * (var4 - 1.5F),
            LINE_PAINT
         );
      }
   }

   private void drawSwitchControl(Canvas canvas, float var2, float var3, float var4) {
      float var5 = 6.8F + this.switchHover * 1.5F - this.switchPress * 0.7F;
      int var6 = mix(-723211, UiTheme.accent(), this.switchHover * 0.32F);
      SkijaUi.rounded(canvas, var2 - var5, var3 - var5, var5 * 2.0F, var5 * 2.0F, var5, alpha(var6, var4));
      String text = "⇄";
      float var8 = 5.4F;
      float var9 = SkijaUi.boldTextWidth(text, var8);
      SkijaUi.boldText(
         canvas, text, var2 - var9 * 0.5F, var3 - var5, var5 * 2.0F, alpha(-15657706, var4), var8
      );
   }

   private void drawUtility(Canvas canvas, String text, float var3, float var4, float var5, float var6, int var7, float var8) {
      float var9 = 5.7F;
      float var10 = SkijaUi.boldTextWidth(text, var9);
      float var11 = var4 - 6.0F + var6;
      SkijaUi.boldText(
         canvas, text, var3 - var10 * 0.5F, var11, 12.0F, alpha(mix(-3222061, -1, var5), var8), var9
      );
      float var12 = 7.0F + var5 * 10.0F;
      SkijaUi.rounded(
         canvas,
         var3 - var12 * 0.5F,
         var4 + 9.0F,
         var12,
         1.2F,
         0.6F,
         alpha(var7, var8 * (0.35F + var5 * 0.65F))
      );
   }

   private void drawBrand(Canvas canvas, float var2) {
      float var3 = 22.0F;
      float var4 = 17.0F;
      SkijaUi.boldText(canvas, "Evelyn", var3, var4, 14.0F, alpha(-1, var2), 9.0F);
      SkijaUi.text(
         canvas,
         cleanVersion(),
         var3,
         var4 + 13.0F,
         10.0F,
         alpha(-6379098, var2),
         6.2F
      );
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean var2) {
      if (event.button() != 0 || this.pendingAction != null) {
         return false;
      }

      if (MenuThemes.isPrismHome()) {
         int var7 = PrismStyle.homeHit(this.width, this.height, (float)event.x(), (float)event.y());
         if (var7 < 0) {
            return false;
         }

         this.prismFocus = var7;
         this.prismOpen(var7);
         return true;
      } else {
         MainMenuScreen.Layout layout2 = this.layout();
         float var4 = (float)event.x() - layout2.centerX();
         float var5 = (float)event.y() - layout2.centerY();
         float var6 = (float)Math.hypot(var4, var5);
         if (var6 <= 15.0F && this.centerOpen <= 0.35F) {
            this.centerOpen = 1.0F;
            return true;
         }

         if (this.centerOpen > 0.35F && var6 <= 57.0F) {
            if (var6 <= 11.8F) {
               this.switchPress = 1.0F;
               this.queue(() -> {
                  TitleScreenMode.useVanilla();
                  this.minecraft.setScreen(new TitleScreen());
               });
            } else {
               switch (utilityAt(var4, var5)) {
                  case 1:
                     this.quitPress = 1.0F;
                     this.queue(this.minecraft::stop);
                     break;
                  case 2:
                     this.altPress = 1.0F;
                     this.queue(() -> this.minecraft.setScreen(new AltManagerScreen(this)));
                     break;
                  default:
                     this.settingsPress = 1.0F;
                     this.queue(() -> this.minecraft.setScreen(new OptionsScreen(this, this.minecraft.options, false)));
               }
            }

            return true;
         } else {
            if (sideAt(layout2, (float)event.x(), (float)event.y()) < 0) {
               this.singlePress = 1.0F;
               this.queue(() -> this.minecraft.setScreen(new SelectWorldScreen(this)));
            } else {
               this.multiPress = 1.0F;
               this.queue(
                  () -> this.minecraft
                     .setScreen((Screen)(this.minecraft.options.skipMultiplayerWarning ? new JoinMultiplayerScreen(this) : new SafetyScreen(this)))
               );
            }

            return true;
         }
      }
   }

   private void updateMotion(MainMenuScreen.Layout layout2, float var2, boolean var3) {
      float var4 = this.mouseX - layout2.centerX();
      float var5 = this.mouseY - layout2.centerY();
      float var6 = (float)Math.hypot(var4, var5);
      float var7 = this.centerOpen > 0.08F ? 61.0F : 21.0F;
      boolean var8 = var3 && var6 <= var7;
      this.centerOpen = approach(this.centerOpen, var8 ? 1.0F : 0.0F, var2, 10.0F);
      boolean var9 = var3 && this.centerOpen > 0.18F && var6 <= 61.0F;
      boolean var10 = var9 && var6 <= 11.8F;
      int var11 = utilityAt(var4, var5);
      this.switchHover = approach(this.switchHover, var10 ? 1.0F : 0.0F, var2, 14.0F);
      this.quitHover = approach(
         this.quitHover, var9 && !var10 && var11 == 1 ? 1.0F : 0.0F, var2, 14.0F
      );
      this.settingsHover = approach(
         this.settingsHover, var9 && !var10 && var11 == 0 ? 1.0F : 0.0F, var2, 14.0F
      );
      this.altHover = approach(
         this.altHover, var9 && !var10 && var11 == 2 ? 1.0F : 0.0F, var2, 14.0F
      );
      int var12 = sideAt(layout2, this.mouseX, this.mouseY);
      this.singleHover = approach(
         this.singleHover, var3 && !var9 && var12 < 0 ? 1.0F : 0.0F, var2, 8.0F
      );
      this.multiHover = approach(
         this.multiHover, var3 && !var9 && var12 >= 0 ? 1.0F : 0.0F, var2, 8.0F
      );
      this.singlePress = approach(this.singlePress, 0.0F, var2, 20.0F);
      this.multiPress = approach(this.multiPress, 0.0F, var2, 20.0F);
      this.quitPress = approach(this.quitPress, 0.0F, var2, 20.0F);
      this.settingsPress = approach(this.settingsPress, 0.0F, var2, 20.0F);
      this.altPress = approach(this.altPress, 0.0F, var2, 20.0F);
      this.switchPress = approach(this.switchPress, 0.0F, var2, 20.0F);
   }

   private static int utilityAt(float var0, float var1) {
      float var2 = (float)Math.toDegrees(Math.atan2(var1, var0));
      if (var2 < 0.0F) {
         var2 += 360.0F;
      }

      if (var2 >= 90.0F && var2 < 210.0F) {
         return 1;
      } else {
         return var2 >= 210.0F && var2 < 330.0F ? 2 : 0;
      }
   }

   private static int sideAt(MainMenuScreen.Layout layout2, float var1, float var2) {
      float var3 = var1 - layout2.centerX();
      float var4 = var2 - layout2.centerY();
      double var5 = Math.toRadians(8.0);
      float var7 = (float)(Math.cos(var5) * var3 + Math.sin(var5) * var4);
      return var7 < 0.0F ? -1 : 1;
   }

   private void queue(Runnable action) {
      this.pendingAction = action;
      this.pendingActionAt = System.nanoTime();
   }

   public boolean keyPressed(KeyEvent keyEvent) {
      if (MenuThemes.isPrismHome()) {
         int var2 = keyEvent.key();
         if (var2 == 258 || var2 == 262 || var2 == 263 || var2 == 264 || var2 == 265) {
            int var3 = var2 == 263 ? -1 : (var2 == 265 ? -2 : (var2 == 264 ? 2 : 1));
            this.prismFocus = Math.floorMod(this.prismFocus + var3, 7);
            return true;
         }

         if (var2 == 257 || var2 == 335 || var2 == 32) {
            this.prismOpen(this.prismFocus);
            return true;
         }
      }

      return keyEvent.isEscape() || super.keyPressed(keyEvent);
   }

   public boolean shouldCloseOnEsc() {
      return false;
   }

   private MainMenuScreen.Layout layout() {
      float var1 = this.width * 0.5F;
      float var2 = this.height * 0.5F;
      float var3 = (float)Math.hypot(this.width, this.height) + 8.0F;
      float var4 = this.width < 520
         ? this.width * 0.24F
         : Math.min(210.0F, this.width * 0.25F);
      return new MainMenuScreen.Layout(var1, var2, var3, var4, this.width - var4);
   }

   private float frameDelta(long var1) {
      float var3 = Math.min(
         0.05F, Math.max(0.0F, (float)(var1 - this.lastFrame) / 1e+09F)
      );
      this.lastFrame = var1;
      return var3;
   }

   private MainMenuScreen.Entrance entrance(long var1) {
      float var3 = (float)(var1 - this.openedAt) / 1.0E9F;
      float var4 = easeOut(stage(var3, 0.0F, 0.7F));
      float var5 = easeOut(stage(var3, 0.58F, 0.28F));
      float var6 = easeOut(stage(var3, 0.86F, 0.28F));
      float var7 = var5 < 1.0F ? lerp(0.18F, 1.55F, var5) : lerp(1.55F, 1.0F, var6);
      float var8 = easeOut(stage(var3, 1.08F, 0.55F));
      float var9 = easeOut(stage(var3, 1.34F, 0.4F));
      return new MainMenuScreen.Entrance(Math.max(0.7F, var4), Math.max(0.65F, var5), var7, Math.max(0.75F, var8), Math.max(0.9F, var9), true, var3 >= 1.74F);
   }

   private boolean entranceReady(long var1) {
      return this.entrancePlayed || (float)(var1 - this.openedAt) / 1e+09F >= 1.5860001F;
   }

   private static float stage(float var0, float var1, float var2) {
      return clamp((var0 - var1) / var2, 0.0F, 1.0F);
   }

   private static float easeOut(float var0) {
      float var1 = 1.0F - clamp(var0, 0.0F, 1.0F);
      return 1.0F - var1 * var1 * var1;
   }

   private static float approach(float var0, float var1, float var2, float var3) {
      return var0 + (var1 - var0) * (1.0F - (float)Math.exp(-var3 * var2));
   }

   private static float smooth(float var0) {
      float var1 = clamp(var0, 0.0F, 1.0F);
      return var1 * var1 * (3.0F - 2.0F * var1);
   }

   private static float lerp(float var0, float var1, float var2) {
      return var0 + (var1 - var0) * var2;
   }

   private static int mix(int var0, int var1, float var2) {
      float var3 = clamp(var2, 0.0F, 1.0F);
      int var4 = Math.round((var0 >>> 24 & 0xFF) + ((var1 >>> 24 & 0xFF) - (var0 >>> 24 & 0xFF)) * var3);
      int var5 = Math.round((var0 >>> 16 & 0xFF) + ((var1 >>> 16 & 0xFF) - (var0 >>> 16 & 0xFF)) * var3);
      int var6 = Math.round((var0 >>> 8 & 0xFF) + ((var1 >>> 8 & 0xFF) - (var0 >>> 8 & 0xFF)) * var3);
      int var7 = Math.round((var0 & 0xFF) + ((var1 & 0xFF) - (var0 & 0xFF)) * var3);
      return UiTheme.argb(var4, var5, var6, var7);
   }

   private static int alpha(int var0, float var1) {
      int var2 = var0 >>> 24;
      return UiTheme.withAlpha(var0, Math.round(var2 * clamp(var1, 0.0F, 1.0F)));
   }

   private static float clamp(float var0, float var1, float var2) {
      return Math.max(var1, Math.min(var2, var0));
   }

   private static String cleanVersion() {
      return "26.1".replaceFirst("^[vV]", "");
   }

   private void drawSilk(Canvas canvas, MainMenuScreen.Layout layout2, long var3) {
      float var5 = Math.min(this.height * 0.27F, 72.0F);
      float var6 = EvelynUiPolicy.TOUCH ? this.height * 0.18F : (float)Math.sin(var3 % 12000000000L / 1.2E10 * Math.PI * 2.0) * this.height * 0.28F;
      int var7 = canvas.save();

      try {
         canvas.translate(layout2.centerX(), layout2.centerY());
         canvas.rotate(8.0F);

         for (int index = 3; index > 0; index--) {
            LINE_PAINT.setStrokeWidth(index * 1.25F).setColor(UiTheme.withAlpha(UiTheme.accent(), 9 + (3 - index) * 9));
            canvas.drawLine(-index * 0.6F, var6 - var5 * (1.0F - 0.14F * index), -index * 0.6F, var6 + var5 * (1.0F - 0.14F * index), LINE_PAINT);
         }
      } finally {
         canvas.restoreToCount(var7);
      }
   }

   private void prismOpen(int var1) {
      switch (var1) {
         case 0:
            this.minecraft.setScreen(new SelectWorldScreen(this));
            break;
         case 1:
            this.minecraft.setScreen((Screen)(this.minecraft.options.skipMultiplayerWarning ? new JoinMultiplayerScreen(this) : new SafetyScreen(this)));
            break;
         case 2:
            this.minecraft.setScreen(new OptionsScreen(this, this.minecraft.options, false));
            break;
         case 3:
            ModuleManager.INSTANCE.init();
            this.minecraft.setScreen(ClickGui.INSTANCE.createScreen(this));
            break;
         case 4:
            this.minecraft.stop();
            break;
         case 5:
            this.minecraft.setScreen(new AltManagerScreen(this));
            break;
         case 6:
            this.minecraft.setScreen(new MusicScreen(this));
      }
   }

   private record Entrance(float background, float dotAlpha, float dotScale, float lines, float content, boolean interactive, boolean complete) {
   }

   private record Layout(float centerX, float centerY, float extent, float leftLabelX, float rightLabelX) {
   }
}
