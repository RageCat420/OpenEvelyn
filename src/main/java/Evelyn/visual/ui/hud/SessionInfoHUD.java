package Evelyn.visual.ui.hud;

import Evelyn.visual.event.events.Render2DEvent;
import Evelyn.visual.module.Category;
import Evelyn.visual.render.SkijaRenderer;
import Evelyn.visual.render.SkijaUi;
import Evelyn.visual.setting.settings.BooleanSetting;
import Evelyn.visual.setting.settings.ColorSetting;
import Evelyn.visual.setting.settings.DoubleSetting;
import Evelyn.visual.setting.settings.EnumSetting;
import Evelyn.visual.setting.settings.IntSetting;
import Evelyn.visual.ui.UiTheme;
import io.github.humbleui.skija.Canvas;
import io.github.humbleui.skija.Paint;
import io.github.humbleui.skija.SamplingMode;
import io.github.humbleui.types.RRect;
import io.github.humbleui.types.Rect;
import java.awt.Color;
import java.util.Locale;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.resources.Identifier;

public final class SessionInfoHUD extends EpsilonHudModule {
   public static final SessionInfoHUD INSTANCE = new SessionInfoHUD();
   private static final Paint SKIN_PAINT = new Paint().setAntiAlias(false);
   public final DoubleSetting scale = this.add(
      new DoubleSetting(
         "Scale",
         1.0,
         0.65,
         1.8,
         0.05
      )
   );
   public final BooleanSetting showServerIp = this.add(new BooleanSetting("Show Server IP", false));
   public final BooleanSetting background = this.add(new BooleanSetting("Background", true));
   public final ColorSetting backgroundColor = this.add(
      new ColorSetting("Background Color", new Color(UiTheme.withAlpha(UiTheme.SURFACE, 208), true), true).visibleWhen(this.background::get)
   );
   public final BooleanSetting blur = this.add(new BooleanSetting("Blur", false));
   public final IntSetting blurStrength = this.add(new IntSetting("Blur Strength", 6, 1, 16, 1).visibleWhen(this.blur::get));
   public final BooleanSetting border = this.add(new BooleanSetting("Border", true));
   public final DoubleSetting borderWidth = this.add(
      new DoubleSetting(
            "Border Width",
            1.2,
            0.5,
            4.0,
            0.1
         )
         .visibleWhen(this.border::get)
   );
   public final DoubleSetting borderRadius = this.add(
      new DoubleSetting(
            "Border Radius",
            6.0,
            0.0,
            16.0,
            0.5
         )
         .visibleWhen(() -> this.background.get() || this.border.get() || this.blur.get())
   );
   public final EnumSetting<HudRenderUtil.BorderMode> borderMode = this.add(
      new EnumSetting<>("Border Mode", HudRenderUtil.BorderMode.Single).visibleWhen(this.border::get)
   );
   public final ColorSetting borderColor = this.add(
      new ColorSetting("Border Color", new Color(75, 155, 255), false)
         .visibleWhen(() -> this.border.get() && this.borderMode.is(HudRenderUtil.BorderMode.Single))
   );
   public final ColorSetting borderStart = this.add(
      new ColorSetting("Border Start", new Color(66, 225, 255), false)
         .visibleWhen(() -> this.border.get() && this.borderMode.is(HudRenderUtil.BorderMode.Gradient))
   );
   public final ColorSetting borderEnd = this.add(
      new ColorSetting("Border End", new Color(126, 92, 255), false)
         .visibleWhen(() -> this.border.get() && this.borderMode.is(HudRenderUtil.BorderMode.Gradient))
   );
   private Object observedConnection;
   private long sessionStartMillis;

   private SessionInfoHUD() {
      super("Session Info", Category.RENDER, 22, 700, 122.0F, 55.0F);
   }

   @Override
   protected void renderHud(Render2DEvent event) {
      if (this.noPlayer()) {
         this.observedConnection = null;
         this.sessionStartMillis = 0L;
      } else {
         this.updateSessionStart();
         float scaleValue = this.scale.get().floatValue();
         float var3 = 6.0F * scaleValue;
         float var4 = 28.0F * scaleValue;
         float var5 = 7.0F * scaleValue;
         float var6 = 9.2F * scaleValue;
         float var7 = 6.4F * scaleValue;
         float var8 = 6.8F * scaleValue;
         String text3 = this.elapsedText();
         String text2 = this.serverText();
         boolean var11 = this.showServerIp.get();
         float var12 = Math.max(SkijaUi.boldTextWidth(text3, var6), SkijaUi.boldTextWidth("SESSION INFO", var8));
         if (var11) {
            var12 = Math.max(var12, SkijaUi.textWidth(text2, var7));
         }

         var12 = Math.min(var12, 142.0F * scaleValue);
         float var13 = var3 * 2.0F + var4 + var5 + var12;
         float var14 = 55.0F * scaleValue;
         float var15 = this.renderX(event, var13);
         float var16 = this.renderY(event, var14);
         float borderRadiusValue = Math.min(this.borderRadius.get().floatValue() * scaleValue, var14 * 0.5F);
         this.updateBounds(var13, var14);
         if (!HudFusionManager.isFused(this, event)) {
            if (this.blur.get()) {
               HudRenderUtil.blur(event.canvas(), var15, var16, var13, var14, borderRadiusValue, this.blurStrength.get().intValue() * 0.55F);
            }

            if (this.background.get()) {
               HudRenderUtil.coloredSurface(event.canvas(), var15, var16, var13, var14, borderRadiusValue, this.backgroundColor.argb(), HudFusionManager.Edges.NONE);
            }

            if (this.border.get()) {
               HudRenderUtil.border(
                  event.canvas(),
                  var15,
                  var16,
                  var13,
                  var14,
                  borderRadiusValue,
                  this.borderWidth.get().floatValue() * scaleValue,
                  1.0F,
                  this.borderMode.get(),
                  this.borderColor.argb(),
                  this.borderStart.argb(),
                  this.borderEnd.argb(),
                  255
               );
            }
         }

         float var18 = 17.0F * scaleValue;
         SkijaUi.boldText(event.canvas(), "SESSION INFO", var15 + var3, var16, var18, UiTheme.TEXT, var8);
         SkijaUi.fill(
            event.canvas(),
            var15 + var3,
            var16 + var18 - 1.0F * scaleValue,
            var13 - var3 * 2.0F,
            1.0F * scaleValue,
            UiTheme.withAlpha(UiTheme.accent(), 150)
         );
         float var19 = var16 + var18;
         float var20 = var14 - var18;
         float var21 = var15 + var3;
         float var22 = var19 + (var20 - var4) * 0.5F;
         this.drawAvatar(event.canvas(), var21, var22, var4, 5.0F * scaleValue);
         float var23 = var21 + var4 + var5;
         if (var11) {
            SkijaUi.boldText(
               event.canvas(), text3, var23, var19 + 2.0F * scaleValue, 17.0F * scaleValue, UiTheme.TEXT, var6
            );
            SkijaUi.text(
               event.canvas(),
               HudRenderUtil.fit(text2, var12, var7, false),
               var23,
               var19 + 19.0F * scaleValue,
               12.0F * scaleValue,
               UiTheme.TEXT_MUTED,
               var7
            );
         } else {
            SkijaUi.boldText(event.canvas(), text3, var23, var19, var20, UiTheme.TEXT, var6);
         }
      }
   }

