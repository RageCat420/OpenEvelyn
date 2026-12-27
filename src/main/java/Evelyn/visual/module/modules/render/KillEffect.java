package Evelyn.visual.module.modules.render;

import Evelyn.visual.event.Listen;
import Evelyn.visual.event.events.AttackEvent;
import Evelyn.visual.event.events.Render2DEvent;
import Evelyn.visual.event.events.RespawnEvent;
import Evelyn.visual.event.events.TickEvent;
import Evelyn.visual.module.Category;
import Evelyn.visual.module.Module;
import Evelyn.visual.render.SkijaUi;
import Evelyn.visual.setting.settings.BooleanSetting;
import Evelyn.visual.setting.settings.ButtonSetting;
import Evelyn.visual.setting.settings.ColorSetting;
import Evelyn.visual.setting.settings.DoubleSetting;
import Evelyn.visual.setting.settings.EnumSetting;
import Evelyn.visual.setting.settings.IntSetting;
import io.github.humbleui.skija.Canvas;
import io.github.humbleui.skija.Paint;
import io.github.humbleui.skija.PaintMode;
import io.github.humbleui.skija.Path;
import io.github.humbleui.types.Point;
import java.awt.Color;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class KillEffect extends Module {
   public static final KillEffect INSTANCE = new KillEffect();
   private static final int MAX_TRACKED_TARGETS = 32;
   private static final long ENTER_DURATION_NANOS = 220000000L;
   private static final long EXIT_DURATION_NANOS = 240000000L;
   private static final Paint PREVIEW_PAINT = new Paint().setAntiAlias(true);
   public final EnumSetting<KillEffect.Style> style = this.add(new EnumSetting<>("Style", KillEffect.Style.COMBO));
   public final EnumSetting<KillEffect.Targets> targets = this.add(new EnumSetting<>("Targets", KillEffect.Targets.PLAYERS));
   public final ColorSetting accent = this.add(new ColorSetting("Accent", new Color(87, 226, 255), false));
   public final DoubleSetting scale = this.add(
      new DoubleSetting(
         "Scale",
         1.0,
         0.5,
         2.0,
         0.05
      )
   );
   public final IntSetting yOffset = this.add(new IntSetting("Y Offset", 34, -160, 160, 2));
   public final DoubleSetting duration = this.add(
      new DoubleSetting(
         "Duration",
         1.8,
         0.6,
         4.0,
         0.1
      )
   );
   public final DoubleSetting confirmWindow = this.add(
      new DoubleSetting(
         "Confirm Window",
         6.0,
         1.0,
         12.0,
         0.5
      )
   );
   public final DoubleSetting comboWindow = this.add(
      new DoubleSetting(
         "Combo Window",
         4.0,
         1.0,
         10.0,
         0.5
      )
   );
   public final EnumSetting<KillEffect.KillSound> sound = this.add(new EnumSetting<>("Sound", KillEffect.KillSound.LEVEL_UP));
   public final DoubleSetting soundVolume = this.add(
      new DoubleSetting(
            "Sound Volume",
            0.75,
            0.1,
            1.0,
            0.05
         )
         .visibleWhen(() -> !this.sound.is(KillEffect.KillSound.NONE))
   );
   public final BooleanSetting targetName = this.add(new BooleanSetting("Target Name", true));
   public final BooleanSetting distance = this.add(new BooleanSetting("Distance", false));
   public final BooleanSetting glow = this.add(new BooleanSetting("Glow", true));
   public final IntSetting glowStrength = this.add(new IntSetting("Glow Strength", 5, 1, 10, 1).visibleWhen(this.glow::get));
   public final ButtonSetting preview = this.add(new ButtonSetting("Preview", this::showPreview));
   private final Map<UUID, KillEffect.TrackedTarget> trackedTargets = new LinkedHashMap<>();
   private Paint effectPaint;
   private long effectStartedNanos;
   private long lastKillNanos;
   private String victimName = "";
   private float victimDistance;
   private int comboCount;
   private int previewCombo;
   private boolean showing;

   private KillEffect() {
      super("Kill Effect", Category.RENDER);
   }

   @Override
   protected void onEnable() {
      this.effectPaint = new Paint().setAntiAlias(true);
      this.clearState();
   }

   @Override
   protected void onDisable() {
      this.clearState();
      if (this.effectPaint != null) {
         this.effectPaint.close();
         this.effectPaint = null;
      }
   }

   @Override
   public String getInfo() {
      return this.style.displayValue();
   }

   @Listen
   private void onAttack(AttackEvent event) {
      if (!this.noPlayer()
         && event.getAttacker() == this.mc.player
         && event.getTarget() instanceof LivingEntity target
         && target != this.mc.player
         && target.isAlive()) {
         if (!this.targets.is(KillEffect.Targets.PLAYERS) || target instanceof Player) {
            long now = System.nanoTime();
            KillEffect.TrackedTarget tracked = new KillEffect.TrackedTarget(target, now, displayName(target), this.mc.player.distanceTo(target));
            this.trackedTargets.remove(target.getUUID());
            this.trackedTargets.put(target.getUUID(), tracked);
            this.trimTrackedTargets();
         }
      }
   }

   @Listen
   private void onTick(TickEvent.Post event) {
      if (this.noPlayer()) {
         this.trackedTargets.clear();
      } else {
         long now = System.nanoTime();
         long confirmationNanos = secondsToNanos(this.confirmWindow.get());
         Iterator<KillEffect.TrackedTarget> iterator = this.trackedTargets.values().iterator();

         while (iterator.hasNext()) {
            KillEffect.TrackedTarget tracked = iterator.next();
            LivingEntity target = tracked.entity();
            if (target.level() != this.mc.level || now - tracked.attackedAtNanos() > confirmationNanos) {
               iterator.remove();
            } else if (target.isDeadOrDying() || target.getHealth() <= 0.0F) {
               iterator.remove();
               this.confirmKill(tracked, now);
            }
         }
      }
   }

   @Listen
   private void onRespawn(RespawnEvent event) {
      this.clearState();
   }

   @Listen
   private void onRender2D(Render2DEvent event) {
      if (this.showing && this.effectPaint != null) {
         long now = System.nanoTime();
         long displayNanos = secondsToNanos(this.duration.get());
         long elapsedNanos = now - this.effectStartedNanos;
         if (elapsedNanos >= 0L && elapsedNanos < displayNanos) {
            float elapsed = (float)elapsedNanos / (float)displayNanos;
            float enter = easeOutCubic(clamp((float)elapsedNanos / 2.2e+08F));
            float remainingExit = clamp((float)(displayNanos - elapsedNanos) / 2.4e+08F);
            float alpha = enter * smoothStep(remainingExit);
            float popScale = lerp(1.58F, 1.0F, enter)
               * lerp(0.94F, 1.0F, remainingExit);
            float renderScale = this.scale.get().floatValue() * popScale;
            float centerX = event.width() * 0.5F;
            float centerY = event.height() * 0.5F
               + this.yOffset.get().intValue()
               + (1.0F - enter) * 9.0F;
            int color = withAlpha(this.accent.argb(), alpha);
            Canvas canvas = event.canvas();
            int save = canvas.save();
            canvas.translate(centerX, centerY);
            canvas.scale(renderScale, renderScale);

            try {
               Runnable drawing = () -> this.drawStyle(
                  canvas, color, alpha, 1.0F - elapsed, this.comboCount, this.victimName, this.victimDistance
               );
               if (this.glow.get() && alpha > 0.02F) {
                  SkijaUi.glowLayer(
                     canvas,
                     -112.0F,
                     -42.0F,
                     224.0F,
                     102.0F,
                     8.0F,
                     this.glowStrength.get(),
                     drawing
                  );
               }

               drawing.run();
            } finally {
               canvas.restoreToCount(save);
            }
         } else {
            this.showing = false;
         }
      }
   }

   public void renderPreview(Canvas canvas, float x, float y, float width, float height) {
      if (canvas != null && !(width <= 1.0F) && !(height <= 1.0F)) {
         float contentWidth = this.style.is(KillEffect.Style.MINIMAL) ? 200.0F : 112.0F;
         float contentHeight = this.style.is(KillEffect.Style.MINIMAL) ? 44.0F : 72.0F;
         float fitScale = Math.min(
            Math.max(0.1F, width - 16.0F) / contentWidth,
            Math.max(0.1F, height - 16.0F) / contentHeight
         );
         float scaleProgress = clamp((this.scale.get().floatValue() - 0.5F) / 1.5F);
         float previewScale = Math.max(
            0.12F, fitScale * lerp(0.58F, 1.0F, scaleProgress)
         );
         int color = this.accent.argb();
         int save = canvas.save();
         canvas.translate(x + width * 0.5F, y + height * 0.46F);
         canvas.scale(previewScale, previewScale);

         try {
            Runnable drawing = () -> this.drawStyle(
               canvas, color, 1.0F, 0.68F, 3, "Preview Target", 12.4F
            );
            if (this.glow.get()) {
               SkijaUi.glowLayer(
                  canvas,
                  -112.0F,
                  -42.0F,
                  224.0F,
                  102.0F,
                  8.0F,
                  this.glowStrength.get(),
                  drawing
               );
            }

            drawing.run();
         } finally {
            canvas.restoreToCount(save);
         }
      }
   }

   private void confirmKill(KillEffect.TrackedTarget tracked, long now) {
      long comboNanos = secondsToNanos(this.comboWindow.get());
      this.comboCount = this.lastKillNanos != 0L && now - this.lastKillNanos <= comboNanos ? this.comboCount + 1 : 1;
      this.lastKillNanos = now;
      this.showEffect(tracked.name(), tracked.distance(), now);
   }

   private void showPreview() {
      this.previewCombo = this.previewCombo % 6 + 1;
      this.comboCount = this.previewCombo;
      this.showEffect("Preview Target", 12.4F, System.nanoTime());
   }

   private void showEffect(String name, float targetDistance, long now) {
      this.victimName = ellipsize(name, 24);
      this.victimDistance = targetDistance;
      this.effectStartedNanos = now;
      this.showing = true;
      this.playSelectedSound();
   }

   private void playSelectedSound() {
      SoundEvent event = switch ((KillEffect.KillSound)this.sound.get()) {
         case NONE -> null;
         case CRITICAL -> SoundEvents.PLAYER_ATTACK_CRIT;
         case LEVEL_UP -> SoundEvents.PLAYER_LEVELUP;
         case TOTEM -> SoundEvents.TOTEM_USE;
         case CHALLENGE -> SoundEvents.UI_TOAST_CHALLENGE_COMPLETE;
         case PLING -> (SoundEvent)SoundEvents.NOTE_BLOCK_PLING.value();
         case ANVIL -> SoundEvents.ANVIL_LAND;
         case THUNDER -> SoundEvents.LIGHTNING_BOLT_THUNDER;
      };
      if (event != null) {
         this.mc.getSoundManager().play(SimpleSoundInstance.forUI(event, 1.0F, this.soundVolume.get().floatValue()));
      }
   }

   private void drawStyle(Canvas canvas, int color, float alpha, float progress, int displayedCombo, String displayedName, float displayedDistance) {
      switch ((KillEffect.Style)this.style.get()) {
         case COMBO:
            this.drawCombo(canvas, color, alpha, progress, displayedCombo, displayedName, displayedDistance);
            break;
         case BADGE:
            this.drawBadge(canvas, color, alpha, progress, displayedCombo, displayedName, displayedDistance);
            break;
         case MINIMAL:
            this.drawMinimal(canvas, color, alpha, progress, displayedCombo, displayedName, displayedDistance);
      }
   }

   private void drawCombo(Canvas canvas, int color, float alpha, float progress, int displayedCombo, String displayedName, float displayedDistance) {
      int dim = withAlpha(-1, alpha * 0.18F);
      int white = withAlpha(-1, alpha);
      this.strokeCircle(canvas, 0.0F, 0.0F, 22.0F, 1.1F, dim);
      this.strokeArc(
         canvas,
         0.0F,
         0.0F,
         22.0F,
         -90.0F,
         360.0F * clamp(progress),
         2.0F,
         color
      );
      this.drawDiamond(
         canvas,
         0.0F,
         0.0F,
         15.5F,
         1.1F,
         withAlpha(color, alpha * 0.72F)
      );
      this.drawSkull(canvas, 0.0F, -0.5F, color, alpha);

      for (int i = 0; i < 5; i++) {
         float x = (i - 2) * 6.0F;
         int pipColor = i < Math.min(displayedCombo, 5) ? color : dim;
         this.fillCircle(canvas, x, 27.0F, 1.35F, pipColor);
      }

      if (displayedCombo > 5) {
         drawCenteredText(
            canvas, "+" + (displayedCombo - 5), 31.0F, 7.0F, color, 6.5F
         );
      }

      drawCenteredText(
         canvas, comboLabel(displayedCombo), 34.0F, 10.0F, white, 8.5F
      );
      this.drawTargetLine(canvas, 45.0F, alpha, displayedName, displayedDistance);
   }

   private void drawBadge(Canvas canvas, int color, float alpha, float progress, int displayedCombo, String displayedName, float displayedDistance) {
      int dim = withAlpha(-1, alpha * 0.2F);
      int white = withAlpha(-1, alpha);
      Point[] shield = new Point[]{
         new Point(0.0F, -22.0F),
         new Point(19.0F, -10.0F),
         new Point(14.0F, 14.0F),
         new Point(0.0F, 24.0F),
         new Point(-14.0F, 14.0F),
         new Point(-19.0F, -10.0F)
      };
      this.drawPolygon(canvas, shield, false, 1.2F, dim);
      this.drawSkull(canvas, 0.0F, -1.0F, color, alpha);
      float sweep = 22.0F * clamp(progress);

      for (int side : new int[]{-1, 1}) {
         for (int i = 0; i < Math.min(displayedCombo, 4); i++) {
            float inset = i * 5.0F;
            SkijaUi.line(
               canvas,
               side * (27.0F + inset),
               -sweep * 0.45F,
               side * (31.0F + inset),
               0.0F,
               1.5F,
               color
            );
            SkijaUi.line(
               canvas,
               side * (31.0F + inset),
               0.0F,
               side * (27.0F + inset),
               sweep * 0.45F,
               1.5F,
               color
            );
         }
      }

      drawCenteredText(
         canvas, comboLabel(displayedCombo), 30.0F, 10.0F, white, 8.5F
      );
      this.drawTargetLine(canvas, 41.0F, alpha, displayedName, displayedDistance);
   }

   private void drawMinimal(Canvas canvas, int color, float alpha, float progress, int displayedCombo, String displayedName, float displayedDistance) {
      String title = comboLabel(displayedCombo);
      String detail = this.targetLine(displayedName, displayedDistance);
      float titleWidth = SkijaUi.textWidth(title, 8.5F);
      float detailWidth = detail.isEmpty() ? 0.0F : SkijaUi.textWidthWithFallback(detail, 7.0F);
      float width = Math.max(
         92.0F, Math.min(200.0F, Math.max(titleWidth, detailWidth) + 52.0F)
      );
      float height = detail.isEmpty() ? 28.0F : 37.0F;
      float left = -width * 0.5F;
      float top = -height * 0.5F;
      SkijaUi.rounded(canvas, left, top, width, height, 5.0F, withAlpha(-435548652, alpha));
      SkijaUi.rounded(canvas, left, top, 3.0F, height * clamp(progress), 1.5F, color);
      this.drawSkull(canvas, left + 19.0F, 0.0F, color, alpha);
      SkijaUi.text(
         canvas,
         title,
         left + 37.0F,
         top + 5.0F,
         10.0F,
         withAlpha(-1, alpha),
         8.5F
      );
      if (!detail.isEmpty()) {
         SkijaUi.textWithFallback(
            canvas,
            detail,
            left + 37.0F,
            top + 18.0F,
            10.0F,
            withAlpha(-4603444, alpha),
            7.0F
         );
      }
   }

   private void drawSkull(Canvas canvas, float centerX, float centerY, int color, float alpha) {
      int cutout = withAlpha(-15723236, alpha);
      this.fillCircle(canvas, centerX, centerY - 2.5F, 7.7F, color);
      SkijaUi.rounded(
         canvas,
         centerX - 5.4F,
         centerY + 2.0F,
         10.8F,
         6.0F,
         2.0F,
         color
      );
      SkijaUi.rounded(
         canvas,
         centerX - 4.8F,
         centerY - 4.5F,
         3.0F,
         2.4F,
         0.8F,
         cutout
      );
      SkijaUi.rounded(
         canvas,
         centerX + 1.8F,
         centerY - 4.5F,
         3.0F,
         2.4F,
         0.8F,
         cutout
      );

      for (int i = -1; i <= 1; i++) {
         SkijaUi.fill(
            canvas,
            centerX + i * 3.0F - 0.55F,
            centerY + 4.0F,
            1.1F,
            4.0F,
            cutout
         );
      }
   }

   private void drawTargetLine(Canvas canvas, float top, float alpha, String displayedName, float displayedDistance) {
      String line = this.targetLine(displayedName, displayedDistance);
      if (!line.isEmpty()) {
         drawCenteredFallbackText(canvas, line, top, 9.0F, withAlpha(-2629912, alpha), 7.5F);
      }
   }

   private String targetLine(String displayedName, float displayedDistance) {
      if (!this.targetName.get() && !this.distance.get()) {
         return "";
      } else {
         String distanceText = String.format(Locale.ROOT, "%.1fm", displayedDistance);
         if (!this.targetName.get()) {
            return distanceText;
         } else {
            return this.distance.get() ? displayedName + "  " + distanceText : displayedName;
         }
      }
   }

   private static String comboLabel(int displayedCombo) {
      return switch (displayedCombo) {
         case 1 -> "ELIMINATED";
         case 2 -> "DOUBLE KILL";
         case 3 -> "TRIPLE KILL";
         case 4 -> "QUAD KILL";
         case 5 -> "PENTA KILL";
         default -> displayedCombo + " KILL CHAIN";
      };
   }

   private void strokeCircle(Canvas canvas, float x, float y, float radius, float thickness, int color) {
      Paint paint = this.renderPaint();
      paint.setMode(PaintMode.STROKE).setStrokeWidth(thickness).setColor(color);
      canvas.drawCircle(x, y, radius, paint);
      paint.setMode(PaintMode.FILL).setStrokeWidth(1.0F);
   }

   private void strokeArc(Canvas canvas, float x, float y, float radius, float start, float sweep, float thickness, int color) {
      Paint paint = this.renderPaint();
      paint.setMode(PaintMode.STROKE).setStrokeWidth(thickness).setColor(color);
      canvas.drawArc(x - radius, y - radius, x + radius, y + radius, start, sweep, false, paint);
      paint.setMode(PaintMode.FILL).setStrokeWidth(1.0F);
   }

   private void fillCircle(Canvas canvas, float x, float y, float radius, int color) {
      Paint paint = this.renderPaint();
      paint.setMode(PaintMode.FILL).setColor(color);
      canvas.drawCircle(x, y, radius, paint);
   }

   private void drawDiamond(Canvas canvas, float x, float y, float radius, float thickness, int color) {
      Point[] points = new Point[]{new Point(x, y - radius), new Point(x + radius, y), new Point(x, y + radius), new Point(x - radius, y)};
      this.drawPolygon(canvas, points, false, thickness, color);
   }

   private void drawPolygon(Canvas canvas, Point[] points, boolean fill, float thickness, int color) {
      try {
         Path path = Path.makePolygon(points, true);

         try {
            Paint paint = this.renderPaint();
            paint.setMode(fill ? PaintMode.FILL : PaintMode.STROKE).setStrokeWidth(thickness).setColor(color);
            canvas.drawPath(path, paint);
         } catch (Throwable error) {
            if (path != null) {
               try {
                  path.close();
               } catch (Throwable error2) {
                  error.addSuppressed(error2);
               }
            }

            throw error;
         }

         if (path != null) {
            path.close();
         }
      } finally {
         this.renderPaint().setMode(PaintMode.FILL).setStrokeWidth(1.0F);
      }
   }

   private Paint renderPaint() {
      return this.effectPaint != null ? this.effectPaint : PREVIEW_PAINT;
   }

   private static void drawCenteredText(Canvas canvas, String text, float top, float height, int color, float size) {
      float width = SkijaUi.textWidth(text, size);
      SkijaUi.text(canvas, text, -width * 0.5F, top, height, color, size);
   }

   private static void drawCenteredFallbackText(Canvas canvas, String text, float top, float height, int color, float size) {
      float width = SkijaUi.textWidthWithFallback(text, size);
      SkijaUi.textWithFallback(canvas, text, -width * 0.5F, top, height, color, size);
   }

   private void trimTrackedTargets() {
      while (this.trackedTargets.size() > 32) {
         Iterator<UUID> iterator = this.trackedTargets.keySet().iterator();
         if (!iterator.hasNext()) {
            return;
         }

         iterator.next();
         iterator.remove();
      }
   }

   private void clearState() {
      this.trackedTargets.clear();
      this.showing = false;
      this.effectStartedNanos = 0L;
      this.lastKillNanos = 0L;
      this.victimName = "";
      this.victimDistance = 0.0F;
      this.comboCount = 0;
      this.previewCombo = 0;
   }

   private static String displayName(LivingEntity target) {
      String name = target.getDisplayName().getString();
      return name.isBlank() ? target.getName().getString() : name;
   }

   private static String ellipsize(String text, int maxCodePoints) {
      String safe = text == null ? "" : text.strip();
      int count = safe.codePointCount(0, safe.length());
      if (count <= maxCodePoints) {
         return safe;
      }

      int end = safe.offsetByCodePoints(0, Math.max(1, maxCodePoints - 3));
      return safe.substring(0, end) + "...";
   }

   private static long secondsToNanos(double seconds) {
      return (long)(seconds * 1e+09);
   }

   private static float easeOutCubic(float progress) {
      float remaining = 1.0F - clamp(progress);
      return 1.0F - remaining * remaining * remaining;
   }

   private static float smoothStep(float progress) {
      float clamped = clamp(progress);
      return clamped * clamped * (3.0F - 2.0F * clamped);
   }

   private static float lerp(float from, float to, float progress) {
      return from + (to - from) * progress;
   }

   private static float clamp(float input) {
      return Math.max(0.0F, Math.min(1.0F, input));
   }

   private static int withAlpha(int color, float alpha) {
      int baseAlpha = color >>> 24;
      int adjusted = Math.max(0, Math.min(255, Math.round(baseAlpha * clamp(alpha))));
      return adjusted << 24 | color & 16777215;
   }

   public enum KillSound {
      NONE,
      CRITICAL,
      LEVEL_UP,
      TOTEM,
      CHALLENGE,
      PLING,
      ANVIL,
      THUNDER;
   }

   public enum Style {
      COMBO,
      BADGE,
      MINIMAL;
   }

   public enum Targets {
      PLAYERS,
      ALL;
   }

   private record TrackedTarget(LivingEntity entity, long attackedAtNanos, String name, float distance) {
   }
}
