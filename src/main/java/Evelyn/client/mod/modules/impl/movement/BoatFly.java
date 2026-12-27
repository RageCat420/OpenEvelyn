package Evelyn.client.mod.modules.impl.movement;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.KeyboardInputEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.InputCompatibility;
import Evelyn.client.api.utils.player.MovementUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.boat.Boat;

public class BoatFly extends Module {
   public static BoatFly INSTANCE;
   private final SliderSetting speedConfig = this.add(
      new SliderSetting(
         "Speed", 2.5, 0.1, 10.0
      )
   );
   private final SliderSetting vSpeedConfig = this.add(
      new SliderSetting(
         "VerticalSpeed",
         1.0,
         0.1,
         5.0
      )
   );
   private final SliderSetting doubleTapDelay = this.add(new SliderSetting("DoubleTapDelay", 300, 100, 1000));
   private final Timer timer = new Timer();
   private boolean wasSneakPressed = false;

   public BoatFly() {
      super("BoatFly", Module.Category.Movement);
      this.setChinese("飞船");
      INSTANCE = this;
   }

   @Override
   public void onEnable() {
      this.timer.reset();
      this.wasSneakPressed = false;
   }

   @Override
   public void onDisable() {
      if (!nullCheck() && mc.player.getVehicle() != null) {
         mc.player.getVehicle().setNoGravity(false);
      }
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (!nullCheck()) {
         Entity vehicle = mc.player.getVehicle();
         if (vehicle != null && vehicle instanceof Boat) {
            vehicle.setNoGravity(true);
            double motionY = 0.0;
            if (mc.options.keyJump.isDown()) {
               motionY = this.vSpeedConfig.getValue();
            } else if (mc.options.keyShift.isDown()) {
               motionY = -this.vSpeedConfig.getValue();
            }

            double[] move = MovementUtil.directionSpeed(this.speedConfig.getValueFloat());
            vehicle.setDeltaMovement(move[0], motionY, move[1]);
            vehicle.setYRot(mc.player.getYRot());
         }
      }
   }

   @EventListener(priority = -100)
   public void keyboard(KeyboardInputEvent event) {
      if (!nullCheck()) {
         Entity vehicle = mc.player.getVehicle();
         if (vehicle != null && vehicle instanceof Boat) {
            boolean isSneakKeyDown = mc.options.keyShift.isDown();
            if (isSneakKeyDown && !this.wasSneakPressed) {
               if (!this.timer.passed((long)this.doubleTapDelay.getValue())) {
                  mc.player.removeVehicle();
               } else {
                  this.timer.reset();
               }
            }

            this.wasSneakPressed = isSneakKeyDown;
            InputCompatibility.setSneaking(mc.player.input, false);
         }
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "BoatFly";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.speedConfig == setting) {
         return "speedConfig";
      } else if (this.vSpeedConfig == setting) {
         return "vSpeedConfig";
      } else {
         return this.doubleTapDelay == setting ? "doubleTapDelay" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
