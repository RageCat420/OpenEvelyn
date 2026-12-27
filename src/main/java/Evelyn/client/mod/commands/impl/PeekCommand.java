package Evelyn.client.mod.commands.impl;

import Evelyn.client.mod.commands.Command;
import Evelyn.client.mod.modules.impl.misc.ShulkerViewer;
import java.util.List;
import net.minecraft.world.item.ItemStack;

public class PeekCommand extends Command {
   private static final ItemStack[] ITEMS;
   private static final String COMMAND_NAME;

   public PeekCommand() {
      super(COMMAND_NAME, "");
   }

   @Override
   public void runCommand(String[] array) {
      ShulkerViewer.openContainer(mc.player.getMainHandItem(), ITEMS, true);
   }

   @Override
   public String[] getAutocorrect(int count, List<String> list) {
      return null;
   }



   
   
   static {
      COMMAND_NAME = "peek";
      ITEMS = new ItemStack[27];
   }
}
