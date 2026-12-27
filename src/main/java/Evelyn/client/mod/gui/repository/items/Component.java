package Evelyn.client.mod.gui.repository.items;

import Evelyn.api.core.impl.FontManager;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.utils.math.Easing;
import Evelyn.client.api.utils.math.SmoothAnimationUtil;
import Evelyn.client.api.utils.render.ColorUtil;
import Evelyn.client.api.utils.render.GuiOpacity;
import Evelyn.client.api.utils.render.Render2DUtil;
import Evelyn.client.mod.Mod;
import Evelyn.client.mod.gui.repository.RepositoryCategoryIcons;
import Evelyn.client.mod.gui.repository.RepositoryGuiScreen;
import Evelyn.client.mod.gui.repository.RepositoryGuiStyle;
import Evelyn.client.mod.gui.repository.items.buttons.BindButton;
import Evelyn.client.mod.gui.repository.items.buttons.Button;
import Evelyn.client.mod.gui.repository.items.buttons.ModuleButton;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.client.HudEditor;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class Component extends Mod {
   private final List<Item> items = new ArrayList<>();
   private final Module.Category category;
   public boolean drag;
   protected GuiGraphicsExtractor context;
   private int x;
   private int y;
   private int x2;
   private int y2;
   private int width;
   private int height;
   private boolean open;
   private boolean hidden = false;
   private float scrollTarget = 0.0F;
   private final SmoothAnimationUtil scrollAnimation = new SmoothAnimationUtil(
      0.0, 0.18, 0.05
   );
   private long lastScrollTime = 0L;
   private final SmoothAnimationUtil scrollBarAlpha = new SmoothAnimationUtil(
      0.0, 0.12, 0.5
   );
   private float currentSmoothScroll = 0.0F;

   public Component(String name, Module.Category category, int x, int y, boolean open) {
      super(name);
      this.category = category;
      this.setX(x);
      this.setY(y);
      this.setWidth(93);
      this.setHeight(18);
      this.open = open;
      this.setupItems();
   }

   private boolean isHudEditorOpen() {
      return HudEditor.INSTANCE == null
         ? false
         : this.category == Module.Category.HUD && HudEditor.INSTANCE.isOff() || this.category != Module.Category.HUD && HudEditor.INSTANCE.isOn();
   }

   public boolean isMouseOver(double mouseX, double mouseY) {
      if (this.isHudEditorOpen()) {
         return false;
      }

      float maxH = RepositoryGuiStyle.getInstance().maxHeight.getValueFloat();
      float contentH = this.open ? Math.min(this.getTotalItemHeight(), maxH) : 0.0F;
      return mouseX >= this.x && mouseX <= this.x + this.width && mouseY >= this.y && mouseY <= this.y + this.height + contentH;
   }

   public void addItem(Item item) {
      this.items.add(item);
   }

   public void setupItems() {
   }

   private void drag(int mouseX, int mouseY) {
      if (this.drag) {
         this.x = this.x2 + mouseX;
         this.y = this.y2 + mouseY;
      }
   }

   public List<float[]> getClippedShaderRects() {
      List<float[]> rects = new ArrayList<>();
      if (!this.isHudEditorOpen() && this.open) {
         float totalItemHeight = this.getTotalItemHeight();
         float maxH = RepositoryGuiStyle.getInstance().maxHeight.getValueFloat();
         boolean needsScroll = totalItemHeight > maxH;
         float clampedHeight = needsScroll ? maxH : totalItemHeight;
         float smoothScroll = this.currentSmoothScroll;
         float panelStartY = this.y + this.height - 5.0F;
         float panelEndY = this.y + this.height + clampedHeight;
         float currentY = this.y + this.height - 3.0F;

         for (Item item : this.items) {
            if (!item.isHidden()) {
               float itemY = currentY - smoothScroll;
               if (item instanceof ModuleButton mb && mb.getState()) {
                  float buttonH = mb.getButtonHeight() - 0.5F;
                  float buttonBottom = itemY + buttonH;
                  float drawY = Math.max(itemY, panelStartY);
                  float drawBottom = Math.min(buttonBottom, panelEndY);
                  float drawH = drawBottom - drawY;
                  if (drawH > 0.0F) {
                     rects.add(new float[]{this.x + 2.0F, drawY, this.width - 4.0F, drawH});
                  }
               }

               if (item instanceof ModuleButton mb) {
                  currentY += mb.getButtonHeight() + 1.5F + (float)mb.itemHeight;
               } else {
                  currentY += item.getHeight() + 1.5F;
               }
            }
         }

         return rects;
      } else {
         return rects;
      }
   }

   public void drawScreen(GuiGraphicsExtractor context, int mouseX, int mouseY, float partialTicks) {
      if (!this.isHudEditorOpen()) {
         this.context = context;
         this.drag(mouseX, mouseY);
         float totalItemHeight = this.open ? this.getTotalItemHeight() : 0.0F;
         float maxH = RepositoryGuiStyle.getInstance().maxHeight.getValueFloat();
         boolean needsScroll = totalItemHeight > maxH;
         float clampedHeight = this.open && needsScroll ? maxH : totalItemHeight;
         if (!needsScroll) {
            this.scrollTarget = 0.0F;
            this.scrollAnimation.setTarget(0.0);
         } else {
            float maxScroll = totalItemHeight - clampedHeight;
            if (this.scrollTarget < 0.0F) {
               this.scrollTarget = 0.0F;
            }

            if (this.scrollTarget > maxScroll) {
               this.scrollTarget = maxScroll;
            }

            this.scrollAnimation.setTarget(this.scrollTarget);
         }

         this.currentSmoothScroll = (float)this.scrollAnimation.update();
         float smoothScroll = this.currentSmoothScroll;
         long timeSinceScroll = System.currentTimeMillis() - this.lastScrollTime;
         if (needsScroll && timeSinceScroll < 750L) {
            this.scrollBarAlpha.setTarget(100.0);
         } else {
            this.scrollBarAlpha.setTarget(0.0);
         }

         double barAlpha = this.scrollBarAlpha.update();
         Render2DUtil.drawRect(
            context.pose(),
            this.x,
            this.y,
            this.width,
            this.height - 5.0F,
            RepositoryGuiStyle.getInstance().topBarColor.getValue().getRGB()
         );
         if (this.open) {
            if (RepositoryGuiStyle.getInstance().blur.getValue()) {
               FlowerClient.BLUR
                  .applyBlur(
                     1.0F
                        + (RepositoryGuiStyle.getInstance().radius.getValueFloat() - 1.0F)
                           * (float)RepositoryGuiStyle.getInstance().alphaValue,
                     this.x,
                     (float)this.y + this.height - 5.0F,
                     this.width,
                     clampedHeight + 5.0F
                  );
            }

            if (RepositoryGuiStyle.getInstance().panelBGColor.booleanValue) {
               Render2DUtil.drawRectWithOutline(
                  context.pose(),
                  this.x,
                  (float)this.y + this.height - 5.0F,
                  this.width,
                  clampedHeight + 5.0F,
                  RepositoryGuiStyle.getInstance().panelBGColor.getValue(),
                  RepositoryGuiStyle.getInstance().lineColor.getValue()
               );
            }

            if (RepositoryGuiStyle.getInstance().line.getValue()) {
               int lineCol = ColorUtil.injectAlpha(
                  RepositoryGuiStyle.getInstance().lineColor.getValue().getRGB(), RepositoryGuiStyle.getInstance().lineColor.getValue().getAlpha()
               );
               Render2DUtil.drawLine(
                  context.pose(),
                  this.x + 0.2F,
                  this.y + this.height + clampedHeight,
                  this.x + 0.2F,
                  (float)this.y + this.height - 5.0F,
                  lineCol
               );
               Render2DUtil.drawLine(
                  context.pose(),
                  this.x + this.width,
                  this.y + this.height + clampedHeight,
                  this.x + this.width,
                  (float)this.y + this.height - 5.0F,
                  lineCol
               );
               Render2DUtil.drawLine(
                  context.pose(), this.x, this.y + this.height + clampedHeight, this.x + this.width, this.y + this.height + clampedHeight, lineCol
               );
            }

            context.enableScissor(this.x, this.y + this.height - 5, this.x + this.width, (int)(this.y + this.height + clampedHeight));
            float currentY = this.getY() + this.getHeight() - 3.0F;

            for (Item item : this.getItems()) {
               if (!item.isHidden()) {
                  item.setLocation(this.x + 2.0F, currentY - smoothScroll);
                  item.setWidth(this.getWidth() - 4);
                  if (item.getY() + item.getHeight() > this.y && item.getY() < this.y + this.height + clampedHeight + 10.0F) {
                     item.drawScreen(context, mouseX, mouseY, partialTicks);
                  }

                  if (item instanceof ModuleButton mb) {
                     currentY += mb.getButtonHeight() + 1.5F + (float)mb.itemHeight;
                  } else {
                     currentY += item.getHeight() + 1.5F;
                  }
               }
            }

            context.disableScissor();
            if (needsScroll && barAlpha > 0.5) {
               int barColorInt = new Color(
                     255, 255, 255, (int)Math.min(255.0, Math.max(0.0, barAlpha))
                  )
                  .getRGB();
               float barW = 0.8F;
               float barH = Math.max(8.0F, clampedHeight * (clampedHeight / totalItemHeight) * 0.6F);
               if (barH > clampedHeight - 4.0F) {
                  barH = clampedHeight - 4.0F;
               }

               float maxScrollVal = totalItemHeight - clampedHeight;
               float scrollPercent = maxScrollVal > 0.0F ? smoothScroll / maxScrollVal : 0.0F;
               float barY = scrollPercent * (clampedHeight - barH - 2.0F);
               Render2DUtil.drawRect(
                  context.pose(), this.x + this.width - barW - 0.8F, this.y + this.height + barY, barW, barH, barColorInt
               );
            }
         }

         RepositoryCategoryIcons.draw(context, this.category, this.x + 6, this.y + 3);
         this.drawString(
            this.getName(),
            this.x + 20.0F,
            this.y - 1.0F - (-RepositoryGuiStyle.getInstance().titleOffset.getValueInt() - 6),
            Button.enableTextColor
         );
      }
   }

   public void onMouseScroll(double mouseX, double mouseY, double amount) {
      if (!this.isHudEditorOpen()) {
         if (this.open) {
            float maxH = RepositoryGuiStyle.getInstance().maxHeight.getValueFloat();
            float totalH = this.getTotalItemHeight();
            if (totalH > maxH) {
               this.scrollTarget = this.scrollTarget - (float)(amount * 20.0);
               this.lastScrollTime = System.currentTimeMillis();
               float maxScroll = totalH - maxH;
               if (this.scrollTarget < 0.0F) {
                  this.scrollTarget = 0.0F;
               }

               if (this.scrollTarget > maxScroll) {
                  this.scrollTarget = maxScroll;
               }
            }
         }
      }
   }

   public void mouseClicked(int mouseX, int mouseY, int mouseButton) {
      if (!this.isHudEditorOpen()) {
         if (mouseButton == 0 && this.isHovering(mouseX, mouseY)) {
            this.x2 = this.x - mouseX;
            this.y2 = this.y - mouseY;
            RepositoryGuiScreen.getInstance().getComponents().forEach(component -> {
               if (component.drag) {
                  component.drag = false;
               }
            });
            this.drag = true;
         } else if (mouseButton == 1 && this.isHovering(mouseX, mouseY)) {
            this.open = !this.open;
            if (this.open) {
               this.scrollTarget = 0.0F;
               this.scrollAnimation.setTarget(0.0);
            }

            Item.sound();
         } else if (this.open) {
            this.getItems().forEach(item -> item.mouseClicked(mouseX, mouseY, mouseButton));
         }
      }
   }

   public void mouseReleased(int mouseX, int mouseY, int releaseButton) {
      if (!this.isHudEditorOpen()) {
         if (releaseButton == 0) {
            this.drag = false;
         }

         if (this.open) {
            this.getItems().forEach(item -> item.mouseReleased(mouseX, mouseY, releaseButton));
         }
      }
   }

   public void onKeyTyped(char typedChar, int keyCode) {
      if (!this.isHudEditorOpen()) {
         if (this.open) {
            this.getItems().forEach(item -> item.onKeyTyped(typedChar, keyCode));
         }
      }
   }

   public boolean hasListeningBind() {
      if (this.isHudEditorOpen()) {
         return false;
      }

      if (!this.open) {
         return false;
      }

      for (Item item : this.items) {
         if (item instanceof BindButton bind && bind.isListening) {
            return true;
         }

         if (item instanceof ModuleButton mb) {
            for (Item subItem : mb.getItems()) {
               if (subItem instanceof BindButton bind && bind.isListening) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   public void onKeyPressed(int key) {
      if (!this.isHudEditorOpen()) {
         if (this.open) {
            this.getItems().forEach(item -> item.onKeyPressed(key));
         }
      }
   }

   public void addButton(ModuleButton button) {
      this.items.add(button);
   }

   public int getX() {
      return this.x;
   }

   public void setX(int x) {
      this.x = x;
   }

   public int getY() {
      return this.y;
   }

   public void setY(int y) {
      this.y = y;
   }

   public int getWidth() {
      return this.width;
   }

   public void setWidth(int width) {
      this.width = width;
   }

   public int getHeight() {
      return this.height;
   }

   public void setHeight(int height) {
      this.height = height;
   }

   public boolean isHidden() {
      return this.hidden;
   }

   public void setHidden(boolean hidden) {
      this.hidden = hidden;
   }

   public boolean isOpen() {
      return this.open;
   }

   public final List<Item> getItems() {
      return this.items;
   }

   private boolean isHovering(int mouseX, int mouseY) {
      return mouseX >= this.getX() && mouseX <= this.getX() + this.getWidth() && mouseY >= this.getY() && mouseY <= this.getY() + this.getHeight() - 5;
   }

   private float getTotalItemHeight() {
      float height = 0.0F;

      for (Item item : this.getItems()) {
         item.update();
         if (item instanceof ModuleButton mb) {
            mb.itemHeight = mb.animation.get(mb.subOpen ? mb.getItemHeight() : 0.0, 200L, Easing.CubicInOut);
            height += mb.getButtonHeight() + 1.5F + (float)mb.itemHeight;
         } else {
            height += item.getHeight() + 1.5F;
         }
      }

      return height;
   }

   protected void drawString(String text, double x, double y, int color) {
      if (RepositoryGuiStyle.getInstance().font.getValue()) {
         int rawAlpha = color >> 24 & 0xFF;
         float alpha = rawAlpha == 0 ? 1.0F : rawAlpha / 255.0F;
         FontManager.get()
            .drawString(
               this.context.pose(),
               text,
               (float)x,
               (float)y,
               (color >> 16 & 0xFF) / 255.0F,
               (color >> 8 & 0xFF) / 255.0F,
               (color & 0xFF) / 255.0F,
               alpha,
               RepositoryGuiStyle.getInstance().shadow.getValue()
            );
      } else {
         this.context.text(mc.font, text, (int)x, (int)y, GuiOpacity.apply(color), RepositoryGuiStyle.getInstance().shadow.getValue());
      }
   }
}
