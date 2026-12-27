package Evelyn.client.mod.modules.impl.movement;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.KeyboardInputEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.events.impl.UpdateRotateEvent;
import Evelyn.client.api.utils.math.MathUtil;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.path.BaritoneUtil;
import Evelyn.client.api.utils.path.TPUtils;
import Evelyn.client.api.utils.player.InputCompatibility;
import Evelyn.client.api.utils.player.MovementUtil;
import Evelyn.client.core.impl.RotationManager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.combat.Aura;
import Evelyn.client.mod.modules.impl.exploit.MaceSpoof;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.phys.Vec3;

public class FlatMace extends Module {
   public static FlatMace INSTANCE;
   private final SliderSetting height = this.add(
      new SliderSetting(
         "Height",
         5.0,
         1.0,
         30.0,
         0.5
      )
   );
   private final SliderSetting delay = this.add(
      new SliderSetting(
         "Delay",
         200.0,
         10.0,
         2000.0,
         10.0
      )
   );
   private final BooleanSetting holdMode = this.add(new BooleanSetting("HoldMode", true));
   private final BooleanSetting autoMaceSpoof = this.add(new BooleanSetting("AutoMaceSpoof", true));
   private final BooleanSetting internalCam = this.add(new BooleanSetting("InternalCam", false).setParent());
   private final SliderSetting camSpeed = this.add(
      new SliderSetting(
         "HSpeed",
         1.0,
         0.0,
         3.0,
         () -> this.internalCam.getValue()
      )
   );
   private final SliderSetting camVSpeed = this.add(
      new SliderSetting(
         "VSpeed",
         0.42,
         0.0,
         3.0,
         () -> this.internalCam.getValue()
      )
   );
   private final BooleanSetting camRotate = this.add(new BooleanSetting("Rotate", true, () -> this.internalCam.getValue()));
   private final Timer timer = new Timer();
   private float i;
   private float j;
   private float k;
   private float l;
   private double m;
   private double n;
   private double o;
   private double p;
   private double q;
   private double r;
   private float s;
   private float t;
   private boolean u;
   private boolean v;
   private MaceSpoof.LagMode lagMode;
   private MaceSpoof.TimerMode timerMode;
   private double y;

   public FlatMace() {
      super("FlatMace", Module.Category.Mace);
      this.setChinese("平地锤");
      INSTANCE = this;
   }

   @Override
   public String getInfo() {
      return String.format("+%.1f %.0fms", this.height.getValue(), this.delay.getValue());
   }

   @Override
   public void onEnable() {
      this.timer.reset();
      if (nullCheck()) {
         this.disable();
      } else {
         if (this.internalCam.getValue()) {
            this.s = this.a();
            this.t = this.b();
            this.j = this.b();
            this.i = this.a();
            this.l = this.j;
            this.k = this.i;
            this.m = mc.player.getX();
            this.n = mc.player.getY() + mc.player.getEyeHeight(mc.player.getPose());
            this.o = mc.player.getZ();
            this.p = this.m;
            this.q = this.n;
            this.r = this.o;
         }

         if (this.autoMaceSpoof.getValue()) {
            if (MaceSpoof.INSTANCE != null && !MaceSpoof.INSTANCE.isOn()) {
               this.u = true;
               this.lagMode = MaceSpoof.INSTANCE.getLagMode();
               this.timerMode = MaceSpoof.INSTANCE.getTimerMode();
               this.y = MaceSpoof.INSTANCE.getLandDistance();
               MaceSpoof.INSTANCE.enable();
               MaceSpoof.INSTANCE.setLagMode(MaceSpoof.LagMode.Progressive);
            } else {
               this.u = false;
            }
         }

         if (Aura.INSTANCE != null && !Aura.INSTANCE.isOn()) {
            this.v = true;
            Aura.INSTANCE.enable();
         } else {
            this.v = false;
         }
      }
   }

