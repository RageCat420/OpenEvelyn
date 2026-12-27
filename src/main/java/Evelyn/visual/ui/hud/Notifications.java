package Evelyn.visual.ui.hud;

import Evelyn.visual.event.events.Render2DEvent;
import Evelyn.visual.module.Category;
import Evelyn.visual.notification.NotificationManager;
import Evelyn.visual.render.SkijaUi;
import Evelyn.visual.setting.settings.BooleanSetting;
import Evelyn.visual.setting.settings.EnumSetting;
import Evelyn.visual.setting.settings.IntSetting;
import Evelyn.visual.ui.EvelynUiPolicy;
import Evelyn.visual.ui.UiTheme;
import Evelyn.visual.ui.clickgui.PopClickGuiScreen;
import java.util.List;
import net.minecraft.client.Minecraft;

public final class Notifications extends EpsilonHudModule {
   public static final Notifications INSTANCE = new Notifications();
   private static final float BASE_WIDTH = 184.0F;
   private static final float BASE_HEIGHT = 30.0F;
   private static final float GAP = 4.0F;
   private static final int EXIT_TIME = 220;
   public final BooleanSetting moduleState = this.add(new BooleanSetting("Module State", true));
   public final BooleanSetting moduleActions = this.add(new BooleanSetting("Module Actions", true));
   public final IntSetting duration = this.add(new IntSetting("Display Time", 2000, 500, 5000, 100));
   public final IntSetting maxVisible = this.add(new IntSetting("Max Visible", 4, 1, 6, 1));
   public final EnumSetting<Notifications.Position> position = this.add(new EnumSetting<>("Position", Notifications.Position.TOP_CENTER));
   public final IntSetting scalePercent = this.add(new IntSetting("Scale", 100, 60, 160, 5));

   private Notifications() {
      super("Notifications", Category.HUD, 500, 0, 184.0F, 30.0F);
      this.setEnabled(true);
   }

   @Override
   protected void onDisable() {
      NotificationManager.INSTANCE.clear();
   }

   @Override
   protected void renderHud(Render2DEvent event) {
      if (EvelynUiPolicy.TOUCH) {
         NotificationManager.INSTANCE.beginMenuFrame(Minecraft.getInstance().screen instanceof PopClickGuiScreen popClickGuiScreen ? popClickGuiScreen : null);
      }

      float scalePercentValue = this.scalePercent.get().intValue() / 100.0F;
      float panelWidth = Math.min(184.0F * scalePercentValue, event.width() - 12.0F);
      float panelHeight = 30.0F * scalePercentValue;
      if (!(panelWidth < 92.0F) && !(event.height() < panelHeight + 12.0F)) {
         int capacity = Math.max(1, (int)((event.height() - 12.0F) / (panelHeight + 4.0F * scalePercentValue)));
         List list = NotificationManager.INSTANCE.visible(this.duration.get() + 220, Math.min(this.maxVisible.get(), capacity));
         this.updateBounds(panelWidth, panelHeight);
         if (!list.isEmpty()) {
            float baseX = this.startX(event.width(), panelWidth);
            float count = this.startY(event.height(), panelHeight, list.size(), scalePercentValue);
            float direction = this.stacksUpward() ? -1.0F : 1.0F;
            long now = System.currentTimeMillis();

            for (int index = 0; index < list.size(); index++) {
               NotificationManager.Entry entry = (NotificationManager.Entry)list.get(index);
               float entryY = count + index * (panelHeight + 4.0F * scalePercentValue) * direction;
               float progress = this.animationProgress(entry, now);
               if (!(progress <= 0.01F)) {
                  this.drawEntry(event, entry, baseX, entryY, panelWidth, panelHeight, scalePercentValue, progress, now);
               }
            }
         }
      }
   }

