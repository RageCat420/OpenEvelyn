package Evelyn.client.mod.modules.impl.player;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.LookDirectionEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;

public class Yaw extends Module {
   public static Yaw INSTANCE;
   private final BooleanSetting yawLock = this.add(new BooleanSetting("YawLock", true));
   private final BooleanSetting smart = this.add(new BooleanSetting("Smart", true));
   private final SliderSetting yaw = this.add(
      new SliderSetting(
         "Yaw",
         0.0,
         -180.0,
         180.0,
         0.1,
         () -> !this.smart.getValue()
      )
   );
   private final BooleanSetting pitchLock = this.add(new BooleanSetting("PitchLock", true));
   private final SliderSetting pitch = this.add(
      new SliderSetting(
         "Pitch",
         0.0,
         -90.0,
         90.0,
         0.1
      )
   );
   private final BooleanSetting lock = this.add(new BooleanSetting("Lock", true));

   public Yaw() {
      super("Yaw", Module.Category.Player);
      this.setChinese("视角锁定");
      INSTANCE = this;
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (this.yawLock.getValue()) {
         mc.player
            .setYRot(
               this.smart.getValue()
                  ? Math.round((mc.player.getYRot() + 1.0F) / 45.0F) * 45.0F
                  : this.yaw.getValueFloat()
            );
      }

      if (this.pitchLock.getValue()) {
         mc.player.setXRot(this.pitch.getValueFloat());
      }
   }

   @EventListener
   public void onLookDirection(LookDirectionEvent event) {
      if (this.lock.getValue()) {
         event.cancel();
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "Yaw";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.yawLock == setting) {
         return "yawLock";
      } else if (this.smart == setting) {
         return "smart";
      } else if (this.yaw == setting) {
         return "yaw";
      } else if (this.pitchLock == setting) {
         return "pitchLock";
      } else if (this.pitch == setting) {
         return "pitch";
      } else {
         return this.lock == setting ? "lock" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
