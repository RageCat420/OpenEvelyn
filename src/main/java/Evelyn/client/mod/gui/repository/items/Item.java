package Evelyn.client.mod.gui.repository.items;

import Evelyn.api.core.impl.FontManager;
import Evelyn.client.api.utils.render.GuiOpacity;
import Evelyn.client.mod.Mod;
import Evelyn.client.mod.gui.repository.RepositoryGuiStyle;
import java.awt.Color;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

public class Item extends Mod {
   public static GuiGraphicsExtractor context;
   protected float x;
   protected float y;
   protected int width;
   protected int height;
   private boolean hidden;

   public Item(String name) {
      super(name);
   }

   public void setLocation(float x, float y) {
      this.x = x;
      this.y = y;
   }

   public static void sound() {
      if (RepositoryGuiStyle.getInstance().sound.getValue()) {
         mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, RepositoryGuiStyle.getInstance().soundPitch.getValueFloat()));
      }
   }

   public void drawScreen(GuiGraphicsExtractor context, int mouseX, int mouseY, float partialTicks) {
   }

   public void mouseClicked(int mouseX, int mouseY, int mouseButton) {
   }

   public void mouseReleased(int mouseX, int mouseY, int releaseButton) {
   }

   public void update() {
   }

   public void onKeyTyped(char typedChar, int keyCode) {
   }

   public void onKeyPressed(int key) {
   }

   public float getX() {
      return this.x;
   }

   public float getY() {
      return this.y;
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

   protected void drawString(String text, double x, double y, Color color) {
      this.drawString(text, x, y, color.getRGB() | color.getAlpha() << 24);
   }

   protected void drawString(String text, double x, double y, int color) {
      if (RepositoryGuiStyle.getInstance().font.getValue()) {
         int rawAlpha = color >> 24 & 0xFF;
         float alpha = rawAlpha == 0 ? 1.0F : rawAlpha / 255.0F;
         FontManager.get()
            .drawString(
               context.pose(),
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
         context.text(mc.font, text, (int)x, (int)y, GuiOpacity.apply(color), RepositoryGuiStyle.getInstance().shadow.getValue());
      }
   }

   protected int getFontHeight() {
      return RepositoryGuiStyle.getInstance().font.getValue() ? (int)FontManager.get().getFontHeight() : 9;
   }

   protected int getWidth(String s) {
      return RepositoryGuiStyle.getInstance().font.getValue() ? (int)FontManager.get().getWidth(s) : mc.font.width(s);
   }
}