   private void drawEntry(
      Render2DEvent event,
      NotificationManager.Entry entry,
      float baseX,
      float baseY,
      float width,
      float height,
      float scale,
      float progress,
      long now
   ) {
      float slide = (1.0F - ease(progress)) * (width + 10.0F);
      float x = this.docksLeft() ? baseX - slide : baseX + slide;
      if (EvelynUiPolicy.TOUCH) {
         NotificationManager.INSTANCE.menuBounds(entry, x, baseY, width, height);
      }

      int alpha = Math.round(255.0F * progress);
      int accent = withAlpha(entry.type().color(), alpha);
      HudRenderUtil.panel(event.canvas(), x, baseY, width, height, Math.round(184.0F * progress));
      SkijaUi.fill(event.canvas(), x + 4.0F * scale, baseY + 5.0F * scale, 2.0F * scale, height - 10.0F * scale, accent);
      String icon = switch (entry.type()) {
         case SUCCESS -> "+";
         case ERROR -> "x";
         case WARNING -> "!";
         case INFO -> "i";
      };
      float iconSize = 7.6F * scale;
      float iconWidth = SkijaUi.boldTextWidth(icon, iconSize);
      SkijaUi.boldText(event.canvas(), icon, x + 10.0F * scale - iconWidth * 0.5F, baseY, height, accent, iconSize);
      float textX = x + 17.0F * scale;
      float textWidth = width - 23.0F * scale;
      String title = HudRenderUtil.fit(entry.title(), textWidth, 7.8F * scale, true);
      String message = HudRenderUtil.fit(entry.message(), textWidth, 6.7F * scale, false);
      float textY = baseY + (height - 22.0F * scale) * 0.5F;
      SkijaUi.boldText(event.canvas(), title, textX, textY, 12.0F * scale, withAlpha(UiTheme.TEXT, alpha), 7.8F * scale);
      SkijaUi.text(
         event.canvas(),
         message,
         textX,
         textY + 12.0F * scale,
         10.0F * scale,
         withAlpha(UiTheme.TEXT_MUTED, Math.round(220.0F * progress)),
         6.7F * scale
      );
      float remaining = 1.0F
         - Math.min(1.0F, (float)Math.max(0L, now - entry.visibleAt()) / Math.max(1, this.duration.get()));
      SkijaUi.fill(
         event.canvas(),
         x + 5.0F * scale,
         baseY + height - 2.0F * scale,
         (width - 10.0F * scale) * remaining,
         Math.max(1.0F, scale),
         accent
      );
   }

   private float animationProgress(NotificationManager.Entry entry, long now) {
      long elapsed = Math.max(0L, now - entry.visibleAt());
      if (elapsed < 190L) {
         return (float)elapsed / 190.0F;
      } else {
         return elapsed <= this.duration.get().intValue()
            ? 1.0F
            : 1.0F
               - Math.min(1.0F, (float)(elapsed - this.duration.get().intValue()) / 220.0F);
      }
   }

   private float startX(float screenWidth, float panelWidth) {
      return switch ((Notifications.Position)this.position.get()) {
         case TOP_CENTER -> (screenWidth - panelWidth) * 0.5F;
         case TOP_RIGHT, BOTTOM_RIGHT -> screenWidth - panelWidth - 6.0F;
         case TOP_LEFT, BOTTOM_LEFT -> 6.0F;
         case CUSTOM -> HudRenderUtil.normalizedPosition(this.xPosition, screenWidth, panelWidth);
      };
   }

   private float startY(float screenHeight, float panelHeight, int count, float scale) {
      return switch ((Notifications.Position)this.position.get()) {
         case TOP_CENTER, TOP_RIGHT, TOP_LEFT -> 6.0F;
         case BOTTOM_RIGHT, BOTTOM_LEFT -> screenHeight - panelHeight - 6.0F;
         case CUSTOM -> {
            float baseY = HudRenderUtil.normalizedPosition(this.yPosition, screenHeight, panelHeight);
            float totalHeight = (count - 1) * (panelHeight + 4.0F * scale);
            yield this.stacksUpward()
               ? HudRenderUtil.clamp(baseY, 6.0F + totalHeight, screenHeight - panelHeight - 6.0F)
               : HudRenderUtil.clamp(
                  baseY, 6.0F, Math.max(6.0F, screenHeight - panelHeight - 6.0F - totalHeight)
               );
         }
      };
   }

   public void useCustomPosition() {
      this.position.set(Notifications.Position.CUSTOM);
   }

   private boolean stacksUpward() {
      return this.position.is(Notifications.Position.BOTTOM_LEFT)
         || this.position.is(Notifications.Position.BOTTOM_RIGHT)
         || this.position.is(Notifications.Position.CUSTOM) && this.yPosition.get() > 700;
   }

   private boolean docksLeft() {
      return this.position.is(Notifications.Position.TOP_LEFT)
         || this.position.is(Notifications.Position.BOTTOM_LEFT)
         || this.position.is(Notifications.Position.CUSTOM) && this.xPosition.get() < 500;
   }

   private static float ease(float progress) {
      float clamped = HudRenderUtil.clamp(progress, 0.0F, 1.0F);
      return 1.0F - (float)Math.pow(1.0F - clamped, 3.0);
   }

   private static int withAlpha(int color, int alpha) {
      return Math.max(0, Math.min(255, alpha)) << 24 | color & 16777215;
   }

   @Override
   public int editorColor() {
      return UiTheme.INFO;
   }

   public enum Position {
      TOP_CENTER,
      TOP_RIGHT,
      TOP_LEFT,
      BOTTOM_RIGHT,
      BOTTOM_LEFT,
      CUSTOM;
   }
}
