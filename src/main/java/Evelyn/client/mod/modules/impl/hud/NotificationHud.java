package Evelyn.client.mod.modules.impl.hud;

import Evelyn.api.core.impl.FontManager;
import Evelyn.api.gui.fonts.FontRenderer;
import Evelyn.client.api.utils.math.AnimateUtil;
import Evelyn.client.api.utils.math.Easing;
import Evelyn.client.api.utils.render.Render2DUtil;
import Evelyn.client.core.impl.BlurManager;
import Evelyn.client.mod.modules.HudElement;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.awt.Color;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Matrix3x2fStack;

public class NotificationHud extends Module implements HudElement {
   public static NotificationHud INSTANCE;
   private static final float CARD_WIDTH = 170.0F;
   private static final float CARD_HEIGHT = 36.0F;
   private static final float ACCENT_WIDTH = 2.0F;
   private static final float TEXT_PADDING = 10.0F;
   private static final float CONTENT_PADDING = 12.0F;
   private static final float LINE_GAP = 2.0F;
   private static final float CARD_GAP = 4.0F;
   private static final float TITLE_FONT_SIZE = 8.5F;
   private static final float MESSAGE_FONT_SIZE = 9.0F;
   private static final long HOLD_DURATION_MS = 1000L;
   private static final long EXPAND_DURATION_MS = 300L;
   private static final long REVEAL_DURATION_MS = 200L;
   private final SliderSetting scale = this.add(
      new SliderSetting(
         "Scale",
         1.0,
         0.5,
         2.0,
         0.05
      )
   );
   private final ColorSetting enableColor = this.add(new ColorSetting("Enable Color", new Color(48, 226, 178, 255)));
   private final ColorSetting disableColor = this.add(new ColorSetting("Disable Color", new Color(220, 50, 50, 255)));
   private final ColorSetting infoColor = this.add(new ColorSetting("Info Color", new Color(99, 150, 145, 255)));
   private final ColorSetting bgColor = this.add(new ColorSetting("Bg Color", new Color(20, 20, 20, 180)));
   private final ColorSetting titleColor = this.add(new ColorSetting("Title Color", new Color(255, 255, 255, 255)));
   private final ColorSetting msgColor = this.add(new ColorSetting("Msg Color", new Color(181, 181, 181, 255)));
   private final BooleanSetting blur = this.add(new BooleanSetting("Blur", true));
   private final SliderSetting blurStrength = this.add(
      new SliderSetting(
         "Blur Strength",
         30.0,
         0.0,
         100.0,
         1.0
      )
   );
   private final SliderSetting textOffset = this.add(
      new SliderSetting(
         "Text Offset",
         0.0,
         -10.0,
         10.0,
         1.0
      )
   );
   private int elementX = 10;
   private int elementY = 10;
   private final List<NotificationHud.Notification> list = new CopyOnWriteArrayList<>();

   public NotificationHud() {
      super("Notification", Module.Category.HUD);
      this.setChinese("通知消息");
      INSTANCE = this;
   }

   private static float getCardWidth() {
      return 170.0F * INSTANCE.scale.getValueFloat();
   }

   private static float getCardHeight() {
      return 36.0F * INSTANCE.scale.getValueFloat();
   }

   private static float getAccentWidth() {
      return 2.0F * INSTANCE.scale.getValueFloat();
   }

   private static float getTextPadding() {
      return 10.0F * INSTANCE.scale.getValueFloat();
   }

   private static float getLineGap() {
      return 2.0F * INSTANCE.scale.getValueFloat();
   }

   private static float getCardGap() {
      return 4.0F * INSTANCE.scale.getValueFloat();
   }

   private static float getTitleFontSize() {
      return 8.5F * INSTANCE.scale.getValueFloat();
   }

   private static float getMessageFontSize() {
      return 9.0F * INSTANCE.scale.getValueFloat();
   }

   public static void send(String title, String message, NotificationHud.NotificationType type) {
      if (INSTANCE != null && INSTANCE.isOn()) {
         INSTANCE.list.add(new NotificationHud.Notification(title, message, type));
      }
   }

   @Override
   public void onRender2D(GuiGraphicsExtractor context, float tickDelta) {
      this.renderElement(context, tickDelta);
   }

   @Override
   public void renderElement(GuiGraphicsExtractor context, float tickDelta) {
      if (!this.list.isEmpty()) {
         float currentY = this.elementY;

         for (NotificationHud.Notification notif : this.list) {
            notif.updateY(currentY);
            notif.render(context);
            if (!notif.isDead) {
               currentY += (getCardHeight() + getCardGap()) * notif.getHeightProgress();
            }
         }

         this.list.removeIf(n -> n.isDead);
      }
   }

