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

public class SuperLongJump extends Module {
   public static SuperLongJump INSTANCE;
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
   private final SliderSetting duration = this.add(
      new SliderSetting(
            "Duration",
            2.0,
            0.1,
            10.0,
            0.1
         )
         .setSuffix("s")
   );
   private final SliderSetting cooldown = this.add(
      new SliderSetting(
            "Cooldown",
            3.0,
            0.0,
            30.0,
            0.5
         )
         .setSuffix("s")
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
   private final BooleanSetting disableStrafeSpeed = this.add(new BooleanSetting("DisableStrafeSpeed", true));
   private final Timer timer = new Timer();
   private final Timer timer2 = new Timer();
   private final Timer timer3 = new Timer();
   private boolean wasBurstKeyPressed = false;
   private boolean firstTapPending = false;
   private boolean jumpActive = false;
   private boolean strafeSpeedDisabled = false;

   public SuperLongJump() {
      super("SuperLongJump", "Double-tap key to activate super long jump", Module.Category.Movement);
      this.setChinese("超级远跳");
      INSTANCE = this;
   }

   @Override
   public void onEnable() {
      this.jumpActive = false;
      this.firstTapPending = false;
      this.wasBurstKeyPressed = false;
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (!nullCheck()) {
         boolean burstPressed = this.burstKey.isPressed();
         if (burstPressed && !this.wasBurstKeyPressed) {
            if (this.firstTapPending && !this.timer.passedMs((long)(this.doubleTapWindow.getValue() * 1000.0))) {
               if (this.cooldown.getValue() <= 0.0
                  || this.timer3.passedMs((long)(this.cooldown.getValue() * 1000.0))) {
                  if (this.disableStrafeSpeed.getValue()
                     && Evelyn.client.mod.modules.impl.movement.StrafeSpeed.INSTANCE != null
                     && Evelyn.client.mod.modules.impl.movement.StrafeSpeed.INSTANCE.isOn()) {
                     Evelyn.client.mod.modules.impl.movement.StrafeSpeed.INSTANCE.disable();
                     this.strafeSpeedDisabled = true;
                  }

                  this.jumpActive = true;
                  this.timer2.reset();
                  this.firstTapPending = false;
               }
            } else {
               this.firstTapPending = true;
               this.timer.reset();
            }
         }

         this.wasBurstKeyPressed = burstPressed;
         if (this.jumpActive && this.timer2.passedMs((long)(this.duration.getValue() * 1000.0))) {
            this.jumpActive = false;
            this.timer3.reset();
            if (this.strafeSpeedDisabled && Evelyn.client.mod.modules.impl.movement.StrafeSpeed.INSTANCE != null && !Evelyn.client.mod.modules.impl.movement.StrafeSpeed.INSTANCE.isOn()) {
               Evelyn.client.mod.modules.impl.movement.StrafeSpeed.INSTANCE.enable();
            }

            this.strafeSpeedDisabled = false;
         }
      }
   }

   @EventListener
   public void onMove(MoveEvent event) {
      if (!nullCheck()) {
         if (this.jumpActive && this.timer2.passedMs((long)(this.duration.getValue() * 1000.0))) {
            this.jumpActive = false;
            this.timer3.reset();
            if (this.strafeSpeedDisabled && Evelyn.client.mod.modules.impl.movement.StrafeSpeed.INSTANCE != null && !Evelyn.client.mod.modules.impl.movement.StrafeSpeed.INSTANCE.isOn()) {
               Evelyn.client.mod.modules.impl.movement.StrafeSpeed.INSTANCE.enable();
            }

            this.strafeSpeedDisabled = false;
         } else if (this.jumpActive && !mc.player.onGround() && MovementUtil.isMoving()) {
            if (this.slowFall.getValue()) {
               double motionY = MovementUtil.getMotionY();
               if (motionY < 0.0) {
                  MovementUtil.setMotionY(Math.max(motionY, -this.fallSpeed.getValue()));
               }
            }

            double[] array = MovementUtil.directionSpeed(this.airSpeed.getValue());
            event.setX(array[0]);
            event.setZ(array[1]);
         }
      }
   }

   @Override
   public String getInfo() {
      if (this.jumpActive) {
         long durationValue = (long)(this.duration.getValue() * 1000.0) - this.timer2.getMs();
         return String.format("%.1fs", Math.max(0.0, durationValue / 1000.0));
      } else {
         return null;
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "SuperLongJump";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.burstKey == setting) {
         return "burstKey";
      } else if (this.doubleTapWindow == setting) {
         return "doubleTapWindow";
      } else if (this.airSpeed == setting) {
         return "airSpeed";
      } else if (this.duration == setting) {
         return "duration";
      } else if (this.cooldown == setting) {
         return "cooldown";
      } else if (this.slowFall == setting) {
         return "slowFall";
      } else if (this.fallSpeed == setting) {
         return "fallSpeed";
      } else {
         return this.disableStrafeSpeed == setting ? "disableStrafeSpeed" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
