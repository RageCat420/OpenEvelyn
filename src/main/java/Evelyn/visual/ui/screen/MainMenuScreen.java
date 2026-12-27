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
      long now = System.nanoTime();
      this.openedAt = this.entrancePlayed ? now - 1740000000L : now;
      this.lastFrame = now;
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
         long now = System.nanoTime();
         float delta = this.frameDelta(now);
         MainMenuScreen.Entrance entrance2 = this.entrance(now);
         if (entrance2.complete()) {
            this.entrancePlayed = true;
         }

         MainMenuScreen.Layout layout2 = this.layout();
         this.updateMotion(layout2, delta, entrance2.interactive());
         canvas.drawColor(-16777216);
         if (entrance2.background() > 0.0F) {
            int layerId = canvas.saveLayerAlpha(null, Math.round(255.0F * entrance2.background()));
            ScreenBackdrop.drawMainMenu(
               canvas,
               this.width,
               this.height,
               EvelynUiPolicy.TOUCH ? 0.0F : (float)(now % 3600000000000L) / 1.0E9F,
               EvelynUiPolicy.TOUCH ? this.width * 0.5F : this.mouseX,
               EvelynUiPolicy.TOUCH ? this.height * 0.5F : this.mouseY,
               48
            );
            canvas.restoreToCount(layerId);
         }

         this.drawFields(canvas, layout2, entrance2.content());
         this.drawSilk(canvas, layout2, now);
         this.drawDivider(canvas, layout2, entrance2.lines());
         this.drawDestinations(canvas, layout2, entrance2.content(), (float)now / 1.0E9F);
         this.drawCenterControl(canvas, layout2, entrance2.dotAlpha(), entrance2.dotScale(), entrance2.content());
         this.drawBrand(canvas, entrance2.content());
         if (this.pendingAction != null && now >= this.pendingActionAt) {
            Runnable action = this.pendingAction;
            this.pendingAction = null;
            action.run();
         }
      }
   }

   private void drawFields(Canvas canvas, MainMenuScreen.Layout layout2, float contentAlpha) {
      float extent2 = layout2.extent();
      int singleColor = UiTheme.withAlpha(
         UiTheme.accent(), Math.round((5.0F + this.singleHover * 18.0F) * contentAlpha)
      );
      int multiColor = UiTheme.withAlpha(-940963, Math.round((4.0F + this.multiHover * 16.0F) * contentAlpha));
      int save2 = canvas.save();

      try {
         canvas.translate(layout2.centerX(), layout2.centerY());
         canvas.rotate(8.0F);
         SkijaUi.fill(canvas, -extent2, -extent2, extent2, extent2 * 2.0F, singleColor);
         SkijaUi.fill(canvas, 0.0F, -extent2, extent2, extent2 * 2.0F, multiColor);
      } finally {
         canvas.restoreToCount(save2);
      }
   }

   private void drawDivider(Canvas canvas, MainMenuScreen.Layout layout2, float lineProgress) {
      if (!(lineProgress <= 0.0F)) {
         int save2 = canvas.save();

         try {
            canvas.translate(layout2.centerX(), layout2.centerY());
            canvas.rotate(8.0F);
            float lerp2 = lerp(8.25F, 45.5F, smooth(this.centerOpen));
            float lerp3 = lerp(lerp2, layout2.extent(), lineProgress);
            LINE_PAINT.setStrokeWidth(4.0F).setColor(UiTheme.withAlpha(-1, Math.round(18.0F * lineProgress)));
            canvas.drawLine(0.0F, -lerp2, 0.0F, -lerp3, LINE_PAINT);
            canvas.drawLine(0.0F, lerp2, 0.0F, lerp3, LINE_PAINT);
            LINE_PAINT.setStrokeWidth(1.25F).setColor(UiTheme.withAlpha(-1, Math.round(218.0F * lineProgress)));
            canvas.drawLine(0.0F, -lerp2, 0.0F, -lerp3, LINE_PAINT);
            canvas.drawLine(0.0F, lerp2, 0.0F, lerp3, LINE_PAINT);
         } finally {
            canvas.restoreToCount(save2);
         }
      }
   }

   private void drawDestinations(Canvas canvas, MainMenuScreen.Layout layout2, float contentAlpha, float time) {
      float pulse = 0.5F + 0.5F * (float)Math.sin(time * 6.0F);
      this.drawDestination(
         canvas,
         "SINGLE PLAYER",
         layout2.leftLabelX(),
         layout2.centerY(),
         -1.0F,
         this.singleHover,
         this.singlePress,
         UiTheme.accent(),
         contentAlpha,
         pulse
      );
      this.drawDestination(
         canvas, "MULTI PLAYER", layout2.rightLabelX(), layout2.centerY(), 1.0F, this.multiHover, this.multiPress, -940963, contentAlpha, pulse
      );
   }

   private void drawDestination(Canvas canvas, String text, float labelX, float centerY, float direction, float hover, float press, int color, float alphaScale, float pulse) {
      float width2 = this.width < 520 ? 12.0F : 17.0F;
      float textWidth = SkijaUi.boldTextWidth(text, width2);
      float textX = labelX
         - textWidth * 0.5F
         + direction * (hover * 5.0F - press * 2.0F);
      float labelY = centerY - 17.0F + press * 1.5F;
      int mix2 = mix(-3748148, -1, hover);
      float smooth2 = smooth(hover) * alphaScale;
      float pillWidth = (textWidth + 46.0F) * smooth2;
      float pillHeight = 38.0F;
      if (pillWidth > 0.5F) {
         float pillX = labelX - pillWidth * 0.5F;
         float pillY = centerY - pillHeight * 0.5F;
         int pillAlpha = Math.round((112.0F + pulse * 34.0F) * smooth2);
         SkijaUi.rounded(canvas, pillX, pillY, pillWidth, pillHeight, 2.0F, UiTheme.argb(pillAlpha, 0, 0, 0));
         float lineAlpha = smooth2 * (0.28F + pulse * 0.42F);
         SkijaUi.fill(canvas, pillX, pillY, pillWidth, 1.0F, alpha(color, lineAlpha));
         SkijaUi.fill(canvas, pillX, pillY + pillHeight - 1.0F, pillWidth, 1.0F, alpha(color, lineAlpha));
      }

      SkijaUi.boldText(
         canvas,
         text,
         textX,
         labelY,
         24.0F,
         alpha(mix2, alphaScale * (0.72F + hover * 0.28F)),
         width2
      );
      float underlineWidth = 34.0F + hover * 36.0F;
      float underlineX = labelX - underlineWidth * 0.5F;
      SkijaUi.rounded(
         canvas,
         underlineX,
         labelY + 29.0F,
         underlineWidth,
         1.5F,
         0.75F,
         alpha(color, alphaScale * (0.32F + hover * 0.68F))
      );
   }

   private void drawCenterControl(Canvas canvas, MainMenuScreen.Layout layout2, float dotAlpha, float dotScale, float contentAlpha) {
      float smooth2 = smooth(this.centerOpen) * contentAlpha;
      float lerp2 = lerp(11.0F, 47.0F, smooth2);
      float centerX2 = layout2.centerX();
      float centerY2 = layout2.centerY();
      float lerp3 = lerp(11.0F * dotScale, 33.84F, smooth2);
      int whiteAlpha = Math.round(255.0F * dotAlpha * (1.0F - smooth2));
      if (whiteAlpha > 0) {
         SkijaUi.rounded(
            canvas,
            centerX2 - lerp3,
            centerY2 - lerp3,
            lerp3 * 2.0F,
            lerp3 * 2.0F,
            lerp3,
            UiTheme.argb(whiteAlpha, 255, 255, 255)
         );
      }

      if (smooth2 > 0.01F) {
         RING_PAINT.setStrokeWidth(lerp(1.0F, 2.2F, smooth2))
            .setColor(UiTheme.withAlpha(-1, Math.round(235.0F * smooth2)));
         canvas.drawCircle(centerX2, centerY2, lerp2, RING_PAINT);
         float clamped = clamp(
            (smooth2 - 0.38F) / 0.62F, 0.0F, 1.0F
         );
         this.drawUtilityDividers(canvas, centerX2, centerY2, lerp2, clamped);
         this.drawUtility(canvas, "ALT", centerX2, centerY2 - lerp2 * 0.52F, this.altHover, this.altPress, -2903041, clamped);
         this.drawUtility(
            canvas,
            "QUIT",
            centerX2 - lerp2 * 0.45F,
            centerY2 + lerp2 * 0.28F,
            this.quitHover,
            this.quitPress,
            -1939100,
            clamped
         );
         this.drawUtility(
            canvas,
            "SETTINGS",
            centerX2 + lerp2 * 0.45F,
            centerY2 + lerp2 * 0.28F,
            this.settingsHover,
            this.settingsPress,
            UiTheme.accent(),
            clamped
         );
         this.drawSwitchControl(canvas, centerX2, centerY2, clamped);
      }
   }

   private void drawUtilityDividers(Canvas canvas, float centerX, float centerY, float outerRadius, float opacity) {
      LINE_PAINT.setStrokeWidth(0.8F).setColor(alpha(-1191182337, opacity));

      for (float angleDegrees : new float[]{-30.0F, 90.0F, 210.0F}) {
         double angleRadians = Math.toRadians(angleDegrees);
         float cosAngle = (float)Math.cos(angleRadians);
         float sinAngle = (float)Math.sin(angleRadians);
         float innerRadius = 8.8F;
         canvas.drawLine(
            centerX + cosAngle * innerRadius,
            centerY + sinAngle * innerRadius,
            centerX + cosAngle * (outerRadius - 1.5F),
            centerY + sinAngle * (outerRadius - 1.5F),
            LINE_PAINT
         );
      }
   }

   private void drawSwitchControl(Canvas canvas, float centerX, float centerY, float opacity) {
      float radius = 6.8F + this.switchHover * 1.5F - this.switchPress * 0.7F;
      int mix2 = mix(-723211, UiTheme.accent(), this.switchHover * 0.32F);
      SkijaUi.rounded(canvas, centerX - radius, centerY - radius, radius * 2.0F, radius * 2.0F, radius, alpha(mix2, opacity));
      String text = "⇄";
      float fontSize = 5.4F;
      float textWidth = SkijaUi.boldTextWidth(text, fontSize);
      SkijaUi.boldText(
         canvas, text, centerX - textWidth * 0.5F, centerY - radius, radius * 2.0F, alpha(-15657706, opacity), fontSize
      );
   }

   private void drawUtility(Canvas canvas, String text, float centerX, float anchorY, float hover, float press, int color, float opacity) {
      float fontSize = 5.7F;
      float textWidth = SkijaUi.boldTextWidth(text, fontSize);
      float textY = anchorY - 6.0F + press;
      SkijaUi.boldText(
         canvas, text, centerX - textWidth * 0.5F, textY, 12.0F, alpha(mix(-3222061, -1, hover), opacity), fontSize
      );
      float underlineWidth = 7.0F + hover * 10.0F;
      SkijaUi.rounded(
         canvas,
         centerX - underlineWidth * 0.5F,
         anchorY + 9.0F,
         underlineWidth,
         1.2F,
         0.6F,
         alpha(color, opacity * (0.35F + hover * 0.65F))
      );
   }

   private void drawBrand(Canvas canvas, float contentAlpha) {
      float brandX = 22.0F;
      float brandY = 17.0F;
      SkijaUi.boldText(canvas, "Evelyn", brandX, brandY, 14.0F, alpha(-1, contentAlpha), 9.0F);
      SkijaUi.text(
         canvas,
         cleanVersion(),
         brandX,
         brandY + 13.0F,
         10.0F,
         alpha(-6379098, contentAlpha),
         6.2F
      );
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (event.button() != 0 || this.pendingAction != null) {
         return false;
      }

      if (MenuThemes.isPrismHome()) {
         int hitIndex = PrismStyle.homeHit(this.width, this.height, (float)event.x(), (float)event.y());
         if (hitIndex < 0) {
            return false;
         }

         this.prismFocus = hitIndex;
         this.prismOpen(hitIndex);
         return true;
      } else {
         MainMenuScreen.Layout layout2 = this.layout();
         float centerX2 = (float)event.x() - layout2.centerX();
         float centerY2 = (float)event.y() - layout2.centerY();
         float distance = (float)Math.hypot(centerX2, centerY2);
         if (distance <= 15.0F && this.centerOpen <= 0.35F) {
            this.centerOpen = 1.0F;
            return true;
         }

         if (this.centerOpen > 0.35F && distance <= 57.0F) {
            if (distance <= 11.8F) {
               this.switchPress = 1.0F;
               this.queue(() -> {
                  TitleScreenMode.useVanilla();
                  this.minecraft.setScreen(new TitleScreen());
               });
            } else {
               switch (utilityAt(centerX2, centerY2)) {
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

   private void updateMotion(MainMenuScreen.Layout layout2, float delta, boolean interactive) {
      float centerX2 = this.mouseX - layout2.centerX();
      float centerY2 = this.mouseY - layout2.centerY();
      float distance = (float)Math.hypot(centerX2, centerY2);
      float centerOpen2 = this.centerOpen > 0.08F ? 61.0F : 21.0F;
      boolean centerHovered = interactive && distance <= centerOpen2;
      this.centerOpen = approach(this.centerOpen, centerHovered ? 1.0F : 0.0F, delta, 10.0F);
      boolean overUtility = interactive && this.centerOpen > 0.18F && distance <= 61.0F;
      boolean overSwitch = overUtility && distance <= 11.8F;
      int utilityAt2 = utilityAt(centerX2, centerY2);
      this.switchHover = approach(this.switchHover, overSwitch ? 1.0F : 0.0F, delta, 14.0F);
      this.quitHover = approach(
         this.quitHover, overUtility && !overSwitch && utilityAt2 == 1 ? 1.0F : 0.0F, delta, 14.0F
      );
      this.settingsHover = approach(
         this.settingsHover, overUtility && !overSwitch && utilityAt2 == 0 ? 1.0F : 0.0F, delta, 14.0F
      );
      this.altHover = approach(
         this.altHover, overUtility && !overSwitch && utilityAt2 == 2 ? 1.0F : 0.0F, delta, 14.0F
      );
      int sideAt2 = sideAt(layout2, this.mouseX, this.mouseY);
      this.singleHover = approach(
         this.singleHover, interactive && !overUtility && sideAt2 < 0 ? 1.0F : 0.0F, delta, 8.0F
      );
      this.multiHover = approach(
         this.multiHover, interactive && !overUtility && sideAt2 >= 0 ? 1.0F : 0.0F, delta, 8.0F
      );
      this.singlePress = approach(this.singlePress, 0.0F, delta, 20.0F);
      this.multiPress = approach(this.multiPress, 0.0F, delta, 20.0F);
      this.quitPress = approach(this.quitPress, 0.0F, delta, 20.0F);
      this.settingsPress = approach(this.settingsPress, 0.0F, delta, 20.0F);
      this.altPress = approach(this.altPress, 0.0F, delta, 20.0F);
      this.switchPress = approach(this.switchPress, 0.0F, delta, 20.0F);
   }

   private static int utilityAt(float offsetX, float offsetY) {
      float angle = (float)Math.toDegrees(Math.atan2(offsetY, offsetX));
      if (angle < 0.0F) {
         angle += 360.0F;
      }

      if (angle >= 90.0F && angle < 210.0F) {
         return 1;
      } else {
         return angle >= 210.0F && angle < 330.0F ? 2 : 0;
      }
   }

   private static int sideAt(MainMenuScreen.Layout layout2, float pointX, float pointY) {
      float centerX2 = pointX - layout2.centerX();
      float centerY2 = pointY - layout2.centerY();
      double angle = Math.toRadians(8.0);
      float projection = (float)(Math.cos(angle) * centerX2 + Math.sin(angle) * centerY2);
      return projection < 0.0F ? -1 : 1;
   }

   private void queue(Runnable action) {
      this.pendingAction = action;
      this.pendingActionAt = System.nanoTime();
   }

   public boolean keyPressed(KeyEvent keyEvent) {
      if (MenuThemes.isPrismHome()) {
         int key2 = keyEvent.key();
         if (key2 == 258 || key2 == 262 || key2 == 263 || key2 == 264 || key2 == 265) {
            int focusDelta = key2 == 263 ? -1 : (key2 == 265 ? -2 : (key2 == 264 ? 2 : 1));
            this.prismFocus = Math.floorMod(this.prismFocus + focusDelta, 7);
            return true;
         }

         if (key2 == 257 || key2 == 335 || key2 == 32) {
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
      float width2 = this.width * 0.5F;
      float height2 = this.height * 0.5F;
      float distance = (float)Math.hypot(this.width, this.height) + 8.0F;
      float width3 = this.width < 520
         ? this.width * 0.24F
         : Math.min(210.0F, this.width * 0.25F);
      return new MainMenuScreen.Layout(width2, height2, distance, width3, this.width - width3);
   }

   private float frameDelta(long now) {
      float delta = Math.min(
         0.05F, Math.max(0.0F, (float)(now - this.lastFrame) / 1e+09F)
      );
      this.lastFrame = now;
      return delta;
   }

   private MainMenuScreen.Entrance entrance(long now) {
      float elapsed = (float)(now - this.openedAt) / 1.0E9F;
      float easeOut2 = easeOut(stage(elapsed, 0.0F, 0.7F));
      float easeOut3 = easeOut(stage(elapsed, 0.58F, 0.28F));
      float easeOut4 = easeOut(stage(elapsed, 0.86F, 0.28F));
      float dotScale = easeOut3 < 1.0F ? lerp(0.18F, 1.55F, easeOut3) : lerp(1.55F, 1.0F, easeOut4);
      float easeOut5 = easeOut(stage(elapsed, 1.08F, 0.55F));
      float easeOut6 = easeOut(stage(elapsed, 1.34F, 0.4F));
      return new MainMenuScreen.Entrance(Math.max(0.7F, easeOut2), Math.max(0.65F, easeOut3), dotScale, Math.max(0.75F, easeOut5), Math.max(0.9F, easeOut6), true, elapsed >= 1.74F);
   }

   private boolean entranceReady(long now) {
      return this.entrancePlayed || (float)(now - this.openedAt) / 1e+09F >= 1.5860001F;
   }

   private static float stage(float time, float start, float duration) {
      return clamp((time - start) / duration, 0.0F, 1.0F);
   }

   private static float easeOut(float progress) {
      float inverse = 1.0F - clamp(progress, 0.0F, 1.0F);
      return 1.0F - inverse * inverse * inverse;
   }

   private static float approach(float current, float target, float deltaTime, float speed) {
      return current + (target - current) * (1.0F - (float)Math.exp(-speed * deltaTime));
   }

   private static float smooth(float progress) {
      float clamped = clamp(progress, 0.0F, 1.0F);
      return clamped * clamped * (3.0F - 2.0F * clamped);
   }

   private static float lerp(float from, float to, float t) {
      return from + (to - from) * t;
   }

   private static int mix(int fromColor, int toColor, float progress) {
      float clamped = clamp(progress, 0.0F, 1.0F);
      int alpha = Math.round((fromColor >>> 24 & 0xFF) + ((toColor >>> 24 & 0xFF) - (fromColor >>> 24 & 0xFF)) * clamped);
      int red = Math.round((fromColor >>> 16 & 0xFF) + ((toColor >>> 16 & 0xFF) - (fromColor >>> 16 & 0xFF)) * clamped);
      int green = Math.round((fromColor >>> 8 & 0xFF) + ((toColor >>> 8 & 0xFF) - (fromColor >>> 8 & 0xFF)) * clamped);
      int blue = Math.round((fromColor & 0xFF) + ((toColor & 0xFF) - (fromColor & 0xFF)) * clamped);
      return UiTheme.argb(alpha, red, green, blue);
   }

   private static int alpha(int color, float opacity) {
      int alphaChannel = color >>> 24;
      return UiTheme.withAlpha(color, Math.round(alphaChannel * clamp(opacity, 0.0F, 1.0F)));
   }

   private static float clamp(float num, float min2, float max2) {
      return Math.max(min2, Math.min(max2, num));
   }

   private static String cleanVersion() {
      return "26.1".replaceFirst("^[vV]", "");
   }

   private void drawSilk(Canvas canvas, MainMenuScreen.Layout layout2, long now) {
      float waveHeight = Math.min(this.height * 0.27F, 72.0F);
      float waveCenterY = EvelynUiPolicy.TOUCH ? this.height * 0.18F : (float)Math.sin(now % 12000000000L / 1.2E10 * Math.PI * 2.0) * this.height * 0.28F;
      int save2 = canvas.save();

      try {
         canvas.translate(layout2.centerX(), layout2.centerY());
         canvas.rotate(8.0F);

         for (int index = 3; index > 0; index--) {
            LINE_PAINT.setStrokeWidth(index * 1.25F).setColor(UiTheme.withAlpha(UiTheme.accent(), 9 + (3 - index) * 9));
            canvas.drawLine(-index * 0.6F, waveCenterY - waveHeight * (1.0F - 0.14F * index), -index * 0.6F, waveCenterY + waveHeight * (1.0F - 0.14F * index), LINE_PAINT);
         }
      } finally {
         canvas.restoreToCount(save2);
      }
   }

   private void prismOpen(int index) {
      switch (index) {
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