   @Override
   public String getElementName() {
      return this.getChinese() != null ? this.getChinese() : this.getName();
   }

   @Override
   public int getElementX() {
      return this.elementX;
   }

   @Override
   public void setElementX(int x) {
      this.elementX = x;
   }

   @Override
   public int getElementY() {
      return this.elementY;
   }

   @Override
   public void setElementY(int y) {
      this.elementY = y;
   }

   @Override
   public int getElementWidth() {
      return (int)getCardWidth();
   }

   @Override
   public int getElementHeight() {
      return (int)getCardHeight();
   }

   @Override
   public boolean isElementVisible() {
      return this.isEnabled();
   }

   @Override
   public String flowerConfigClassId() {
      return "NotificationHud";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.scale == setting) {
         return "scale";
      } else if (this.enableColor == setting) {
         return "enableColor";
      } else if (this.disableColor == setting) {
         return "disableColor";
      } else if (this.infoColor == setting) {
         return "infoColor";
      } else if (this.bgColor == setting) {
         return "bgColor";
      } else if (this.titleColor == setting) {
         return "titleColor";
      } else if (this.msgColor == setting) {
         return "msgColor";
      } else if (this.blur == setting) {
         return "blur";
      } else if (this.blurStrength == setting) {
         return "blurStrength";
      } else {
         return this.textOffset == setting ? "textOffset" : super.flowerConfigSettingFieldId(setting);
      }
   }

   private static class Notification {
      private final String title;
      private final String message;
      private final NotificationHud.NotificationType type;
      private final long startTime;
      private float renderY = -1.0F;
      private float heightProgress = 1.0F;
      public boolean isDead = false;

      public Notification(String title, String message, NotificationHud.NotificationType type) {
         this.title = title;
         this.message = message;
         this.type = type;
         this.startTime = System.currentTimeMillis();
      }

      public float getHeightProgress() {
         return this.heightProgress;
      }

      public void updateY(float targetY) {
         if (this.renderY < 0.0F) {
            this.renderY = targetY;
         }

         this.renderY = AnimateUtil.fast(targetY, this.renderY, 16.0F);
      }

      public void render(GuiGraphicsExtractor context) {
         if (NotificationHud.INSTANCE != null) {
            long elapsed = System.currentTimeMillis() - this.startTime;
            long t_s1_end = 300L;
            long t_s2_end = 500L;
            long t_s3_end = 1500L;
            long t_s2r_end = t_s3_end + 200L;
            long t_s1r_end = t_s3_end + 200L + 300L;
            if (elapsed > t_s1r_end) {
               this.isDead = true;
            } else {
               int x = NotificationHud.INSTANCE.elementX;
               int y = Math.round(this.renderY);
               if (elapsed <= t_s1_end) {
                  float delta = (float)elapsed / 300.0F;
                  float progress = (float)Easing.CubicOut.ease(delta);
                  this.heightProgress = progress;
                  this.renderStage1(context, x, y, progress);
               } else if (elapsed <= t_s2_end) {
                  float delta = (float)(elapsed - t_s1_end) / 200.0F;
                  float progress = (float)Easing.CubicOut.ease(delta);
                  this.heightProgress = 1.0F;
                  this.renderStage2(context, x, y, progress);
               } else if (elapsed <= t_s3_end) {
                  this.heightProgress = 1.0F;
                  this.renderStage3(context, x, y);
               } else if (elapsed <= t_s2r_end) {
                  float delta = (float)(elapsed - t_s3_end) / 200.0F;
                  float progress = (float)Easing.CubicOut.ease(delta);
                  this.heightProgress = 1.0F;
                  this.renderStage2(context, x, y, 1.0F - progress);
               } else {
                  float delta = (float)(elapsed - t_s2r_end) / 300.0F;
                  float progress = (float)Easing.CubicOut.ease(delta);
                  this.heightProgress = 1.0F - progress;
                  this.renderStage1(context, x, y, 1.0F - progress);
               }
            }
         }
      }

      private void renderStage1(GuiGraphicsExtractor context, int x, int y, float progress) {
         Color accent = this.getAccentColor();
         Matrix3x2fStack ms = context.pose();
         float cardW = NotificationHud.getCardWidth();
         float cardH = NotificationHud.getCardHeight();
         float drawW = cardW * progress;
         Render2DUtil.drawRect(ms, x, y, drawW, cardH, accent);
      }

      private void renderStage2(GuiGraphicsExtractor context, int x, int y, float progress) {
         NotificationHud inst = NotificationHud.INSTANCE;
         Color bg = inst.bgColor.getValue();
         Color accent = this.getAccentColor();
         Matrix3x2fStack ms = context.pose();
         float cardW = NotificationHud.getCardWidth();
         float cardH = NotificationHud.getCardHeight();
         float accentW = NotificationHud.getAccentWidth();
         this.applyBlurIfNeeded(context, x, y, (int)cardW, (int)cardH);
         Render2DUtil.drawRect(ms, x, y, cardW, cardH, bg);
         int alpha = (int)(255.0F * progress);
         if (alpha > 4) {
            this.drawNotifText(context, x, y, alpha);
         }

         float accentStartX = x + (cardW - accentW) * progress;
         float accentDrawW = cardW - (accentStartX - x);
         Render2DUtil.drawRect(ms, accentStartX, y, accentDrawW, cardH, accent);
      }

      private void renderStage3(GuiGraphicsExtractor context, int x, int y) {
         NotificationHud inst = NotificationHud.INSTANCE;
         Color bg = inst.bgColor.getValue();
         Color accent = this.getAccentColor();
         Matrix3x2fStack ms = context.pose();
         float cardW = NotificationHud.getCardWidth();
         float cardH = NotificationHud.getCardHeight();
         float accentW = NotificationHud.getAccentWidth();
         this.applyBlurIfNeeded(context, x, y, (int)cardW, (int)cardH);
         Render2DUtil.drawRect(ms, x, y, cardW, cardH, bg);
         Render2DUtil.drawRect(ms, x + cardW - accentW, y, accentW, cardH, accent);
         this.drawNotifText(context, x, y, 255);
      }

      private void drawNotifText(GuiGraphicsExtractor context, int x, int y, int alpha) {
         NotificationHud inst = NotificationHud.INSTANCE;
         int textOffsetY = inst.textOffset.getValueInt();
         float titleSize = NotificationHud.getTitleFontSize();
         float msgSize = NotificationHud.getMessageFontSize();
         FontRenderer titleFont = FontManager.getNotificationFont(titleSize);
         FontRenderer msgFont = FontManager.getNotificationFont(msgSize);
         float titleH = titleFont.getFontHeight("A");
         float msgH = msgFont.getFontHeight("A");
         float lineGap = NotificationHud.getLineGap();
         float totalTextH = titleH + lineGap + msgH;
         float cardH = NotificationHud.getCardHeight();
         float paddingL = NotificationHud.getTextPadding();
         float textStartY = y + (cardH - totalTextH) * 0.5F + textOffsetY;
         float textX = x + paddingL;
         Color titleC = inst.titleColor.getValue();
         Color msgC = inst.msgColor.getValue();
         float tA = alpha / 255.0F * (titleC.getAlpha() / 255.0F);
         float mA = alpha / 255.0F * (msgC.getAlpha() / 255.0F);
         Matrix3x2fStack ms = context.pose();
         titleFont.drawString(
            ms,
            this.title,
            textX,
            Math.round(textStartY),
            titleC.getRed() / 255.0F,
            titleC.getGreen() / 255.0F,
            titleC.getBlue() / 255.0F,
            tA,
            false
         );
         msgFont.drawString(
            ms,
            this.message,
            textX,
            Math.round(textStartY + titleH + lineGap),
            msgC.getRed() / 255.0F,
            msgC.getGreen() / 255.0F,
            msgC.getBlue() / 255.0F,
            mA,
            false
         );
      }

      private void applyBlurIfNeeded(GuiGraphicsExtractor context, int x, int y, int w, int h) {
         NotificationHud inst = NotificationHud.INSTANCE;
         if (inst.blur.getValue()) {
            float percentage = inst.blurStrength.getValueInt() / 100.0F;
            float actualRadius = percentage * 20.0F;
            if (!(actualRadius <= 0.0F)) {
               new BlurManager().applyBlur(actualRadius, x, y, w, h);
            }
         }
      }

      private Color getAccentColor() {
         if (NotificationHud.INSTANCE == null) {
            return new Color(100, 200, 100);
         }

         return switch (this.type) {
            case ENABLE -> NotificationHud.INSTANCE.enableColor.getValue();
            case DISABLE -> NotificationHud.INSTANCE.disableColor.getValue();
            case INFO -> NotificationHud.INSTANCE.infoColor.getValue();
         };
      }
   }

   public enum NotificationType {
      ENABLE,
      DISABLE,
      INFO;
   }
}
