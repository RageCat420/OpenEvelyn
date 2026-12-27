package Evelyn.client.mod.modules.impl.player;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.LookDirectionEvent;
import Evelyn.client.api.utils.math.MathUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import com.mojang.blaze3d.vertex.PoseStack;

public class FreeLook extends Module {
   public static FreeLook INSTANCE;
   private float fakeYaw;
   private float fakePitch;
   private float prevFakeYaw;
   private float prevFakePitch;

   public FreeLook() {
      super("FreeLook", Module.Category.Player);
      this.setChinese("自由视角");
      INSTANCE = this;
   }

   @Override
   public void onEnable() {
      if (nullCheck()) {
         this.disable();
      } else {
         this.fakePitch = mc.player.getXRot();
         this.fakeYaw = mc.player.getYRot();
         this.prevFakePitch = this.fakePitch;
         this.prevFakeYaw = this.fakeYaw;
      }
   }

   @EventListener
   public void onLookDirection(LookDirectionEvent event) {
      this.fakeYaw = this.fakeYaw + (float)event.getCursorDeltaX() * 0.15F;
      this.fakePitch = this.fakePitch + (float)event.getCursorDeltaY() * 0.15F;
      event.cancel();
   }

   @Override
   public void onRender3D(PoseStack matrixStack) {
      this.prevFakeYaw = this.fakeYaw;
      this.prevFakePitch = this.fakePitch;
   }

   public float getFakeYaw() {
      return MathUtil.interpolate(this.prevFakeYaw, this.fakeYaw, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
   }

   public float getFakePitch() {
      return MathUtil.interpolate(this.prevFakePitch, this.fakePitch, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
   }

   @Override
   public String flowerConfigClassId() {
      return "FreeLook";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      return super.flowerConfigSettingFieldId(setting);
   }
}
