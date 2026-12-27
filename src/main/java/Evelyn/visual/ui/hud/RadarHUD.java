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
         float var3 = 88.0F * scaleValue;
         float var4 = this.renderX(event, var3);
         float var5 = this.renderY(event, var3);
         float var6 = var4 + var3 * 0.5F;
         float var7 = var5 + var3 * 0.5F;
         float var8 = var3 * 0.5F - 7.0F * scaleValue;
         this.updateBounds(var3, var3);
         Canvas canvas2 = event.canvas();
         HudRenderUtil.panel(canvas2, var4, var5, var3, var3, 170);
         SkijaUi.fill(
            canvas2,
            var4 + 6.0F * scaleValue,
            var7,
            var3 - 12.0F * scaleValue,
            Math.max(1.0F, 0.6F * scaleValue),
            UiTheme.withAlpha(UiTheme.BORDER, 120)
         );
         SkijaUi.fill(
            canvas2,
            var6,
            var5 + 6.0F * scaleValue,
            Math.max(1.0F, 0.6F * scaleValue),
            var3 - 12.0F * scaleValue,
            UiTheme.withAlpha(UiTheme.BORDER, 120)
         );
         drawCircle(canvas2, var6, var7, var8 * 0.5F, UiTheme.withAlpha(UiTheme.BORDER, 95));
         drawCircle(
            canvas2,
            var6,
            var7,
            Math.max(0.0F, var8 * 0.5F - 1.0F * scaleValue),
            UiTheme.withAlpha(UiTheme.SURFACE, 168)
         );
         double var10 = this.rotateFacing.get() ? Math.toRadians(this.mc.player.getYRot()) : 0.0;
         double var12 = this.radarRange.get();

         for (Entity entity : this.mc.level.entitiesForRendering()) {
            if (entity != this.mc.player && this.include(entity)) {
               double var16 = entity.getX() - this.mc.player.getX();
               double var18 = entity.getZ() - this.mc.player.getZ();
               double var20 = Math.hypot(var16, var18);
               if (!(var20 > var12)) {
                  double var22 = Math.atan2(var18, var16) - var10 - 1.5707963267948966;
                  float var24 = (float)Math.min(1.0, var20 / var12)
                     * (var8 - 3.0F * scaleValue);
                  float var25 = var6 + (float)Math.sin(var22) * var24;
                  float var26 = var7 - (float)Math.cos(var22) * var24;
                  drawCircle(canvas2, var25, var26, 2.0F * scaleValue, this.entityColor(entity));
               }
            }
         }

         drawCircle(canvas2, var6, var7, 2.2F * scaleValue, UiTheme.accent());
         SkijaUi.fill(
            canvas2,
            var6 - 1.0F * scaleValue,
            var7 - 6.0F * scaleValue,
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

   private static void drawCircle(Canvas canvas, float var1, float var2, float var3, int var4) {
      if (!(var3 <= 0.0F)) {
         SkijaUi.rounded(canvas, var1 - var3, var2 - var3, var3 * 2.0F, var3 * 2.0F, var3, var4);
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
