package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.combat.CombatUtil;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.combat.crystal.AutoCrystalDamage;
import Evelyn.client.mod.modules.impl.player.SpeedMine;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class AutoCev extends Module {
   public static AutoCev INSTANCE;
   public final SliderSetting targetRange = this.add(new SliderSetting("TargetRange", 6.0, 1.0, 10.0, 0.1).setSuffix("m"));
   public final SliderSetting range = this.add(new SliderSetting("Range", 5.0, 1.0, 6.0, 0.1).setSuffix("m"));
   public final BooleanSetting civ = this.add(new BooleanSetting("Civ", true));
   public final BooleanSetting burrow = this.add(new BooleanSetting("Burrow", true));
   public final BooleanSetting onlyHole = this.add(new BooleanSetting("OnlyHole", false));
   public final BooleanSetting helper = this.add(new BooleanSetting("Helper", true));
   public final SliderSetting progress = this.add(new SliderSetting("Progress", 0.9, 0.0, 1.0, 0.01));
   public final SliderSetting minDamage = this.add(new SliderSetting("MinDamage", 6.0, 0.0, 36.0, 0.5));
   public final SliderSetting maxSelfDamage = this.add(new SliderSetting("MaxSelfDamage", 10.0, 0.0, 36.0, 0.5));
   public final BooleanSetting antiSuicide = this.add(new BooleanSetting("AntiSuicide", true));
   public final SliderSetting placeDelay = this.add(new SliderSetting("PlaceDelay", 50, 0, 500).setSuffix("ms"));
   public final BooleanSetting rotate = this.add(new BooleanSetting("Rotate", true));
   public final BooleanSetting inventory = this.add(new BooleanSetting("InventorySwap", true));
   public final BooleanSetting usingPause = this.add(new BooleanSetting("UsingPause", true));
   private Player target;
   private BlockPos cevBlock;
   private BlockPos crystalPos;
   private long lastPlace;
   private boolean taskQueued;

   public AutoCev() {
      super("AutoCev", Module.Category.Combat);
      this.setChinese("自动炸头");
      INSTANCE = this;
   }

   @Override
   public String getInfo() {
      return this.target == null ? null : this.target.getName().getString();
   }

   @Override
   public void onDisable() {
      this.target = null;
      this.cevBlock = null;
      this.crystalPos = null;
      this.taskQueued = false;
   }

   private boolean ready() {
      return !Module.nullCheck()
         && SpeedMine.INSTANCE != null
         && SpeedMine.INSTANCE.isOn()
         && (!this.usingPause.getValue() || !mc.player.isUsingItem())
         && !SpeedMine.INSTANCE.shouldPauseForManualTarget();
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (!this.ready()) {
         this.target = null;
      } else {
         this.target = this.findTarget();
         if (this.target == null) {
            this.cevBlock = null;
            this.crystalPos = null;
         } else {
            BlockPos pos = EntityUtil.getEntityPos(this.target, true);
            if (this.burrow.getValue() && this.blastProof(pos) && this.breakable(pos) && this.inRange(pos)) {
               this.cevBlock = null;
               this.crystalPos = null;
               SpeedMine.INSTANCE.mine(pos);
            } else if (!this.choose(pos)) {
               this.cevBlock = null;
               this.crystalPos = null;
            } else {
               this.step();
            }
         }
      }
   }

   @EventListener
   public void onPacketReceive(PacketEvent.MainReceive mainReceive) {
      if (!this.taskQueued && this.cevBlock != null && mainReceive.getPacket() instanceof ClientboundBlockUpdatePacket clientboundBlockUpdatePacket && clientboundBlockUpdatePacket.getPos().equals(this.cevBlock)) {
         BlockState state2 = clientboundBlockUpdatePacket.getBlockState();
         if (state2.canBeReplaced()) {
            this.taskQueued = true;
            mc.schedule(new AutoCev.Task(this, true));
         } else if (state2.is(Blocks.OBSIDIAN) || state2.is(Blocks.CRYING_OBSIDIAN)) {
            this.taskQueued = true;
            mc.schedule(new AutoCev.Task(this, false));
         }
      }
   }

   private Player findTarget() {
      Player targetPlayer = null;
      double bestDistance = Double.MAX_VALUE;

      for (Player targetPlayer2 : CombatUtil.getEnemies(this.targetRange.getValue())) {
         if (!this.onlyHole.getValue() || this.inHole(EntityUtil.getEntityPos(targetPlayer2, true))) {
            double distanceSq = mc.player.distanceToSqr(targetPlayer2);
            if (distanceSq < bestDistance) {
               bestDistance = distanceSq;
               targetPlayer = targetPlayer2;
            }
         }
      }

      return targetPlayer;
   }

   private boolean inHole(BlockPos pos) {
      if (!this.blastProof(pos.below())) {
         return false;
      }

      for (Direction direction : Plane.HORIZONTAL) {
         if (!this.blastProof(pos.relative(direction))) {
            return false;
         }
      }

      return true;
   }

   private boolean blastProof(BlockPos pos) {
      BlockState state2 = mc.level.getBlockState(pos);
      return !state2.isAir() && !state2.canBeReplaced() && state2.getBlock().getExplosionResistance() >= 600.0F;
   }

   private boolean breakable(BlockPos pos) {
      BlockState state2 = mc.level.getBlockState(pos);
      return !state2.is(Blocks.BEDROCK) && !SpeedMine.unbreakable(pos);
   }

   private boolean inRange(BlockPos pos) {
      double rangeValue = Math.min(this.range.getValue(), SpeedMine.INSTANCE.range.getValue());
      return mc.player.getEyePosition().distanceToSqr(pos.getCenter()) <= rangeValue * rangeValue;
   }

   private boolean usable(BlockPos pos2, BlockPos pos) {
      BlockState state3 = mc.level.getBlockState(pos2);
      BlockState state2 = mc.level.getBlockState(pos);
      if (!this.inRange(pos2) || !this.inRange(pos)) {
         return false;
      } else if (!state3.canBeReplaced() && !this.breakable(pos2)) {
         return false;
      } else if (!state2.isAir() && !this.breakable(pos)) {
         return false;
      } else {
         return state3.canBeReplaced() && BlockUtil.getPlaceSide(pos2) == null && this.helperFor(pos2) == null
            ? false
            : this.damage(this.target, pos, pos2) >= this.minDamage.getValue() && this.selfSafe(pos, pos2);
      }
   }

   private boolean choose(BlockPos pos3) {
      BlockPos pos = pos3.above(2);
      boolean adjacentCevBlock = this.cevBlock != null && this.cevBlock.getY() == pos3.getY() + 1 && this.cevBlock.distManhattan(pos3.above()) == 1;
      if (this.cevBlock != null && (this.cevBlock.equals(pos) || adjacentCevBlock) && this.usable(this.cevBlock, this.crystalPos)) {
         return true;
      }

      if (this.usable(pos, pos.above())) {
         this.cevBlock = pos;
         this.crystalPos = pos.above();
         return true;
      }

      if (this.civ.getValue()) {
         for (Direction direction : Plane.HORIZONTAL) {
            BlockPos pos2 = pos3.relative(direction).above();
            if (this.usable(pos2, pos2.above())) {
               this.cevBlock = pos2;
               this.crystalPos = pos2.above();
               return true;
            }
         }
      }

      return false;
   }

   private void step() {
      BlockState state3 = mc.level.getBlockState(this.cevBlock);
      BlockState state2 = mc.level.getBlockState(this.crystalPos);
      if (!state2.isAir()) {
         SpeedMine.INSTANCE.mine(this.crystalPos);
      } else {
         EndCrystal crystal = this.crystalAt(this.crystalPos);
         if (state3.canBeReplaced()) {
            if (crystal != null) {
               this.tryExplode();
            } else {
               this.placeObsidian();
            }
         } else if (!state3.is(Blocks.OBSIDIAN) && !state3.is(Blocks.CRYING_OBSIDIAN)) {
            if (!this.cevBlock.equals(SpeedMine.getBreakPos())) {
               SpeedMine.INSTANCE.mine(this.cevBlock);
            }
         } else if (!this.cevBlock.equals(SpeedMine.getBreakPos())) {
            SpeedMine.INSTANCE.mine(this.cevBlock);
         } else {
            if (crystal == null
               && SpeedMine.progress >= this.progress.getValue()
               && System.currentTimeMillis() - this.lastPlace >= this.placeDelay.getValueInt()
               && BlockUtil.canPlaceCrystal(this.crystalPos)) {
               this.placeCrystal();
            }
         }
      }
   }

   private boolean tryExplode() {
      EndCrystal crystal = this.crystalAt(this.crystalPos);
      if (crystal != null && mc.level.getBlockState(this.cevBlock).canBeReplaced()) {
         Vec3 vec = crystal.position();
         float selfDamage = AutoCrystalDamage.calculate(mc.level, mc.player, mc.player.getBoundingBox(), vec, null, false);
         if (!(selfDamage > this.maxSelfDamage.getValue()) && (!this.antiSuicide.getValue() || !(selfDamage >= EntityUtil.getHealth(mc.player)))) {
            if (this.usingPause.getValue() && mc.player.isUsingItem()) {
               return false;
            }

            CrystalHit.attack(crystal, this.rotate.getValue());
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private void placeObsidian() {
      if (System.currentTimeMillis() - this.lastPlace >= this.placeDelay.getValueInt()) {
         BlockPos pos = this.cevBlock;
         if (BlockUtil.getPlaceSide(pos) == null) {
            pos = this.helperFor(this.cevBlock);
            if (pos == null) {
               return;
            }
         }

         if (BlockUtil.canPlace(pos)) {
            int inventoryValue = this.inventory.getValue() ? InventoryUtil.findBlockInventorySlot(Blocks.OBSIDIAN) : InventoryUtil.findBlock(Blocks.OBSIDIAN);
            if (inventoryValue >= 0) {
               int selectedSlot = mc.player.getInventory().getSelectedSlot();
               this.swap(inventoryValue);
               BlockUtil.placeBlock(pos, this.rotate.getValue());
               this.swapBack(inventoryValue, selectedSlot);
               this.lastPlace = System.currentTimeMillis();
            }
         }
      }
   }

   private BlockPos helperFor(BlockPos pos2) {
      if (!this.helper.getValue()) {
         return null;
      }

      for (Direction direction : Plane.HORIZONTAL) {
         BlockPos pos = pos2.relative(direction);
         if (mc.level.getBlockState(pos).canBeReplaced() && BlockUtil.getPlaceSide(pos) != null && BlockUtil.canPlace(pos) && this.inRange(pos)) {
            return pos;
         }
      }

      for (Direction direction2 : Plane.HORIZONTAL) {
         BlockPos pos3 = pos2.relative(direction2).below();
         if (mc.level.getBlockState(pos2.relative(direction2)).canBeReplaced()
            && mc.level.getBlockState(pos3).canBeReplaced()
            && BlockUtil.getPlaceSide(pos3) != null
            && BlockUtil.canPlace(pos3)
            && this.inRange(pos3)) {
            return pos3;
         }
      }

      return null;
   }

   private void placeCrystal() {
      if (this.selfSafe(this.crystalPos, this.cevBlock)) {
         boolean hasOffhandCrystal = mc.player.getOffhandItem().getItem() == Items.END_CRYSTAL;
         if (hasOffhandCrystal) {
            BlockUtil.placeCrystal(this.crystalPos, this.rotate.getValue());
            this.lastPlace = System.currentTimeMillis();
         } else {
            int inventoryValue = this.inventory.getValue() ? InventoryUtil.findItemInventorySlot(Items.END_CRYSTAL) : InventoryUtil.findItem(Items.END_CRYSTAL);
            if (inventoryValue >= 0) {
               int selectedSlot = mc.player.getInventory().getSelectedSlot();
               this.swap(inventoryValue);
               BlockUtil.placeCrystal(this.crystalPos, this.rotate.getValue());
               this.swapBack(inventoryValue, selectedSlot);
               this.lastPlace = System.currentTimeMillis();
            }
         }
      }
   }

   private void swap(int slot) {
      if (this.inventory.getValue()) {
         InventoryUtil.inventorySwap(slot, mc.player.getInventory().getSelectedSlot());
      } else {
         InventoryUtil.switchToSlot(slot);
      }
   }

   private void swapBack(int inventorySlot, int selectedSlot) {
      if (this.inventory.getValue()) {
         InventoryUtil.inventorySwap(inventorySlot, mc.player.getInventory().getSelectedSlot());
         EntityUtil.syncInventory();
      } else {
         InventoryUtil.switchToSlot(selectedSlot);
      }
   }

   private EndCrystal crystalAt(BlockPos pos) {
      for (EndCrystal crystal : mc.level.getEntitiesOfClass(EndCrystal.class, new AABB(pos))) {
         if (crystal.isAlive() && crystal.blockPosition().equals(pos)) {
            return crystal;
         }
      }

      return null;
   }

   private float damage(LivingEntity target2, BlockPos pos, BlockPos pos2) {
      Vec3 vec = new Vec3(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
      return AutoCrystalDamage.calculate(mc.level, target2, target2.getBoundingBox(), vec, null, false, true, Set.of(pos2), false);
   }

   private boolean selfSafe(BlockPos pos2, BlockPos pos) {
      float selfDamage = this.damage(mc.player, pos2, pos);
      return selfDamage <= this.maxSelfDamage.getValue() && (!this.antiSuicide.getValue() || !(selfDamage >= EntityUtil.getHealth(mc.player)));
   }

   @Override
   public String flowerConfigClassId() {
      return "AutoCev";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      return null;
   }

   @Override
   public LivingEntity evelyn$runtimeTarget() {
      return this.target;
   }

   static final class Task implements Runnable {
      private final AutoCev owner;
      private final boolean broken;

      Task(AutoCev autoCev, boolean isBroken) {
         this.owner = autoCev;
         this.broken = isBroken;
      }

      @Override
      public void run() {
         AutoCev autoCev = this.owner;
         autoCev.taskQueued = false;
         if (autoCev.isOn() && autoCev.ready() && autoCev.cevBlock != null && autoCev.target != null) {
            if (this.broken) {
               if (autoCev.tryExplode()) {
                  autoCev.lastPlace = 0L;
                  autoCev.placeObsidian();
               }
            } else if (autoCev.cevBlock.equals(SpeedMine.getBreakPos())
               && SpeedMine.progress >= autoCev.progress.getValue()
               && autoCev.crystalAt(autoCev.crystalPos) == null
               && BlockUtil.canPlaceCrystal(autoCev.crystalPos)) {
               autoCev.placeCrystal();
            }
         }
      }
   }
}
