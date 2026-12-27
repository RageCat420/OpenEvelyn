package Evelyn.visual.ui.hud;

import Evelyn.visual.event.events.Render2DEvent;
import Evelyn.visual.manager.FriendManager;
import Evelyn.visual.render.SkijaUi;
import Evelyn.visual.setting.settings.BooleanSetting;
import Evelyn.visual.setting.settings.DoubleSetting;
import Evelyn.visual.setting.settings.EnumSetting;
import Evelyn.visual.ui.UiTheme;
import io.github.humbleui.skija.Canvas;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;

public final class RadarHUD extends EpsilonHudModule {
   public static final RadarHUD INSTANCE = new RadarHUD();
   public final DoubleSetting scale = this.add(
      new DoubleSetting(
         "Scale",
         1.0,
         0.65,
         1.8,
         0.05
      )
   );
   public final DoubleSetting radarRange = this.add(
      new DoubleSetting(
         "Range",
         64.0,
         8.0,
         192.0,
         4.0
      )
   );
   public final EnumSetting<RadarHUD.Filter> filter = this.add(new EnumSetting<>("Filter", RadarHUD.Filter.All));
   public final BooleanSetting rotateFacing = this.add(new BooleanSetting("Rotate With Facing", true));

   private RadarHUD() {
      super("Radar HUD", 880, 170, 88.0F, 88.0F);
   }

   @Override
   protected void renderHud(Render2DEvent event) {
      if (!this.noPlayer()) {
         float scaleValue = this.scale.get().floatValue();
         float radarSize = 88.0F * scaleValue;
         float panelX = this.renderX(event, radarSize);
         float panelY = this.renderY(event, radarSize);
         float centerX = panelX + radarSize * 0.5F;
         float centerY = panelY + radarSize * 0.5F;
         float radarRadius = radarSize * 0.5F - 7.0F * scaleValue;
         this.updateBounds(radarSize, radarSize);
         Canvas canvas2 = event.canvas();
         HudRenderUtil.panel(canvas2, panelX, panelY, radarSize, radarSize, 170);
         SkijaUi.fill(
            canvas2,
            panelX + 6.0F * scaleValue,
            centerY,
            radarSize - 12.0F * scaleValue,
            Math.max(1.0F, 0.6F * scaleValue),
            UiTheme.withAlpha(UiTheme.BORDER, 120)
         );
         SkijaUi.fill(
            canvas2,
            centerX,
            panelY + 6.0F * scaleValue,
            Math.max(1.0F, 0.6F * scaleValue),
            radarSize - 12.0F * scaleValue,
            UiTheme.withAlpha(UiTheme.BORDER, 120)
         );
         drawCircle(canvas2, centerX, centerY, radarRadius * 0.5F, UiTheme.withAlpha(UiTheme.BORDER, 95));
         drawCircle(
            canvas2,
            centerX,
            centerY,
            Math.max(0.0F, radarRadius * 0.5F - 1.0F * scaleValue),
            UiTheme.withAlpha(UiTheme.SURFACE, 168)
         );
         double rotateFacing2 = this.rotateFacing.get() ? Math.toRadians(this.mc.player.getYRot()) : 0.0;
         double radarRange2 = this.radarRange.get();

         for (Entity entity : this.mc.level.entitiesForRendering()) {
            if (entity != this.mc.player && this.include(entity)) {
               double x = entity.getX() - this.mc.player.getX();
               double z = entity.getZ() - this.mc.player.getZ();
               double distance = Math.hypot(x, z);
               if (!(distance > radarRange2)) {
                  double n2 = Math.atan2(z, x) - rotateFacing2 - 1.5707963267948966;
                  float blipDistance = (float)Math.min(1.0, distance / radarRange2)
                     * (radarRadius - 3.0F * scaleValue);
                  float blipX = centerX + (float)Math.sin(n2) * blipDistance;
                  float blipY = centerY - (float)Math.cos(n2) * blipDistance;
                  drawCircle(canvas2, blipX, blipY, 2.0F * scaleValue, this.entityColor(entity));
               }
            }
         }

         drawCircle(canvas2, centerX, centerY, 2.2F * scaleValue, UiTheme.accent());
         SkijaUi.fill(
            canvas2,
            centerX - 1.0F * scaleValue,
            centerY - 6.0F * scaleValue,
            2.0F * scaleValue,
            5.0F * scaleValue,
            UiTheme.accent()
         );
      }
   }

   private boolean include(Entity entity) {
      return switch ((RadarHUD.Filter)this.filter.get()) {
         case Players -> entity instanceof Player;
         case Mobs -> entity instanceof Monster;
         case Animals -> entity instanceof Animal;
         case All -> entity instanceof Player || entity instanceof Monster || entity instanceof Animal;
      };
   }

   private int entityColor(Entity entity) {
      if (entity instanceof Player targetPlayer && FriendManager.INSTANCE.isFriend(targetPlayer)) {
         return UiTheme.SUCCESS;
      } else if (entity instanceof Monster) {
         return UiTheme.DANGER;
      } else {
         return entity instanceof Animal ? UiTheme.WARNING : UiTheme.INFO;
      }
   }

   private static void drawCircle(Canvas canvas, float x, float y, float radius, int segments) {
      if (!(radius <= 0.0F)) {
         SkijaUi.rounded(canvas, x - radius, y - radius, radius * 2.0F, radius * 2.0F, radius, segments);
      }
   }

   @Override
   public int editorColor() {
      return UiTheme.INFO;
   }

   @Override
   public String getInfo() {
      return this.filter.get().name();
   }

   public enum Filter {
      Players,
      Mobs,
      Animals,
      All;
   }
}
