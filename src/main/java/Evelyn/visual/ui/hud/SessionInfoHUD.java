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
         float paddingX = 6.0F * scaleValue;
         float avatarSize = 28.0F * scaleValue;
         float gap = 7.0F * scaleValue;
         float elapsedFontSize = 9.2F * scaleValue;
         float serverFontSize = 6.4F * scaleValue;
         float titleFontSize = 6.8F * scaleValue;
         String text3 = this.elapsedText();
         String text2 = this.serverText();
         boolean showIp = this.showServerIp.get();
         float contentWidth = Math.max(SkijaUi.boldTextWidth(text3, elapsedFontSize), SkijaUi.boldTextWidth("SESSION INFO", titleFontSize));
         if (showIp) {
            contentWidth = Math.max(contentWidth, SkijaUi.textWidth(text2, serverFontSize));
         }

         contentWidth = Math.min(contentWidth, 142.0F * scaleValue);
         float panelWidth = paddingX * 2.0F + avatarSize + gap + contentWidth;
         float panelHeight = 55.0F * scaleValue;
         float panelX = this.renderX(event, panelWidth);
         float panelY = this.renderY(event, panelHeight);
         float borderRadiusValue = Math.min(this.borderRadius.get().floatValue() * scaleValue, panelHeight * 0.5F);
         this.updateBounds(panelWidth, panelHeight);
         if (!HudFusionManager.isFused(this, event)) {
            if (this.blur.get()) {
               HudRenderUtil.blur(event.canvas(), panelX, panelY, panelWidth, panelHeight, borderRadiusValue, this.blurStrength.get().intValue() * 0.55F);
            }

            if (this.background.get()) {
               HudRenderUtil.coloredSurface(event.canvas(), panelX, panelY, panelWidth, panelHeight, borderRadiusValue, this.backgroundColor.argb(), HudFusionManager.Edges.NONE);
            }

            if (this.border.get()) {
               HudRenderUtil.border(
                  event.canvas(),
                  panelX,
                  panelY,
                  panelWidth,
                  panelHeight,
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

         float headerHeight = 17.0F * scaleValue;
         SkijaUi.boldText(event.canvas(), "SESSION INFO", panelX + paddingX, panelY, headerHeight, UiTheme.TEXT, titleFontSize);
         SkijaUi.fill(
            event.canvas(),
            panelX + paddingX,
            panelY + headerHeight - 1.0F * scaleValue,
            panelWidth - paddingX * 2.0F,
            1.0F * scaleValue,
            UiTheme.withAlpha(UiTheme.accent(), 150)
         );
         float contentTop = panelY + headerHeight;
         float contentHeight = panelHeight - headerHeight;
         float contentX = panelX + paddingX;
         float avatarY = contentTop + (contentHeight - avatarSize) * 0.5F;
         this.drawAvatar(event.canvas(), contentX, avatarY, avatarSize, 5.0F * scaleValue);
         float textX = contentX + avatarSize + gap;
         if (showIp) {
            SkijaUi.boldText(
               event.canvas(), text3, textX, contentTop + 2.0F * scaleValue, 17.0F * scaleValue, UiTheme.TEXT, elapsedFontSize
            );
            SkijaUi.text(
               event.canvas(),
               HudRenderUtil.fit(text2, contentWidth, serverFontSize, false),
               textX,
               contentTop + 19.0F * scaleValue,
               12.0F * scaleValue,
               UiTheme.TEXT_MUTED,
               serverFontSize
            );
         } else {
            SkijaUi.boldText(event.canvas(), text3, textX, contentTop, contentHeight, UiTheme.TEXT, elapsedFontSize);
         }
      }
   }

   private void updateSessionStart() {
      Object connection = this.mc.getConnection() == null ? this.mc.level : this.mc.getConnection();
      if (this.observedConnection != connection || this.sessionStartMillis <= 0L) {
         this.observedConnection = connection;
         long playerTicks = Math.max(0L, this.mc.player.tickCount);
         this.sessionStartMillis = System.currentTimeMillis() - playerTicks * 50L;
      }
   }

   private String elapsedText() {
      long now = Math.max(0L, (System.currentTimeMillis() - this.sessionStartMillis) / 1000L);
      long hours = now / 3600L;
      long minutes = now / 60L % 60L;
      long seconds = now % 60L;
      return String.format(Locale.ROOT, "%dH %02dM %02dS", hours, minutes, seconds);
   }

   private String serverText() {
      ServerData serverData = this.mc.getCurrentServer();
      return serverData != null && serverData.ip != null && !serverData.ip.isBlank() ? serverData.ip : "Singleplayer";
   }

   private void drawAvatar(Canvas canvas, float x, float y, float size, float radius) {
      int save2 = canvas.save();
      canvas.clipRRect(RRect.makeXYWH(x, y, size, size, radius), true);

      try {
         Identifier id = this.mc.player.getSkin() != null && this.mc.player.getSkin().body() != null ? this.mc.player.getSkin().body().texturePath() : null;
         if (id == null) {
            SkijaUi.fill(canvas, x, y, size, size, UiTheme.accent());
            return;
         }

         try (SkijaRenderer.BorrowedImage borrowedImage = SkijaRenderer.borrowTexture(id)) {
            if (borrowedImage != null) {
               drawSkinLayer(canvas, borrowedImage, x, y, size, 8.0F, 8.0F);
               drawSkinLayer(canvas, borrowedImage, x, y, size, 40.0F, 8.0F);
               return;
            }

            SkijaUi.fill(canvas, x, y, size, size, UiTheme.accent());
         }
      } catch (Throwable error) {
         SkijaUi.fill(canvas, x, y, size, size, UiTheme.accent());
         return;
      } finally {
         canvas.restoreToCount(save2);
      }
   }

   private static void drawSkinLayer(Canvas canvas, SkijaRenderer.BorrowedImage borrowedImage, float destX, float textureWidth, float textureHeight, float sourceX, float sourceY) {
      float width = borrowedImage.image().getWidth();
      float height = borrowedImage.image().getHeight();
      Rect rect = Rect.makeLTRB(
         sourceX / 64.0F * width,
         sourceY / 64.0F * height,
         (sourceX + 8.0F) / 64.0F * width,
         (sourceY + 8.0F) / 64.0F * height
      );
      canvas.drawImageRect(borrowedImage.image(), rect, Rect.makeXYWH(destX, textureWidth, textureHeight, textureHeight), SamplingMode.DEFAULT, SKIN_PAINT, true);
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
