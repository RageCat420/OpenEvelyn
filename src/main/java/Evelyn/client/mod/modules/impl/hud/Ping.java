package Evelyn.client.mod.modules.impl.hud;

import Evelyn.api.core.impl.FontManager;
import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.render.TextUtil;
import Evelyn.client.mod.modules.HudElement;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import java.awt.Color;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class Ping extends Module implements HudElement {
   public static Ping INSTANCE;
   private int elementX = 2;
   private int elementY = 62;
   private HudElement.AlignMode alignMode = HudElement.AlignMode.LEFT;
   private final BooleanSetting shadow = this.add(new BooleanSetting("Shadow", true));
   private final ColorSetting color = this.add(new ColorSetting("Color", new Color(208, 0, 0)));
   private int latency = 0;
   private final Timer timer = new Timer();

   public Ping() {
      super("Ping", Module.Category.HUD);
      this.setChinese("延迟显示");
      INSTANCE = this;
   }

   private String buildPingText() {
      return "Ping §f" + this.latency + "ms";
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!nullCheck() && event.isPost()) {
         if (this.timer.passedMs(1000.0)) {
            this.timer.reset();
            if (mc.getConnection() != null && mc.player != null) {
               net.minecraft.client.multiplayer.PlayerInfo entry = mc.getConnection().getPlayerInfo(mc.player.getUUID());
               if (entry != null) {
                  this.latency = entry.getLatency();
               }
            }
         }
      }
   }

   @Override
   public void onRender2D(GuiGraphicsExtractor drawContext, float tickDelta) {
      this.renderElement(drawContext, tickDelta);
   }

   @Override
   public String getElementName() {
      return this.getChinese() != null ? this.getChinese() : this.getName();
   }

   @Override
   public int getElementX() {
      return this.alignMode == HudElement.AlignMode.RIGHT ? this.elementX - this.getElementWidth() : this.elementX;
   }

   @Override
   public void setElementX(int x) {
      if (this.alignMode == HudElement.AlignMode.RIGHT) {
         this.elementX = x + this.getElementWidth();
      } else {
         this.elementX = x;
      }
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
      return (int)FontManager.getWidth(this.buildPingText()) + 4;
   }

   @Override
   public int getElementHeight() {
      return (int)FontManager.getFontHeight() + 2;
   }

   @Override
   public boolean isElementVisible() {
      return this.isOn();
   }

   @Override
   public HudElement.AlignMode getAlignMode() {
      return this.alignMode;
   }

   @Override
   public void setAlignMode(HudElement.AlignMode mode) {
      if (mode != this.alignMode) {
         if (mode == HudElement.AlignMode.RIGHT && this.alignMode == HudElement.AlignMode.LEFT) {
            this.elementX = this.elementX + this.getElementWidth();
         } else if (mode == HudElement.AlignMode.LEFT && this.alignMode == HudElement.AlignMode.RIGHT) {
            this.elementX = this.elementX - this.getElementWidth();
         }

         this.alignMode = mode;
      }
   }

   @Override
   public int getRightAnchorX() {
      return this.alignMode == HudElement.AlignMode.RIGHT ? this.elementX : this.elementX + this.getElementWidth();
   }

   @Override
   public void setRightAnchorX(int rightX) {
      if (this.alignMode == HudElement.AlignMode.RIGHT) {
         this.elementX = rightX;
      } else {
         this.elementX = rightX - this.getElementWidth();
      }
   }

   @Override
   public void renderElement(GuiGraphicsExtractor context, float tickDelta) {
      int renderX = this.getElementX();
      TextUtil.drawString(context, this.buildPingText(), renderX, this.elementY, this.color.getValue().getRGB(), this.shadow.getValue());
   }

   @Override
   public String flowerConfigClassId() {
      return "PingHud";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.shadow == setting) {
         return "shadow";
      } else {
         return this.color == setting ? "color" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
