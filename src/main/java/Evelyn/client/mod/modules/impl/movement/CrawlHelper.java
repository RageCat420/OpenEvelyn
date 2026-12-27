package Evelyn.client.mod.modules.impl.movement;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.InputCompatibility;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.exploit.Phase;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import net.minecraft.world.entity.Pose;

public class CrawlHelper extends Module {
   public final BooleanSetting autoJump = this.add(new BooleanSetting("AutoJump", true));
   public final BooleanSetting autoPhase = this.add(new BooleanSetting("AutoPhase", true).setParent());
   public final SliderSetting waitTime = this.add(
      new SliderSetting(
         "WaitTime",
         500.0,
         0.0,
         2000.0,
         50.0,
         () -> this.autoPhase.isOpen()
      )
   );
   private final Timer timer = new Timer();

   public CrawlHelper() {
      super("CrawlHelper", Module.Category.Movement);
      this.setChinese("爬行辅助");
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (mc.player != null && mc.level != null) {
         if (!event.isPost()) {
            boolean isCrawlingPose = mc.player.getPose() == Pose.SWIMMING;
            boolean isLowHeight = mc.player.getBoundingBox().getYsize() < 1.0;
            boolean isNotInWater = !mc.player.isInWater();
            boolean isReallyCrawling = isCrawlingPose && isLowHeight && isNotInWater;
            boolean isMoving = InputCompatibility.forward(mc.player.input) != 0.0F
               || InputCompatibility.strafe(mc.player.input) != 0.0F;
            if (isReallyCrawling) {
               boolean isCollidingWall = mc.player.horizontalCollision;
               boolean isPhaseActive = Phase.INSTANCE != null && Phase.INSTANCE.isOn();
               if (this.autoJump.getValue() && isMoving && mc.player.onGround()) {
                  boolean shouldSuppressJump = this.autoPhase.getValue() && isCollidingWall || isPhaseActive;
                  if (!shouldSuppressJump) {
                     mc.player.jumpFromGround();
                  }
               }

               if (!this.autoPhase.getValue() || !isMoving) {
                  this.timer.reset();
               } else if (isCollidingWall) {
                  if (this.timer.passedMs(this.waitTime.getValueInt()) && Phase.INSTANCE != null) {
                     Phase.INSTANCE.enable();
                     this.timer.reset();
                  }
               } else {
                  this.timer.reset();
               }
            } else {
               this.timer.reset();
            }
         }
      }
   }

   @Override
   public void onEnable() {
      this.timer.reset();
   }

   @Override
   public String flowerConfigClassId() {
      return "LieDownMove";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.autoJump == setting) {
         return "autoJump";
      } else if (this.autoPhase == setting) {
         return "autoPhase";
      } else {
         return this.waitTime == setting ? "waitTime" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
