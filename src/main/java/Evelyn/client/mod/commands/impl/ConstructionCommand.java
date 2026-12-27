package Evelyn.client.mod.commands.impl;

import Evelyn.client.FlowerClient;
import Evelyn.client.features.construction.BuildArea;
import Evelyn.client.features.construction.ConstructionRuntime;
import Evelyn.client.features.construction.ConstructionTask;
import Evelyn.client.mod.commands.Command;
import Evelyn.client.mod.modules.impl.player.ConstructionModule;
import java.util.List;
import java.util.Locale;

public final class ConstructionCommand extends Command {
   public ConstructionCommand() {
      super("build", "<clear|auto> <panel|pos1 X Y Z|pos2 X Y Z|preview|start|pause|resume|cancel|status>");
   }

   @Override
   public void runCommand(String[] array) {
      try {
         if (array.length < 2) {
            this.sendUsage();
            return;
         }
         String text2 = switch (array[0].toLowerCase(Locale.ROOT)) {
            case "clear" -> "BuildClear";
            case "auto" -> "AutoBuilder";
            default -> throw new IllegalArgumentException("请选择 clear 或 auto");
         };
         ConstructionModule constructionModule = (ConstructionModule)FlowerClient.MODULE
            .getModules()
            .stream()
            .filter(candidate -> candidate.getName().equals(text2))
            .findFirst()
            .orElseThrow();
         switch (array[1].toLowerCase(Locale.ROOT)) {
            case "panel":
               ConstructionRuntime.open(constructionModule);
               break;
            case "pos1":
            case "pos2":
               if (array.length != 5) {
                  throw new IllegalArgumentException("坐标应为 X Y Z");
               }

               String text = ConstructionTask.coordinates(BuildArea.parse(array[2] + " " + array[3] + " " + array[4]));
               if (array[1].equalsIgnoreCase("pos1")) {
                  constructionModule.cornerA.setValue(text);
               } else {
                  constructionModule.cornerB.setValue(text);
               }

               this.sendChatMessage("§b选区角点已设置：" + text);
               break;
            case "preview":
               ConstructionRuntime.preview(constructionModule);
               this.sendChatMessage("§b预览完成：" + ConstructionRuntime.task(constructionModule).area.volume() + " 格选区；尚未施工");
               break;
            case "start":
               mc.setScreen(null);
               ConstructionRuntime.start(constructionModule);
               break;
            case "pause":
               ConstructionRuntime.pause(constructionModule);
               break;
            case "resume":
               mc.setScreen(null);
               ConstructionRuntime.resume(constructionModule);
               break;
            case "cancel":
               ConstructionRuntime.cancel(constructionModule);
               break;
            case "status":
               ConstructionTask constructionTask = ConstructionRuntime.task(constructionModule);
               this.sendChatMessage(constructionTask == null ? "尚无任务，请先预览" : constructionTask.status());
               break;
            default:
               this.sendUsage();
         }
      } catch (Exception error) {
         this.sendChatMessage("§c建筑控制：" + error.getMessage());
      }
   }

   @Override
   public String[] getAutocorrect(int count, List<String> list) {
      return count == 1
         ? new String[]{"clear", "auto"}
         : (count == 2 ? new String[]{"panel", "pos1", "pos2", "preview", "start", "pause", "resume", "cancel", "status"} : null);
   }
}
