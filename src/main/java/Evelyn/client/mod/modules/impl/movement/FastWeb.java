package Evelyn.client.mod.modules.impl.movement;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.TimerEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.math.LagPauseCounter;
import Evelyn.client.api.utils.player.MovementUtil;
import Evelyn.client.api.utils.player.PacketMotion;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.world.level.block.WebBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class FastWeb extends Module {
   public static FastWeb INSTANCE;
   public final EnumSetting<FastWeb.Mode> mode = this.add(new EnumSetting<>("Mode", FastWeb.Mode.Vanilla));
   public final BooleanSetting onlySneak = this.add(new BooleanSetting("OnlySneak", true));
   public final BooleanSetting grim = this.add(new BooleanSetting("Grim", false).setParent());
   public final BooleanSetting abortPacket = this.add(new BooleanSetting("AbortPacket", true, this.grim::isOpen));
   public final SliderSetting xZSlow = this.add(
      new SliderSetting(
            "XZSpeed",
            25.0,
            0.0,
            100.0,
            0.1,
            () -> this.mode.getValue() == FastWeb.Mode.Custom
         )
         .setSuffix("%")
   );
   public final SliderSetting ySlow = this.add(
      new SliderSetting(
            "YSpeed",
            100.0,
            0.0,
            100.0,
            0.1,
            () -> this.mode.getValue() == FastWeb.Mode.Custom
         )
         .setSuffix("%")
   );
   private final SliderSetting fastSpeed = this.add(
      new SliderSetting(
         "Speed",
         3.0,
         0.0,
         8.0,
         () -> this.mode.getValue() == FastWeb.Mode.Vanilla || this.mode.getValue() == FastWeb.Mode.Strict
      )
   );
   private boolean accelerating = false;
   private final BooleanSetting noLag = this.add(new BooleanSetting("NoLag", false).setParent());
   private final SliderSetting lagCount = this.add(
      new SliderSetting(
         "LagCount",
         3.0,
         1.0,
         20.0,
         1.0,
         () -> this.noLag.getValue() && this.noLag.isOpen()
      )
   );
   private final SliderSetting lagPause = this.add(
      new SliderSetting(
            "LagPause",
            5.0,
            0.1,
            30.0,
            0.1,
            () -> this.noLag.getValue() && this.noLag.isOpen()
         )
         .setSuffix("s")
   );
   private final LagPauseCounter lagPauseCounter = new LagPauseCounter();

   public FastWeb() {
      super("FastWeb", "So you don't need to keep timer on keybind", Module.Category.Movement);
      this.setChinese("蜘蛛网加速");
      INSTANCE = this;
      this.noLag.injectTask(this::resetState);
   }

   @Override
   public void onEnable() {
      this.resetState();
   }

   @Override
   public void onDisable() {
      this.resetState();
   }

   private void resetState() {
      this.accelerating = false;
      this.lagPauseCounter.reset();
   }

   public boolean canAccelerate() {
      this.lagPauseCounter.useWorld(mc.level);
      return this.isOn() && !nullCheck() && (!this.noLag.getValue() || !this.lagPauseCounter.isPaused(System.nanoTime() / 1000000L));
   }

   @EventListener
   public void onReceivePacket(PacketEvent.Receive event) {
      if (this.noLag.getValue()
         && !event.isCancelled()
         && this.canAccelerate()
         && event.getPacket() instanceof ClientboundPlayerPositionPacket packet
         && (!this.onlySneak.getValue() || mc.options.keyShift.isDown())
         && FlowerClient.PLAYER.isInWeb(mc.player)) {
         if (this.grim.getValue() || !this.mode.is(FastWeb.Mode.Vanilla) && !this.mode.is(FastWeb.Mode.Strict) || !mc.player.onGround()) {
            Vec3 correctionDelta = PacketMotion.correctionOffset(mc.player.position(), packet);
            double dx = correctionDelta.x;
            double dy = correctionDelta.y;
            double dz = correctionDelta.z;
            if (!(dx * dx + dy * dy + dz * dz <= 0.25)) {
               this.lagPauseCounter.record(this.lagCount.getValueInt(), Math.round(this.lagPause.getValue() * 1000.0), System.nanoTime() / 1000000L);
            }
         }
      }
   }

   @Override
   public String getInfo() {
      return this.noLag.getValue() && this.lagPauseCounter.isPaused(System.nanoTime() / 1000000L) ? "LagPause" : this.mode.getValue().name();
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (!this.canAccelerate()) {
         this.accelerating = false;
      } else {
         this.accelerating = !mc.player.onGround() && (mc.options.keyShift.isDown() || !this.onlySneak.getValue()) && FlowerClient.PLAYER.isInWeb(mc.player);
         if (this.accelerating && this.mode.is(FastWeb.Mode.Vanilla)) {
            MovementUtil.setMotionY(-this.fastSpeed.getValue());
         }

         if (this.grim.getValue() && (mc.options.keyShift.isDown() || !this.onlySneak.getValue())) {
            for (BlockPos pos : this.getIntersectingWebs()) {
               if (this.abortPacket.getValue()) {
                  mc.getConnection().send(new ServerboundPlayerActionPacket(Action.ABORT_DESTROY_BLOCK, pos, Direction.DOWN));
               }

               mc.getConnection().send(new ServerboundPlayerActionPacket(Action.STOP_DESTROY_BLOCK, pos, Direction.DOWN));
            }
         }
      }
   }

   @EventListener(priority = -100)
   public void onTimer(TimerEvent event) {
      if (this.canAccelerate() && this.accelerating && this.mode.getValue() == FastWeb.Mode.Strict) {
         event.set(this.fastSpeed.getValueFloat());
      }
   }

   public List<BlockPos> getIntersectingWebs() {
      int radius = 2;
      List<BlockPos> blocks = new ArrayList<>();

      for (int x = radius; x > -radius; x--) {
         for (int y = radius; y > -radius; y--) {
            for (int z = radius; z > -radius; z--) {
               BlockPos blockPos = BlockPos.containing(mc.player.getX() + x, mc.player.getY() + y, mc.player.getZ() + z);
               if (!(mc.player.position().distanceTo(blockPos.getCenter()) > 1.0)
                  || !(mc.player.getEyePosition().distanceTo(blockPos.getCenter()) > 1.0)) {
                  BlockState state = mc.level.getBlockState(blockPos);
                  if (state.getBlock() instanceof WebBlock) {
                     blocks.add(blockPos);
                  }
               }
            }
         }
      }

      return blocks;
   }

   @Override
   public String flowerConfigClassId() {
      return "FastWeb";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.mode == setting) {
         return "mode";
      } else if (this.onlySneak == setting) {
         return "onlySneak";
      } else if (this.grim == setting) {
         return "grim";
      } else if (this.abortPacket == setting) {
         return "abortPacket";
      } else if (this.xZSlow == setting) {
         return "xZSlow";
      } else if (this.ySlow == setting) {
         return "ySlow";
      } else if (this.fastSpeed == setting) {
         return "fastSpeed";
      } else if (this.noLag == setting) {
         return "noLag";
      } else if (this.lagCount == setting) {
         return "lagCount";
      } else {
         return this.lagPause == setting ? "lagPause" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum Mode {
      Vanilla,
      Strict,
      Custom,
      Ignore;
   }
}
