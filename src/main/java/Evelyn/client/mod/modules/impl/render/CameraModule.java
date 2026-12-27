package Evelyn.client.mod.modules.impl.render;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.utils.math.AnimateUtil;
import Evelyn.client.api.utils.math.Easing;
import Evelyn.client.api.utils.math.FadeUtils;
import Evelyn.client.api.utils.math.MathUtil;
import Evelyn.client.api.utils.render.NativePostEffect;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.CameraType;
import net.minecraft.resources.Identifier;

public class CameraModule extends Module {
   public static CameraModule INSTANCE;
   public final BooleanSetting cameraClipEnabled = this.add(new BooleanSetting("CameraClip", false));
   public final SliderSetting clipDistance = this.add(
      new SliderSetting(
         "Clip Distance",
         4.0,
         1.0,
         20.0
      )
   );
   public final SliderSetting clipAnimateTime = this.add(new SliderSetting("Clip AnimationTime", 200, 0, 1000));
   private final EnumSetting<Easing> clipEase = this.add(new EnumSetting<>("Clip Ease", Easing.CubicInOut));
   final FadeUtils clipAnimation = new FadeUtils(300L);
   private final BooleanSetting clipNoFront = this.add(new BooleanSetting("Clip NoFront", false));
   boolean clipFirst = false;
   public final BooleanSetting aspectRatioEnabled = this.add(new BooleanSetting("AspectRatio", false));
   public final SliderSetting ratio = this.add(
      new SliderSetting(
         "Ratio",
         1.78,
         0.0,
         5.0,
         0.01
      )
   );
   public final BooleanSetting fovEnabled = this.add(new BooleanSetting("Fov", false));
   public final SliderSetting fov = this.add(
      new SliderSetting(
         "Fov Value",
         90.0,
         30.0,
         170.0,
         1.0
      )
   );
   public final SliderSetting itemFov = this.add(
      new SliderSetting(
         "ItemFov",
         70.0,
         30.0,
         170.0,
         1.0
      )
   );
   public final BooleanSetting motionCameraEnabled = this.add(new BooleanSetting("MotionCamera", false));
   public final BooleanSetting motionNoFirstPerson = this.add(new BooleanSetting("Motion NoFirstPerson", true));
   public final SliderSetting motionFirstPersonSpeed = this.add(
      new SliderSetting(
         "Motion FirstPersonSpeed",
         0.6,
         0.0,
         1.0,
         0.01
      )
   );
   public final SliderSetting motionSpeed = this.add(
      new SliderSetting(
         "Motion Speed",
         0.3,
         0.0,
         1.0,
         0.01
      )
   );
   private double cameraX;
   private double cameraY;
   private double cameraZ;
   private double prevCameraX;
   private double prevCameraY;
   private double prevCameraZ;
   private static final Identifier MOTION_BLUR_SHADER_ID = Identifier.fromNamespaceAndPath("motionblur", "shaders/post/motion_blur.json");
   public final BooleanSetting motionBlurEnabled = this.add(new BooleanSetting("MotionBlur", false).setParent());
   public final SliderSetting blurAmount = this.add(
      new SliderSetting(
         "Blur Amount",
         50.0,
         0.0,
         100.0,
         1.0,
         this.motionBlurEnabled::isOpen
      )
   );
   public final BooleanSetting blurDynamicUpdate = this.add(new BooleanSetting("Blur DynamicUpdate", true, this.motionBlurEnabled::isOpen));
   private NativePostEffect nativePostEffect;
   private float lastBlurFactor = -1.0F;

   public CameraModule() {
      super("Camera", Module.Category.Render);
      this.setChinese("摄像机");
      INSTANCE = this;
      this.blurAmount.injectTask(() -> {
         if (this.isMotionBlurOn() && !this.blurDynamicUpdate.getValue()) {
            this.updateBlurUniform();
         }
      });
   }

   @Override
   public void onEnable() {
      if (!nullCheck() && this.motionCameraEnabled.getValue()) {
         this.cameraX = mc.player.getX();
         this.cameraY = mc.player.getY() + mc.player.getEyeHeight(mc.player.getPose());
         this.cameraZ = mc.player.getZ();
         this.prevCameraX = this.cameraX;
         this.prevCameraY = this.cameraY;
         this.prevCameraZ = this.cameraZ;
      }

      if (this.motionBlurEnabled.getValue()) {
         this.initPostEffect();
      }
   }

   @Override
   public void onDisable() {
      this.releasePostEffect();
   }

   @EventListener
   public void onUpdate(ClientTickEvent event) {
      if (!event.isPre() && !nullCheck()) {
         if (this.isMotionCameraOn()) {
            this.prevCameraX = this.cameraX;
            this.prevCameraY = this.cameraY;
            this.prevCameraZ = this.cameraZ;
            double speed = mc.options.getCameraType().isFirstPerson() ? this.motionFirstPersonSpeed.getValue() : this.motionSpeed.getValue();
            this.cameraX = AnimateUtil.animate(this.cameraX, mc.player.getX(), speed);
            this.cameraY = AnimateUtil.animate(this.cameraY, mc.player.getY() + mc.player.getEyeHeight(mc.player.getPose()), speed);
            this.cameraZ = AnimateUtil.animate(this.cameraZ, mc.player.getZ(), speed);
         }

         if (this.motionBlurEnabled.getValue()) {
            if (this.nativePostEffect == null) {
               this.initPostEffect();
            }
         } else if (this.nativePostEffect != null) {
            this.releasePostEffect();
         }
      }
   }

