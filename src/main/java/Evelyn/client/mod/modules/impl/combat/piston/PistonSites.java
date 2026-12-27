package Evelyn.client.mod.modules.impl.combat.piston;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

public final class PistonSites {
   private static final Direction[] SIDES = new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
   private static final Direction[] NEIGHBORS = Direction.values();
   private static final int[] HEIGHTS = new int[]{1, 2, 0};
   private static final int PISTON_BIT = 1;
   private static final int CRYSTAL_BIT = 2;
   private static final int POWER_BIT = 4;
   private static final int[] ORDER = new int[]{1, 2, 4};
   private static final PistonSites.Plan NO = new PistonSites.Plan(PistonSites.Step.INVALID, 0);
   private static final PistonSites.Plan WAIT = new PistonSites.Plan(PistonSites.Step.WAIT, 0);
   private static final PistonSites.Plan DONE = new PistonSites.Plan(PistonSites.Step.ARRIVED, 0);

   private PistonSites() {
   }

   public static boolean intersectsCrystal(BlockPos pos, BlockPos pos2) {
      return Math.abs(pos.getX() - pos2.getX()) <= 1
         && Math.abs(pos.getZ() - pos2.getZ()) <= 1
         && pos.getY() >= pos2.getY()
         && pos.getY() < pos2.getY() + 2;
   }

   static BlockPos[] pistonSpots(BlockPos pos, Direction direction) {
      Direction direction3 = direction.getClockWise();
      Direction direction2 = direction.getCounterClockWise();
      BlockPos pos4 = pos.relative(direction);
      BlockPos pos3 = pos.above();
      BlockPos pos2 = pos3.relative(direction);
      return new BlockPos[]{
         pos,
         pos4,
         pos.relative(direction3),
         pos.relative(direction2),
         pos4.relative(direction3),
         pos4.relative(direction2),
         pos3,
         pos2,
         pos3.relative(direction3),
         pos3.relative(direction2),
         pos2.relative(direction3),
         pos2.relative(direction2)
      };
   }

   private static PistonSites.Plan actions(PistonSites.Layout layout, PistonSites.View view, PistonSites.Stock stock) {
      BlockPos pos = layout.goal();
      if (!view.allowedDirection(layout.outward) || !view.inRange(layout.crystal) || !view.inRange(layout.piston) || !view.inRange(layout.power) || !view.inRange(pos)
         )
       {
         return NO;
      }

      if (view.crystalHere(pos)) {
         return DONE;
      }

      boolean hasPiston = view.pistonHere(layout.piston, layout.push());
      BlockPos pos2 = layout.piston.relative(layout.push());
      if (view.clearHead(pos2) || hasPiston && view.ownHead(pos2, layout.push())) {
         boolean hasPower = view.powerHere(layout.power, layout.piston);
         if (hasPiston && view.extended(layout.piston)) {
            return hasPower ? WAIT : NO;
         } else {
            return actions(layout, view, stock, hasPiston, hasPower, view.crystalHere(layout.crystal));
         }
      } else {
         return NO;
      }
   }

   private static PistonSites.Plan actions(PistonSites.Layout layout, PistonSites.View view, PistonSites.Stock stock, boolean hasPiston, boolean hasPower, boolean hasCrystal) {
      int mask = (hasPiston ? 1 : 0) | (hasCrystal ? 2 : 0) | (hasPower ? 4 : 0);
      if (mask == 7) {
         return WAIT;
      }

      if ((hasPiston || stock.piston) && (hasCrystal || stock.crystal && view.canCrystal(layout.crystal)) && (hasPower || stock.power)) {
         if (hasPiston && hasPower && !hasCrystal) {
            return NO;
         }

         int search2 = search(layout, view, mask, 0);
         return search2 == 0
            ? NO
            : new PistonSites.Plan(
               search2 == 1 ? PistonSites.Step.PISTON : (search2 == 2 ? PistonSites.Step.CRYSTAL : PistonSites.Step.POWER), 3 - Integer.bitCount(mask)
            );
      } else {
         return NO;
      }
   }

