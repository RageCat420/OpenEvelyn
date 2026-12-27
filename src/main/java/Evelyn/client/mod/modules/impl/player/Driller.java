package Evelyn.client.mod.modules.impl.player;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.combat.CombatUtil;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.player.InventoryView;
import Evelyn.client.api.utils.player.MovementPackets;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.client.mod.modules.settings.impl.StringSetting;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class Driller extends Module {
   private final SliderSetting range = this.add(
         new SliderSetting(
            "Range",
            5.0,
            1.0,
            20.0,
            0.5
         )
      )
      .setSuffix(" blocks");
   private final SliderSetting totem = this.add(new SliderSetting("Totem", 1, 0, 36));
   private final SliderSetting health = this.add(
         new SliderSetting(
            "Health",
            15.0,
            1.0,
            36.0,
            0.5
         )
      )
      .setSuffix(" hp");
   private final StringSetting offsetY = this.add(new StringSetting("OffsetY", "-70"));
   private boolean jumpStarted = false;

   public Driller() {
      super("Driller", Module.Category.Player);
      this.setChinese("钻地");
   }

   @Override
   public void onDisable() {
      this.jumpStarted = false;
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (mc.player != null && mc.level != null && mc.getConnection() != null) {
         if (mc.player.getY() < -64.0) {
            this.jumpStarted = false;
         } else if (this.jumpStarted) {
            if (!mc.player.onGround()) {
               this.jumpStarted = false;
               this.startElytraDescent();
            }
         } else if (CombatUtil.getClosestEnemy(this.range.getValue()) != null) {
            int totemCount = InventoryUtil.getItemCount(Items.TOTEM_OF_UNDYING);
            int totemThreshold = this.totem.getValueInt();
            if (totemCount <= totemThreshold) {
               if (totemCount == totemThreshold) {
                  float totalHealth = mc.player.getHealth() + mc.player.getAbsorptionAmount();
                  if (totalHealth >= this.health.getValue()) {
                     return;
                  }
               }

               this.startDrill();
            }
         }
      }
   }

   private void startDrill() {
      if (mc.player.onGround()) {
         mc.player.jumpFromGround();
         this.jumpStarted = true;
      } else {
         this.startElytraDescent();
      }
   }

   private void startElytraDescent() {
      double targetY = this.parseOffsetY();
      this.equipElytra();
      mc.getConnection().send(new ServerboundPlayerCommandPacket(mc.player, Action.START_FALL_FLYING));
      mc.player.startFallFlying();
      double x = mc.player.getX();
      double z = mc.player.getZ();
      mc.player.setPos(x, targetY, z);
      mc.getConnection().send(new Pos(x, targetY, z, false, MovementPackets.horizontalCollision()));
   }

   private void equipElytra() {
      for (ItemStack is : InventoryView.armor(mc.player)) {
         if (is.getItem() == Items.ELYTRA) {
            return;
         }
      }

      int elytraHotbar = InventoryUtil.findItem(Items.ELYTRA);
      if (elytraHotbar != -1) {
         mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, 6, elytraHotbar, ContainerInput.SWAP, mc.player);
      } else {
         int elytraInventory = InventoryUtil.findItemInventorySlot(Items.ELYTRA);
         if (elytraInventory != -1) {
            mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, elytraInventory, 0, ContainerInput.PICKUP, mc.player);
            mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, 6, 0, ContainerInput.PICKUP, mc.player);
            mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, elytraInventory, 0, ContainerInput.PICKUP, mc.player);
         }
      }
   }

   private double parseOffsetY() {
      try {
         return Double.parseDouble(this.offsetY.getValue().trim());
      } catch (NumberFormatException e) {
         return -70.0;
      }
   }

   @Override
   public String getInfo() {
      return this.offsetY.getValue();
   }

   @Override
   public String flowerConfigClassId() {
      return "Driller";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.range == setting) {
         return "range";
      } else if (this.totem == setting) {
         return "totem";
      } else if (this.health == setting) {
         return "health";
      } else {
         return this.offsetY == setting ? "offsetY" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
