package Evelyn.client.mod.modules.impl.movement;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.combat.CombatUtil;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.world.BlockPosX;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.exploit.Blink;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownExperienceBottle;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

public class Flatten extends Module {
   public static Flatten INSTANCE;
   private final BooleanSetting booleanSetting = this.add(new BooleanSetting("Rotate", true));
   private final BooleanSetting checkMine = this.add(new BooleanSetting("DetectMining", true));
   private final BooleanSetting inventory = this.add(new BooleanSetting("InventorySwap", true));
   private final BooleanSetting usingPause = this.add(new BooleanSetting("UsingPause", true));
   private final BooleanSetting cover = this.add(new BooleanSetting("Cover", false));
   private final SliderSetting blocksPer = this.add(new SliderSetting("BlocksPer", 2, 1, 8));
   private final SliderSetting delay = this.add(new SliderSetting("Delay", 100, 0, 1000));
   private final Timer timer = new Timer();
   int progress = 0;

   public Flatten() {
      super("Flatten", Module.Category.Movement);
      this.setChinese("填平脚下");
      INSTANCE = this;
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      this.progress = 0;
      if ((!this.inventory.getValue() || EntityUtil.inInventory())
         && (!Blink.INSTANCE.isOn() || !Blink.INSTANCE.pauseModule.getValue())
         && (!this.usingPause.getValue() || !mc.player.isUsingItem())
         && mc.player.onGround()
         && this.timer.passed(this.delay.getValueInt())) {
         int oldSlot = mc.player.getInventory().getSelectedSlot();
         int block;
         if ((block = this.findObsidianSlot()) != -1 && EntityUtil.isInsideBlock()) {
            BlockPos pos1 = new BlockPosX(
                  mc.player.getX() + 0.5,
                  mc.player.getY() + 0.5,
                  mc.player.getZ() + 0.5
               )
               .below();
            BlockPos pos2 = new BlockPosX(
                  mc.player.getX() - 0.5,
                  mc.player.getY() + 0.5,
                  mc.player.getZ() + 0.5
               )
               .below();
            BlockPos pos3 = new BlockPosX(
                  mc.player.getX() + 0.5,
                  mc.player.getY() + 0.5,
                  mc.player.getZ() - 0.5
               )
               .below();
            BlockPos pos4 = new BlockPosX(
                  mc.player.getX() - 0.5,
                  mc.player.getY() + 0.5,
                  mc.player.getZ() - 0.5
               )
               .below();
            if (this.canPlaceAt(pos1) || this.canPlaceAt(pos2) || this.canPlaceAt(pos3) || this.canPlaceAt(pos4)) {
               CombatUtil.attackCrystal(pos1, this.booleanSetting.getValue(), this.usingPause.getValue());
               CombatUtil.attackCrystal(pos2, this.booleanSetting.getValue(), this.usingPause.getValue());
               CombatUtil.attackCrystal(pos3, this.booleanSetting.getValue(), this.usingPause.getValue());
               CombatUtil.attackCrystal(pos4, this.booleanSetting.getValue(), this.usingPause.getValue());
               this.selectSlot(block);
               this.tryPlaceBlock(pos1, this.booleanSetting.getValue());
               this.tryPlaceBlock(pos2, this.booleanSetting.getValue());
               this.tryPlaceBlock(pos3, this.booleanSetting.getValue());
               this.tryPlaceBlock(pos4, this.booleanSetting.getValue());
               if (this.inventory.getValue()) {
                  this.selectSlot(block);
                  EntityUtil.syncInventory();
               } else {
                  this.selectSlot(oldSlot);
               }
            }
         }
      }
   }

   private void tryPlaceBlock(BlockPos pos, boolean rotate) {
      if (this.canPlaceAt(pos)) {
         if (!(this.progress < this.blocksPer.getValue())) {
            return;
         }

         Direction side = BlockUtil.getPlaceSide(pos);
         if (side == null) {
            return;
         }

         this.progress++;
         BlockUtil.placedPos.add(pos);
         BlockUtil.clickBlock(pos.relative(side), side.getOpposite(), rotate);
         this.timer.reset();
      }
   }

   private void selectSlot(int slot) {
      if (this.inventory.getValue()) {
         InventoryUtil.inventorySwap(slot, mc.player.getInventory().getSelectedSlot());
      } else {
         InventoryUtil.switchToSlot(slot);
      }
   }

   private boolean canPlaceAt(BlockPos pos) {
      if (this.checkMine.getValue() && FlowerClient.BREAK.isMining(pos)) {
         return false;
      } else if (this.cover.getValue() && mc.level.isEmptyBlock(pos.above())) {
         return false;
      } else if (BlockUtil.getPlaceSide(pos) == null) {
         return false;
      } else {
         return !BlockUtil.canReplace(pos) ? false : !this.hasBlockingEntity(pos);
      }
   }

   private boolean hasBlockingEntity(BlockPos pos) {
      for (Entity entity : BlockUtil.getEntities(new AABB(pos))) {
         if (entity != mc.player
            && entity.isAlive()
            && !(entity instanceof ItemEntity)
            && !(entity instanceof ExperienceOrb)
            && !(entity instanceof ThrownExperienceBottle)
            && !(entity instanceof Arrow)
            && !(entity instanceof EndCrystal)) {
            return true;
         }
      }

      return false;
   }

   private int findObsidianSlot() {
      return this.inventory.getValue() ? InventoryUtil.findBlockInventorySlot(Blocks.OBSIDIAN) : InventoryUtil.findBlock(Blocks.OBSIDIAN);
   }

   @Override
   public String flowerConfigClassId() {
      return "Flatten";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.booleanSetting == setting) {
         return "rotate";
      } else if (this.checkMine == setting) {
         return "checkMine";
      } else if (this.inventory == setting) {
         return "inventory";
      } else if (this.usingPause == setting) {
         return "usingPause";
      } else if (this.cover == setting) {
         return "cover";
      } else if (this.blocksPer == setting) {
         return "blocksPer";
      } else {
         return this.delay == setting ? "delay" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
