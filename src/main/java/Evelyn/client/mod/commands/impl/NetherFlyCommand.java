package Evelyn.client.mod.commands.impl;

import Evelyn.client.mod.commands.Command;
import Evelyn.client.mod.modules.impl.movement.NetherAutoFlight;
import java.util.List;
import net.minecraft.core.BlockPos;

public final class NetherFlyCommand extends Command {
   public NetherFlyCommand() {
      super("netherfly", "x y z | stop | status");
   }

   @Override
   public void runCommand(String[] array) {
      NetherAutoFlight netherAutoFlight = NetherAutoFlight.INSTANCE;
      if (netherAutoFlight == null) {
         this.sendChatMessage("地狱自动飞行模块未加载");
      } else if (array.length == 1 && array[0].equalsIgnoreCase("stop")) {
         netherAutoFlight.disable();
         this.sendChatMessage("已停止导航，恢复手动平飞");
      } else if (array.length == 1 && array[0].equalsIgnoreCase("status")) {
         this.sendChatMessage(netherAutoFlight.status());
      } else if (array.length != 3) {
         this.sendUsage();
      } else {
         try {
            int x = Integer.parseInt(array[0]);
            int y = Integer.parseInt(array[1]);
            int z = Integer.parseInt(array[2]);
            if (Math.abs((long)x) > 29999000L || Math.abs((long)z) > 29999000L) {
               throw new NumberFormatException();
            }

            netherAutoFlight.start(new BlockPos(x, y, z));
         } catch (NumberFormatException error) {
            this.sendChatMessage("坐标必须为世界范围内的整数");
         }
      }
   }

   @Override
   public String[] getAutocorrect(int count, List<String> list) {
      return count == 1 ? new String[]{"stop", "status", "<x>"} : (count == 2 ? new String[]{"<y>"} : (count == 3 ? new String[]{"<z>"} : null));
   }
}