   private static boolean allowed(PistonSites.Layout layout, PistonSites.View view, int mask, int step, int firstStep) {
      boolean hasPiston = (mask & 1) != 0;
      boolean hasCrystal = (mask & 2) != 0;
      boolean hasPower = (mask & 4) != 0;
      if (step == 1) {
         if (hasCrystal && intersectsCrystal(layout.piston, layout.crystal)) {
            return false;
         }

         if (!view.canBlock(layout.piston) && (firstStep == 0 || !hasPower || !view.futurePistonSupport(layout.piston, layout.power))) {
            return false;
         }

         if (!hasCrystal && (hasPower || view.otherSignal(layout.piston))) {
            return false;
         }
      } else if (step == 2) {
         if (hasPower && (layout.power.equals(layout.crystal) || layout.power.equals(layout.crystal.above()))
            || hasPiston && (layout.piston.equals(layout.crystal) || layout.piston.equals(layout.crystal.above()))) {
            return false;
         }

         if (hasPiston && (hasPower || view.otherSignal(layout.piston))) {
            return false;
         }
      } else {
         if (hasCrystal && intersectsCrystal(layout.power, layout.crystal)) {
            return false;
         }

         if (hasPiston ? !view.canPower(layout.power, layout.piston) : !view.canPowerBefore(layout.power, layout.piston)) {
            return false;
         }

         if (hasPiston && !hasCrystal) {
            return false;
         }
      }

      return true;
   }

   private static int search(PistonSites.Layout layout, PistonSites.View view, int mask, int firstStep) {
      if (mask == 7) {
         return firstStep;
      }

      for (int bit : ORDER) {
         if ((mask & bit) == 0 && allowed(layout, view, mask, bit, firstStep)) {
            int search2 = search(layout, view, mask | bit, firstStep == 0 ? bit : firstStep);
            if (search2 != 0) {
               return search2;
            }
         }
      }

      return 0;
   }

   public static boolean canStart(PistonSites.Layout layout, PistonSites.View view, PistonSites.Stock stock, PistonSites.Step step) {
      int stepBit = step == PistonSites.Step.PISTON ? 1 : (step == PistonSites.Step.CRYSTAL ? 2 : (step == PistonSites.Step.POWER ? 4 : 0));
      PistonSites.Plan plan = actions(layout, view, stock);
      if (stepBit != 0 && plan != NO && plan != WAIT && plan != DONE) {
         int mask = (view.pistonHere(layout.piston, layout.push()) ? 1 : 0)
            | (view.crystalHere(layout.crystal) ? 2 : 0)
            | (view.powerHere(layout.power, layout.piston) ? 4 : 0);
         return (mask & stepBit) == 0 && allowed(layout, view, mask, stepBit, 0) && search(layout, view, mask | stepBit, stepBit) != 0 ? view.predict(layout).usable() : false;
      } else {
         return false;
      }
   }

   public static PistonSites.View assumeCrystal(PistonSites.View view, BlockPos pos) {
      return new PistonSites.Assumed(view, pos);
   }

   public static PistonSites.Step next(PistonSites.Layout layout, PistonSites.View view, PistonSites.Stock stock) {
      PistonSites.Plan plan = actions(layout, view, stock);
      if (plan != NO && plan != WAIT && plan != DONE) {
         return view.predict(layout).usable() ? plan.first : PistonSites.Step.INVALID;
      } else {
         return plan.first;
      }
   }

