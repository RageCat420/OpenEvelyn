package Evelyn.client.mod.modules.impl.movement;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.MoveEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.MovementUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BindSetting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;

public class BurstStrafe extends Module {
   public static BurstStrafe INSTANCE;
   private final BindSetting burstKey = this.add(new BindSetting("BurstKey", -1));
   private final SliderSetting doubleTapWindow = this.add(
      new SliderSetting(
            "DoubleTap",
            0.3,
            0.1,
            1.0,
            0.05
         )
         .setSuffix("s")
   );
   private final SliderSetting airSpeed = this.add(
      new SliderSetting(
         "Speed",
         0.6,
         0.1,
         2.0,
         0.01
      )
   );
   private final BooleanSetting slowFall = this.add(new BooleanSetting("SlowFall", true));
   private final SliderSetting fallSpeed = this.add(
      new SliderSetting(
            "FallSpeed",
            0.05,
            0.01,
            0.5,
            0.01,
            this.slowFall::getValue
         )
         .setSuffix("b/t")
   );
   private final Timer timer = new Timer();
   private boolean g = false;
   private boolean h = false;
   private boolean i = false;

   public BurstStrafe() {
      super("BurstStrafe", "Double-tap key to activate air burst strafe", Module.Category.Movement);
      this.setChinese("爆发加速");
      INSTANCE = this;
   }

   @Override
   public void onEnable() {
      this.i = false;
      this.h = false;
      this.g = false;
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (!nullCheck()) {
         boolean var2 = this.burstKey.isPressed();
         if (var2 && !this.g) {
            if (this.h && !this.timer.passedMs((long)(this.doubleTapWindow.getValue() * 1000.0))) {
               this.i = true;
               this.h = false;
            } else {
               this.h = true;
               this.timer.reset();
            }
         }

         this.g = var2;
         if (this.i && mc.player.onGround()) {
            this.i = false;
         }
      }
   }

   @EventListener
   public void onMove(MoveEvent event) {
      if (!nullCheck() && this.i && !mc.player.onGround() && MovementUtil.isMoving()) {
         if (this.slowFall.getValue()) {
            double var2 = MovementUtil.getMotionY();
            if (var2 < 0.0) {
               MovementUtil.setMotionY(Math.max(var2, -this.fallSpeed.getValue()));
            }
         }

         double[] array = MovementUtil.directionSpeed(this.airSpeed.getValue());
         event.setX(array[0]);
         event.setZ(array[1]);
      }
   }

   @Override
   public String getInfo() {
      return this.i ? "Bursting" : null;
   }

   @Override
   public String flowerConfigClassId() {
      return "BurstStrafe";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.burstKey == setting) {
         return "burstKey";
      } else if (this.doubleTapWindow == setting) {
         return "doubleTapWindow";
      } else if (this.airSpeed == setting) {
         return "airSpeed";
      } else if (this.slowFall == setting) {
         return "slowFall";
      } else {
         return this.fallSpeed == setting ? "fallSpeed" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