   private void updateSessionStart() {
      Object value = this.mc.getConnection() == null ? this.mc.level : this.mc.getConnection();
      if (this.observedConnection != value || this.sessionStartMillis <= 0L) {
         this.observedConnection = value;
         long var2 = Math.max(0L, this.mc.player.tickCount);
         this.sessionStartMillis = System.currentTimeMillis() - var2 * 50L;
      }
   }

   private String elapsedText() {
      long var1 = Math.max(0L, (System.currentTimeMillis() - this.sessionStartMillis) / 1000L);
      long var3 = var1 / 3600L;
      long var5 = var1 / 60L % 60L;
      long var7 = var1 % 60L;
      return String.format(Locale.ROOT, "%dH %02dM %02dS", var3, var5, var7);
   }

   private String serverText() {
      ServerData serverData = this.mc.getCurrentServer();
      return serverData != null && serverData.ip != null && !serverData.ip.isBlank() ? serverData.ip : "Singleplayer";
   }

   private void drawAvatar(Canvas canvas, float var2, float var3, float var4, float var5) {
      int var6 = canvas.save();
      canvas.clipRRect(RRect.makeXYWH(var2, var3, var4, var4, var5), true);

      try {
         Identifier id = this.mc.player.getSkin() != null && this.mc.player.getSkin().body() != null ? this.mc.player.getSkin().body().texturePath() : null;
         if (id == null) {
            SkijaUi.fill(canvas, var2, var3, var4, var4, UiTheme.accent());
            return;
         }

         try (SkijaRenderer.BorrowedImage borrowedImage = SkijaRenderer.borrowTexture(id)) {
            if (borrowedImage != null) {
               drawSkinLayer(canvas, borrowedImage, var2, var3, var4, 8.0F, 8.0F);
               drawSkinLayer(canvas, borrowedImage, var2, var3, var4, 40.0F, 8.0F);
               return;
            }

            SkijaUi.fill(canvas, var2, var3, var4, var4, UiTheme.accent());
         }
      } catch (Throwable error) {
         SkijaUi.fill(canvas, var2, var3, var4, var4, UiTheme.accent());
         return;
      } finally {
         canvas.restoreToCount(var6);
      }
   }

   private static void drawSkinLayer(Canvas canvas, SkijaRenderer.BorrowedImage borrowedImage, float var2, float var3, float var4, float var5, float var6) {
      float var7 = borrowedImage.image().getWidth();
      float var8 = borrowedImage.image().getHeight();
      Rect rect = Rect.makeLTRB(
         var5 / 64.0F * var7,
         var6 / 64.0F * var8,
         (var5 + 8.0F) / 64.0F * var7,
         (var6 + 8.0F) / 64.0F * var8
      );
      canvas.drawImageRect(borrowedImage.image(), rect, Rect.makeXYWH(var2, var3, var4, var4), SamplingMode.DEFAULT, SKIN_PAINT, true);
   }

   @Override
   public int editorColor() {
      return this.borderColor.argb();
   }

   @Override
   public boolean supportsHudFusion() {
      return true;
   }

   @Override
   public boolean hudFusionBorderEnabled() {
      return this.border.get();
   }

   @Override
   public boolean hudFusionBackgroundEnabled() {
      return this.background.get();
   }

   @Override
   public HudFusionManager.FusionStyle hudFusionStyle() {
      float scaleValue = this.scale.get().floatValue();
      return new HudFusionManager.FusionStyle(
         this.background.get(),
         this.backgroundColor.argb(),
         this.blur.get(),
         this.blurStrength.get().intValue() * 0.55F,
         false,
         0.0F,
         this.border.get(),
         this.borderRadius.get().floatValue() * scaleValue,
         this.borderWidth.get().floatValue() * scaleValue,
         this.borderMode.get(),
         this.borderColor.argb(),
         this.borderStart.argb(),
         this.borderEnd.argb()
      );
   }
}
