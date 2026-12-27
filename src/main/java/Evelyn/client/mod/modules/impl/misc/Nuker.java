package Evelyn.client.mod.modules.impl.misc;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.player.SpeedMine;
import Evelyn.client.mod.modules.impl.render.PlaceRender;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.world.level.block.Blocks;

public class Nuker extends Module {
   private final SliderSetting range = this.add(
      new SliderSetting(
         "Range",
         4.0,
         0.0,
         8.0,
         0.1
      )
   );
   private final BooleanSetting down = this.add(new BooleanSetting("Down", false));
   private final BooleanSetting sand = this.add(new BooleanSetting("Sand", false));
   private final SliderSetting breaks = this.add(new SliderSetting("Breaks", 10, 0, 20, this.sand::getValue));

   public Nuker() {
      super("Nuker", Module.Category.Misc);
      this.setChinese("范围挖掘");
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      BlockPos miningPos = SpeedMine.getBreakPos();
      if (miningPos == null || mc.level.isEmptyBlock(miningPos)) {
         if (this.sand.getValue()) {
            if (!mc.player.onGround()) {
               return;
            }

            int b = 0;

            for (BlockPos sand : BlockUtil.getSphere(this.range.getValueFloat(), mc.player.getEyePosition())) {
               if (mc.level.getBlockState(sand).getBlock() == Blocks.SAND || mc.level.getBlockState(sand).getBlock() == Blocks.RED_SAND) {
                  Direction side = BlockUtil.getClickSideStrict(sand);
                  if (side != null) {
                     PlaceRender.INSTANCE.create(sand);
                     FlowerClient.ROTATION.snapAt(sand.getCenter());
                     sendSequencedPacket(id -> new ServerboundPlayerActionPacket(Action.STOP_DESTROY_BLOCK, sand, side, id));
                     sendSequencedPacket(id -> new ServerboundPlayerActionPacket(Action.START_DESTROY_BLOCK, sand, side, id));
                     sendSequencedPacket(id -> new ServerboundPlayerActionPacket(Action.STOP_DESTROY_BLOCK, sand, side, id));
                     FlowerClient.ROTATION.snapBack();
                     if (++b >= this.breaks.getValue()) {
                        return;
                     }
                  }
               }
            }
         } else {
            BlockPos pos = this.findMineTarget();
            if (pos != null && SpeedMine.INSTANCE != null && SpeedMine.INSTANCE.isOn()) {
               SpeedMine.INSTANCE.mine(pos);
            }
         }
      }
   }

   private BlockPos findMineTarget() {
      BlockPos down = null;

      for (BlockPos pos : BlockUtil.getSphere(this.range.getValueFloat(), mc.player.getEyePosition())) {
         if (!mc.level.isEmptyBlock(pos) && !SpeedMine.unbreakable(pos) && BlockUtil.getClickSideStrict(pos) != null) {
            if (pos.getY() >= mc.player.getY()) {
               return pos;
            }

            if (down == null && this.down.getValue()) {
               down = pos;
            }
         }
      }

      return down;
   }

   @Override
   public String flowerConfigClassId() {
      return "Nuker";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.range == setting) {
         return "range";
      } else if (this.down == setting) {
         return "down";
      } else if (this.sand == setting) {
         return "sand";
      } else {
         return this.breaks == setting ? "breaks" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
