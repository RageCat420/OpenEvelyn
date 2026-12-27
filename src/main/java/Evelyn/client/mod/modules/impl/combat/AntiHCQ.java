package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.RotationEvent;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.EntityPackets;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.phys.Vec3;

public class AntiHCQ extends Module {
   private final SliderSetting range = this.add(
      new SliderSetting(
            "Range",
            4.0,
            0.0,
            6.0,
            0.1
         )
         .setSuffix("m")
   );
   private final SliderSetting delay = this.add(new SliderSetting("Delay", 100, 0, 1000).setSuffix("ms"));
   private final BooleanSetting rotation = this.add(new BooleanSetting("Rotation", true));
   private final BooleanSetting onlyHole = this.add(new BooleanSetting("Only Hole", true));
   private final Timer timer = new Timer();
   private final Timer timer2 = new Timer();
   private Vec3 vec = null;

   public AntiHCQ() {
      super("AntiHCQ", Module.Category.Combat);
      this.setChinese("反邓伟业");
   }

   @Override
   public void onEnable() {
      this.vec = null;
      this.timer.reset();
      this.timer2.reset();
   }

   @Override
   public void onDisable() {
      this.vec = null;
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!nullCheck()) {
         if (!this.onlyHole.getValue() || FlowerClient.HOLE.isHole(mc.player.blockPosition())) {
            if (this.timer.passedMs(this.delay.getValue())) {
               EndCrystal targetCrystal = null;
               double minDist = 1.7976931348623157e+308;

               for (Entity entity : FlowerClient.THREAD.getEntities()) {
                  if (entity instanceof EndCrystal crystal && crystal.isAlive()) {
                     double dist = mc.player.distanceTo(crystal);
                     if (!(dist > this.range.getValue()) && mc.player.hasLineOfSight(crystal) && dist < minDist) {
                        minDist = dist;
                        targetCrystal = crystal;
                     }
                  }
               }

               if (targetCrystal != null) {
                  if (this.rotation.getValue()) {
                     this.vec = targetCrystal.position();
                     this.timer2.reset();
                  }

                  mc.getConnection().send(EntityPackets.attack(targetCrystal, mc.player.isShiftKeyDown()));
                  mc.player.swing(InteractionHand.MAIN_HAND);
                  mc.player.resetAttackStrengthTicker();
                  this.timer.reset();
               }
            }
         }
      }
   }

   @EventListener
   public void onRotate(RotationEvent event) {
      if (this.timer2.passedMs(300.0)) {
         this.vec = null;
      }

      if (this.vec != null && this.rotation.getValue()) {
         event.setTarget(this.vec, 1.0F, 100.0F);
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "AntiHCQ";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.range == setting) {
         return "range";
      } else if (this.delay == setting) {
         return "delay";
      } else if (this.rotation == setting) {
         return "rotation";
      } else {
         return this.onlyHole == setting ? "onlyHole" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
