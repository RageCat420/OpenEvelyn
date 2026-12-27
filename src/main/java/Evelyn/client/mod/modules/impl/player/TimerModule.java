package Evelyn.client.mod.modules.impl.player;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.math.Easing;
import Evelyn.client.api.utils.math.FadeUtils;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.MovementUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BindSetting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.awt.Color;
import java.text.DecimalFormat;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;

public class TimerModule extends Module {
   public static TimerModule INSTANCE;
   public final SliderSetting multiplier = this.add(
      new SliderSetting(
         "Speed",
         1.0,
         0.1,
         5.0,
         0.01
      )
   );
   public final BindSetting boostKey = this.add(new BindSetting("HoldKey", -1));
   public final SliderSetting boost = this.add(
      new SliderSetting(
         "OnKey",
         1.0,
         0.1,
         10.0,
         0.01
      )
   );
   final DecimalFormat df = new DecimalFormat("0.0");
   private final BooleanSetting tickShift = this.add(new BooleanSetting("TickShift", true).setParent());
   private final SliderSetting shiftTimer = this.add(
      new SliderSetting(
         "ShiftTimer",
         2.0,
         1.0,
         10.0,
         0.1,
         this.tickShift::isOpen
      )
   );
   private final SliderSetting accumulate = this.add(
      new SliderSetting(
            "Charge",
            2000.0,
            1.0,
            10000.0,
            50.0,
            this.tickShift::isOpen
         )
         .setSuffix("ms")
   );
   private final SliderSetting minAccumulate = this.add(
      new SliderSetting(
            "MinCharge",
            500.0,
            1.0,
            10000.0,
            50.0,
            this.tickShift::isOpen
         )
         .setSuffix("ms")
   );
   private final BooleanSetting smooth = this.add(new BooleanSetting("Smooth", true, this.tickShift::isOpen).setParent());
   private final EnumSetting<Easing> enumSetting = this.add(new EnumSetting<>("Ease", Easing.CubicInOut, () -> this.smooth.isOpen() && this.tickShift.isOpen()));
   private final BooleanSetting reset = this.add(new BooleanSetting("Reset", true, this.tickShift::isOpen));
   private final BooleanSetting indicator = this.add(new BooleanSetting("Indicator", true, this.tickShift::isOpen).setParent());
   private final ColorSetting work = this.add(new ColorSetting("Completed", new Color(0, 255, 0), () -> this.indicator.isOpen() && this.tickShift.isOpen()));
   private final ColorSetting charging = this.add(new ColorSetting("Charging", new Color(255, 0, 0), () -> this.indicator.isOpen() && this.tickShift.isOpen()));
   private final SliderSetting yOffset = this.add(
      new SliderSetting(
         "YOffset",
         0.0,
         -200.0,
         200.0,
         1.0,
         () -> this.indicator.isOpen() && this.tickShift.isOpen()
      )
   );
   private final Timer timer2 = new Timer();
   private final Timer timer3 = new Timer();
   private final FadeUtils end = new FadeUtils(500L);
   long lastMs = 0L;
   boolean moving = false;

   public TimerModule() {
      super("Timer", Module.Category.Player);
      this.setChinese("时间加速");
      INSTANCE = this;
   }

   @Override
   public void onDisable() {
      FlowerClient.TIMER.reset();
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      FlowerClient.TIMER.tryReset();
   }

   @Override
   public void onEnable() {
      FlowerClient.TIMER.reset();
   }

   @Override
   public void onRender2D(GuiGraphicsExtractor drawContext, float tickDelta) {
      if (this.tickShift.getValue()) {
         this.timer2.setMs(Math.min(Math.max(0L, this.timer2.getMs()), this.accumulate.getValueInt()));
         if (MovementUtil.isMoving() && !EntityUtil.isInsideBlock()) {
            if (!this.moving) {
               if (this.timer2.passedMs(this.minAccumulate.getValue())) {
                  this.timer3.reset();
                  this.lastMs = this.timer2.getMs();
               } else {
                  this.lastMs = 0L;
               }

               this.moving = true;
            }

            this.timer2.reset();
            if (this.timer3.passed(this.lastMs)) {
               FlowerClient.TIMER.reset();
            } else if (this.smooth.getValue()) {
               double timer = FlowerClient.TIMER.getDefault()
                  + (1.0 - this.end.ease(this.enumSetting.getValue()))
                     * (this.shiftTimer.getValueFloat() - 1.0F)
                     * (this.lastMs / this.accumulate.getValue());
               FlowerClient.TIMER.set((float)Math.max(FlowerClient.TIMER.getDefault(), timer));
            } else {
               FlowerClient.TIMER.set(this.shiftTimer.getValueFloat());
            }
         } else {
            if (this.moving) {
               FlowerClient.TIMER.reset();
               if (this.reset.getValue()) {
                  this.timer2.reset();
               } else {
                  this.timer2.setMs(Math.max(this.lastMs - this.timer3.getMs(), 0L));
               }

               this.moving = false;
            }

            this.end.setLength(this.timer2.getMs());
            this.end.reset();
         }

         if (this.indicator.getValue()) {
            double current = this.moving ? Math.max(this.lastMs - this.timer3.getMs(), 0L) : this.timer2.getMs();
            boolean completed = this.moving && current > 0.0 || current >= this.minAccumulate.getValueInt();
            double max = this.accumulate.getValue();
            String text = this.df.format(current / max * 100.0) + "%";
            drawContext.text(
               mc.font,
               text,
               mc.getWindow().getGuiScaledWidth() / 2 - mc.font.width(text) / 2,
               mc.getWindow().getGuiScaledHeight() / 2 + 9 - this.yOffset.getValueInt(),
               completed ? this.work.getValue().getRGB() : this.charging.getValue().getRGB(),
               true
            );
         }
      }
   }

   @Override
   public String getInfo() {
      if (!this.tickShift.getValue()) {
         return null;
      }

      double current = this.moving ? Math.max(this.lastMs - this.timer3.getMs(), 0L) : this.timer2.getMs();
      double max = this.accumulate.getValue();
      double percent = Math.min(current / max * 100.0, 100.0);
      return this.df.format(percent) + "%";
   }

   @EventListener
   public void onReceivePacket(PacketEvent.Receive event) {
      if (event.getPacket() instanceof ClientboundPlayerPositionPacket) {
         this.lastMs = 0L;
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "TimerModule";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.multiplier == setting) {
         return "multiplier";
      } else if (this.boostKey == setting) {
         return "boostKey";
      } else if (this.boost == setting) {
         return "boost";
      } else if (this.tickShift == setting) {
         return "tickShift";
      } else if (this.shiftTimer == setting) {
         return "shiftTimer";
      } else if (this.accumulate == setting) {
         return "accumulate";
      } else if (this.minAccumulate == setting) {
         return "minAccumulate";
      } else if (this.smooth == setting) {
         return "smooth";
      } else if (this.enumSetting == setting) {
         return "ease";
      } else if (this.reset == setting) {
         return "reset";
      } else if (this.indicator == setting) {
         return "indicator";
      } else if (this.work == setting) {
         return "work";
      } else if (this.charging == setting) {
         return "charging";
      } else {
         return this.yOffset == setting ? "yOffset" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
