package Evelyn.client.mod.commands.impl;

import Evelyn.client.core.impl.RotationManager;
import Evelyn.client.mod.commands.Command;
import java.text.DecimalFormat;
import java.util.List;
import net.minecraft.world.phys.Vec3;

public class AimCommand extends Command {
   public AimCommand() {
      super("aim", "[x] [y] [z]");
   }

   @Override
   public void runCommand(String[] array) {
      if (array.length != 3) {
         this.sendUsage();
         return;
      }

      double x = this.resolveCoordinate(array[0], mc.player.getX());
      if (Double.isNaN(x)) {
         this.sendUsage();
         return;
      }
      double y = this.resolveCoordinate(array[1], mc.player.getY());
      if (Double.isNaN(y)) {
         this.sendUsage();
         return;
      }
      double z = this.resolveCoordinate(array[2], mc.player.getZ());
      if (Double.isNaN(z)) {
         this.sendUsage();
         return;
      }

      float[] rotation = RotationManager.getRotation(new Vec3(x, y, z));
      mc.player.setYRot(rotation[0]);
      mc.player.setXRot(rotation[1]);
      DecimalFormat format = new DecimalFormat("0.0");
      this.sendChatMessage("§fAim to §eX:" + format.format(x) + " Y:" + format.format(y) + " Z:" + format.format(z));
   }

   private double resolveCoordinate(String text, double origin) {
      if (this.isNumeric(text)) {
         return Double.parseDouble(text);
      }
      if (!text.startsWith("~")) {
         return Double.NaN;
      }

      String offset = text.replace("~", "");
      if (this.isNumeric(offset)) {
         return origin + Double.parseDouble(offset);
      }
      return offset.isEmpty() ? origin : Double.NaN;
   }

   private boolean isNumeric(String text) {
      return text.matches("-?\\d+(\\.\\d+)?");
   }

   @Override
   public String[] getAutocorrect(int count, List<String> list) {
      return new String[]{"~ "};
   }
}
