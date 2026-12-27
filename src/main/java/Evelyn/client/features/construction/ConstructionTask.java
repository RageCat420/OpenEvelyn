package Evelyn.client.features.construction;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class ConstructionTask {
   public final ConstructionTask.Kind kind;
   public final BuildArea area;
   public final Map<BlockPos, BlockState> blueprint;
   public final boolean flatten;
   public final boolean clearFirst;
   public final boolean autoWalk;
   public final boolean useScaffold;
   public final boolean removeScaffold;
   public final int groundY;
   private final Map<BlockPos, BlockState> temporary = new LinkedHashMap<>();
   private final Map<BlockPos, BlockState> uncertainTemporary = new LinkedHashMap<>();
   private final Map<BlockPos, Long> uncertainRevision = new HashMap<>();
   private final Set<BlockPos> protectedPositions = new HashSet<>();
   private final Map<BlockPos, Integer> attempts = new HashMap<>();
   private volatile ConstructionTask.Phase phase = ConstructionTask.Phase.Preview;
   private volatile long ticket;
   private ConstructionTask.Stage stage;
   private String reason = "预览：尚未开始施工";
   private BlockPos target;
   private BlockPos pending;
   private BlockPos walkTarget;
   private BlockState expected;
   private boolean pendingTemporary;
   private boolean acknowledged;
   private int ticks;
   private int sentAt;
   private int movedAt;
   private int completed;
   private boolean acquired;
   private BlockPos visitTarget;
   private final Map<BlockPos, Integer> visits = new HashMap<>();

   public ConstructionTask(
      ConstructionTask.Kind kind2,
      BuildArea buildArea,
      Map<BlockPos, BlockState> map,
      boolean flattenGround,
      int simulation,
      boolean step,
      boolean autoWalkEnabled,
      boolean scaffoldEnabled,
      boolean removeScaffoldEnabled
   ) {
      this.kind = Objects.requireNonNull(kind2);
      this.area = Objects.requireNonNull(buildArea);
      this.flatten = flattenGround;
      this.groundY = simulation;
      this.clearFirst = step;
      this.autoWalk = autoWalkEnabled;
      this.useScaffold = scaffoldEnabled;
      this.removeScaffold = removeScaffoldEnabled;
      if (map.size() > 8192) {
         throw new IllegalArgumentException("第一版投影最多 8192 个非空气方块");
      } else {
         LinkedHashMap map2 = new LinkedHashMap();
         map.forEach((blueprintPos, blueprintState) -> {
            if (buildArea.contains(blueprintPos) && blueprintState != null && !blueprintState.isAir()) {
               map2.put(blueprintPos.immutable(), blueprintState);
            } else {
               throw new IllegalArgumentException("蓝图方块范围无效");
            }
         });
         this.blueprint = Collections.unmodifiableMap(map2);
         this.stage = kind2 != ConstructionTask.Kind.Clear && !step ? ConstructionTask.Stage.Building : ConstructionTask.Stage.Clearing;
         if (kind2 == ConstructionTask.Kind.Build && map.isEmpty()) {
            throw new IllegalArgumentException("选区内没有投影方块");
         } else if (flattenGround && (simulation < buildArea.min().getY() - 1 || simulation > buildArea.max().getY())) {
            throw new IllegalArgumentException("保留地面 Y 必须位于选区内或紧邻底部");
         }
      }
   }

   public ConstructionTask.Phase phase() {
      return this.phase;
   }

   public ConstructionTask.Stage stage() {
      return this.stage;
   }

   public String reason() {
      return this.reason;
   }

   public BlockPos target() {
      return this.pending != null ? this.pending : this.target;
   }

   public int completed() {
      return this.completed;
   }

   public int protectedCount() {
      return this.protectedPositions.size();
   }

   public Map<BlockPos, BlockState> temporary() {
      return Collections.unmodifiableMap(this.temporary);
   }

   public Map<BlockPos, BlockState> uncertainTemporary() {
      return Collections.unmodifiableMap(this.uncertainTemporary);
   }

   public boolean active() {
      return this.phase == ConstructionTask.Phase.Running || this.phase == ConstructionTask.Phase.Moving || this.phase == ConstructionTask.Phase.Waiting;
   }

   public void restorePaused(ConstructionTask.Stage stage2, int completedCount, Map<BlockPos, BlockState> map) {
      if (completedCount >= 0 && completedCount <= 65536 && map.size() <= 256) {
         for (Entry entry : map.entrySet()) {
            if (!this.area.withinWorkMargin((BlockPos)entry.getKey()) || ((BlockState)entry.getValue()).isAir()) {
               throw new IllegalArgumentException("临时平台范围无效");
            }
         }

         this.stage = stage2;
         this.completed = completedCount;
         this.temporary.putAll(map);
         this.phase = ConstructionTask.Phase.Paused;
         this.reason = "已加载施工记录；继续前重新核对世界";
      } else {
         throw new IllegalArgumentException("施工记录计数超限");
      }
   }

   public void restoreUncertain(Map<BlockPos, BlockState> map) {
      if (map.size() + this.temporary.size() > 256) {
         throw new IllegalArgumentException("临时平台记录超限");
      }

      for (Entry entry : map.entrySet()) {
         if (!this.area.withinWorkMargin((BlockPos)entry.getKey()) || ((BlockState)entry.getValue()).isAir() || this.temporary.containsKey(entry.getKey())) {
            throw new IllegalArgumentException("未确认平台记录无效");
         }

         this.uncertainTemporary.put((BlockPos)entry.getKey(), (BlockState)entry.getValue());
         this.uncertainRevision.put((BlockPos)entry.getKey(), 0L);
      }
   }

   public void start(ConstructionTask.Port port) {
      if (this.phase != ConstructionTask.Phase.Preview && this.phase != ConstructionTask.Phase.Paused) {
         throw new IllegalStateException("该任务不能开始");
      }

      String text = port.guard();
      if (text != null) {
         this.pause(port, text);
      } else if (!this.uncertainTemporary.isEmpty()) {
         this.pause(port, "临时平台仍在等待服务器确认，请等待更新后继续；断线后可重新预览");
      } else {
         port.acquire();
         this.acquired = true;
         this.pending = null;
         this.walkTarget = null;
         this.visits.clear();
         this.visitTarget = null;
         this.phase = ConstructionTask.Phase.Running;
         this.reason = "正在核对选区";
      }
   }

   public void pause(ConstructionTask.Port port, String text) {
      boolean acquired2 = this.acquired;
      this.acquired = false;
      this.pending = null;
      this.expected = null;
      this.walkTarget = null;
      this.acknowledged = false;
      this.phase = ConstructionTask.Phase.Paused;
      this.reason = text;
      if (port == null) {
         if (acquired2) {
            throw new IllegalStateException("施工控制接口丢失，请检查当前连接");
         }
      } else {
         try {
            port.stop();
         } finally {
            if (acquired2) {
               port.release();
            }
         }
      }
   }

   public void cancel(ConstructionTask.Port port) {
      this.pause(port, "任务已取消；已施工方块保留");
      this.phase = ConstructionTask.Phase.Cancelled;
   }

   public long waitTicket() {
      return this.phase == ConstructionTask.Phase.Waiting ? this.ticket : 0L;
   }

   public long receiveTicket() {
      return this.ticket;
   }

   private boolean matches(BlockState state2) {
      return this.expected != null && (this.expected.isAir() ? state2.isAir() : this.expected.equals(state2));
   }

   public void acknowledge(BlockPos pos, BlockState state2) {
      this.acknowledge(this.waitTicket(), pos, state2);
   }

   public void observeTemporary(BlockPos pos, BlockState state2) {
      this.observeTemporary(this.receiveTicket(), pos, state2);
   }

   public void observeTemporary(long revision, BlockPos pos, BlockState state3) {
      BlockState state2 = this.uncertainTemporary.get(pos);
      if (state2 != null && revision >= this.uncertainRevision.getOrDefault(pos, Long.MAX_VALUE)) {
         if (state2.equals(state3)) {
            this.temporary.put(pos.immutable(), state2);
            this.uncertainTemporary.remove(pos);
            this.uncertainRevision.remove(pos);
         } else if (state3.isAir()) {
            this.uncertainTemporary.remove(pos);
            this.uncertainRevision.remove(pos);
         }
      }
   }

   public void acknowledge(long revision, BlockPos pos, BlockState state2) {
      if (revision != 0L && revision == this.ticket && this.phase == ConstructionTask.Phase.Waiting && this.pending != null && this.pending.equals(pos)) {
         this.acknowledged = this.matches(state2);
      }

      this.observeTemporary(revision, pos, state2);
   }

   public void tick(ConstructionTask.Port port) {
      if (this.active()) {
         this.ticks++;
         String text2 = port.guard();
         if (text2 != null) {
            this.pause(port, text2);
         } else if (this.phase == ConstructionTask.Phase.Waiting) {
            port.stop();
            if (this.acknowledged && port.loaded(this.pending) && this.matches(port.state(this.pending))) {
               if (this.pendingTemporary) {
                  this.temporary.put(this.pending, this.expected);
                  this.uncertainTemporary.remove(this.pending);
                  this.uncertainRevision.remove(this.pending);
               } else {
                  port.finishAction();
                  this.completed++;
                  if (this.stage == ConstructionTask.Stage.Cleanup) {
                     this.temporary.remove(this.pending);
                  }
               }

               this.pending = null;
               this.expected = null;
               this.phase = ConstructionTask.Phase.Running;
               this.reason = "服务器已确认施工结果";
            } else {
               if (this.ticks - this.sentAt > 160) {
                  BlockPos pos = this.pending;
                  this.pause(port, "服务器未确认 " + coordinates(pos) + "；请检查保护、延迟或放置协议后继续");
               }
            }
         } else if (this.phase == ConstructionTask.Phase.Moving) {
            if (this.walkTarget == null || !port.standable(this.walkTarget) || !port.transition(port.feet(), this.walkTarget)) {
               this.pause(port, "路线已变化，暂停重新核对站位");
            } else if (port.arrived(this.walkTarget)) {
               port.stop();
               this.walkTarget = null;
               this.phase = ConstructionTask.Phase.Running;
            } else if (this.ticks - this.movedAt > 100) {
               this.pause(port, "移动受阻，请手动接管后继续");
            } else {
               port.walk(this.walkTarget);
            }
         } else {
            port.stop();
            this.target = this.choose(port);
            if (this.phase != ConstructionTask.Phase.Paused) {
               if (this.target == null) {
                  if (this.stage == ConstructionTask.Stage.Clearing && this.kind == ConstructionTask.Kind.Build) {
                     this.stage = ConstructionTask.Stage.Building;
                     this.reason = "清场完成，开始按层建筑";
                  } else if (this.stage != ConstructionTask.Stage.Cleanup && this.removeScaffold && !this.temporary.isEmpty()) {
                     this.stage = ConstructionTask.Stage.Cleanup;
                     this.reason = "建筑完成，回收临时平台";
                  } else {
                     this.phase = ConstructionTask.Phase.Complete;
                     this.reason = this.protectedPositions.isEmpty() ? "任务完成" : "允许施工部分完成，保留 " + this.protectedPositions.size() + " 个受保护方块";
                     if (this.acquired) {
                        port.release();
                        this.acquired = false;
                     }
                  }
               } else if (!port.canAct(this.target)) {
                  if (!this.autoWalk) {
                     this.pause(port, "目标超出触及范围，请靠近 " + coordinates(this.target));
                  } else {
                     List list = GroundRoute.find(port.feet(), port, standPos -> port.canActFrom(standPos, this.target), this.area::withinWorkMargin);
                     if (list != null && !list.isEmpty()) {
                        this.move((BlockPos)list.get(0), port);
                     } else if (!this.useScaffold || !this.assistedStep(port, this.target)) {
                        this.pause(port, "没有可安全到达的站位，请靠近或补充通道：" + coordinates(this.target));
                     }
                  }
               } else {
                  BlockState state2 = this.stage == ConstructionTask.Stage.Building ? this.blueprint.get(this.target) : Blocks.AIR.defaultBlockState();
                  if (state2 == null) {
                     this.pause(port, "蓝图目标已失效");
                  } else {
                     if (this.stage != ConstructionTask.Stage.Building) {
                        String text = port.breakProblem(this.target);
                        if (text != null) {
                           this.pause(port, text + "：" + coordinates(this.target));
                           return;
                        }
                     } else if (!port.hasMaterial(state2)) {
                        this.pause(port, "材料不足：" + state2.getBlock());
                        return;
                     }

                     int attempts2 = this.attempts.merge(this.target, 1, Integer::sum);
                     if (attempts2 > 3) {
                        this.pause(port, "同一方块连续失败超过三次，需检查后重新预览：" + coordinates(this.target));
                     } else {
                        boolean submitted = this.stage == ConstructionTask.Stage.Building ? port.place(this.target, state2, false) : port.startBreak(this.target);
                        if (!submitted) {
                           this.pause(port, "目标无法提交，请检查工具、支撑或手动挖掘：" + coordinates(this.target));
                        } else {
                           this.waitFor(this.target, state2, false);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private BlockPos choose(ConstructionTask.Port port) {
      ArrayList<BlockPos> list = new ArrayList<>();

      for (BlockPos pos2 : this.stage == ConstructionTask.Stage.Building
         ? this.blueprint.keySet()
         : (this.stage == ConstructionTask.Stage.Cleanup ? new ArrayList<>(this.temporary.keySet()) : this.area.positions())) {
         BlockPos pos = pos2.immutable();
         if ((this.stage != ConstructionTask.Stage.Clearing || !this.flatten || pos.getY() > this.groundY)
            && (this.stage == ConstructionTask.Stage.Cleanup || !this.temporary.containsKey(pos))) {
            if (!port.loaded(pos)) {
               this.pause(port, "选区有未加载区块，请加载后继续：" + coordinates(pos));
               return null;
            }

            BlockState state3 = port.state(pos);
            if (this.stage == ConstructionTask.Stage.Building) {
               BlockState state4 = this.blueprint.get(pos);
               if (state3.equals(state4)) {
                  continue;
               }

               if (!state3.canBeReplaced()) {
                  this.pause(port, "投影位置存在错误方块，请清理或启用清场：" + coordinates(pos));
                  return null;
               }
            } else {
               if (state3.isAir()) {
                  continue;
               }

               if (this.stage == ConstructionTask.Stage.Clearing && this.kind == ConstructionTask.Kind.Build) {
                  BlockState state2 = this.blueprint.get(pos);
                  if (state2 != null && state2.equals(state3)) {
                     continue;
                  }
               }

               if (this.stage == ConstructionTask.Stage.Cleanup && !state3.equals(this.temporary.get(pos))) {
                  this.pause(port, "临时平台已被改变，停止自动回收：" + coordinates(pos));
                  return null;
               }

               if (port.protectedBlock(pos)) {
                  this.protectedPositions.add(pos);
                  continue;
               }
            }

            list.add(pos);
         }
      }

      Comparator<BlockPos> comparator = Comparator.comparingInt(Vec3i::getY);
      if (this.stage != ConstructionTask.Stage.Building) {
         comparator = comparator.reversed();
      }

      list.sort(comparator.thenComparingDouble(candidatePos -> candidatePos.distSqr(port.feet())));
      return list.isEmpty() ? null : (BlockPos)list.get(0);
   }

   private boolean assistedStep(ConstructionTask.Port port, BlockPos pos5) {
      if (this.temporary.size() + this.uncertainTemporary.size() >= 256) {
         this.pause(port, "临时平台达到 256 方块上限，请手动整理后重新预览");
         return true;
      }

      if (this.stage == ConstructionTask.Stage.Cleanup) {
         return false;
      }

      BlockPos pos2 = port.feet();
      if (Math.abs(pos2.getX() - pos5.getX()) + Math.abs(pos2.getZ() - pos5.getZ()) > 2) {
         List list2 = GroundRoute.find(
            pos2,
            port,
            routePos -> routePos.getY() >= pos2.getY() && Math.abs(routePos.getX() - pos5.getX()) + Math.abs(routePos.getZ() - pos5.getZ()) <= 2,
            this.area::withinWorkMargin
         );
         if (list2 != null && !list2.isEmpty()) {
            this.move((BlockPos)list2.get(0), port);
            return true;
         }
      }

      if (pos5.getY() - pos2.getY() < 2) {
         return false;
      }

      BlockState state2 = port.scaffoldState();
      if (state2 != null && port.hasMaterial(state2)) {
         ArrayList<int[]> list = new ArrayList<>(List.of(new int[]{1, 0}, new int[]{-1, 0}, new int[]{0, 1}, new int[]{0, -1}));
         list.sort(Comparator.comparingInt(stepOffset -> Math.abs(pos2.getX() + stepOffset[0] - pos5.getX()) + Math.abs(pos2.getZ() + stepOffset[1] - pos5.getZ())));

         for (int[] array : list) {
            BlockPos pos6 = pos2.offset(array[0], 1, array[1]);
            if (this.area.withinWorkMargin(pos6) && pos6.getY() <= this.area.max().getY() + 1) {
               BlockPos pos4 = pos6.below();
               if (!this.blueprint.containsKey(pos4)
                  && !this.protectedPositions.contains(pos4)
                  && port.loaded(pos6.above())
                  && port.state(pos6).isAir()
                  && port.state(pos6.above()).isAir()) {
                  if (port.standable(pos6) && port.transition(pos2, pos6)) {
                     this.move(pos6, port);
                     return true;
                  }

                  BlockPos pos3 = pos4.below();
                  BlockPos pos = port.state(pos3).isAir() ? pos3 : pos4;
                  if (port.loaded(pos)
                     && port.state(pos).isAir()
                     && port.canAct(pos)
                     && !this.blueprint.containsKey(pos)
                     && !pos.equals(pos2)
                     && !pos.equals(pos2.below())
                     && port.place(pos, state2, true)) {
                     this.waitFor(pos, state2, true);
                     return true;
                  }
               }
            }
         }

         return false;
      } else {
         this.pause(port, "临时平台材料不足");
         return true;
      }
   }

   private void move(BlockPos pos, ConstructionTask.Port port) {
      if (!Objects.equals(this.visitTarget, this.target)) {
         this.visits.clear();
         this.visitTarget = this.target;
      }

      if (this.visits.merge(pos, 1, Integer::sum) > 3) {
         this.pause(port, "施工站位反复往返，暂停重新规划");
      } else {
         port.finishAction();
         this.walkTarget = pos;
         this.movedAt = this.ticks;
         this.phase = ConstructionTask.Phase.Moving;
         this.reason = "移动至安全站位 " + coordinates(pos);
         port.walk(pos);
      }
   }

   private void waitFor(BlockPos pos, BlockState state2, boolean temporary) {
      this.pending = pos.immutable();
      this.expected = state2;
      this.ticket++;
      if (temporary) {
         this.uncertainTemporary.put(this.pending, state2);
         this.uncertainRevision.put(this.pending, this.ticket);
      }

      this.pendingTemporary = temporary;
      this.acknowledged = false;
      this.sentAt = this.ticks;
      this.phase = ConstructionTask.Phase.Waiting;
      this.reason = "等待服务器确认 " + coordinates(pos);
   }

   public static String coordinates(BlockPos pos) {
      return pos == null ? "—" : pos.getX() + " " + pos.getY() + " " + pos.getZ();
   }

   public String status() {
      return this.stage + " / " + this.phase + " · 已确认 " + this.completed + " · " + this.reason;
   }

   public enum Kind {
      Clear,
      Build;
   }

   public enum Phase {
      Preview,
      Running,
      Moving,
      Waiting,
      Paused,
      Complete,
      Cancelled;
   }

   public interface Port extends GroundRoute.Terrain {
      BlockPos feet();

      default boolean arrived(BlockPos pos) {
         return this.feet().equals(pos);
      }

      boolean loaded(BlockPos pos);

      BlockState state(BlockPos pos);

      String breakProblem(BlockPos pos);

      boolean protectedBlock(BlockPos pos);

      boolean canAct(BlockPos pos);

      boolean canActFrom(BlockPos pos, BlockPos pos2);

      boolean startBreak(BlockPos pos);

      boolean place(BlockPos pos, BlockState state2, boolean skipProjection);

      boolean hasMaterial(BlockState state2);

      BlockState scaffoldState();

      String guard();

      void walk(BlockPos pos);

      void stop();

      default void finishAction() {
      }

      void acquire();

      void release();
   }

   public enum Stage {
      Clearing,
      Building,
      Cleanup;
   }
}
