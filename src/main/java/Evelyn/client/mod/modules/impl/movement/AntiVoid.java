package Evelyn.client.mod.modules.impl.movement;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.player.MovementUtil;
import Evelyn.client.api.utils.world.BlockPosX;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import net.minecraft.world.level.block.Blocks;

public class AntiVoid extends Module {
   private final SliderSetting voidHeight = this.add(
      new SliderSetting(
         "VoidHeight",
         -64.0,
         -64.0,
         319.0,
         1.0
      )
   );
   private final SliderSetting height = this.add(
      new SliderSetting(
         "Height",
         100.0,
         -40.0,
         256.0,
         1.0
      )
   );

   public AntiVoid() {
      super("AntiVoid", "Allows you to fly over void blocks", Module.Category.Movement);
      this.setChinese("反虚空");
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      boolean isVoid = true;

      for (int i = (int)mc.player.getY(); i > this.voidHeight.getValueInt() - 1; i--) {
         if (!mc.level.getBlockState(new BlockPosX(mc.player.getX(), i, mc.player.getZ())).isAir()
            && mc.level.getBlockState(new BlockPosX(mc.player.getX(), i, mc.player.getZ())).getBlock() != Blocks.VOID_AIR) {
            isVoid = false;
            break;
         }
      }

      if (mc.player.getY() < this.height.getValue() + this.voidHeight.getValue() && isVoid) {
         MovementUtil.setMotionY(0.0);
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "AntiVoid";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.voidHeight == setting) {
         return "voidHeight";
      } else {
         return this.height == setting ? "height" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
