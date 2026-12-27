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
   private float currentYaw;
   private float currentPitch;
   private float previousYaw;
   private float previousPitch;
   private double currentX;
   private double currentY;
   private double currentZ;
   private double previousX;
   private double previousY;
   private double previousZ;
   private float fakeYaw;
   private float fakePitch;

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
         this.fakeYaw = this.getPlayerYaw();
         this.fakePitch = this.getPlayerPitch();
         this.currentPitch = this.getPlayerPitch();
         this.currentYaw = this.getPlayerYaw();
         this.previousPitch = this.currentPitch;
         this.previousYaw = this.currentYaw;
         this.currentX = mc.player.getX();
         this.currentY = mc.player.getY() + mc.player.getEyeHeight(mc.player.getPose());
         this.currentZ = mc.player.getZ();
         this.previousX = this.currentX;
         this.previousY = this.currentY;
         this.previousZ = this.currentZ;
      }
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (this.rotate.getValue() && mc.hitResult != null && mc.hitResult.getLocation() != null) {
         float[] angle = RotationManager.getRotation(mc.hitResult.getLocation());
         this.fakeYaw = angle[0];
         this.fakePitch = angle[1];
      }

      if (BaritoneUtil.isPathing()) {
         double[] motion = MovementUtil.directionSpeed(this.speed.getValue());
         this.previousX = this.currentX;
         this.previousY = this.currentY;
         this.previousZ = this.currentZ;
         this.currentX = this.currentX + motion[0];
         this.currentZ = this.currentZ + motion[1];
         if (mc.options.keyJump.isDown()) {
            this.currentY = this.currentY + this.hspeed.getValue();
         }

         if (mc.options.keyShift.isDown()) {
            this.currentY = this.currentY - this.hspeed.getValue();
         }
      }
   }

   @EventListener(priority = 200)
   public void onRotate(UpdateRotateEvent event) {
      if (!BaritoneUtil.isPathing() && !event.isModified()) {
         event.setYawWithoutSync(this.fakeYaw);
         event.setPitchWithoutSync(this.fakePitch);
      }
   }

   @Override
   public void onRender3D(PoseStack matrixStack) {
      this.previousYaw = this.currentYaw;
      this.previousPitch = this.currentPitch;
      this.currentYaw = this.getPlayerYaw();
      this.currentPitch = this.getPlayerPitch();
   }

   private float getPlayerYaw() {
      return mc.player.getYRot();
   }

   private float getPlayerPitch() {
      return mc.player.getXRot();
   }

   @EventListener
   public void onKeyboardInput(KeyboardInputEvent event) {
      if (mc.player != null) {
         double[] motion = MovementUtil.directionSpeed(this.speed.getValue());
         this.previousX = this.currentX;
         this.previousY = this.currentY;
         this.previousZ = this.currentZ;
         this.currentX = this.currentX + motion[0];
         this.currentZ = this.currentZ + motion[1];
         if (mc.options.keyJump.isDown()) {
            this.currentY = this.currentY + this.hspeed.getValue();
         }

         if (mc.options.keyShift.isDown()) {
            this.currentY = this.currentY - this.hspeed.getValue();
         }

         InputCompatibility.setForward(mc.player.input, 0.0F);
         InputCompatibility.setStrafe(mc.player.input, 0.0F);
         InputCompatibility.setJumping(mc.player.input, false);
         InputCompatibility.setSneaking(mc.player.input, false);
      }
   }

   public float getFakeYaw() {
      return MathUtil.interpolate(this.previousYaw, this.currentYaw, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
   }

   public float getFakePitch() {
      return MathUtil.interpolate(this.previousPitch, this.currentPitch, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
   }

   public double getFakeX() {
      return MathUtil.interpolate(this.previousX, this.currentX, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
   }

   public double getFakeY() {
      return MathUtil.interpolate(this.previousY, this.currentY, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
   }

   public double getFakeZ() {
      return MathUtil.interpolate(this.previousZ, this.currentZ, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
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
