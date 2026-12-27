package Evelyn.client.mod.commands.impl;

import Evelyn.client.FlowerClient;
import Evelyn.client.mod.commands.Command;
import Evelyn.client.mod.modules.impl.render.MapDrawerModule;
import java.util.ArrayList;
import java.util.List;

public final class MapBuildCommand extends Command {
   public MapBuildCommand() {
      super("mapbuild", "<lock|unlock|start|stop|folder>");
   }

   @Override
   public void runCommand(String[] parameters) {
      if (parameters.length != 1) {
         this.sendUsage();
      } else {
         MapDrawerModule module = MapDrawerModule.INSTANCE;
         if (module == null) {
            this.sendChatMessage("§cMapDrawer 尚未初始化");
         } else {
            switch (parameters[0].toLowerCase()) {
               case "lock":
                  this.sendChatMessage(module.lockPosition() ? "§aMapDrawer 预览位置已锁定" : "§cMapDrawer 未载入地图");
                  break;
               case "unlock":
                  module.unlockPosition();
                  this.sendChatMessage("§aMapDrawer 预览位置已解锁");
                  break;
               case "start":
                  this.sendChatMessage(module.startBuilding() ? "§aMapDrawer 已开始建造" : "§cMapDrawer 无法开始建造");
                  break;
               case "stop":
                  module.stopBuilding();
                  this.sendChatMessage("§aMapDrawer 已停止建造");
                  break;
               case "folder":
                  this.sendChatMessage("§7地图目录: §f" + module.getMapDirectory());
                  break;
               default:
                  this.sendUsage();
            }
         }
      }
   }

   @Override
   public String[] getAutocorrect(int count, List<String> separated) {
      if (count == 1 && !separated.isEmpty()) {
         String input = separated.getLast().toLowerCase();
         List<String> result = new ArrayList<>();

         for (String action : List.of("lock", "unlock", "start", "stop", "folder")) {
            if (action.startsWith(input) || input.equalsIgnoreCase(FlowerClient.getPrefix() + "mapbuild")) {
               result.add(action);
            }
         }

         return result.toArray(new String[0]);
      } else {
         return new String[0];
      }
   }
}
