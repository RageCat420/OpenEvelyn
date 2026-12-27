package Evelyn.client.api.utils.render;

import Evelyn.api.interfaces.IChatHudLineHook;
import Evelyn.client.api.utils.math.FadeUtils;
import Evelyn.client.mod.modules.impl.client.ClientSetting;
import Evelyn.client.mod.modules.impl.hud.ChatPosition;
import java.awt.Color;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent.ChatGraphicsAccess;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.client.multiplayer.chat.GuiMessage.Line;
import net.minecraft.client.multiplayer.chat.GuiMessageTag.Icon;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix3x2f;

public final class ChatRenderHooks {
   public static final ThreadLocal<Line> LINE = new ThreadLocal<>();
   public static final ThreadLocal<GuiGraphicsExtractor> GRAPHICS = new ThreadLocal<>();

   private ChatRenderHooks() {
   }

   public static ChatGraphicsAccess decorate(final ChatGraphicsAccess delegate, final int screenHeight) {
      return new ChatGraphicsAccess() {
         public void updatePose(Consumer<Matrix3x2f> updater) {
            delegate.updatePose(pose -> {
               if (ChatPosition.shouldEdit()) {
                  pose.translate(ChatPosition.getXPos() - 4, ChatPosition.getYPos() + ChatPosition.getHeightValue() - (screenHeight - 40));
               }

               updater.accept(pose);
            });
         }

         public void fill(int x0, int y0, int x1, int y1, int color) {
            ClientSetting settings = ClientSetting.INSTANCE;
            GuiGraphicsExtractor graphics = ChatRenderHooks.GRAPHICS.get();
            Line line = ChatRenderHooks.LINE.get();
            if (settings != null && settings.chatFrame.getValue() && graphics != null && line != null) {
               int width = Math.max(1, x1 - x0);
               if (settings.chatDynamicWidth.getValue()) {
                  width = Math.min(width, Math.max(18, Minecraft.getInstance().font.width(line.content()) + 12));
               }

               int alpha = color >>> 24;
               Color bg = settings.chatFrameColor.getValue();
               Color border = settings.chatBorderColor.getValue();
               bg = ColorUtil.injectAlpha(bg, bg.getAlpha() * alpha / 255);
               border = ColorUtil.injectAlpha(border, border.getAlpha() * alpha / 255);
               GuiDrawing.bind(graphics);
               float height = Math.max(1, y1 - y0);
               float radius = settings.chatFrameRadius.getValueFloat();
               Render2DUtil.drawRoundedRect(
                  graphics.pose(), x0, y0 + 0.5F, width, height - 1.0F, radius, bg
               );
               if (border.getAlpha() > 0) {
                  Render2DUtil.drawRoundedStroke(
                     graphics.pose(), x0, y0 + 0.5F, width, height - 1.0F, radius, border, 28
                  );
               }
            } else {
               delegate.fill(x0, y0, x1, y1, color);
            }
         }

         public boolean handleMessage(int top, float opacity, FormattedCharSequence message) {
            Line line = ChatRenderHooks.LINE.get();
            ClientSetting settings = ClientSetting.INSTANCE;
            if (line != null && settings != null) {
               IChatHudLineHook metadata = (IChatHudLineHook)(Object)line.parent();
               FadeUtils fade = metadata.alienClient$getFade();
               double ease = fade == null ? 0.0 : fade.ease(settings.ease.getValue());
               int offset = (int)((1.0 - ease) * settings.animateOffset.getValue());
               if (settings.fade.getValue()) {
                  opacity = (float)Math.max(0.0392156862745098, opacity * ease);
               }

               if (metadata.alienClient$getSync()) {
                  int rgb = settings.color.getValue().getRGB() & 16777215;
                  FormattedCharSequence original = message;
                  message = sink -> original.accept((index, style, codepoint) -> sink.accept(index, ChatRenderHooks.notificationStyle(style, rgb), codepoint));
               }

               delegate.updatePose(pose -> pose.translate(offset, 0.0F));

               try {
                  return delegate.handleMessage(top, opacity, message);
               } finally {
                  delegate.updatePose(pose -> pose.translate(-offset, 0.0F));
               }
            } else {
               return delegate.handleMessage(top, opacity, message);
            }
         }

         public void handleTag(int x0, int y0, int x1, int y1, float opacity, GuiMessageTag tag) {
            ClientSetting settings = ClientSetting.INSTANCE;
            if (settings == null || !settings.hideIndicator.getValue()) {
               delegate.handleTag(x0, y0, x1, y1, opacity, tag);
            }
         }

         public void handleTagIcon(int left, int bottom, boolean visible, GuiMessageTag tag, Icon icon) {
            ClientSetting settings = ClientSetting.INSTANCE;
            if (settings == null || !settings.hideIndicator.getValue()) {
               delegate.handleTagIcon(left, bottom, visible, tag, icon);
            }
         }
      };
   }

   public static Style notificationStyle(Style style, int rgb) {
      return style.getColor() == null ? style.withColor(rgb) : style;
   }
}
