package Evelyn.client.mod.modules.impl.player;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.KeyboardInputEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.events.impl.UpdateRotateEvent;
import Evelyn.client.api.utils.math.MathUtil;
import Evelyn.client.api.utils.path.BaritoneUtil;
import Evelyn.client.api.utils.player.InputCompatibility;
import Evelyn.client.api.utils.player.MovementUtil;
import Evelyn.client.core.impl.RotationManager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import com.mojang.blaze3d.vertex.PoseStack;

public class Freecam extends Module {
   public static Freecam INSTANCE;
   private final SliderSetting speed = this.add(
      new SliderSetting("HSpeed", 1.0, 0.0, 3.0)
   );
   private final SliderSetting hspeed = this.add(
      new SliderSetting("VSpeed", 0.42, 0.0, 3.0)
   );
   private final BooleanSetting rotate = this.add(new BooleanSetting("Rotate", true));
   private float d;
   private float e;
   private float f;
   private float g;
   private double h;
   private double i;
   private double j;
   private double k;
   private double l;
   private double m;
   private float n;
   private float o;

   public Freecam() {
      super("Freecam", Module.Category.Player);
      this.setChinese("自由相机");
      INSTANCE = this;
   }

   @Override
   public void onEnable() {
      if (nullCheck()) {
         this.disable();
      } else {
         this.n = this.a();
         this.o = this.b();
         this.e = this.b();
         this.d = this.a();
         this.g = this.e;
         this.f = this.d;
         this.h = mc.player.getX();
         this.i = mc.player.getY() + mc.player.getEyeHeight(mc.player.getPose());
         this.j = mc.player.getZ();
         this.k = this.h;
         this.l = this.i;
         this.m = this.j;
      }
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (this.rotate.getValue() && mc.hitResult != null && mc.hitResult.getLocation() != null) {
         float[] angle = RotationManager.getRotation(mc.hitResult.getLocation());
         this.n = angle[0];
         this.o = angle[1];
      }

      if (BaritoneUtil.isPathing()) {
         double[] motion = MovementUtil.directionSpeed(this.speed.getValue());
         this.k = this.h;
         this.l = this.i;
         this.m = this.j;
         this.h = this.h + motion[0];
         this.j = this.j + motion[1];
         if (mc.options.keyJump.isDown()) {
            this.i = this.i + this.hspeed.getValue();
         }

         if (mc.options.keyShift.isDown()) {
            this.i = this.i - this.hspeed.getValue();
         }
      }
   }

   @EventListener(priority = 200)
   public void onRotate(UpdateRotateEvent event) {
      if (!BaritoneUtil.isPathing() && !event.isModified()) {
         event.setYawWithoutSync(this.n);
         event.setPitchWithoutSync(this.o);
      }
   }

   @Override
   public void onRender3D(PoseStack matrixStack) {
      this.f = this.d;
      this.g = this.e;
      this.d = this.a();
      this.e = this.b();
   }

   private float a() {
      return mc.player.getYRot();
   }

   private float b() {
      return mc.player.getXRot();
   }

   @EventListener
   public void onKeyboardInput(KeyboardInputEvent event) {
      if (mc.player != null) {
         double[] motion = MovementUtil.directionSpeed(this.speed.getValue());
         this.k = this.h;
         this.l = this.i;
         this.m = this.j;
         this.h = this.h + motion[0];
         this.j = this.j + motion[1];
         if (mc.options.keyJump.isDown()) {
            this.i = this.i + this.hspeed.getValue();
         }

         if (mc.options.keyShift.isDown()) {
            this.i = this.i - this.hspeed.getValue();
         }

         InputCompatibility.setForward(mc.player.input, 0.0F);
         InputCompatibility.setStrafe(mc.player.input, 0.0F);
         InputCompatibility.setJumping(mc.player.input, false);
         InputCompatibility.setSneaking(mc.player.input, false);
      }
   }

   public float getFakeYaw() {
      return MathUtil.interpolate(this.f, this.d, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
   }

   public float getFakePitch() {
      return MathUtil.interpolate(this.g, this.e, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
   }

   public double getFakeX() {
      return MathUtil.interpolate(this.k, this.h, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
   }

   public double getFakeY() {
      return MathUtil.interpolate(this.l, this.i, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
   }

   public double getFakeZ() {
      return MathUtil.interpolate(this.m, this.j, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
   }

   @Override
   public String flowerConfigClassId() {
      return "Freecam";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.speed == setting) {
         return "speed";
      } else if (this.hspeed == setting) {
         return "hspeed";
      } else {
         return this.rotate == setting ? "rotate" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
