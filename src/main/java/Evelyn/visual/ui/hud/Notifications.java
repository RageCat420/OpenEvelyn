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
      float var17 = Math.min(184.0F * scalePercentValue, event.width() - 12.0F);
      float var4 = 30.0F * scalePercentValue;
      if (!(var17 < 92.0F) && !(event.height() < var4 + 12.0F)) {
         int var5 = Math.max(1, (int)((event.height() - 12.0F) / (var4 + 4.0F * scalePercentValue)));
         List list = NotificationManager.INSTANCE.visible(this.duration.get() + 220, Math.min(this.maxVisible.get(), var5));
         this.updateBounds(var17, var4);
         if (!list.isEmpty()) {
            float var7 = this.startX(event.width(), var17);
            float count = this.startY(event.height(), var4, list.size(), scalePercentValue);
            float var9 = this.stacksUpward() ? -1.0F : 1.0F;
            long var10 = System.currentTimeMillis();

            for (int index = 0; index < list.size(); index++) {
               NotificationManager.Entry entry = (NotificationManager.Entry)list.get(index);
               float var14 = count + index * (var4 + 4.0F * scalePercentValue) * var9;
               float var15 = this.animationProgress(entry, var10);
               if (!(var15 <= 0.01F)) {
                  this.drawEntry(event, entry, var7, var14, var17, var4, scalePercentValue, var15, var10);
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

   private float animationProgress(NotificationManager.Entry entry, long var2) {
      long var4 = Math.max(0L, var2 - entry.visibleAt());
      if (var4 < 190L) {
         return (float)var4 / 190.0F;
      } else {
         return var4 <= this.duration.get().intValue()
            ? 1.0F
            : 1.0F
               - Math.min(1.0F, (float)(var4 - this.duration.get().intValue()) / 220.0F);
      }
   }

   private float startX(float var1, float var2) {
      return switch ((Notifications.Position)this.position.get()) {
         case TOP_CENTER -> (var1 - var2) * 0.5F;
         case TOP_RIGHT, BOTTOM_RIGHT -> var1 - var2 - 6.0F;
         case TOP_LEFT, BOTTOM_LEFT -> 6.0F;
         case CUSTOM -> HudRenderUtil.normalizedPosition(this.xPosition, var1, var2);
      };
   }

   private float startY(float var1, float var2, int var3, float var4) {
      return switch ((Notifications.Position)this.position.get()) {
         case TOP_CENTER, TOP_RIGHT, TOP_LEFT -> 6.0F;
         case BOTTOM_RIGHT, BOTTOM_LEFT -> var1 - var2 - 6.0F;
         case CUSTOM -> {
            float var5 = HudRenderUtil.normalizedPosition(this.yPosition, var1, var2);
            float var6 = (var3 - 1) * (var2 + 4.0F * var4);
            yield this.stacksUpward()
               ? HudRenderUtil.clamp(var5, 6.0F + var6, var1 - var2 - 6.0F)
               : HudRenderUtil.clamp(
                  var5, 6.0F, Math.max(6.0F, var1 - var2 - 6.0F - var6)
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

   private static float ease(float var0) {
      float var1 = HudRenderUtil.clamp(var0, 0.0F, 1.0F);
      return 1.0F - (float)Math.pow(1.0F - var1, 3.0);
   }

   private static int withAlpha(int var0, int var1) {
      return Math.max(0, Math.min(255, var1)) << 24 | var0 & 16777215;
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
