package Evelyn.client.mod.modules.impl.hud;

import Evelyn.api.core.impl.FontManager;
import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.render.TextUtil;
import Evelyn.client.mod.modules.HudElement;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import java.awt.Color;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class Packets extends Module implements HudElement {
   public static Packets INSTANCE;
   private int elementX = 2;
   private int elementY = 122;
   private final BooleanSetting shadow = this.add(new BooleanSetting("Shadow", true));
   private final ColorSetting color = this.add(new ColorSetting("Color", new Color(208, 0, 0)));
   private final AtomicInteger received = new AtomicInteger();
   private final AtomicInteger sent = new AtomicInteger();
   private int receivedCount = 0;
   private int sentCount = 0;
   private final Timer timer = new Timer();

   public Packets() {
      super("Packets", Module.Category.HUD);
      this.setChinese("数据包显示");
      INSTANCE = this;
   }

   private String buildPacketsText() {
      return "Packets §f" + this.receivedCount + "<-" + this.sentCount;
   }

   @EventListener
   public void onReceive(PacketEvent.Receive e) {
      this.received.incrementAndGet();
   }

   @EventListener
   public void onMainReceive(PacketEvent.MainReceive e) {
      if (FlowerClient.MODULE == null) {
         this.received.incrementAndGet();
      }
   }

   @EventListener
   public void onSend(PacketEvent.Send e) {
      this.countOutgoing();
   }

   @EventListener
   public void onSent(PacketEvent.Sent e) {
      if (FlowerClient.MODULE == null) {
         this.countOutgoing();
      }
   }

   private void countOutgoing() {
      this.sent.incrementAndGet();
   }

   @Override
   public void onRender2D(GuiGraphicsExtractor drawContext, float tickDelta) {
      if (this.timer.passedMs(150.0)) {
         this.receivedCount = this.received.getAndSet(0);
         this.sentCount = this.sent.getAndSet(0);
         this.timer.reset();
      }

      this.renderElement(drawContext, tickDelta);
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
      return (int)FontManager.getWidth(this.buildPacketsText()) + 4;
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
   public void renderElement(GuiGraphicsExtractor context, float tickDelta) {
      TextUtil.drawString(context, this.buildPacketsText(), this.elementX, this.elementY, this.color.getValue().getRGB(), this.shadow.getValue());
   }

   @Override
   public String flowerConfigClassId() {
      return "PacketHud";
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
