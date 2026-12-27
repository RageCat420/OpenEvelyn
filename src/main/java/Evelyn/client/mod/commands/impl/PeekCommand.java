package Evelyn.client.mod.commands.impl;

import Evelyn.client.mod.commands.Command;
import Evelyn.client.mod.modules.impl.misc.ShulkerViewer;
import java.util.List;
import net.minecraft.world.item.ItemStack;

public class PeekCommand extends Command {
   private static final ItemStack[] ITEMS;
   private static final String a;

   public PeekCommand() {
      super(a, "");
   }

   @Override
   public void runCommand(String[] array) {
      ShulkerViewer.openContainer(mc.player.getMainHandItem(), ITEMS, true);
   }

   @Override
   public String[] getAutocorrect(int var1, List<String> list) {
      return null;
   }



   
   
   static {
      a = "peek";
      ITEMS = new ItemStack[27];
   }
}
