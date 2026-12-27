package Evelyn.client.mod.gui.repository.items.buttons;

import Evelyn.client.api.utils.math.Animation;
import Evelyn.client.api.utils.render.Render2DUtil;
import Evelyn.client.mod.gui.repository.RepositoryGuiScreen;
import Evelyn.client.mod.gui.repository.RepositoryGuiStyle;
import Evelyn.client.mod.gui.repository.items.Item;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BindSetting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.client.mod.modules.settings.impl.StringSetting;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class ModuleButton extends Button {
   private final Module module;
   private List<Item> items = new ArrayList<>();
   public boolean subOpen;
   public double itemHeight;
   public final Animation animation = new Animation();
   public float shaderX;
   public float shaderY;
   public float shaderW;
   public float shaderH;
   public boolean needsShader = false;

   public ModuleButton(Module module) {
      super(module.getName());
      this.module = module;
      this.initSettings();
   }

   public final List<Item> getItems() {
      return this.items;
   }

   public void initSettings() {
      ArrayList<Item> newItems = new ArrayList<>();

      for (Setting setting : this.module.getSettings()) {
         if (setting instanceof BooleanSetting s) {
            newItems.add(new BooleanButton(s));
         }

         if (setting instanceof BindSetting s) {
            newItems.add(new BindButton(s));
         }

         if (setting instanceof StringSetting s) {
            newItems.add(new StringButton(s));
         }

         if (setting instanceof SliderSetting s) {
            newItems.add(new SliderButton(s));
         }

         if (setting instanceof EnumSetting<?> s) {
            newItems.add(new EnumButton(s));
         }

         if (setting instanceof ColorSetting s) {
            newItems.add(new PickerButton(s));
         }
      }

      this.items = newItems;
   }

   @Override
   public void update() {
      for (Item item : this.items) {
         item.update();
      }
   }

   @Override
   public void drawScreen(GuiGraphicsExtractor context, int mouseX, int mouseY, float partialTicks) {
      boolean hovered = this.isHovering(mouseX, mouseY);
      boolean pressed = this.getState();
      RepositoryGuiStyle gui = RepositoryGuiStyle.getInstance();
      Color enableBG = gui.enableBGColor.getValue();
      if (pressed && gui.toggleShader.getValue()) {
         Render2DUtil.drawRect(context.pose(), this.x, this.y, this.width, this.height - 0.5F, new Color(0, 0, 0, 30).getRGB());
      } else if (pressed) {
         int bgColor = hovered
            ? new Color(enableBG.getRed(), enableBG.getGreen(), enableBG.getBlue(), Math.min(255, enableBG.getAlpha() + 40)).getRGB()
            : enableBG.getRGB();
         Render2DUtil.drawRect(context.pose(), this.x, this.y, this.width, this.height - 0.5F, bgColor);
      } else {
         int bgColor = hovered ? Button.hoverBGColor : Button.defaultBGColor;
         Render2DUtil.drawRect(context.pose(), this.x, this.y, this.width, this.height - 0.5F, bgColor);
      }

      this.drawString(
         this.module.getDisplayName(),
         this.x + 2.3F,
         this.y - 2.0F - RepositoryGuiScreen.getInstance().getTextOffset(),
         pressed ? Button.enableTextColor : Button.defaultTextColor
      );
      if (gui.bind.booleanValue && this.module.getBindSetting().getValue() != -1) {
         String bindText = "[" + this.module.getBindSetting().getKeyString() + "]";
         context.pose().pushMatrix();
         context.pose().scale(0.7F, 0.7F);
         this.drawString(
            bindText,
            (this.x + this.width - (gui.gear.booleanValue ? 28.0F : 14.0F))
               / 0.7F,
            (this.y - 1.0F - RepositoryGuiScreen.getInstance().getTextOffset()) / 0.7F,
            gui.bind.getValue().getRGB()
         );
         context.pose().popMatrix();
      }

      if (gui.gear.booleanValue) {
         this.drawString(
            this.subOpen ? "-" : "+",
            this.x + this.width - 8.0F,
            this.y - 1.7F - RepositoryGuiScreen.getInstance().getTextOffset(),
            gui.gear.getValue().getRGB()
         );
      }

      int targetH = this.subOpen ? this.getItemHeight() : 0;
      this.itemHeight = this.animation.get(targetH, gui.length.getValueInt(), gui.easing.getValue());
      if (this.itemHeight > 0.0) {
         Color lineColor = gui.lineColor.getValue();
         Color bgColor = gui.enableBGColor.getValue();
         Render2DUtil.drawRect(context.pose(), this.x, this.y + this.height, this.width, (float)this.itemHeight, bgColor);
         Render2DUtil.drawRect(context.pose(), this.x, this.y + this.height, 1.0F, (float)this.itemHeight, lineColor);
         Render2DUtil.drawRect(
            context.pose(),
            this.x + this.width - 1.0F,
            this.y + this.height,
            1.0F,
            (float)this.itemHeight,
            lineColor
         );
         Render2DUtil.drawRect(
            context.pose(),
            this.x,
            this.y + this.height + (float)this.itemHeight - 1.0F,
            this.width,
            1.0F,
            lineColor
         );
         float subY = this.height + 2;

         for (Item item : this.items) {
            if (!item.isHidden()) {
               item.setHeight(this.height);
               item.setLocation(this.x + 1.0F, this.y + subY);
               item.setWidth(this.width - 9);
               if (subY + item.getHeight() <= this.height + this.itemHeight + 2.0) {
                  item.drawScreen(context, mouseX, mouseY, partialTicks);
               }

               subY += item.getHeight() + 2;
            }
         }
      }
   }

   @Override
   public void mouseClicked(int mouseX, int mouseY, int mouseButton) {
      super.mouseClicked(mouseX, mouseY, mouseButton);
      if (!this.items.isEmpty()) {
         if (mouseButton == 1 && this.isHovering(mouseX, mouseY)) {
            this.subOpen = !this.subOpen;
            sound();
         }

         if (this.subOpen) {
            for (Item item : this.items) {
               if (!item.isHidden()) {
                  item.mouseClicked(mouseX, mouseY, mouseButton);
               }
            }
         }
      }
   }

   @Override
   public void onKeyTyped(char typedChar, int keyCode) {
      super.onKeyTyped(typedChar, keyCode);
      if (!this.items.isEmpty() && this.subOpen) {
         for (Item item : this.items) {
            if (!item.isHidden()) {
               item.onKeyTyped(typedChar, keyCode);
            }
         }
      }
   }

   @Override
   public void onKeyPressed(int key) {
      super.onKeyPressed(key);
      if (!this.items.isEmpty() && this.subOpen) {
         for (Item item : this.items) {
            if (!item.isHidden()) {
               item.onKeyPressed(key);
            }
         }
      }
   }

   public int getButtonHeight() {
      return super.getHeight();
   }

   public int getItemHeight() {
      int h = 3;

      for (Item item : this.items) {
         if (!item.isHidden()) {
            h += item.getHeight() + 2;
         }
      }

      return h;
   }

   @Override
   public int getHeight() {
      return super.getHeight() + (int)this.itemHeight;
   }

   public Module getModule() {
      return this.module;
   }

   @Override
   public void toggle() {
      this.module.toggle();
   }

   @Override
   public boolean getState() {
      return this.module.isOn();
   }
}
