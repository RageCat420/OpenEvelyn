package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.combat.CombatUtil;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.world.BlockPosX;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.exploit.Blink;
import Evelyn.client.mod.modules.impl.player.MineHold;
import Evelyn.client.mod.modules.impl.player.SpeedMine;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;

public class AutoMine extends Module {
   public static final List<Block> hard = Arrays.asList(
      Blocks.OBSIDIAN, Blocks.ENDER_CHEST, Blocks.NETHERITE_BLOCK, Blocks.CRYING_OBSIDIAN, Blocks.RESPAWN_ANCHOR, Blocks.ANCIENT_DEBRIS, Blocks.ANVIL
   );
   public static AutoMine INSTANCE;
   public final SliderSetting targetRange = this.add(
      new SliderSetting(
            "TargetRange",
            6.0,
            0.0,
            8.0,
            0.1
         )
         .setSuffix("m")
   );
   public final SliderSetting range = this.add(
      new SliderSetting(
            "Range",
            6.0,
            0.0,
            8.0,
            0.1
         )
         .setSuffix("m")
   );
   private final BooleanSetting burrow = this.add(new BooleanSetting("Burrow", true));
   private final BooleanSetting head = this.add(new BooleanSetting("Head", true));
   private final BooleanSetting face = this.add(new BooleanSetting("Face", true));
   private final BooleanSetting down = this.add(new BooleanSetting("Down", false));
   private final BooleanSetting surround = this.add(new BooleanSetting("Surround", true));
   private final BooleanSetting cevPause = this.add(new BooleanSetting("CevPause", true));
   private final BooleanSetting priorityOwn = this.add(new BooleanSetting("PriorityOwn", true));
   private final BooleanSetting forceDouble = this.add(new BooleanSetting("ForceDouble", false));

   public AutoMine() {
      super("AutoMine", Module.Category.Combat);
      this.setChinese("自动挖掘");
      INSTANCE = this;
      MineHold.installMine(this);
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (!Blink.INSTANCE.isOn() || !Blink.INSTANCE.pauseModule.getValue()) {
         if (this.priorityOwn.getValue() && this.shouldPauseForManualTarget()) {
            return;
         }

         Player player = CombatUtil.getClosestEnemy(this.targetRange.getValue());
         if (player != null) {
            if (SpeedMine.secondPos != null && !SpeedMine.secondPos.equals(SpeedMine.getBreakPos())) {
               return;
            }

            this.mineTarget(player);
         }
      }
   }

   private boolean shouldPauseForManualTarget() {
      return SpeedMine.INSTANCE != null && SpeedMine.INSTANCE.shouldPauseForManualTarget();
   }