   @Override
   public void onDisable() {
      boolean wasMaceSpoofEnabledByUs = this.u;
      this.v = false;
      this.u = false;
      if (Aura.INSTANCE != null && Aura.INSTANCE.isOn()) {
         try {
            Aura.INSTANCE.disable();
         } catch (Throwable error3) {
         }
      }

      if (MaceSpoof.INSTANCE != null && MaceSpoof.INSTANCE.isOn()) {
         try {
            if (wasMaceSpoofEnabledByUs) {
               MaceSpoof.INSTANCE.setLagMode(this.lagMode);
               MaceSpoof.INSTANCE.setTimerMode(this.timerMode);
               MaceSpoof.INSTANCE.setLandDistance(this.y);
            }
         } catch (Throwable error) {
         }

         try {
            MaceSpoof.INSTANCE.disable();
         } catch (Throwable error2) {
         }
      }
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (this.internalCam.getValue()) {
         if (this.camRotate.getValue() && mc.getCameraEntity() != null && mc.getCameraEntity().position() != null) {
            float[] array2 = RotationManager.getRotation(mc.getCameraEntity().position());
            this.s = array2[0];
            this.t = array2[1];
         }

         if (BaritoneUtil.isPathing()) {
            double[] array = MovementUtil.directionSpeed(this.camSpeed.getValue());
            this.p = this.m;
            this.q = this.n;
            this.r = this.o;
            this.m = this.m + array[0];
            this.o = this.o + array[1];
            if (mc.options.keyUp.isDown()) {
               this.n = this.n + this.camVSpeed.getValue();
            }

            if (mc.options.keyDown.isDown()) {
               this.n = this.n - this.camVSpeed.getValue();
            }
         }
      }
   }

   @EventListener(priority = 200)
   public void onRotate(UpdateRotateEvent event) {
      if (this.internalCam.getValue() && !nullCheck() && this.isOn() && !BaritoneUtil.isPathing() && !event.isModified()) {
         event.setYawWithoutSync(this.s);
         event.setPitchWithoutSync(this.t);
      }
   }

   @Override
   public void onRender3D(PoseStack poseStack) {
      if (this.internalCam.getValue() && !nullCheck() && this.isOn()) {
         this.k = this.i;
         this.l = this.j;
         this.i = this.a();
         this.j = this.b();
      }
   }

   private float a() {
      return mc.player.getYRot();
   }

   private float b() {
      return mc.player.getXRot();
   }

   @EventListener
   public void onKeyboardInput(KeyboardInputEvent keyboardInputEvent) {
      if (this.internalCam.getValue() && !nullCheck() && this.isOn() && mc.player != null) {
         double[] array = MovementUtil.directionSpeed(this.camSpeed.getValue());
         this.p = this.m;
         this.q = this.n;
         this.r = this.o;
         this.m = this.m + array[0];
         this.o = this.o + array[1];
         if (mc.options.keyUp.isDown()) {
            this.n = this.n + this.camVSpeed.getValue();
         }

         if (mc.options.keyDown.isDown()) {
            this.n = this.n - this.camVSpeed.getValue();
         }

         InputCompatibility.setForward(mc.player.input, 0.0F);
         InputCompatibility.setStrafe(mc.player.input, 0.0F);
         InputCompatibility.setJumping(mc.player.input, false);
         InputCompatibility.setSneaking(mc.player.input, false);
      }
   }

   public double getFakeX() {
      return MathUtil.interpolate(this.p, this.m, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
   }

   public double getFakeY() {
      return MathUtil.interpolate(this.q, this.n, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
   }

   public double getFakeZ() {
      return MathUtil.interpolate(this.r, this.o, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
   }

   public float getFakeYaw() {
      return MathUtil.interpolate(this.k, this.i, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
   }

   public float getFakePitch() {
      return MathUtil.interpolate(this.l, this.j, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!nullCheck() && !event.isPost() && (!this.holdMode.getValue() || mc.options.keyUp.isDown()) && this.timer.passedMs((long)this.delay.getValue())) {
         double var2 = mc.player.getX();
         double heightValue = mc.player.getY() + this.height.getValue();
         double var6 = mc.player.getZ();
         TPUtils.newTeleport(new Vec3(var2, heightValue, var6));
         mc.player.snapTo(var2, heightValue, var6);
         this.timer.reset();
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "FlatMace";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.height == setting) {
         return "height";
      } else if (this.delay == setting) {
         return "delay";
      } else if (this.holdMode == setting) {
         return "holdMode";
      } else if (this.autoMaceSpoof == setting) {
         return "autoMaceSpoof";
      } else if (this.internalCam == setting) {
         return "internalCam";
      } else if (this.camSpeed == setting) {
         return "camSpeed";
      } else if (this.camVSpeed == setting) {
         return "camVSpeed";
      } else {
         return this.camRotate == setting ? "camRotate" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
