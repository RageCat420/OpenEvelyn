package Evelyn.client.mod.modules.impl.client;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.api.utils.win.ImeUtils;
import Evelyn.client.api.events.impl.Render2DEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.render.Render2DUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.awt.Color;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractCommandBlockEditScreen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.client.gui.screens.inventory.JigsawBlockEditScreen;
import net.minecraft.client.gui.screens.inventory.StructureBlockEditScreen;

public class CNInputFix extends Module {
   public static CNInputFix INSTANCE;
   public final SliderSetting posX = this.add(
      new SliderSetting(
         "PosX",
         20.0,
         0.0,
         1000.0,
         1.0
      )
   );
   public final SliderSetting posY = this.add(
      new SliderSetting(
         "PosY",
         20.0,
         0.0,
         1000.0,
         1.0
      )
   );
   public final BooleanSetting horizontal = this.add(new BooleanSetting("Horizontal", true));
   public final ColorSetting bgColor = this.add(new ColorSetting("BgColor", new Color(30, 30, 40, 200)));
   public final ColorSetting compColor = this.add(new ColorSetting("CompColor", new Color(80, 200, 120)));
   public final ColorSetting textColor = this.add(new ColorSetting("TextColor", new Color(255, 255, 255)));
   public final SliderSetting bgRadius = this.add(
      new SliderSetting(
         "BgRadius",
         4.0,
         0.0,
         10.0,
         1.0
      )
   );
   private boolean wasTyping = true;

   public CNInputFix() {
      super("CNInputFix", Module.Category.Client);
      this.setChinese("中文输入法");
      INSTANCE = this;
   }

   @Override
   public void onEnable() {
      super.onEnable();
      ImeUtils.startImeMonitor();
      this.wasTyping = true;
   }

   @Override
   public void onDisable() {
      super.onDisable();
      ImeUtils.stopImeMonitor();
      ImeUtils.setImeAllowed(true);
   }

   private boolean isTypingScreen() {
      if (mc != null && mc.screen != null) {
         Screen s = mc.screen;
         if (s.getFocused() instanceof EditBox) {
            return true;
         } else if (s instanceof ChatScreen) {
            return true;
         } else if (s instanceof AbstractSignEditScreen) {
            return true;
         } else if (s instanceof AnvilScreen) {
            return true;
         } else if (s instanceof BookEditScreen) {
            return true;
         } else if (s instanceof AbstractCommandBlockEditScreen) {
            return true;
         } else {
            return s instanceof JigsawBlockEditScreen ? true : s instanceof StructureBlockEditScreen;
         }
      } else {
         return false;
      }
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (this.isOn() && mc != null) {
         boolean isTypingNow = this.isTypingScreen();
         if (isTypingNow != this.wasTyping) {
            this.wasTyping = isTypingNow;
            ImeUtils.setImeAllowed(isTypingNow);
         }
      }
   }

   @EventListener
   public void onRender2D(Render2DEvent event) {
      try {
         if (!this.isOn() || mc.screen == null) {
            return;
         }

         if (!this.isTypingScreen()) {
            return;
         }

         ImeUtils.ImeData ime = ImeUtils.getImeData();
         if (ime.composition == null || ime.composition.isEmpty()) {
            return;
         }

         GuiGraphicsExtractor ctx = event.drawContext;
         Font tr = mc.font;
         float padding = 4.0F;
         float radius = this.bgRadius.getValueFloat();
         float x = this.posX.getValueFloat();
         float y = this.posY.getValueFloat();
         if (x == 20.0F && y == 20.0F) {
            x = mc.getWindow().getGuiScaledWidth() / 2.0F - 50.0F;
            y = mc.getWindow().getGuiScaledHeight() - 50.0F;
         }

         if (this.horizontal.getValue()) {
            float totalW = tr.width(ime.composition + " ");

            for (String c : ime.candidates) {
               totalW += tr.width(c + "  ");
            }

            float boxW = totalW + padding * 2.0F;
            float boxH = 9 * 2 + padding * 3.0F;
            Render2DUtil.drawRoundedRect(ctx.pose(), x, y, boxW, boxH, radius, this.bgColor.getValue());
            ctx.text(tr, ime.composition, (int)(x + padding), (int)(y + padding), this.compColor.getValue().getRGB());
            float curX = x + padding;
            float candY = y + padding * 2.0F + 9.0F;

            for (String cand : ime.candidates) {
               ctx.text(tr, cand, (int)curX, (int)candY, this.textColor.getValue().getRGB());
               curX += tr.width(cand + "  ");
            }
         } else {
            float maxW = tr.width(ime.composition);

            for (String c : ime.candidates) {
               float w = tr.width(c);
               if (w > maxW) {
                  maxW = w;
               }
            }

            float boxW = maxW + padding * 2.0F;
            float boxH = 9 + ime.candidates.size() * (9 + 2) + padding * 2.0F;
            Render2DUtil.drawRoundedRect(ctx.pose(), x, y, boxW, boxH, radius, this.bgColor.getValue());
            ctx.text(tr, ime.composition, (int)(x + padding), (int)(y + padding), this.compColor.getValue().getRGB());
            float curY = y + padding + 9.0F + 2.0F;

            for (String cand : ime.candidates) {
               ctx.text(tr, cand, (int)(x + padding), (int)curY, this.textColor.getValue().getRGB());
               curY += 9 + 2;
            }
         }
      } catch (Throwable error) {
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "CNInputFix";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.posX == setting) {
         return "posX";
      } else if (this.posY == setting) {
         return "posY";
      } else if (this.horizontal == setting) {
         return "horizontal";
      } else if (this.bgColor == setting) {
         return "bgColor";
      } else if (this.compColor == setting) {
         return "compColor";
      } else if (this.textColor == setting) {
         return "textColor";
      } else {
         return this.bgRadius == setting ? "bgRadius" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