   private void mineTarget(Player player) {
      if (!MineHold.wait(player)) {
         BlockPos pos = EntityUtil.getEntityPos(player, true);
         if (SpeedMine.getBreakPos() == null
            || SpeedMine.getBreakPos().equals(SpeedMine.secondPos)
            || SpeedMine.secondPos == null
            || mc.level.isEmptyBlock(SpeedMine.secondPos)
            || !this.forceDouble.getValue()) {
            double[] yOffset = new double[]{
               -0.8, 0.3, 1.1
            };
            double[] xzOffset = new double[]{0.3, -0.3};

            for (Player entity : CombatUtil.getEnemies(this.targetRange.getValue())) {
               for (double y : yOffset) {
                  for (double x : xzOffset) {
                     for (double z : xzOffset) {
                        BlockPos offsetPos = new BlockPosX(entity.getX() + x, entity.getY() + y, entity.getZ() + z);
                        if (this.shouldMine(offsetPos) && offsetPos.equals(SpeedMine.getBreakPos())) {
                           return;
                        }
                     }
                  }
               }
            }

            List<Float> yList = new ArrayList<>();
            if (this.down.getValue()) {
               yList.add(-0.8F);
            }

            if (this.head.getValue()) {
               yList.add(2.3F);
            }

            if (this.burrow.getValue()) {
               yList.add(0.3F);
            }

            if (this.face.getValue()) {
               yList.add(1.1F);
            }

            MineHold.layers(yList, player);
            Iterator iterator2 = yList.iterator();

            while (iterator2.hasNext()) {
               double y = ((Float)iterator2.next()).floatValue();

               for (double offset : xzOffset) {
                  BlockPos offsetPos = new BlockPosX(player.getX() + offset, player.getY() + y, player.getZ() + offset);
                  if (this.shouldMine(offsetPos)) {
                     SpeedMine.INSTANCE.mine(offsetPos);
                     return;
                  }
               }
            }

            iterator2 = yList.iterator();

            while (iterator2.hasNext()) {
               double y = ((Float)iterator2.next()).floatValue();

               for (double offsetx : xzOffset) {
                  for (double offset2 : xzOffset) {
                     BlockPos offsetPos = new BlockPosX(player.getX() + offset2, player.getY() + y, player.getZ() + offsetx);
                     if (this.shouldMine(offsetPos)) {
                        SpeedMine.INSTANCE.mine(offsetPos);
                        return;
                     }
                  }
               }
            }

            if (this.surround.getValue()) {
               for (Direction i : Direction.values()) {
                  if (i != Direction.UP
                     && i != Direction.DOWN
                     && !(Math.sqrt(mc.player.getEyePosition().distanceToSqr(pos.relative(i).getCenter())) > this.range.getValue())
                     && (mc.level.isEmptyBlock(pos.relative(i)) || pos.relative(i).equals(SpeedMine.getBreakPos()))
                     && this.canPlaceCrystal(pos.relative(i), false)
                     && !pos.relative(i).equals(SpeedMine.secondPos)) {
                     return;
                  }
               }

               ArrayList<BlockPos> list = new ArrayList<>();

               for (Direction ix : Direction.values()) {
                  if (ix != Direction.UP
                     && ix != Direction.DOWN
                     && !(Math.sqrt(mc.player.getEyePosition().distanceToSqr(pos.relative(ix).getCenter())) > this.range.getValue())
                     && this.shouldMine(pos.relative(ix))
                     && this.canPlaceCrystal(pos.relative(ix), true)
                     && !this.isBesidePlayer(pos.relative(ix))) {
                     list.add(pos.relative(ix));
                  }
               }

               if (!list.isEmpty()) {
                  SpeedMine.INSTANCE.mine(list.stream().min(Comparator.comparingDouble(E -> E.distToCenterSqr(mc.player.getEyePosition()))).get());
               } else {
                  for (Direction ixx : Direction.values()) {
                     if (ixx != Direction.UP
                        && ixx != Direction.DOWN
                        && !(Math.sqrt(mc.player.getEyePosition().distanceToSqr(pos.relative(ixx).getCenter())) > this.range.getValue())
                        && this.shouldMine(pos.relative(ixx))
                        && this.canPlaceCrystal(pos.relative(ixx), false)) {
                        list.add(pos.relative(ixx));
                     }
                  }

                  if (!list.isEmpty()) {
                     SpeedMine.INSTANCE.mine(list.stream().min(Comparator.comparingDouble(E -> E.distToCenterSqr(mc.player.getEyePosition()))).get());
                  }
               }
            }
         }
      }
   }

   private boolean isBesidePlayer(BlockPos pos) {
      for (Direction i : Direction.values()) {
         if (i != Direction.UP && i != Direction.DOWN) {
            BlockPos self = EntityUtil.getPlayerPos(true);
            if (self.relative(i).equals(pos)) {
               return true;
            }
         }
      }

      return false;
   }

   public boolean canPlaceCrystal(BlockPos pos, boolean block) {
      BlockPos obsPos = pos.below();
      BlockPos boost = obsPos.above();
      return (BlockUtil.getBlock(obsPos) == Blocks.BEDROCK || BlockUtil.getBlock(obsPos) == Blocks.OBSIDIAN || !block)
         && BlockUtil.noEntityBlockCrystal(boost, true, true)
         && BlockUtil.noEntityBlockCrystal(boost.above(), true, true);
   }

   private boolean isMineable(BlockPos pos) {
      return mc.player.getEyePosition().distanceTo(pos.getCenter()) <= SpeedMine.INSTANCE.range.getValue()
         && hard.contains(BlockUtil.getBlock(pos))
         && BlockUtil.getClickSideStrict(pos) != null;
   }

   private boolean shouldMine(BlockPos pos) {
      BlockState state = mc.level.getBlockState(pos);
      return state.getBlock() instanceof TrapDoorBlock && pos.equals(SpeedMine.getBreakPos())
         ? false
         : this.isMineable(pos)
            && (BlockUtil.getClickSideStrict(pos) != null || pos.equals(SpeedMine.getBreakPos()))
            && (
               !pos.equals(SpeedMine.secondPos)
                  || !mc.player.getMainHandItem().getItem().builtInRegistryHolder().is(ItemTags.PICKAXES)
                     && !SpeedMine.INSTANCE.autoSwitch.getValue()
                     && !SpeedMine.INSTANCE.noGhostHand.getValue()
            );
   }

   @Override
   public String flowerConfigClassId() {
      return "Breaker";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.targetRange == setting) {
         return "targetRange";
      } else if (this.range == setting) {
         return "range";
      } else if (this.burrow == setting) {
         return "burrow";
      } else if (this.head == setting) {
         return "head";
      } else if (this.face == setting) {
         return "face";
      } else if (this.down == setting) {
         return "down";
      } else if (this.surround == setting) {
         return "surround";
      } else if (this.cevPause == setting) {
         return "cevPause";
      } else if (this.priorityOwn == setting) {
         return "priorityOwn";
      } else {
         return this.forceDouble == setting ? "forceDouble" : super.flowerConfigSettingFieldId(setting);
      }
   }
}
