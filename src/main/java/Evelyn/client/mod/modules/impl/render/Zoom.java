package Evelyn.client.mod.modules.impl.render;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.Render3DEvent;
import Evelyn.client.api.utils.math.Animation;
import Evelyn.client.api.utils.math.Easing;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;

public class Zoom extends Module {
   public static Zoom INSTANCE;
   public static boolean on = false;
   public final EnumSetting<Easing> ease = this.add(new EnumSetting<>("Ease", Easing.CubicInOut));
   final SliderSetting fov = this.add(
      new SliderSetting(
         "ZoomFov",
         60.0,
         0.0,
         130.0,
         1.0
      )
   );
   final Animation animation = new Animation();
   private final SliderSetting animTime = this.add(new SliderSetting("AnimTime", 300, 0, 1000));
   public double currentFov;

   public Zoom() {
      super("Zoom", Module.Category.Render);
      this.setChinese("放大");
      INSTANCE = this;
      FlowerClient.EVENT_BUS.subscribe(new Zoom.ZoomAnim());
   }

   @Override
   public void onEnable() {
      if (nullCheck()) {
         this.disable();
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "Zoom";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.ease == setting) {
         return "ease";
      } else if (this.fov == setting) {
         return "fov";
      } else {
         return this.animTime == setting ? "animTime" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public void updateAnimation() {
      if (this.isOn()) {
         this.currentFov = this.animation.get(this.fov.getValue(), this.animTime.getValueInt(), this.ease.getValue());
         on = true;
      } else if (on) {
         this.currentFov = this.animation.get(0.0, this.animTime.getValueInt(), this.ease.getValue());
         if ((int)this.currentFov == 0) {
            on = false;
         }
      }
   }

   public class ZoomAnim {
      @EventListener
      public void onRender3D(Render3DEvent event) {
         Zoom.this.updateAnimation();
      }
   }
}
