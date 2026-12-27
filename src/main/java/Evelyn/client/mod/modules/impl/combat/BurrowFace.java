package Evelyn.client.mod.modules.impl.combat;

import Evelyn.client.FlowerClient;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.mod.modules.impl.client.AntiCheat;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownExperienceBottle;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class BurrowFace {
   static final double[] JUMP = new double[]{0.4199999868869781, 0.7531999805212017, 0.9999957640154541, 1.1661092609382138};
   static final double[] ARC = new double[]{
      0.41999998688698, 0.7531999805212, 1.00133597911214, 1.16610926093821, 1.24918707874468, 1.17675927506424, 1.02442408821369
   };
   static final BurrowFace.Steps LONG = new BurrowFace.Steps(0.617, 0.255, 0.16, 0.106, 0.032);
   static final double[][] TAILS = new double[][]{{1.24918707874468, 1.17675927506424, 1.02442408821369}, {1.2, 1.1216, 1.0014}};
   static final double HALF = 0.3;
   static final double EDGE = 1.0E-4;
   static final Direction[] ORDER = new Direction[]{Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, Direction.UP};

   private BurrowFace() {
   }

   static List<BlockPos> columns(AABB box2, int var1) {
      ArrayList list = new ArrayList(4);

      for (int index2 = Mth.floor(box2.minX + 1.0E-4); index2 <= Mth.floor(box2.maxX - 1.0E-4); index2++) {
         for (int index = Mth.floor(box2.minZ + 1.0E-4); index <= Mth.floor(box2.maxZ - 1.0E-4); index++) {
            list.add(new BlockPos(index2, var1, index));
         }
      }

      return list;
   }

   static int feetY(Vec3 vec) {
      return Mth.floor(vec.y + 0.5);
   }

   static AABB box(Vec3 vec, double var1) {
      return new AABB(vec.x - 0.3, vec.y, vec.z - 0.3, vec.x + 0.3, vec.y + var1, vec.z + 0.3);
   }

   static Set<BlockPos> touched(Vec3 vec, double var1) {
      HashSet set = new HashSet();
      AABB box2 = box(vec, var1);

      for (int index3 = Mth.floor(box2.minX + 1.0E-4); index3 <= Mth.floor(box2.maxX - 1.0E-4); index3++) {
         for (int index = Mth.floor(box2.minY + 1.0E-4); index <= Mth.floor(box2.maxY - 1.0E-4); index++) {
            for (int index2 = Mth.floor(box2.minZ + 1.0E-4); index2 <= Mth.floor(box2.maxZ - 1.0E-4); index2++) {
               set.add(new BlockPos(index3, index, index2));
            }
         }
      }

      return set;
   }

   static boolean passes(Vec3 vec, double var1, BurrowFace.Cells cells, Set<BlockPos> set) {
      for (BlockPos pos : touched(vec, var1)) {
         if (!set.contains(pos) && !cells.free(pos)) {
            return false;
         }
      }

      return true;
   }

   static boolean overlaps(Vec3 vec, double var1, BlockPos pos) {
      return box(vec, var1).deflate(1.0E-4).intersects(new AABB(pos));
   }

   public static int eyeLayer(Vec3 vec, double var1) {
      return Mth.floor(vec.y + var1) - feetY(vec);
   }

   public static boolean cramped(LocalPlayer player, BurrowFace.Cells cells) {
      Vec3 vec = player.position();
      AABB box2 = player.getBoundingBox();
      if (missing(vec, box2, 0, cells) == 0) {
         return false;
      }

      if (player.isVisuallyCrawling()) {
         return true;
      }

      for (BlockPos pos : columns(box2, feetY(vec))) {
         if (!cells.free(pos.above(2))) {
            return true;
         }
      }

      return false;
   }

   public static int missing(Vec3 vec, AABB box2, int var2, BurrowFace.Cells cells) {
      int var4 = 0;

      for (BlockPos pos : columns(box2, feetY(vec))) {
         if (!cells.solid(pos.above(var2))) {
            var4++;
         }
      }

      return var4;
   }

   public static BurrowFace.Plan plan(
      Vec3 vec, AABB box2, double var2, int var4, BurrowFace.Cells cells, BurrowFace.Steps steps, int var7, int var8, boolean var9
   ) {
      double var10 = box2.getYsize();
      List<BlockPos> list3 = columns(box2, feetY(vec));
      ArrayList<List<BlockPos>> list2 = new ArrayList<>(3);
      int var14 = 0;
      int var15 = 0;

      for (int index3 = 0; index3 < var4; index3++) {
         ArrayList list8 = new ArrayList(4);

         for (BlockPos pos2 : list3) {
            BlockPos pos3 = pos2.above(index3);
            if (!cells.solid(pos3)) {
               var14++;
               if (cells.placeable(pos3)) {
                  list8.add(pos3);
                  var15++;
               }
            }
         }

         list2.add(list8);
      }

      if (var14 == 0) {
         return new BurrowFace.Plan(List.of(), List.of(), false, true, null);
      }

      if (var15 == 0) {
         return new BurrowFace.Plan(List.of(), List.of(), false, false, "位置被实体占着，或正在被挖");
      }

      Set set = touched(vec, var10);
      if (!((List)list2.get(0)).isEmpty() && var8 < 2) {
         ArrayList list9 = new ArrayList(JUMP.length);
         boolean var41 = true;

         for (double var22 : JUMP) {
            Vec3 vec2 = new Vec3(vec.x, vec.y + var22, vec.z);
            if (!passes(vec2, var10, cells, set)) {
               var41 = false;
               break;
            }

            list9.add(vec2);
         }

         if (var41) {
            List list7 = targets(list2, 1, (Vec3)list9.getLast(), var10, var2, cells, var7);
            if (!list7.isEmpty()) {
               BurrowFace.Plan plan3 = var9 && var8 == 0 ? combined(vec, var10, var2, list3, list2, var4, cells, steps, var7, set, list9, list7) : null;
               return plan3 != null ? plan3 : new BurrowFace.Plan(list9, list7, true, false, null);
            }
         }
      }

      BurrowFace.Plan plan2 = null;
      double var42 = 0.0;
      List list4 = targets(list2, var4, vec, var10, var2, cells, var7);
      double var49 = score(list4);
      if (var49 > 0.0) {
         plan2 = new BurrowFace.Plan(List.of(), list4, false, false, null);
         var42 = var49;
      }

      int var47 = Integer.MAX_VALUE;
      int var50 = Integer.MIN_VALUE;
      int var51 = Integer.MAX_VALUE;
      int var23 = Integer.MIN_VALUE;

      for (BlockPos pos : list3) {
         var47 = Math.min(var47, pos.getX());
         var50 = Math.max(var50, pos.getX());
         var51 = Math.min(var51, pos.getZ());
         var23 = Math.max(var23, pos.getZ());
      }

      for (int index5 = var47 - 1; index5 <= var50 + 1; index5++) {
         for (int index = var51 - 1; index <= var23 + 1; index++) {
            boolean var26 = index5 >= var47 && index5 <= var50;
            boolean var27 = index >= var51 && index <= var23;
            boolean var28 = var26 && var27;
            if ((var26 || var27) && (!var28 || list3.size() != 1)) {
               for (int index6 = 0; index6 < 3; index6++) {
                  boolean var30 = (index6 + var8) % 2 == 1;
                  List list = index6 == 2 ? slide(vec, index5 + 0.5, index + 0.5, LONG, false) : slide(vec, index5 + 0.5, index + 0.5, steps, var30);

                  for (int index4 = 0; index4 < (var28 ? 1 : 2); index4++) {
                     List list10 = index4 == 0 ? ground(list, var10, cells, set) : arc(vec, list, var10, cells, set, steps.lift());

                     for (int index2 = 1; index2 <= list10.size(); index2++) {
                        List list5 = targets(list2, var4, (Vec3)list10.get(index2 - 1), var10, var2, cells, var7);
                        double var36 = score(list5);
                        if (!(var36 <= 0.0)) {
                           if (var28 && var8 < 2 && ((BurrowFace.Target)list5.getFirst()).layer() < 2) {
                              var36 += 5000.0;
                           }

                           var36 -= index2 * 2 + index6 * 25 + index4 * 20;
                           if (var36 > var42) {
                              plan2 = new BurrowFace.Plan(List.copyOf(list10.subList(0, index2)), list5, false, false, null);
                              var42 = var36;
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      if (plan2 != null) {
         return plan2;
      }

      for (List<BlockPos> list6 : list2) {
         for (BlockPos pos4 : list6) {
            for (Direction direction : Direction.values()) {
               if (cells.solid(pos4.relative(direction))) {
                  return new BurrowFace.Plan(List.of(), List.of(), false, false, "四周没有空位让开身体，先挖开旁边一格");
               }
            }
         }
      }

      return new BurrowFace.Plan(List.of(), List.of(), false, false, "没有可点击的支撑面");
   }

   static BurrowFace.Plan combined(
      Vec3 vec2,
      double var1,
      double var3,
      List<BlockPos> list,
      List<List<BlockPos>> list8,
      int var7,
      BurrowFace.Cells cells,
      BurrowFace.Steps steps,
      int var10,
      Set<BlockPos> set2,
      List<Vec3> list5,
      List<BurrowFace.Target> list3
   ) {
      if (list3.size() >= ((List)list8.get(0)).size() && list3.size() < var10) {
         HashSet set4 = new HashSet();

         for (BurrowFace.Target target : list3) {
            set4.add(target.pos());
         }

         ArrayList list9 = new ArrayList(list8);
         list9.set(0, List.of());
         BurrowFace.Plan plan2 = null;
         double var17 = 0.0;
         int count = list5.size();
         HashSet<BlockPos> set3 = new HashSet<>();

         for (BlockPos pos2 : list) {
            if (list.size() > 1) {
               set3.add(pos2);
            }

            for (Direction direction : Plane.HORIZONTAL) {
               set3.add(pos2.relative(direction));
            }
         }

         for (BlockPos pos3 : set3) {
            for (int index = 0; index < 3; index++) {
               List list7 = index == 2
                  ? slide(vec2, pos3.getX() + 0.5, pos3.getZ() + 0.5, LONG, false)
                  : slide(vec2, pos3.getX() + 0.5, pos3.getZ() + 0.5, steps, index == 1);

               for (int index2 = 0; index2 < TAILS.length; index2++) {
                  ArrayList list2 = new ArrayList(list5);

                  for (int index3 = 0; index3 < TAILS[index2].length && index3 < list7.size(); index3++) {
                     Vec3 vec = new Vec3(((Vec3)list7.get(index3)).x, vec2.y + TAILS[index2][index3], ((Vec3)list7.get(index3)).z);
                     if (!passes(vec, var1, cells, set2)) {
                        break;
                     }

                     list2.add(vec);
                     List<BurrowFace.Target> list6 = targets(list9, var7, vec, var1, var3, cells, var10 - list3.size(), set4);
                     if (!list6.isEmpty() && ((BurrowFace.Target)list6.getFirst()).layer() == 1) {
                        double var30 = score(list6) - index3 * 2 - index * 25 - index2 * 20;
                        if (!(var30 <= var17)) {
                           ArrayList list4 = new ArrayList(4);

                           for (BurrowFace.Target target3 : list3) {
                              list4.add(target3.at(count));
                           }

                           for (BurrowFace.Target target2 : list6) {
                              list4.add(target2.at(count + index3 + 1));
                           }

                           plan2 = new BurrowFace.Plan(List.copyOf(list2), list4, false, false, null);
                           var17 = var30;
                        }
                     }
                  }
               }
            }
         }

         return plan2;
      } else {
         return null;
      }
   }

   static double score(List<BurrowFace.Target> list) {
      double var1 = 0.0;

      for (BurrowFace.Target target : list) {
         var1 += target.layer() == 0 ? 1000.0 : (target.layer() == 1 ? 300.0 : 40.0);
      }

      return var1;
   }

   static List<BurrowFace.Target> targets(List<List<BlockPos>> list, int var1, Vec3 vec, double var3, double var5, BurrowFace.Cells cells, int var8) {
      return targets(list, var1, vec, var3, var5, cells, var8, Set.of());
   }

   static List<BurrowFace.Target> targets(
      List<List<BlockPos>> list2, int var1, Vec3 vec2, double var3, double var5, BurrowFace.Cells cells, int var8, Set<BlockPos> set
   ) {
      ArrayList list = new ArrayList(4);
      HashSet set2 = new HashSet(set);
      Vec3 vec = vec2.add(0.0, var5, 0.0);

      for (int index2 = 0; index2 < var1 && index2 < list2.size(); index2++) {
         for (int index = 0; index < 2; index++) {
            for (BlockPos pos : (List<BlockPos>)list2.get(index2)) {
               if (list.size() >= var8) {
                  return list;
               }

               if (!set2.contains(pos) && !overlaps(vec2, var3, pos)) {
                  Direction direction = support(pos, cells, set2, vec);
                  if (direction != null) {
                     BlockPos pos2 = pos.relative(direction);
                     set2.add(pos);
                     list.add(new BurrowFace.Target(pos, direction, !set2.contains(pos2) && cells.usable(pos2), index2, -1));
                  }
               }
            }
         }
      }

      return list;
   }

   static Direction support(BlockPos pos, BurrowFace.Cells cells, Set<BlockPos> set, Vec3 vec) {
      Direction direction = null;

      for (Direction direction2 : ORDER) {
         BlockPos pos2 = pos.relative(direction2);
         if (set.contains(pos2) || cells.solid(pos2)) {
            if (cells.visible(pos2, direction2.getOpposite(), vec)) {
               return direction2;
            }

            if (direction == null) {
               direction = direction2;
            }
         }
      }

      return direction;
   }

   static List<Vec3> slide(Vec3 vec, double var1, double var3, BurrowFace.Steps steps, boolean var6) {
      ArrayList list = new ArrayList();
      double[] array4 = new double[]{vec.x, vec.z};
      double[] array3 = new double[]{var1, var3};
      double var10 = steps.dis() > 0.0 ? steps.dis() : 0.25;
      if (var6) {
         var10 = Math.min(var10, 0.25);
      }

      double[][] array2 = var6 ? new double[][]{{var10, 1.0}} : new double[][]{{steps.pre(), 0.0}, {var10, 1.0}, {steps.dis2(), 1.0}, {steps.correct(), 0.0}};

      for (double[] array : array2) {
         for (int index = 0; index < 2; index++) {
            if (!(array[0] <= 0.0)) {
               while (Math.abs(array4[index] - array3[index]) >= array[0] && list.size() < 24) {
                  array4[index] += array4[index] > array3[index] ? -array[0] : array[0];
                  list.add(new Vec3(array4[0], vec.y + steps.lift(), array4[1]));
                  if (array[1] == 0.0) {
                     break;
                  }
               }
            }
         }
      }

      return list;
   }

   static List<Vec3> ground(List<Vec3> list, double var1, BurrowFace.Cells cells, Set<BlockPos> set) {
      ArrayList list2 = new ArrayList();

      for (Vec3 vec : list) {
         if (!passes(vec, var1, cells, set)) {
            break;
         }

         list2.add(vec);
      }

      return list2;
   }

   static List<Vec3> arc(Vec3 vec3, List<Vec3> list, double var2, BurrowFace.Cells cells, Set<BlockPos> set, double var6) {
      ArrayList list2 = new ArrayList();
      double var9 = vec3.x;
      double var11 = vec3.z;
      int var13 = 0;

      for (double var17 : ARC) {
         Vec3 vec2 = new Vec3(var9, vec3.y + var17, var11);
         if (var13 < list.size()) {
            Vec3 vec = new Vec3(((Vec3)list.get(var13)).x, vec3.y + var17, ((Vec3)list.get(var13)).z);
            if (var17 >= 1.0 && passes(vec, var2, cells, set)) {
               vec2 = vec;
               var13++;
               var9 = vec2.x;
               var11 = vec2.z;
            }
         }

         if (!passes(vec2, var2, cells, set)) {
            break;
         }

         list2.add(vec2);
      }

      return list2;
   }

   public static boolean axisVisible(BlockPos pos, Direction direction, Vec3 vec, boolean var3) {
      double var4 = vec.x - pos.getX() - 0.5;
      double var6 = vec.y - pos.getY() - 0.5;
      double var8 = vec.z - pos.getZ() - 0.5;

      return switch (direction) {
         case UP -> var6 > (var3 ? 0.5 : -0.5);
         case DOWN -> var6 < -0.5;
         case EAST -> var4 > 0.5;
         case WEST -> var4 < -0.5;
         case SOUTH -> var8 > 0.5;
         case NORTH -> var8 < -0.5;
         default -> throw new MatchException(null, null);
      };
   }

   public static String report(Vec3 vec, AABB box2, int var2, BurrowFace.Cells cells, String text) {
      StringBuilder builder = new StringBuilder();
      StringBuilder builder4 = new StringBuilder();
      String[] array = new String[]{"脚下", "脸部", "头顶"};

      for (int index = 0; index < var2; index++) {
         StringBuilder builder2 = missing(vec, box2, index, cells) == 0 ? builder : builder4;
         if (builder2.length() > 0) {
            builder2.append("、");
         }

         builder2.append(array[index]);
      }

      if (builder4.length() == 0) {
         return null;
      }

      StringBuilder builder3 = new StringBuilder(var2 == 1 ? "Burrow：" : "面部卡位：");
      if (builder.length() > 0) {
         builder3.append(builder).append("已卡好，");
      }

      builder3.append(builder4).append("没卡上");
      if (text != null) {
         builder3.append("（").append(text).append("）");
      }

      return builder3.toString();
   }

   public static long timeout(int var0) {
      return Math.max(350L, Math.min(1000L, var0 * 2L + 250L));
   }

   public static int ping(LocalPlayer player) {
      PlayerInfo info = player.connection.getPlayerInfo(player.getUUID());
      return info == null ? 0 : Math.max(0, info.getLatency());
   }

   public interface Cells {
      boolean free(BlockPos pos);

      boolean placeable(BlockPos pos);

      boolean solid(BlockPos pos);

      boolean usable(BlockPos pos);

      boolean visible(BlockPos pos, Direction direction, Vec3 vec);
   }

   public record Plan(List<Vec3> path, List<BurrowFace.Target> targets, boolean jump, boolean done, String failure) {
   }

   public static final class Session {
      public static final int WAIT = 0;
      public static final int PLAN = 1;
      public static final int GIVE_UP = 2;
      public static final int MOVED = 3;
      static final int TRIES = 4;
      static final int STAGES = 10;
      static final long SETTLE = 100L;
      static final long FREEZE = 1500L;
      static final long SKIP = 120000L;
      boolean active;
      boolean waiting;
      boolean released;
      Vec3 origin;
      long startedAt;
      long sentAt;
      long confirmedAt;
      int attempt;
      int stages;
      List<BlockPos> expect = List.of();
      long answeredAt;
      boolean whole;
      int wholeMisses;
      long skipUntil;
      String said;
      long saidAt;

      public boolean active() {
         return this.active;
      }

      public int attempt() {
         return this.attempt;
      }

      public void reset() {
         this.active = false;
         this.waiting = false;
         this.released = false;
         this.expect = List.of();
         this.attempt = 0;
         this.stages = 0;
         this.confirmedAt = 0L;
         this.whole = false;
      }

      public void release() {
         this.released = true;
      }

      public boolean released() {
         return this.released;
      }

      public void answered(long var1) {
         if (this.waiting && this.answeredAt == 0L) {
            this.answeredAt = var1;
         }
      }

      public boolean fast(long var1) {
         return var1 >= this.skipUntil;
      }

      private void learn(BurrowFace.Cells cells, long var2) {
         if (this.whole) {
            this.whole = false;
            if (cells.solid(this.expect.getLast())) {
               this.wholeMisses = 0;
            } else {
               if (cells.solid(this.expect.getFirst()) && ++this.wholeMisses >= 2) {
                  this.wholeMisses = 0;
                  this.skipUntil = var2 + 120000L;
               }
            }
         }
      }

      public boolean frozen(long var1) {
         return this.active && var1 - this.startedAt < 1500L;
      }

      public void sent(List<BurrowFace.Target> list, Vec3 vec, long var3) {
         if (!this.active) {
            this.active = true;
            this.origin = vec;
            this.startedAt = var3;
            this.attempt = 0;
            this.stages = 0;
         }

         ArrayList list2 = new ArrayList(list.size());

         for (BurrowFace.Target target : list) {
            list2.add(target.pos());
         }

         this.expect = list2;
         this.sentAt = var3;
         this.confirmedAt = 0L;
         this.answeredAt = 0L;
         this.waiting = true;
         this.stages++;
         this.whole = ((BurrowFace.Target)list.getFirst()).layer() == 0 && ((BurrowFace.Target)list.getLast()).layer() > 0;
      }

      public int poll(BurrowFace.Cells cells, Vec3 vec, long var3, long var5, boolean var7, int var8) {
         if (!this.active) {
            return 1;
         }

         double var9 = vec.x - this.origin.x;
         double var11 = vec.z - this.origin.z;
         if (var9 * var9 + var11 * var11 > 1.0 || Math.abs(vec.y - this.origin.y) > 1.3) {
            return 3;
         }

         if (var7) {
            this.learn(cells, var3);
            return 1;
         }

         if (this.waiting) {
            if (this.answeredAt != 0L && this.answeredAt - this.sentAt < var8 * 7L / 10L) {
               this.answeredAt = 0L;
            }

            int var13 = 0;

            for (BlockPos pos : this.expect) {
               if (cells.solid(pos)) {
                  var13++;
               }
            }

            if (var13 == this.expect.size()) {
               if (this.confirmedAt == 0L) {
                  this.confirmedAt = var3;
               }

               if (this.answeredAt == 0L && var3 - this.confirmedAt < 100L) {
                  return 0;
               }

               this.attempt = 0;
            } else {
               if (var3 - this.sentAt < var5 && (this.answeredAt == 0L || var3 - this.answeredAt < 45L)) {
                  return 0;
               }

               this.attempt = var13 > 0 ? 0 : this.attempt + 1;
            }

            this.waiting = false;
            this.learn(cells, var3);
         }

         return this.attempt < 4 && this.stages < 10 ? 1 : 2;
      }

      public boolean say(String text, long var2) {
         if (text.equals(this.said) && var2 - this.saidAt < 3000L) {
            return false;
         }

         this.said = text;
         this.saidAt = var2;
         return true;
      }
   }

   public record Steps(double pre, double dis, double dis2, double correct, double lift) {
   }

   public record Target(BlockPos pos, Direction side, boolean sneak, int layer, int after) {
      BurrowFace.Target at(int var1) {
         return new BurrowFace.Target(this.pos, this.side, this.sneak, this.layer, var1);
      }

      public Vec3 hit() {
         return this.pos.getCenter().add(this.side.getStepX() * 0.5, this.side.getStepY() * 0.5, this.side.getStepZ() * 0.5);
      }
   }

   public static final class WorldCells implements BurrowFace.Cells {
      final Minecraft mc = Minecraft.getInstance();
      final LocalPlayer self;
      final boolean breakCrystal;
      final boolean detectMine;
      final boolean noSelfPos;
      final BlockPos selfPos;

      public WorldCells(LocalPlayer player, BlockPos pos, boolean var3, boolean var4, boolean var5) {
         this.self = player;
         this.selfPos = pos;
         this.breakCrystal = var3;
         this.detectMine = var4;
         this.noSelfPos = var5;
      }

      @Override
      public boolean free(BlockPos pos) {
         BlockState state2 = this.mc.level.getBlockState(pos);
         return !state2.is(Blocks.COBWEB) && state2.getCollisionShape(this.mc.level, pos).isEmpty();
      }

      @Override
      public boolean solid(BlockPos pos) {
         return !this.mc.level.getBlockState(pos).canBeReplaced();
      }

      @Override
      public boolean usable(BlockPos pos) {
         return BlockUtil.isClickable(this.mc.level.getBlockState(pos).getBlock());
      }

      @Override
      public boolean visible(BlockPos pos, Direction direction, Vec3 vec) {
         return AntiCheat.INSTANCE.placement.getValue().ordinal() == 0
            || BurrowFace.axisVisible(pos, direction, vec, AntiCheat.INSTANCE.upDirectionLimit.getValue());
      }

      @Override
      public boolean placeable(BlockPos pos) {
         if (this.noSelfPos && pos.equals(this.selfPos)) {
            return false;
         }

         if (!BlockUtil.canReplace(pos)) {
            return false;
         }

         if (this.detectMine && FlowerClient.BREAK.isMining(pos)) {
            return false;
         }

         for (Entity entity : BlockUtil.getEntities(new AABB(pos))) {
            if (entity != this.self
               && entity.isAlive()
               && !(entity instanceof ItemEntity)
               && !(entity instanceof ExperienceOrb)
               && !(entity instanceof ThrownExperienceBottle)
               && !(entity instanceof Arrow)
               && (!(entity instanceof EndCrystal) || !this.breakCrystal)) {
               return false;
            }
         }

         return true;
      }
   }
}