   private static boolean better(PistonSites.Landing landing, int actions, PistonSites.Landing landing2, int bestActions) {
      if (landing2 == null) {
         return true;
      }

      if (landing.stability() != landing2.stability()) {
         return landing.stability() > landing2.stability();
      }

      if ((int)landing.damage != (int)landing2.damage) {
         return (int)landing.damage > (int)landing2.damage;
      }

      if ((int)landing.self != (int)landing2.self) {
         return (int)landing.self < (int)landing2.self;
      }

      double margin = Math.min(landing.depth, 1.0 - landing.depth);
      double bestMargin = Math.min(landing2.depth, 1.0 - landing2.depth);
      return Math.abs(margin - bestMargin) > 2.4414062E-4F ? margin > bestMargin : actions < bestActions;
   }

   private static void note(PistonSites.Diagnosis diagnosis, PistonSites.Reason reason) {
      if (diagnosis != null) {
         diagnosis.note(reason);
      }
   }

   public static PistonSites.Layout choose(BlockPos pos, PistonSites.View view, PistonSites.Stock stock, Set<PistonSites.Layout> set) {
      return choose(List.of(pos), view, stock, set, null);
   }

   public static PistonSites.Layout choose(
      List<BlockPos> list, PistonSites.View view, PistonSites.Stock stock, Set<PistonSites.Layout> set, PistonSites.Diagnosis diagnosis
   ) {
      PistonSites.Layout layout2 = null;
      PistonSites.Landing landing2 = null;
      int bestActions = Integer.MAX_VALUE;

      for (BlockPos pos3 : list) {
         for (int height : HEIGHTS) {
            BlockPos pos6 = pos3.above(height);
            if (view.inRange(pos6) && !view.crystalHere(pos6)) {
               for (Direction direction2 : SIDES) {
                  if (!view.allowedDirection(direction2)) {
                     note(diagnosis, PistonSites.Reason.DIRECTION);
                  } else {
                     Direction direction3 = direction2.getOpposite();
                     BlockPos pos2 = pos6.relative(direction2);
                     if (!view.inRange(pos2)) {
                        note(diagnosis, PistonSites.Reason.REACH);
                     } else {
                        boolean hasCrystal = view.crystalHere(pos2);
                        if (!hasCrystal && !stock.crystal) {
                           note(diagnosis, PistonSites.Reason.NO_CRYSTAL);
                        } else if (!hasCrystal && !view.canCrystal(pos2)) {
                           note(diagnosis, PistonSites.Reason.CRYSTAL_BASE);
                        } else {
                           for (BlockPos pos : pistonSpots(pos2.relative(direction2), direction2)) {
                              if (!view.inRange(pos)) {
                                 note(diagnosis, PistonSites.Reason.REACH);
                              } else {
                                 boolean hasPiston = view.pistonHere(pos, direction3);
                                 if (!hasPiston && !stock.piston) {
                                    note(diagnosis, PistonSites.Reason.NO_PISTON);
                                 } else if (hasPiston && view.extended(pos)) {
                                    note(diagnosis, PistonSites.Reason.PISTON_SPOT);
                                 } else {
                                    BlockPos pos5 = pos.relative(direction3);
                                    if (view.clearHead(pos5) || hasPiston && view.ownHead(pos5, direction3)) {
                                       for (Direction direction : NEIGHBORS) {
                                          if (direction != direction3) {
                                             BlockPos pos4 = pos.relative(direction);
                                             if (!view.inRange(pos4)) {
                                                note(diagnosis, PistonSites.Reason.REACH);
                                             } else {
                                                PistonSites.Layout layout = new PistonSites.Layout(pos3, height, direction2, pos2, pos, pos4);
                                                if (set.contains(layout)) {
                                                   note(diagnosis, PistonSites.Reason.COOLDOWN);
                                                } else {
                                                   boolean hasPower = view.powerHere(pos4, pos);
                                                   if (!hasPower && !stock.power) {
                                                      note(diagnosis, PistonSites.Reason.NO_POWER);
                                                   } else {
                                                      if (diagnosis != null) {
                                                         diagnosis.candidates++;
                                                      }

                                                      PistonSites.Plan plan = actions(layout, view, stock, hasPiston, hasPower, hasCrystal);
                                                      if (plan.actions == 0) {
                                                         note(diagnosis, PistonSites.Reason.ORDER);
                                                      } else {
                                                         PistonSites.Landing landing = view.predict(layout);
                                                         if (!landing.usable()) {
                                                            note(diagnosis, view.rejection(landing));
                                                         } else if (better(landing, plan.actions, landing2, bestActions)) {
                                                            layout2 = layout;
                                                            landing2 = landing;
                                                            bestActions = plan.actions;
                                                         }
                                                      }
                                                   }
                                                }
                                             }
                                          }
                                       }
                                    } else {
                                       note(diagnosis, PistonSites.Reason.PISTON_SPOT);
                                    }
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            } else {
               note(diagnosis, PistonSites.Reason.GOAL);
            }
         }
      }

      if (diagnosis != null) {
         diagnosis.found = layout2 != null;
      }

      return layout2;
   }

   static final class Assumed implements PistonSites.View {
      private final PistonSites.View view2;
      private final BlockPos crystal;

      Assumed(PistonSites.View view, BlockPos pos) {
         this.view2 = view;
         this.crystal = pos;
      }

      @Override
      public boolean allowedDirection(Direction direction) {
         return this.view2.allowedDirection(direction);
      }

      @Override
      public boolean inRange(BlockPos pos) {
         return this.view2.inRange(pos);
      }

      @Override
      public boolean crystalHere(BlockPos pos) {
         return pos.equals(this.crystal) || this.view2.crystalHere(pos);
      }

      @Override
      public boolean canCrystal(BlockPos pos) {
         return !pos.equals(this.crystal) && this.view2.canCrystal(pos);
      }

      @Override
      public boolean pistonHere(BlockPos pos, Direction direction) {
         return this.view2.pistonHere(pos, direction);
      }

      @Override
      public boolean extended(BlockPos pos) {
         return this.view2.extended(pos);
      }

      @Override
      public boolean clearHead(BlockPos pos) {
         return this.view2.clearHead(pos);
      }

      @Override
      public boolean ownHead(BlockPos pos, Direction direction) {
         return this.view2.ownHead(pos, direction);
      }

      @Override
      public boolean powerHere(BlockPos pos, BlockPos pos2) {
         return this.view2.powerHere(pos, pos2);
      }

      @Override
      public boolean canBlock(BlockPos pos) {
         return this.view2.canBlock(pos);
      }

      @Override
      public boolean canPower(BlockPos pos2, BlockPos pos) {
         return this.view2.canPower(pos2, pos);
      }

      @Override
      public boolean canPowerBefore(BlockPos pos, BlockPos pos2) {
         return this.view2.canPowerBefore(pos, pos2);
      }

      @Override
      public boolean futurePistonSupport(BlockPos pos, BlockPos pos2) {
         return this.view2.futurePistonSupport(pos, pos2);
      }

      @Override
      public PistonSites.Landing predict(PistonSites.Layout layout) {
         return this.view2.predict(layout);
      }

      @Override
      public boolean otherSignal(BlockPos pos) {
         return this.view2.otherSignal(pos);
      }

      @Override
      public PistonSites.Reason rejection(PistonSites.Landing landing) {
         return this.view2.rejection(landing);
      }
   }

   public static final class Diagnosis {
      private final int[] counts = new int[PistonSites.Reason.values().length];
      private PistonSites.Reason furthest;
      private int candidates;
      private int unconfirmed;
      private boolean found;

      public void reset() {
         Arrays.fill(this.counts, 0);
         this.furthest = null;
         this.candidates = 0;
         this.found = false;
      }

      void note(PistonSites.Reason reason) {
         this.counts[reason.ordinal()]++;
         if (this.furthest == null || reason.ordinal() > this.furthest.ordinal()) {
            this.furthest = reason;
         }
      }

      public void unconfirmed() {
         this.unconfirmed++;
      }

      public boolean failed() {
         return !this.found && this.furthest != null;
      }

      public PistonSites.Reason furthest() {
         return this.furthest;
      }

      public int count(PistonSites.Reason reason) {
         return this.counts[reason.ordinal()];
      }

      public int candidates() {
         return this.candidates;
      }

      public String info(String text) {
         return this.failed() ? text + " | " + this.furthest.label : text;
      }

      public String report() {
         StringBuilder builder = new StringBuilder("活塞水晶+ 没有可用方案，最接近的卡在：");
         builder.append(this.furthest == null ? "无候选" : this.furthest.label).append("（");
         boolean isFirst = true;

         for (PistonSites.Reason reason : PistonSites.Reason.values()) {
            if (this.counts[reason.ordinal()] > 0) {
               if (!isFirst) {
                  builder.append("，");
               }

               builder.append(reason.label).append(' ').append(this.counts[reason.ordinal()]);
               isFirst = false;
            }
         }

         builder.append("）");
         if (this.unconfirmed > 0) {
            builder.append(" 放置未确认 ").append(this.unconfirmed).append(" 次");
         }

         return builder.toString();
      }
   }

   public record Landing(double depth, float damage, float self, boolean safe, boolean blocked) {
      public Landing(double x, float y, float width, boolean flag) {
         this(x, y, width, flag, false);
      }

      public boolean usable() {
         return this.safe && this.depth >= -2.4414062E-4F && this.depth < 1.0002441F;
      }

      int stability() {
         return Math.min(this.depth, 1.0 - this.depth) > 0.04 ? 1 : 0;
      }
   }

   public record Layout(BlockPos origin, int height, Direction outward, BlockPos crystal, BlockPos piston, BlockPos power) {
      public Direction push() {
         return this.outward.getOpposite();
      }

      public BlockPos goal() {
         return this.origin.above(this.height);
      }
   }

   public record Plan(PistonSites.Step first, int actions) {
   }

   public enum Reason {
      GOAL("目标格不可用"),
      DIRECTION("方向受限"),
      REACH("超出范围"),
      NO_CRYSTAL("缺水晶"),
      CRYSTAL_BASE("水晶位不可放"),
      NO_PISTON("缺活塞"),
      PISTON_SPOT("活塞位被占"),
      NO_POWER("缺红石"),
      ORDER("无可行摆放顺序"),
      COOLDOWN("方案冷却中"),
      LANDING("落点被挡"),
      DAMAGE("伤害不足"),
      SELF("自伤过高");

      public final String label;

      Reason(String label) {
         this.label = label;
      }
   }

   public enum Step {
      INVALID,
      PISTON,
      CRYSTAL,
      POWER,
      WAIT,
      ARRIVED;
   }

   public record Stock(boolean piston, boolean crystal, boolean power) {
   }

   public interface View {
      boolean allowedDirection(Direction direction);

      boolean inRange(BlockPos pos);

      boolean crystalHere(BlockPos pos);

      boolean canCrystal(BlockPos pos);

      boolean pistonHere(BlockPos pos, Direction direction);

      boolean extended(BlockPos pos);

      boolean clearHead(BlockPos pos);

      boolean ownHead(BlockPos pos, Direction direction);

      boolean powerHere(BlockPos pos2, BlockPos pos);

      boolean canBlock(BlockPos pos);

      boolean canPower(BlockPos pos2, BlockPos pos);

      boolean canPowerBefore(BlockPos pos, BlockPos pos2);

      boolean futurePistonSupport(BlockPos pos, BlockPos pos2);

      PistonSites.Landing predict(PistonSites.Layout layout);

      default boolean otherSignal(BlockPos pos) {
         return false;
      }

      default PistonSites.Reason rejection(PistonSites.Landing landing) {
         return PistonSites.Reason.LANDING;
      }
   }
}
