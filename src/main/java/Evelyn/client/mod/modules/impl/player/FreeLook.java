package Evelyn.client.mod.modules.impl.player;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.LookDirectionEvent;
import Evelyn.client.api.utils.math.MathUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import com.mojang.blaze3d.vertex.PoseStack;

public class FreeLook extends Module {
   public static FreeLook INSTANCE;
   private float a;
   private float b;
   private float c;
   private float d;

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
         this.b = mc.player.getXRot();
         this.a = mc.player.getYRot();
         this.d = this.b;
         this.c = this.a;
      }
   }

   @EventListener
   public void onLookDirection(LookDirectionEvent event) {
      this.a = this.a + (float)event.getCursorDeltaX() * 0.15F;
      this.b = this.b + (float)event.getCursorDeltaY() * 0.15F;
      event.cancel();
   }

   @Override
   public void onRender3D(PoseStack matrixStack) {
      this.c = this.a;
      this.d = this.b;
   }

   public float getFakeYaw() {
      return MathUtil.interpolate(this.c, this.a, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
   }

   public float getFakePitch() {
      return MathUtil.interpolate(this.d, this.b, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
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
