package Evelyn.client.core.impl;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.BlockActivateEvent;
import Evelyn.client.api.events.impl.GameLeftEvent;
import Evelyn.client.api.events.impl.OpenScreenEvent;
import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.api.utils.world.BlockPosX;
import Evelyn.client.mod.modules.Module;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.phys.AABB;

public class PlayerManager implements Wrapper {
   public static Screen screenToOpen;
   public final NonNullList<ItemStack> ENDERCHEST_ITEM = NonNullList.withSize(27, ItemStack.EMPTY);
   public final Map<Player, PlayerManager.EntityAttribute> map = new ConcurrentHashMap<>();
   public final CopyOnWriteArrayList<Player> inWebPlayers = new CopyOnWriteArrayList<>();
   public boolean known = false;
   private int echestOpenedState;

   private long enderChestRequested;
   private ChestMenu previewedChest;

   public PlayerManager() {
      this(true);
   }

   public PlayerManager(boolean listenToLegacyEvents) {
      if (listenToLegacyEvents) {
         FlowerClient.EVENT_BUS.subscribe(this);
      }
   }

   public void expectEnderChest() {
      this.enderChestRequested = System.nanoTime();
   }

   public void clearOfflinePreview() {
      this.enderChestRequested = 0;
      this.previewedChest = null;
      this.ENDERCHEST_ITEM.clear();
      this.known = false;
      this.map.clear();
      this.inWebPlayers.clear();
      screenToOpen = null;
   }

   public void tickOffline() {
      if (screenToOpen != null && mc.screen == null) {
         mc.setScreen(screenToOpen);
         screenToOpen = null;
      }
      if (mc.player != null && mc.level != null && FlowerClient.THREAD != null) {
         this.map.clear();
         this.inWebPlayers.clear();
         for (Player player : FlowerClient.THREAD.getPlayers()) {
            this.map.put(player, new PlayerManager.EntityAttribute(player.getArmorValue(), player.getAttributeValue(Attributes.ARMOR_TOUGHNESS)));
            this.webUpdate(player);
         }
      }
      if (!(mc.screen instanceof ContainerScreen container) || mc.player.containerMenu != container.getMenu()) {
         this.previewedChest = null;
         return;
      }
      ChestMenu menu = container.getMenu();
      if (menu != this.previewedChest) {
         boolean requested = this.enderChestRequested != 0 && System.nanoTime() - this.enderChestRequested < 3_000_000_000L;
         this.enderChestRequested = 0;
         if (!requested || menu.getRowCount() != 3 || !container.getTitle().equals(Component.translatable("container.enderchest"))) {
            this.previewedChest = null;
            return;
         }
         this.previewedChest = menu;
      }
      for (int slot = 0; slot < this.ENDERCHEST_ITEM.size(); slot++) {
         this.ENDERCHEST_ITEM.set(slot, menu.getContainer().getItem(slot).copy());
      }
      this.known = true;
   }

   @EventListener
   public void onLogout(GameLeftEvent event) {
      this.inWebPlayers.clear();
      this.map.clear();
      this.ENDERCHEST_ITEM.clear();
      this.known = false;
   }

   @EventListener
   private void onBlockActivate(BlockActivateEvent event) {
      if (event.blockState.getBlock() instanceof EnderChestBlock && this.echestOpenedState == 0) {
         this.echestOpenedState = 1;
      }
   }

   @EventListener
   private void onOpenScreenEvent(OpenScreenEvent event) {
      if (this.echestOpenedState == 1 && event.screen instanceof ContainerScreen) {
         this.echestOpenedState = 2;
      } else if (this.echestOpenedState != 0 && mc.screen instanceof ContainerScreen) {
         ChestMenu container = (ChestMenu)((ContainerScreen)mc.screen).getMenu();
         if (container != null) {
            Container inv = container.getContainer();

            for (int i = 0; i < 27; i++) {
               this.ENDERCHEST_ITEM.set(i, inv.getItem(i));
            }

            this.known = true;
            this.echestOpenedState = 0;
         }
      }
   }

   public void onUpdate() {
      if (!Module.nullCheck()) {
         if (screenToOpen != null && mc.screen == null) {
            mc.setScreen(screenToOpen);
            screenToOpen = null;
         }

         this.inWebPlayers.clear();

         for (Player player : FlowerClient.THREAD.getPlayers()) {
            this.map.put(player, new PlayerManager.EntityAttribute(player.getArmorValue(), player.getAttributeValue(Attributes.ARMOR_TOUGHNESS)));
            this.webUpdate(player);
         }
      }
   }

   public boolean isInWeb(Player player) {
      return this.inWebPlayers.contains(player);
   }

   private void webUpdate(Player player) {
      for (float x : new float[]{0.0F, 0.3F, -0.3F}) {
         for (float z : new float[]{0.0F, 0.3F, -0.3F}) {
            for (int y : new int[]{-1, 0, 1, 2}) {
               BlockPos pos = new BlockPosX(player.getX() + x, player.getY(), player.getZ() + z).above(y);
               if (new AABB(pos).intersects(player.getBoundingBox()) && mc.level.getBlockState(pos).getBlock() == Blocks.COBWEB) {
                  this.inWebPlayers.add(player);
                  return;
               }
            }
         }
      }
   }

   public record EntityAttribute(int armor, double toughness) {
   }
}
