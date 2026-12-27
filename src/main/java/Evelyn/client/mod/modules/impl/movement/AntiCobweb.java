package Evelyn.client.mod.modules.impl.movement;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.player.SpeedMine;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;

public class AntiCobweb extends Module {
   public static AntiCobweb INSTANCE;
   private final SliderSetting delay = this.add(
      new SliderSetting(
         "Delay",
         100.0,
         0.0,
         500.0,
         10.0
      )
   );
   private final BooleanSetting mineFeet = this.add(new BooleanSetting("MineFeet", true));
   private final BooleanSetting mineHead = this.add(new BooleanSetting("MineHead", true));
   private final Timer timer = new Timer();

   public AntiCobweb() {
      super("AntiCobweb", Module.Category.Movement);
      this.setChinese("反蜘蛛网");
      INSTANCE = this;
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!nullCheck() && !event.isPost() && mc.player != null) {
         BlockPos pos2 = mc.player.blockPosition();
         BlockPos pos = pos2.above();
         boolean mineFeet2 = this.mineFeet.getValue() && this.isCobweb(pos2);
         boolean mineHead2 = this.mineHead.getValue() && this.isCobweb(pos);
         if ((mineFeet2 || mineHead2) && this.timer.passedMs((long)this.delay.getValue())) {
            if (mineFeet2) {
               SpeedMine.INSTANCE.mine(pos2);
            } else if (mineHead2) {
               SpeedMine.INSTANCE.mine(pos);
            }

            this.timer.reset();
         }
      }
   }

   private boolean isCobweb(BlockPos pos) {
      return mc.level.getBlockState(pos).getBlock() == Blocks.COBWEB;
   }

   @Override
   public String flowerConfigClassId() {
      return "AntiCobweb";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.delay == setting) {
         return "delay";
      } else if (this.mineFeet == setting) {
         return "mineFeet";
      } else {
         return this.mineHead == setting ? "mineHead" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