   @Override
   public void onRender3D(PoseStack matrixStack) {
      if (this.isCameraClipOn()) {
         if (mc.options.getCameraType() == CameraType.THIRD_PERSON_FRONT && this.clipNoFront.getValue()) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
         }

         this.clipAnimation.setLength(this.clipAnimateTime.getValueInt());
         if (mc.options.getCameraType() == CameraType.FIRST_PERSON) {
            if (!this.clipFirst) {
               this.clipFirst = true;
               this.clipAnimation.reset();
            }
         } else if (this.clipFirst) {
            this.clipFirst = false;
            this.clipAnimation.reset();
         }
      }
   }

   public void renderMotionBlur(float tickDelta) {
      if (this.isMotionBlurOn() && this.nativePostEffect != null) {
         float blurFactor = this.computeBlurFactor();
         if (!(blurFactor <= 0.0F)) {
            if (this.blurDynamicUpdate.getValue() || this.lastBlurFactor != blurFactor) {
               this.updateBlurUniform();
            }

            this.nativePostEffect.render(tickDelta);
         }
      }
   }

   private void initPostEffect() {
      this.nativePostEffect = new NativePostEffect(MOTION_BLUR_SHADER_ID);
      this.updateBlurUniform();
   }

   private void releasePostEffect() {
      if (this.nativePostEffect != null) {
         this.nativePostEffect.close();
      }

      this.nativePostEffect = null;
      this.lastBlurFactor = -1.0F;
   }

   private void updateBlurUniform() {
      if (this.nativePostEffect != null) {
         float factor = this.computeBlurFactor();
         this.nativePostEffect.setUniformValue("BlendFactor", factor);
         this.lastBlurFactor = factor;
      }
   }

   private float computeBlurFactor() {
      float amount = (float)this.blurAmount.getValue();
      amount = Math.min(amount, 99.0F);
      return amount / 100.0F;
   }

   public boolean isCameraClipOn() {
      return this.isOn() && this.cameraClipEnabled.getValue();
   }

   public boolean isAspectRatioOn() {
      return this.isOn() && this.aspectRatioEnabled.getValue();
   }

   public boolean isFovOn() {
      return this.isOn() && this.fovEnabled.getValue();
   }

   public boolean isMotionCameraOn() {
      return this.isOn() && this.motionCameraEnabled.getValue() && (!this.motionNoFirstPerson.getValue() || !mc.options.getCameraType().isFirstPerson());
   }

   public boolean isMotionBlurOn() {
      return this.isOn() && this.motionBlurEnabled.getValue();
   }

   public double getClipDistance() {
      double quad = mc.options.getCameraType() == CameraType.FIRST_PERSON
         ? 1.0 - this.clipAnimation.ease(this.clipEase.getValue())
         : this.clipAnimation.ease(this.clipEase.getValue());
      return this.clipDistance.getValue() * quad;
   }

   public double getMotionFakeX() {
      return MathUtil.interpolate(this.prevCameraX, this.cameraX, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
   }

   public double getMotionFakeY() {
      return MathUtil.interpolate(this.prevCameraY, this.cameraY, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
   }

   public double getMotionFakeZ() {
      return MathUtil.interpolate(this.prevCameraZ, this.cameraZ, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
   }

   public void setBlurAmount(int amount) {
      this.blurAmount.setValue(Math.min(Math.max(amount, 0), 100));
      if (this.isMotionBlurOn()) {
         this.updateBlurUniform();
      }
   }

   public int getBlurAmount() {
      return (int)this.blurAmount.getValue();
   }

   @Override
   public String flowerConfigClassId() {
      return "Camera";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.cameraClipEnabled == setting) {
         return "cameraClipEnabled";
      } else if (this.clipDistance == setting) {
         return "clipDistance";
      } else if (this.clipAnimateTime == setting) {
         return "clipAnimateTime";
      } else if (this.clipEase == setting) {
         return "clipEase";
      } else if (this.clipNoFront == setting) {
         return "clipNoFront";
      } else if (this.aspectRatioEnabled == setting) {
         return "aspectRatioEnabled";
      } else if (this.ratio == setting) {
         return "ratio";
      } else if (this.fovEnabled == setting) {
         return "fovEnabled";
      } else if (this.fov == setting) {
         return "fov";
      } else if (this.itemFov == setting) {
         return "itemFov";
      } else if (this.motionCameraEnabled == setting) {
         return "motionCameraEnabled";
      } else if (this.motionNoFirstPerson == setting) {
         return "motionNoFirstPerson";
      } else if (this.motionFirstPersonSpeed == setting) {
         return "motionFirstPersonSpeed";
      } else if (this.motionSpeed == setting) {
         return "motionSpeed";
      } else if (this.motionBlurEnabled == setting) {
         return "motionBlurEnabled";
      } else if (this.blurAmount == setting) {
         return "blurAmount";
      } else {
         return this.blurDynamicUpdate == setting ? "blurDynamicUpdate" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
