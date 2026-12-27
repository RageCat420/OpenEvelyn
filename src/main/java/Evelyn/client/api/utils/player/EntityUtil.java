package Evelyn.client.api.utils.player;

import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.api.utils.world.BlockPosX;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.mod.gui.PeekScreen;
import Evelyn.client.mod.gui.repository.RepositoryGuiScreen;
import Evelyn.client.mod.modules.impl.client.AntiCheat;
import Evelyn.client.mod.modules.settings.enums.SwingSide;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundSwingPacket;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class EntityUtil implements Wrapper {
   public static boolean inInventory() {
      return mc.screen == null
         || mc.screen instanceof OptionsSubScreen
         || mc.screen instanceof OptionsScreen
         || mc.screen instanceof PeekScreen
         || mc.screen instanceof ChatScreen
         || mc.screen instanceof InventoryScreen
         || mc.screen instanceof RepositoryGuiScreen
         || mc.screen instanceof PauseScreen;
   }

   public static boolean isHoldingWeapon(Player player) {
      return player.getMainHandItem().getItem().builtInRegistryHolder().is(ItemTags.SWORDS)
         || player.getMainHandItem().getItem() instanceof AxeItem
         || player.getMainHandItem().getItem() instanceof MaceItem
         || player.getMainHandItem().getItem() instanceof TridentItem;
   }

   public static boolean isInsideBlock(Player player) {
      return BlockUtil.canCollide(player, player.getBoundingBox());
   }

   public static boolean isInsideBlock() {
      return isInsideBlock(mc.player);
   }

   public static int getDamagePercent(ItemStack stack) {
      return stack.getDamageValue() == stack.getMaxDamage()
         ? 100
         : (int)(
            (stack.getMaxDamage() - stack.getDamageValue())
               / Math.max(0.1, stack.getMaxDamage())
               * 100.0
         );
   }

   public static boolean isArmorLow(Player player, int durability) {
      for (ItemStack piece : InventoryView.armor(player)) {
         if (piece == null || piece.isEmpty()) {
            return true;
         }

         if (getDamagePercent(piece) < durability) {
            return true;
         }
      }

      return false;
   }

   public static float getHealth(Entity entity) {
      if (entity.showVehicleHealth()) {
         LivingEntity livingBase = (LivingEntity)entity;
         return livingBase.getHealth() + livingBase.getAbsorptionAmount();
      } else {
         return 0.0F;
      }
   }

   public static BlockPos getEntityPos(Entity entity) {
      return new BlockPosX(entity.position());
   }

   public static BlockPos getPlayerPos(boolean fix) {
      return new BlockPosX(mc.player.position(), fix);
   }

   public static BlockPos getEntityPos(Entity entity, boolean fix) {
      return new BlockPosX(entity.position(), fix);
   }

   public static boolean canSee(BlockPos pos, Direction side) {
      Vec3 testVec = pos.getCenter()
         .add(
            side.getStepX() * 0.5,
            side.getStepY() * 0.5,
            side.getStepZ() * 0.5
         );
      HitResult result = mc.level.clip(new ClipContext(mc.player.getEyePosition(), testVec, Block.COLLIDER, Fluid.NONE, mc.player));
      return result == null || result.getType() == Type.MISS;
   }

   public static void swingHand(InteractionHand hand, SwingSide side) {
      switch (side) {
         case All:
            mc.player.swing(hand);
            break;
         case Client:
            mc.player.swing(hand, false);
            break;
         case Server:
            mc.getConnection().send(new ServerboundSwingPacket(hand));
      }
   }

   public static void syncInventory() {
      if (AntiCheat.INSTANCE.closeScreen.getValue()) {
         mc.getConnection().send(new ServerboundContainerClosePacket(mc.player.containerMenu.containerId));
      }
   }
}
