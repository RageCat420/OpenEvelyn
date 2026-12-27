package Evelyn.client.mod.modules.impl.movement;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.asm.accessors.ILivingEntity;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;

public class NoJumpDelay extends Module {
   public static NoJumpDelay INSTANCE;

   public NoJumpDelay() {
      super("NoJumpDelay", Module.Category.Movement);
      this.setChinese("无跳跃冷却");
      INSTANCE = this;
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      ((ILivingEntity)mc.player).setLastJumpCooldown(0);
   }

   @Override
   public String flowerConfigClassId() {
      return "NoJumpDelay";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      return super.flowerConfigSettingFieldId(setting);
   }
}
