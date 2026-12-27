package Evelyn.client.mod.modules.impl.movement;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.path.BaritoneUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import net.minecraft.client.KeyMapping;

public class AutoWalk extends Module {
   public static AutoWalk INSTANCE;
   private final EnumSetting<AutoWalk.Mode> mode = this.add(new EnumSetting<>("Mode", AutoWalk.Mode.Forward));
   private boolean start;
   private boolean forcingForward;

   public AutoWalk() {
      super("AutoWalk", Module.Category.Movement);
      this.setChinese("自动前进");
      INSTANCE = this;
   }

   @Override
   public void onEnable() {
      this.start = false;
      if (this.mode.is(AutoWalk.Mode.Path) && !BaritoneUtil.loaded) {
         this.sendMessage("§cAutoWalk: Path mode requires a pathing integration; select Forward instead.");
         this.disable();
      }
   }

   @Override
   public void onLogout() {
      this.disable();
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (this.mode.is(AutoWalk.Mode.Forward)) {
         if (mc.screen == null) {
            mc.options.keyUp.setDown(true);
            this.forcingForward = true;
         } else {
            this.releaseForward();
         }
      } else if (this.mode.is(AutoWalk.Mode.Path)) {
         this.releaseForward();
         if (!BaritoneUtil.loaded) {
            this.disable();
            return;
         }
         if (!this.start) {
            BaritoneUtil.forward();
            this.start = true;
         } else if (!BaritoneUtil.isActive()) {
            this.disable();
         }
      }
   }

   @Override
   public void onDisable() {
      this.releaseForward();
      if (this.start) {
         BaritoneUtil.cancelEverything();
      }
   }

   private void releaseForward() {
      if (this.forcingForward) {
         this.forcingForward = false;
         mc.options.keyUp.setDown(false);
         if (mc.screen == null) {
            KeyMapping.setAll();
         }
      }
   }

   public boolean forward() {
      return this.isOn() && this.mode.is(AutoWalk.Mode.Forward);
   }

   @Override
   public String flowerConfigClassId() {
      return "AutoWalk";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      return this.mode == setting ? "mode" : super.flowerConfigSettingFieldId(setting);
   }

   public enum Mode {
      Forward,
      Path;
   }
}
