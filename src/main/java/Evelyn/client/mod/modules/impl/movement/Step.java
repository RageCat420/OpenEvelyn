package Evelyn.client.mod.modules.impl.movement;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.TickEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.path.BaritoneUtil;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.MovementPackets;
import Evelyn.client.api.utils.player.MovementUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.combat.SelfTrap;
import Evelyn.client.mod.modules.impl.combat.Surround;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.world.entity.ai.attributes.Attributes;

public class Step extends Module {
   private final EnumSetting<Step.Mode> mode = this.add(new EnumSetting<>("Mode", Step.Mode.Vanilla));
   private final SliderSetting height = this.add(
      new SliderSetting(
         "Height",
         1.0,
         0.0,
         5.0,
         0.5
      )
   );
   private final BooleanSetting useTimer = this.add(
      new BooleanSetting("Timer", true, () -> this.mode.getValue() == Step.Mode.OldNCP || this.mode.getValue() == Step.Mode.NCP)
   );
   private final BooleanSetting fast = this.add(new BooleanSetting("Fast", true, () -> this.mode.getValue() == Step.Mode.NCP && this.useTimer.getValue()));
   private final BooleanSetting onlyMoving = this.add(new BooleanSetting("OnlyMoving", true));
   private final BooleanSetting surroundPause = this.add(new BooleanSetting("SurroundPause", true));
   private final BooleanSetting inWebPause = this.add(new BooleanSetting("InWebPause", true));
   private final BooleanSetting inBlockPause = this.add(new BooleanSetting("InBlockPause", true));
   private final BooleanSetting sneakingPause = this.add(new BooleanSetting("SneakingPause", true));
   private final BooleanSetting pathingPause = this.add(new BooleanSetting("PathingPause", true));
   boolean timer;
   int packets = 0;

   public Step() {
      super("Step", "Steps up blocks.", Module.Category.Movement);
      this.setChinese("步行辅助");
   }

   public static void setStepHeight(float v) {
      mc.player.getAttribute(Attributes.STEP_HEIGHT).setBaseValue(v);
   }

   @Override
   public void onDisable() {
      if (!nullCheck()) {
         setStepHeight(0.6F);
         FlowerClient.TIMER.reset();
      }
   }

   @Override
   public String getInfo() {
      return this.mode.getValue().name();
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (this.pathingPause.getValue() && BaritoneUtil.isActive()
         || this.sneakingPause.getValue() && mc.player.isShiftKeyDown()
         || this.inBlockPause.getValue() && EntityUtil.isInsideBlock()
         || mc.player.isInLava()
         || mc.player.isInWater()
         || this.inWebPause.getValue() && FlowerClient.PLAYER.isInWeb(mc.player)
         || !mc.player.onGround()
         || this.onlyMoving.getValue() && !MovementUtil.isMoving()
         || this.surroundPause.getValue() && (Surround.INSTANCE.isOn() || SelfTrap.INSTANCE.isOn())) {
         setStepHeight(0.6F);
      } else {
         setStepHeight(this.height.getValueFloat());
      }
   }

   @EventListener
   public void onStep(TickEvent event) {
      if (event.isPost()) {
         this.packets--;
      } else {
         if (this.timer && this.packets <= 0) {
            FlowerClient.TIMER.reset();
            this.timer = false;
         }

         boolean strict = this.mode.getValue() == Step.Mode.NCP;
         if (this.mode.getValue().equals(Step.Mode.OldNCP) || strict) {
            double stepHeight = mc.player.getY() - mc.player.yo;
            if (stepHeight <= 0.75 || stepHeight > this.height.getValue()) {
               return;
            }

            double[] offsets = this.getOffset(stepHeight);
            if (offsets != null && offsets.length > 1) {
               if (this.useTimer.getValue()) {
                  FlowerClient.TIMER.set((float)this.getTimer(stepHeight));
                  this.timer = true;
                  this.packets = 2;
               }

               for (double offset : offsets) {
                  mc.getConnection().send(new Pos(mc.player.xo, mc.player.yo + offset, mc.player.zo, false, MovementPackets.horizontalCollision()));
               }
            }
         }
      }
   }

   public double getTimer(double height) {
      if (height > 0.6 && height <= 1.0) {
         return !this.fast.getValue() && this.mode.getValue() == Step.Mode.NCP
            ? 0.3333333333333333
            : 0.5;
      }

      double[] offsets = this.getOffset(height);
      return offsets == null ? 1.0 : 1.0 / offsets.length;
   }

   public double[] getOffset(double height) {
      boolean strict = this.mode.getValue() == Step.Mode.NCP;
      if (height == 0.75) {
         return strict
            ? new double[]{
               0.42, 0.753, 0.75
            }
            : new double[]{0.42, 0.753};
      } else if (height == 0.8125) {
         return strict
            ? new double[]{
               0.39, 0.7, 0.8125
            }
            : new double[]{0.39, 0.7};
      } else if (height == 0.875) {
         return strict
            ? new double[]{
               0.39, 0.7, 0.875
            }
            : new double[]{0.39, 0.7};
      } else if (height == 1.0) {
         return strict
            ? new double[]{
               0.42, 0.753, 1.0
            }
            : new double[]{0.42, 0.753};
      } else if (height == 1.5) {
         return new double[]{
            0.42,
            0.75,
            1.0,
            1.16,
            1.23,
            1.2
         };
      } else if (height == 2.0) {
         return new double[]{
            0.42,
            0.78,
            0.63,
            0.51,
            0.9,
            1.21,
            1.45,
            1.43
         };
      } else {
         return height == 2.5
            ? new double[]{
               0.425,
               0.821,
               0.699,
               0.599,
               1.022,
               1.372,
               1.652,
               1.869,
               2.019,
               1.907
            }
            : null;
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "Step";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.mode == setting) {
         return "mode";
      } else if (this.height == setting) {
         return "height";
      } else if (this.useTimer == setting) {
         return "useTimer";
      } else if (this.fast == setting) {
         return "fast";
      } else if (this.onlyMoving == setting) {
         return "onlyMoving";
      } else if (this.surroundPause == setting) {
         return "surroundPause";
      } else if (this.inWebPause == setting) {
         return "inWebPause";
      } else if (this.inBlockPause == setting) {
         return "inBlockPause";
      } else if (this.sneakingPause == setting) {
         return "sneakingPause";
      } else {
         return this.pathingPause == setting ? "pathingPause" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum Mode {
      Vanilla,
      OldNCP,
      NCP;
   }
}
