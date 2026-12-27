package Evelyn.client.mod.modules.impl.movement;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.core.impl.CommandManager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.client.navigation.FlightActionState;
import Evelyn.client.navigation.FlightGovernor;
import Evelyn.client.navigation.FlightHooks;
import Evelyn.client.navigation.FlightPathRenderer;
import Evelyn.client.navigation.FlightPlanner;
import Evelyn.client.navigation.FlightRouteState;
import Evelyn.client.navigation.FlightTerrainCache;
import Evelyn.client.navigation.LocalFlightWindow;
import Evelyn.client.navigation.NativeTerrain;
import Evelyn.client.navigation.NcpFlightAccess;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Future;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class NetherAutoFlight extends Module {
   public static NetherAutoFlight INSTANCE;
   public final SliderSetting safety = this.add(
      new SliderSetting(
         "Clearance",
         0.3,
         0.1,
         1.0,
         0.05
      )
   );
   public final SliderSetting horizon = this.add(
      new SliderSetting(
         "LookaheadTicks",
         10.0,
         4.0,
         20.0,
         1.0
      )
   );
   public final BooleanSetting tight = this.add(new BooleanSetting("TightSpaces", false));
   public final BooleanSetting manual = this.add(new BooleanSetting("ManualOverride", true));
   public final BooleanSetting renderPath = this.add(new BooleanSetting("RenderPath", true));
   public final BooleanSetting renderGoal = this.add(new BooleanSetting("RenderGoal", true));
   public final SliderSetting lineWidth = this.add(
      new SliderSetting(
         "PathWidth",
         2.0,
         1.0,
         4.0,
         0.25
      )
   );
   public final ColorSetting pathColor = this.add(new ColorSetting("PathColor", new Color(70, 190, 255, 210)));
   public final ColorSetting activeColor = this.add(new ColorSetting("ActivePathColor", new Color(105, 255, 145, 240)));
   private NativeTerrain nativeTerrain;
   private Future<NativeTerrain.Route> future2;
   private List<NativeTerrain.Cell> list3 = List.of();
   private final FlightTerrainCache flightTerrainCache = new FlightTerrainCache(128);
   private final Map<Long, NetherAutoFlight.Upload> map2 = new HashMap<>();
   private final Map<Long, LevelChunk> map3 = new HashMap<>();
   private final Set<Long> set3 = new HashSet<>();
   private final FlightRouteState flightRouteState = new FlightRouteState();
   private final FlightActionState flightActionState = new FlightActionState();
   private BlockPos target;
   private BlockPos pos2;
   private FlightRouteState.Request request;
   private FlightRouteState.Request request2;
   private boolean segmentComplete;
   private boolean finalGoalReached;
   private int lastPlanTick = -100;
   private Object world;
   private int tick;
   private int pathIndex;
   private int stallCount;
   private long routeGeneration;
   private long retryAfterNanos;
   private double currentYaw;
   private String status = "未设置目标";
   private boolean navigationActive;
   private boolean awaitingTakeoff;
   private boolean jumpStarted;
   private int takeoffAttempts;
   private boolean awaitingMovementInput;
   private boolean cruiseStarted;
   private final FlightGovernor flightGovernor = new FlightGovernor();
   private double cruiseSpeed;
   private double descentSpeed;
   private double allowedSpeed;
   private BooleanSetting ncpSpeedLimit;
   private SliderSetting ncpMaxSpeed;
   private SliderSetting ncpUp;
   private SliderSetting ncpDown;
   private SliderSetting ncpFall;
   private BooleanSetting ncpNoDrag;
   private boolean jumpRequested;
   private boolean sneakRequested;
   private boolean awaitingPlan;
   private int preparedTick = Integer.MIN_VALUE;
   private Vec3 vec4;
   private Vec3 vec5 = Vec3.ZERO;
   private FlightPlanner.V v3;
   private FlightPlanner.Control control2;
   private FlightPlanner.Limits limits;
   private int renderedSegmentCount;

   public NetherAutoFlight() {
      super("NetherAutoFlight", "地狱三维寻路，联动 NCP 鞘翅平飞", Module.Category.Movement);
      this.setChinese("地狱自动飞行");
      INSTANCE = this;
   }

   public void start(BlockPos pos) {
      if (this.isOn()) {
         this.disable();
      }

      if (ElytraFlight.INSTANCE != null) {
         ElytraFlight.INSTANCE.flower$setAutoPath(true);
      }

      this.target = pos;
      this.enable();
   }

   public boolean steering() {
      ElytraFlight elytraFlight = ElytraFlight.INSTANCE;
      return this.isOn()
         && this.navigationActive
         && this.target != null
         && mc.player != null
         && mc.level == this.world
         && mc.player.isFallFlying()
         && elytraFlight != null
         && elytraFlight.isOn()
         && elytraFlight.mode.is(ElytraFlight.Mode.NCP)
         && elytraFlight.flower$autoPathEnabled();
   }

   public double yaw() {
      return this.currentYaw;
   }

   public double limitSpeed(double speed) {
      return this.flightGovernor.limit(speed);
   }

   public double plannedSpeed() {
      return this.cruiseSpeed;
   }

   public double plannedDown() {
      return this.descentSpeed;
   }

   public boolean jumping() {
      return this.jumpRequested;
   }

   public boolean sneaking() {
      return this.sneakRequested;
   }

   public int renderedSegments() {
      return this.renderedSegmentCount;
   }

   @Override
   public void onRender3D(PoseStack poseStack) {
      this.renderedSegmentCount = 0;
      if (this.isOn() && this.navigationActive && mc.player != null && mc.level == this.world && this.renderPath.getValue()) {
         this.renderedSegmentCount = FlightPathRenderer.draw(
            poseStack,
            this.list3,
            this.pathIndex,
            this.vec4,
            this.target,
            this.pathColor.getValue(),
            this.activeColor.getValue(),
            (float)this.lineWidth.getValue(),
            this.renderGoal.getValue()
         );
      }
   }

   public String status() {
      return this.status;
   }

   @Override
   public String getInfo() {
      return this.status;
   }

   @Override
   public void onEnable() {
      this.navigationActive = false;
      if (this.target != null && mc.player != null && mc.level != null) {
         if (mc.level.dimension() != Level.NETHER) {
            this.abortWithMessage("只支持地狱内部赶路");
         } else if (this.target.getY() >= 2 && this.target.getY() <= 125) {
            ElytraFlight elytraFlight = ElytraFlight.INSTANCE;
            if (elytraFlight != null && elytraFlight.mode.is(ElytraFlight.Mode.NCP) && elytraFlight.flower$autoPathEnabled()) {
               this.ncpSpeedLimit = null;
               this.ncpMaxSpeed = null;
               this.ncpUp = null;
               this.ncpDown = null;
               this.ncpFall = null;
               this.ncpNoDrag = null;

               for (Setting setting : elytraFlight.getSettings()) {
                  if (setting instanceof BooleanSetting booleanSetting2 && setting.getName().equals("SpeedLimit")) {
                     this.ncpSpeedLimit = booleanSetting2;
                  }

                  if (setting instanceof SliderSetting sliderSetting2 && setting.getName().equals("MaxSpeed")) {
                     this.ncpMaxSpeed = sliderSetting2;
                  }

                  if (setting instanceof SliderSetting sliderSetting3 && setting.getName().equals("UpFactor")) {
                     this.ncpUp = sliderSetting3;
                  }

                  if (setting instanceof SliderSetting sliderSetting && setting.getName().equals("DownSpeed")) {
                     this.ncpDown = sliderSetting;
                  }

                  if (setting instanceof SliderSetting sliderSetting4 && setting.getName().equals("FallSpeed")) {
                     this.ncpFall = sliderSetting4;
                  }

                  if (setting instanceof BooleanSetting booleanSetting && setting.getName().equals("NoDrag")) {
                     this.ncpNoDrag = booleanSetting;
                  }
               }

               if (!(elytraFlight instanceof NcpFlightAccess) || this.ncpUp == null || this.ncpDown == null || this.ncpFall == null || this.ncpNoDrag == null) {
                  this.abortWithMessage("平飞参数接口不匹配，已停止导航");
               } else if (mc.player.getItemBySlot(EquipmentSlot.CHEST).getItem() != Items.ELYTRA) {
                  this.abortWithMessage("请先装备鞘翅");
               } else if (!mc.player.isInWater() && !mc.player.isInLava() && !mc.player.isPassenger()) {
                  try {
                     this.nativeTerrain = new NativeTerrain(128);
                  } catch (Throwable error) {
                     this.abortWithMessage("原生寻路加载失败：" + error.getClass().getSimpleName());
                     return;
                  }

                  this.world = mc.level;
                  elytraFlight.stopGoto();
                  elytraFlight.flower$resetNavigationRamp();
                  if (!elytraFlight.isOn()) {
                     elytraFlight.enable();
                  }

                  if (!elytraFlight.isOn()) {
                     this.abortWithMessage("鞘翅平飞未能启用");
                  } else {
                     this.currentYaw = mc.player.getYRot();
                     this.tick = 0;
                     this.pathIndex = 0;
                     this.stallCount = 0;
                     this.routeGeneration++;
                     this.retryAfterNanos = 0L;
                     this.flightRouteState.reset(this.routeGeneration);
                     this.flightActionState.reset();
                     this.request2 = null;
                     this.preparedTick = Integer.MIN_VALUE;
                     this.lastPlanTick = -100;
                     this.segmentComplete = false;
                     this.finalGoalReached = false;
                     this.flightGovernor.reset();
                     this.awaitingMovementInput = !this.hasMovementInput();
                     this.cruiseStarted = false;
                     this.awaitingTakeoff = !mc.player.isFallFlying();
                     this.jumpStarted = false;
                     this.takeoffAttempts = 0;
                     this.navigationActive = true;
                     this.status = this.awaitingTakeoff ? "等待鞘翅起飞" : "读取地形";
                     CommandManager.sendMessage(this.awaitingTakeoff ? "正在使用普通跳跃和鞘翅起飞；滑翔后开始规划路线。停止：netherfly stop" : "正在读取地形并规划路线；开始移动后会再次提示。停止：netherfly stop");
                  }
               } else {
                  this.abortWithMessage("请离开液体或坐骑后使用鞘翅起飞");
               }
            } else {
               this.abortWithMessage("请先选择 NCP 模式并开启 AutoPath");
            }
         } else {
            this.abortWithMessage("目标高度须在 2～125，避免地狱顶层");
         }
      } else {
         this.abortWithMessage("请用 netherfly x y z 设置目标");
      }
   }

   private void abortWithMessage(String text) {
      this.status = text;
      CommandManager.sendMessage(text);
      this.disable();
   }

   @Override
   public void onDisable() {
      FlightHooks.releaseInput();
      this.flightActionState.reset();
      this.routeGeneration++;
      this.flightRouteState.reset(this.routeGeneration);
      this.navigationActive = false;
      this.awaitingTakeoff = false;
      this.jumpStarted = false;
      this.takeoffAttempts = 0;
      if (ElytraFlight.INSTANCE != null) {
         ElytraFlight.INSTANCE.flower$setAutoPath(false);
         ElytraFlight.INSTANCE.flower$resetNavigationRamp();
      }

      if (this.future2 != null) {
         this.future2.cancel(false);
      }

      if (this.nativeTerrain != null) {
         this.nativeTerrain.close();
      }

      this.nativeTerrain = null;
      this.future2 = null;
      this.request = null;
      this.request2 = null;
      this.world = null;
      this.target = null;
      this.pos2 = null;
      this.list3 = List.of();
      this.vec4 = null;
      this.vec5 = Vec3.ZERO;
      this.cruiseSpeed = 0.0;
      this.descentSpeed = 0.0;
      this.jumpRequested = false;
      this.sneakRequested = false;
      this.awaitingPlan = true;
      this.preparedTick = Integer.MIN_VALUE;
      this.renderedSegmentCount = 0;
      this.flightTerrainCache.clearAll();
      this.map2.clear();
      this.set3.clear();
      this.map3.clear();
   }

   private boolean hasMovementInput() {
      return mc.options.keyUp.isDown()
         || mc.options.keyDown.isDown()
         || mc.options.keyLeft.isDown()
         || mc.options.keyRight.isDown()
         || mc.options.keyJump.isDown()
         || mc.options.keyShift.isDown();
   }

   @EventListener(priority = 10000)
   public void update(UpdateEvent event) {
      if (this.isOn() && this.navigationActive) {
         if (this.awaitingTakeoff) {
            if (!this.hasMovementInput()) {
               this.awaitingMovementInput = true;
            }

            if (this.manual.getValue() && this.awaitingMovementInput && this.hasMovementInput() && mc.screen == null) {
               this.abortWithMessage("检测到手动操作，已停止自动起飞");
               return;
            }

            ElytraFlight elytraFlight = ElytraFlight.INSTANCE;
            if (mc.player == null
               || mc.level != this.world
               || elytraFlight == null
               || !elytraFlight.isOn()
               || !elytraFlight.mode.is(ElytraFlight.Mode.NCP)
               || !elytraFlight.flower$autoPathEnabled()
               || mc.player.getItemBySlot(EquipmentSlot.CHEST).getItem() != Items.ELYTRA) {
               this.abortWithMessage("起飞条件变化，已停止导航");
               return;
            }

            if (!mc.player.isFallFlying()) {
               if (!mc.player.isInWater() && !mc.player.isInLava() && !mc.player.isPassenger()) {
                  if (++this.takeoffAttempts > 80) {
                     this.abortWithMessage("未能正常展开鞘翅，请检查头顶空间和鞘翅耐久");
                     return;
                  }

                  if (mc.player.onGround() && !this.jumpStarted) {
                     if (!mc.level
                        .noCollision(
                           mc.player,
                           mc.player
                              .getBoundingBox()
                              .move(0.0, 0.5, 0.0)
                        )) {
                        this.abortWithMessage("头顶空间不足，无法正常跳跃起飞");
                        return;
                     }

                     mc.player.jumpFromGround();
                     this.jumpStarted = true;
                     this.status = "普通跳跃起飞";
                  }

                  return;
               }

               this.abortWithMessage("当前状态无法展开鞘翅");
               return;
            }

            this.awaitingTakeoff = false;
            this.awaitingMovementInput = !this.hasMovementInput();
            this.status = "读取地形";
         }

         if (!this.steering()) {
            this.abortWithMessage("飞行或世界状态变化，已交还手动控制");
         } else if (!this.checkManualOverride()) {
            this.refreshBodyShape();
            this.tick++;
            this.processTerrainUploads();
            LocalFlightWindow.Window window = this.createLocalWindow();
            if (this.tick % 200 == 0) {
               this.nativeTerrain.cull(mc.player.chunkPosition().x(), mc.player.chunkPosition().z());
            }

            this.updatePathPlanning(window, System.nanoTime());
            if (mc.player.position().distanceTo(Vec3.atCenterOf(this.target)) < 2.5) {
               mc.player.setDeltaMovement(new Vec3(0.0, 0.0, 0.0));
               CommandManager.sendMessage("已抵达目标附近，停止导航；请手动降落。");
               this.disable();
            }
         }
      }
   }

   @EventListener
   public void packet(PacketEvent.Receive receive) {
      if (this.navigationActive) {
         if (receive.getPacket() instanceof ClientboundPlayerPositionPacket) {
            mc.execute(() -> {
               if (this.navigationActive) {
                  this.routeGeneration++;
                  this.flightRouteState.reset(this.routeGeneration);
                  this.flightActionState.pause();
                  FlightHooks.releaseInput();
                  this.list3 = List.of();
                  this.pathIndex = 0;
                  if (this.future2 != null) {
                     this.future2.cancel(false);
                  }

                  this.future2 = null;
                  this.request = null;
                  this.request2 = null;
                  this.pos2 = null;
                  this.preparedTick = Integer.MIN_VALUE;
                  this.vec5 = Vec3.ZERO;
                  this.cruiseSpeed = 0.0;
                  this.jumpRequested = false;
                  this.sneakRequested = false;
                  this.awaitingPlan = true;
                  long nowNanos = System.nanoTime();
                  boolean correctionLimitReached = this.flightGovernor.correction(nowNanos);
                  if (correctionLimitReached) {
                     ElytraFlight.INSTANCE.disable();
                     this.abortWithMessage("服务器连续纠正位移，已停止导航和平飞，避免重复拉回；请检查此服务器支持的平飞参数。");
                  } else {
                     this.retryAfterNanos = nowNanos + 1000000000L;
                     this.status = "回弹后减速重试";
                     CommandManager.sendMessage("收到服务器位移纠正：暂停 1 秒，下次以更低速度重试。");
                  }
               }
            });
         } else if (receive.getPacket() instanceof ClientboundBlockUpdatePacket || receive.getPacket() instanceof ClientboundSectionBlocksUpdatePacket) {
            if (receive.getPacket() instanceof ClientboundBlockUpdatePacket clientboundBlockUpdatePacket) {
               BlockPos pos = clientboundBlockUpdatePacket.getPos();
               mc.execute(() -> {
                  if (this.navigationActive) {
                     this.markChunkDirty(chunkKey(pos.getX() >> 4, pos.getZ() >> 4));
                  }
               });
            } else if (receive.getPacket() instanceof ClientboundSectionBlocksUpdatePacket clientboundSectionBlocksUpdatePacket) {
               HashSet<Long> set = new HashSet<>();
               clientboundSectionBlocksUpdatePacket.runUpdates((changedPos, updatedState) -> set.add(chunkKey(changedPos.getX() >> 4, changedPos.getZ() >> 4)));
               mc.execute(() -> {
                  if (this.navigationActive) {
                     set.forEach(this::markChunkDirty);
                  }
               });
            }
         }
      }
   }

   private static long chunkKey(int chunkX, int chunkZ) {
      return (long)chunkX << 32 ^ chunkZ & 4294967295L;
   }

   private LocalFlightWindow.Window createLocalWindow() {
      return LocalFlightWindow.around(mc.player.chunkPosition().x(), mc.player.chunkPosition().z(), (Integer)mc.options.renderDistance().get());
   }

   private boolean checkManualOverride() {
      if (!this.hasMovementInput()) {
         this.awaitingMovementInput = true;
      }

      if (this.manual.getValue() && this.awaitingMovementInput && this.hasMovementInput() && mc.screen == null) {
         this.flightActionState.pause();
         this.abortWithMessage("检测到手动操作，已停止自动飞行");
         return true;
      } else {
         return false;
      }
   }

   private static LocalFlightWindow.Point toWindowPoint(BlockPos pos) {
      return new LocalFlightWindow.Point(pos.getX(), pos.getY(), pos.getZ());
   }

   private List<LocalFlightWindow.Point> remainingPathPoints() {
      return this.list3
         .subList(Math.min(this.pathIndex, this.list3.size()), this.list3.size())
         .stream()
         .map(cell -> new LocalFlightWindow.Point(cell.x(), cell.y(), cell.z()))
         .toList();
   }

   private boolean isPointFree(LocalFlightWindow.Point point) {
      AABB box = mc.player.getBoundingBox();
      return this.flightTerrainCache.pointFree(point, box.getXsize(), box.getYsize(), this.safety.getValue());
   }

   private FlightPlanner.Box buildPlayerBoxAt(LocalFlightWindow.Point point) {
      AABB box = mc.player.getBoundingBox();
      double halfWidth = box.getXsize() / 2.0;
      double halfDepth = box.getZsize() / 2.0;
      double safetyValue = FlightPlanner.feetY(point.y(), this.safety.getValue());
      return new FlightPlanner.Box(
         point.x() + 0.5 - halfWidth,
         safetyValue,
         point.z() + 0.5 - halfDepth,
         point.x() + 0.5 + halfWidth,
         safetyValue + box.getYsize(),
         point.z() + 0.5 + halfDepth
      );
   }

   private boolean hasSafeLine(LocalFlightWindow.Point point2, LocalFlightWindow.Point point) {
      double deltaX = point.x() - point2.x();
      double deltaY = point.y() - point2.y();
      double deltaZ = point.z() - point2.z();
      int distance = Math.max(1, (int)Math.ceil(Math.sqrt(deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ)));
      return FlightPlanner.safeSteps(this.buildPlayerBoxAt(point2), new FlightPlanner.V(deltaX / distance, deltaY / distance, deltaZ / distance), distance, this.safety.getValue(), this.flightTerrainCache::clear)
         == distance;
   }

   private boolean isRemainingPathSafe(LocalFlightWindow.Point point, LocalFlightWindow.Window window, Set<Long> set) {
      if (window.contains(point.x(), point.z()) && set.contains(chunkKey(point.x() >> 4, point.z() >> 4)) && this.isPointFree(point)) {
         List<LocalFlightWindow.Point> list = this.remainingPathPoints();
         if (!list.isEmpty() && list.size() <= 64) {
            LocalFlightWindow.Point point2 = point;

            for (LocalFlightWindow.Point point3 : list) {
               if (!window.contains(point3.x(), point3.z()) || !set.contains(chunkKey(point3.x() >> 4, point3.z() >> 4)) || !this.isPointFree(point3) || !this.hasSafeLine(point2, point3)) {
                  return false;
               }

               point2 = point3;
            }

            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private boolean isAheadBlocked(LocalFlightWindow.Point point2) {
      if (!this.flightTerrainCache.contains(point2.x() >> 4, point2.z() >> 4)) {
         return true;
      }

      Vec3 vec3 = mc.player.position();
      AABB box = mc.player.getBoundingBox();
      double safetyValue = this.safety.getValue();
      FlightPlanner.Box box2 = new FlightPlanner.Box(box.minX - safetyValue, box.minY - safetyValue, box.minZ - safetyValue, box.maxX + safetyValue, box.maxY + safetyValue, box.maxZ + safetyValue);
      if (this.flightTerrainCache.waitingFor(box2, this::isChunkTracked)) {
         return true;
      }

      Optional optional = this.flightRouteState.detourFrontier(point2, 16);
      if (optional.isPresent()) {
         LocalFlightWindow.Point point = (LocalFlightWindow.Point)optional.get();
         if (this.checkSegmentTerrain(
               box2,
               vec3,
               new Vec3(point.x() + 0.5, vec3.y, point.z() + 0.5),
               16.0
            )
            > 0) {
            return true;
         }
      }

      double remainingDistance = 16.0;
      Vec3 vec = vec3;

      for (int index = this.pathIndex; index < Math.min(this.list3.size(), this.pathIndex + 24) && remainingDistance > 0.0; index++) {
         NativeTerrain.Cell cell = this.list3.get(index);
         Vec3 vec2 = new Vec3(
            cell.x() + 0.5,
            FlightPlanner.feetY(cell.y(), safetyValue),
            cell.z() + 0.5
         );
         int segmentResult = this.checkSegmentTerrain(box2, vec, vec2, remainingDistance);
         if (segmentResult > 0) {
            return true;
         }

         if (segmentResult < 0) {
            break;
         }

         double count = vec2.subtract(vec).length();
         remainingDistance -= count;
         if (count > 0.0) {
            double offsetX = vec2.x - vec3.x;
            double offsetY = vec2.y - vec3.y;
            double offsetZ = vec2.z - vec3.z;
            box2 = new FlightPlanner.Box(
               box.minX + offsetX - safetyValue,
               box.minY + offsetY - safetyValue,
               box.minZ + offsetZ - safetyValue,
               box.maxX + offsetX + safetyValue,
               box.maxY + offsetY + safetyValue,
               box.maxZ + offsetZ + safetyValue
            );
         }

         if (!this.flightTerrainCache.clear(box2)) {
            break;
         }

         vec = vec2;
      }

      return false;
   }

   private boolean isChunkTracked(long key) {
      return this.map2.containsKey(key) || this.set3.contains(key) && mc.level.getChunkSource().getChunk((int)(key >> 32), (int)key, false) != null;
   }

   private int checkSegmentTerrain(FlightPlanner.Box box2, Vec3 vec3, Vec3 vec2, double alpha) {
      Vec3 vec = vec2.subtract(vec3);
      double count = vec.length();
      if (count < 1e-09) {
         return 0;
      }

      double fraction = Math.min(1.0, alpha / count);
      int steps = Math.max(1, (int)Math.ceil(count * fraction));
      double stepX = vec.x * fraction / steps;
      double stepY = vec.y * fraction / steps;
      double stepZ = vec.z * fraction / steps;

      for (int index = 1; index <= steps; index++) {
         FlightPlanner.Box box = new FlightPlanner.Box(
            box2.x0() + Math.min(stepX * (index - 1), stepX * index),
            box2.y0() + Math.min(stepY * (index - 1), stepY * index),
            box2.z0() + Math.min(stepZ * (index - 1), stepZ * index),
            box2.x1() + Math.max(stepX * (index - 1), stepX * index),
            box2.y1() + Math.max(stepY * (index - 1), stepY * index),
            box2.z1() + Math.max(stepZ * (index - 1), stepZ * index)
         );
         if (this.flightTerrainCache.waitingFor(box, this::isChunkTracked)) {
            return 1;
         }

         if (!this.flightTerrainCache.clear(box)) {
            return -1;
         }
      }

      return 0;
   }

   private void updatePathPlanning(LocalFlightWindow.Window window2, long nowNanos) {
      boolean present = this.future2 != null;
      LocalFlightWindow.Point point8 = toWindowPoint(mc.player.blockPosition());
      Set set = this.flightTerrainCache.completed(window2);
      if (this.flightRouteState.observeDetour(point8, nowNanos, this.future2 != null || this.flightRouteState.detouring() && this.isAheadBlocked(point8))) {
         if (this.future2 != null) {
            this.future2.cancel(false);
         }

         this.future2 = null;
         this.request = null;
         this.request2 = null;
         this.list3 = List.of();
         this.pathIndex = 0;
         this.pos2 = null;
         this.segmentComplete = false;
         this.finalGoalReached = false;
         this.flightActionState.reset();
         this.stallCount = 0;
      }

      if (this.future2 != null && this.future2.isDone()) {
         try {
            NativeTerrain.Route route = this.future2.get();
            List list2 = route.points().stream().map(cell3 -> new LocalFlightWindow.Point(cell3.x(), cell3.y(), cell3.z())).toList();
            Optional optional2 = this.flightRouteState.accept(this.request, this.routeGeneration, point8, window2, set, this.remainingPathPoints(), list2, route.complete(), this::isPointFree, this::hasSafeLine, nowNanos);
            if (optional2.isPresent()) {
               FlightRouteState.Accepted accepted = (FlightRouteState.Accepted)optional2.get();
               LocalFlightWindow.Point point11 = accepted.points().getLast();
               if (this.finalGoalReached
                  && this.segmentComplete
                  && this.stallCount == 0
                  && this.pos2 != null
                  && LocalFlightWindow.distance(this.request.goal().point(), toWindowPoint(this.target)) > LocalFlightWindow.distance(toWindowPoint(this.pos2), toWindowPoint(this.target))
                  && this.isRemainingPathSafe(point8, window2, set)) {
                  this.flightRouteState.reject(this.request, nowNanos);
                  this.future2 = null;
                  return;
               }

               if (!accepted.complete() && !this.segmentComplete && !this.list3.isEmpty()) {
                  NativeTerrain.Cell cell4 = this.list3.getLast();
                  LocalFlightWindow.Point point12 = new LocalFlightWindow.Point(cell4.x(), cell4.y(), cell4.z());
                  if (LocalFlightWindow.distance(point11, point12) < 2.0) {
                     this.flightRouteState.reject(this.request, nowNanos);
                     this.future2 = null;
                     return;
                  }
               }

               this.list3 = accepted.points().stream().map(point6 -> new NativeTerrain.Cell(point6.x(), point6.y(), point6.z())).toList();
               this.request2 = this.request;
               this.pathIndex = 0;
               this.segmentComplete = accepted.complete();
               this.finalGoalReached = accepted.reachesFinalGoal();
               LocalFlightWindow.Point point7 = this.request.goal().point();
               this.pos2 = new BlockPos(point7.x(), point7.y(), point7.z());
               if (!this.segmentComplete) {
                  this.flightRouteState.cooldown(point7, nowNanos);
               }

               this.status = this.segmentComplete ? "分段巡航" : "部分路线续接";
            } else {
               this.flightRouteState.reject(this.request, nowNanos);
               this.status = "更换局部出口";
            }
         } catch (Exception error) {
            this.flightRouteState.reject(this.request, nowNanos);
            this.status = "寻路失败，尝试其他出口";
         } finally {
            this.future2 = null;
         }
      }

      boolean safety2 = !this.list3.isEmpty()
         && mc.player
               .position()
               .distanceTo(
                  new Vec3(
                     this.list3.getLast().x() + 0.5,
                     FlightPlanner.feetY(this.list3.getLast().y(), this.safety.getValue()),
                     this.list3.getLast().z() + 0.5
                  )
               )
            < 2.0;
      LocalFlightWindow.Point point5 = null;
      if (safety2 && !this.finalGoalReached && !this.segmentComplete) {
         NativeTerrain.Cell cell = this.list3.getLast();
         LocalFlightWindow.Point point4 = new LocalFlightWindow.Point(cell.x(), cell.y(), cell.z());
         if (!point8.equals(point4)) {
            Optional optional3 = LocalFlightWindow.project(point8, toWindowPoint(this.target), window2, set);
            if (optional3.isEmpty() || !this.hasSafeLine(point8, ((LocalFlightWindow.Goal)optional3.get()).point())) {
               safety2 = false;
            }
         } else if (!present && !this.flightRouteState.detouring() && this.stallCount < 10 && this.request != null && this.request2 == this.request && !point8.equals(this.request.start()) && this.pos2 != null) {
            LocalFlightWindow.Point point2 = toWindowPoint(this.pos2);
            if (point2.equals(this.request.goal().point())
               && point2.y() == point8.y()
               && LocalFlightWindow.horizontal(point8, point2) <= 64.0
               && window2.contains(point2.x(), point2.z())
               && set.contains(chunkKey(point2.x() >> 4, point2.z() >> 4))
               && this.hasSafeLine(point8, point2)) {
               point5 = point2;
            }
         }
      }

      LocalFlightWindow.Point point10 = point5;
      if (point10 != null && (this.tick - this.lastPlanTick < 5 || System.nanoTime() < this.retryAfterNanos)) {
         safety2 = false;
      }

      if (safety2 && !this.finalGoalReached) {
         if (!this.segmentComplete) {
            NativeTerrain.Cell cell2 = this.list3.getLast();
            this.flightRouteState.exhaustedPartial(new LocalFlightWindow.Point(cell2.x(), cell2.y(), cell2.z()), point8, nowNanos);
         }

         if (this.pos2 != null) {
            this.flightRouteState.cooldown(toWindowPoint(this.pos2), nowNanos);
         }

         this.list3 = List.of();
         this.request2 = null;
         this.pathIndex = 0;
         this.flightActionState.reset();
         this.status = this.segmentComplete ? "接续下一段" : "部分路线末端，寻找出口";
      }

      boolean matches = this.request != null && !window2.equals(this.request.window());
      boolean needsExtension = !this.finalGoalReached && this.flightRouteState.shouldExtend(point8, this.remainingPathPoints(), Math.max(this.cruiseSpeed, mc.player.getDeltaMovement().horizontalDistance()), nowNanos);
      if (this.future2 == null && this.tick - this.lastPlanTick >= 5 && System.nanoTime() >= this.retryAfterNanos) {
         if (!set.contains(chunkKey(point8.x() >> 4, point8.z() >> 4))) {
            if (this.list3.isEmpty()) {
               this.status = "等待当前位置地形快照";
            }
         } else if (this.list3.isEmpty() || this.stallCount >= 10 || matches || needsExtension) {
            boolean stalled = this.stallCount >= 10;
            if (stalled) {
               if (this.pos2 != null && !this.list3.isEmpty()) {
                  this.flightRouteState.cooldown(toWindowPoint(this.pos2), nowNanos);
               }

               for (int index = this.pathIndex; index < Math.min(this.list3.size(), this.pathIndex + 4); index++) {
                  NativeTerrain.Cell cell5 = this.list3.get(index);
                  this.markChunkDirty(chunkKey(cell5.x() >> 4, cell5.z() >> 4));
               }

               this.flightActionState.reset();
               this.stallCount = 0;
               set = this.flightTerrainCache.completed(window2);
            }

            if (!set.contains(chunkKey(point8.x() >> 4, point8.z() >> 4))) {
               this.status = "等待脱困地形更新";
            } else {
               boolean empty = !this.list3.isEmpty() && this.segmentComplete && !matches && !stalled;
               LocalFlightWindow.Point point3 = toWindowPoint(this.target);
               if (this.flightRouteState.detouring()) {
                  Optional optional = LocalFlightWindow.project(point8, point3, window2, set);
                  if (optional.isPresent() && this.hasSafeLine(point8, ((LocalFlightWindow.Goal)optional.get()).point())) {
                     this.flightRouteState.clearDetour();
                  }
               }

               List list = LocalFlightWindow.candidates(
                  point8,
                  point3,
                  window2,
                  set,
                  this::isPointFree,
                  candidatePoint -> (!this.flightRouteState.detouring() && candidatePoint.equals(point10) || this.flightRouteState.allowedExit(point8, candidatePoint, nowNanos))
                     && (
                        !empty
                           || this.flightRouteState.detouring()
                           || this.pos2 == null
                           || LocalFlightWindow.distance(candidatePoint, point3) + 4.0
                              < LocalFlightWindow.distance(toWindowPoint(this.pos2), point3)
                     )
               );
               if (list.isEmpty()) {
                  if (this.list3.isEmpty()) {
                     this.status = "等待视野内可通行出口";
                  }
               } else {
                  LocalFlightWindow.Goal goal2 = (LocalFlightWindow.Goal)list.getFirst();
                  LocalFlightWindow.Point point9 = goal2.point();
                  this.lastPlanTick = this.tick;
                  this.request = this.flightRouteState.begin(this.routeGeneration, window2, set, goal2, point8, nowNanos);
                  this.future2 = this.nativeTerrain
                     .path(
                        new NativeTerrain.Cell(point8.x(), point8.y(), point8.z()),
                        new NativeTerrain.Cell(point9.x(), point9.y(), point9.z()),
                        this.tight.getValue(),
                        window2,
                        this.request.chunks()
                     );
               }
            }
         }
      }
   }

   private void markChunkDirty(long now) {
      this.flightTerrainCache.dirty((int)(now >> 32), (int)now);
      this.set3.add(Long.valueOf(now));
   }

   private void processTerrainUploads() {
      int playerChunkX = mc.player.chunkPosition().x();
      int playerChunkZ = mc.player.chunkPosition().z();
      LocalFlightWindow.Window window2 = this.createLocalWindow();

      for (int index3 = window2.minChunkZ(); index3 <= window2.maxChunkZ(); index3++) {
         for (int index2 = window2.minChunkX(); index2 <= window2.maxChunkX(); index2++) {
            long loadedChunkKey = chunkKey(index2, index3);
            LevelChunk levelChunk2 = mc.level.getChunkSource().getChunk(index2, index3, false);
            if (levelChunk2 == null) {
               this.flightTerrainCache.unload(index2, index3);
               this.map3.remove(loadedChunkKey);
            } else if (this.map3.put(loadedChunkKey, levelChunk2) != levelChunk2) {
               this.markChunkDirty(loadedChunkKey);
            }
         }
      }

      this.map2.entrySet().removeIf(uploadEntry -> {
         NetherAutoFlight.Upload upload = uploadEntry.getValue();
         if (!upload.future().isDone()) {
            return false;
         }

         int uploadChunkX = (int)(uploadEntry.getKey() >> 32);
         int uploadChunkZ = (int)uploadEntry.getKey().longValue();

         try {
            upload.future().get();
            long previousRevision = this.flightTerrainCache.contentRevision();
            if (mc.level.getChunkSource().getChunk(uploadChunkX, uploadChunkZ, false) != null && this.flightTerrainCache.commit(uploadChunkX, uploadChunkZ, upload.token())) {
               this.set3.remove(uploadEntry.getKey());
               if (this.flightTerrainCache.contentRevision() != previousRevision) {
                  this.flightRouteState.terrainChanged();
               }
            }
         } catch (Exception exception) {
            this.markChunkDirty(uploadEntry.getKey());
         }

         return true;
      });

      for (long completedKey : this.flightTerrainCache.completed()) {
         if (mc.level.getChunkSource().getChunk((int)(completedKey >> 32), (int)completedKey, false) == null) {
            this.flightTerrainCache.unload((int)(completedKey >> 32), (int)completedKey);
         }
      }

      this.flightTerrainCache.discardOutside(window2, this.future2 != null && this.request != null ? this.request.window() : null);
      this.map3.keySet().removeIf(mappedChunkKey -> !window2.containsChunk((int)(mappedChunkKey >> 32), (int)mappedChunkKey.longValue()));
      this.set3.removeIf(dirtyChunkKey -> !window2.containsChunk((int)(dirtyChunkKey >> 32), (int)dirtyChunkKey.longValue()));
      if (this.map2.size() < 2) {
         HashSet<Long> set2 = new HashSet<>();

         for (int index6 = this.pathIndex; index6 < Math.min(this.list3.size(), this.pathIndex + 24); index6++) {
            NativeTerrain.Cell cell = this.list3.get(index6);
            set2.add(chunkKey(cell.x() >> 4, cell.z() >> 4));
         }

         ArrayList<Long> list = new ArrayList<>();

         for (int index5 = window2.minChunkZ(); index5 <= window2.maxChunkZ(); index5++) {
            for (int index8 = window2.minChunkX(); index8 <= window2.maxChunkX(); index8++) {
               long candidateKey = chunkKey(index8, index5);
               if (!this.map2.containsKey(candidateKey) && !this.flightTerrainCache.contains(index8, index5) && mc.level.getChunkSource().getChunk(index8, index5, false) != null) {
                  list.add(candidateKey);
               }
            }
         }

         double yawRadians = Math.toRadians(this.currentYaw);
         double forwardX = -Math.sin(yawRadians);
         double forwardZ = Math.cos(yawRadians);
         list.sort(
            Comparator.comparingDouble(
               candidateChunkKey -> {
                  int deltaChunkX = (int)(candidateChunkKey >> 32) - playerChunkX;
                  int deltaChunkZ = (int)candidateChunkKey.longValue() - playerChunkZ;
                  return deltaChunkX * deltaChunkX + deltaChunkZ * deltaChunkZ
                     - (deltaChunkX * forwardX + deltaChunkZ * forwardZ) * 1.5
                     - (this.set3.contains(candidateChunkKey) ? 100 : 0)
                     - (set2.contains(candidateChunkKey) ? 50 : 0)
                     - (deltaChunkX == 0 && deltaChunkZ == 0 ? 1000 : 0);
               }
            )
         );

         for (long uploadKey : list) {
            int chunkX = (int)(uploadKey >> 32);
            int chunkZ = (int)uploadKey;
            LevelChunk levelChunk = mc.level.getChunkSource().getChunk(chunkX, chunkZ, false);
            if (levelChunk != null) {
               boolean[] array = new boolean[32768];
               MutableBlockPos mutableBlockPos = new MutableBlockPos();

               for (int index = 0; index < 128; index++) {
                  LevelChunkSection levelChunkSection = levelChunk.getSection(levelChunk.getSectionIndex(index));
                  if (!levelChunkSection.hasOnlyAir()) {
                     for (int index7 = 0; index7 < 16; index7++) {
                        for (int index4 = 0; index4 < 16; index4++) {
                           BlockState state2 = levelChunkSection.getBlockState(index4, index & 15, index7);
                           if (!state2.isAir()) {
                              mutableBlockPos.set(chunkX * 16 + index4, index, chunkZ * 16 + index7);
                              array[index << 8 | index7 << 4 | index4] = !state2.getFluidState().isEmpty()
                                 || state2.is(Blocks.FIRE)
                                 || state2.is(Blocks.SOUL_FIRE)
                                 || !state2.getCollisionShape(mc.level, mutableBlockPos).isEmpty();
                           }
                        }
                     }
                  }
               }

               long flightTerrainCache2 = this.flightTerrainCache.stage(chunkX, chunkZ, array);

               try {
                  this.map2.put(uploadKey, new NetherAutoFlight.Upload(this.nativeTerrain.put(chunkX, chunkZ, array), flightTerrainCache2));
               } catch (RuntimeException error) {
                  this.markChunkDirty(uploadKey);
                  this.status = "地形快照提交失败";
               }

               return;
            }
         }
      }
   }

   public boolean clear(FlightPlanner.Box box2) {
      if (mc.level == this.world
         && !(box2.y0() < 1.0)
         && !(box2.y1() > 127.0)) {
         MutableBlockPos mutableBlockPos = new MutableBlockPos();
         AABB box = new AABB(box2.x0(), box2.y0(), box2.z0(), box2.x1(), box2.y1(), box2.z1());

         for (int index = (int)Math.floor(box2.x0()); index < Math.ceil(box2.x1()); index++) {
            for (int index3 = (int)Math.floor(box2.z0()); index3 < Math.ceil(box2.z1()); index3++) {
               mutableBlockPos.set(index, Math.max(0, (int)box2.y0()), index3);
               if (!mc.level.hasChunkAt(mutableBlockPos)) {
                  return false;
               }

               for (int index2 = (int)Math.floor(box2.y0()); index2 < Math.ceil(box2.y1()); index2++) {
                  mutableBlockPos.set(index, index2, index3);
                  BlockState state2 = mc.level.getBlockState(mutableBlockPos);
                  if (!state2.getFluidState().isEmpty() || state2.is(Blocks.FIRE) || state2.is(Blocks.SOUL_FIRE)) {
                     return false;
                  }

                  if (!state2.isAir()) {
                     VoxelShape voxelShape = state2.getCollisionShape(mc.level, mutableBlockPos);

                     for (AABB box3 : voxelShape.toAabbs()) {
                        if (box3.move(mutableBlockPos).intersects(box)) {
                           return false;
                        }
                     }
                  }
               }
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private Vec3 waypoint() {
      if (this.list3.isEmpty()) {
         return null;
      }

      Vec3 vec = mc.player.position();
      int count2 = Math.min(this.list3.size(), this.pathIndex + 60);
      int bestIndex = this.pathIndex;
      double bestDistanceSqr = 1.7976931348623157e+308;

      for (int index2 = Math.max(0, this.pathIndex - 5); index2 < count2; index2++) {
         NativeTerrain.Cell cell = this.list3.get(index2);
         double distanceSqr = vec.distanceToSqr(
            cell.x() + 0.5,
            cell.y() + 0.5,
            cell.z() + 0.5
         );
         if (distanceSqr < bestDistanceSqr) {
            bestDistanceSqr = distanceSqr;
            bestIndex = index2;
         }
      }

      this.pathIndex = bestIndex;
      AABB box2 = mc.player.getBoundingBox();
      FlightPlanner.Box box = new FlightPlanner.Box(box2.minX, box2.minY, box2.minZ, box2.maxX, box2.maxY, box2.maxZ);

      for (int index = Math.min(this.list3.size() - 1, this.pathIndex + 24); index >= this.pathIndex; index--) {
         NativeTerrain.Cell cell2 = this.list3.get(index);
         double safetyValue = cell2.y() == mc.player.blockPosition().getY() ? vec.y : FlightPlanner.feetY(cell2.y(), this.safety.getValue());
         Vec3 vec2 = new Vec3(cell2.x() + 0.5, safetyValue, cell2.z() + 0.5);
         Vec3 vec3 = vec2.subtract(vec);
         if (!(vec3.lengthSqr() > 4096.0) && !(vec3.lengthSqr() < 0.0025)) {
            int count = Math.max(1, (int)Math.ceil(vec3.length()));
            FlightPlanner.V v2 = new FlightPlanner.V(vec3.x / count, vec3.y / count, vec3.z / count);
            if (FlightPlanner.safeSteps(box, v2, count, this.safety.getValue(), this.flightTerrainCache::clear) == count) {
               return vec2;
            }
         }
      }

      return null;
   }

   public boolean inputPreparedThisTick() {
      return mc.player != null && this.preparedTick == mc.player.tickCount;
   }

   private void refreshBodyShape() {
      if (this.nativeTerrain.configureBody(mc.player.getBbWidth(), mc.player.getBbHeight(), this.safety.getValue())) {
         this.routeGeneration++;
         this.flightRouteState.reset(this.routeGeneration);
         this.flightActionState.reset();
         if (this.future2 != null) {
            this.future2.cancel(false);
         }

         this.future2 = null;
         this.request = null;
         this.request2 = null;
         this.list3 = List.of();
         this.pathIndex = 0;
         this.pos2 = null;
         this.segmentComplete = false;
         this.finalGoalReached = false;
         this.preparedTick = Integer.MIN_VALUE;
      }
   }

   public void prepareInputStep() {
      if (this.steering() && !this.inputPreparedThisTick() && !this.checkManualOverride()) {
         this.refreshBodyShape();
         NcpFlightAccess ncpFlightAccess = ElytraFlight.INSTANCE;
         this.prepare(!this.ncpNoDrag.getValue(), this.ncpUp.getValue(), this.ncpDown.getValue(), ncpFlightAccess.flower$effectiveNcpSpeed());
      }
   }

   public void prepare(boolean drag, double climb, double descend, double baseSpeed) {
      if (this.steering()) {
         if (!this.checkManualOverride()) {
            this.preparedTick = mc.player.tickCount;
            this.jumpRequested = false;
            this.sneakRequested = false;
            this.cruiseSpeed = 0.0;
            this.descentSpeed = 0.0;
            this.awaitingPlan = true;
            this.vec5 = Vec3.ZERO;
            this.v3 = null;
            this.control2 = null;
            this.limits = null;
            this.vec4 = null;
            if (System.nanoTime() < this.retryAfterNanos) {
               this.flightActionState.pause();
               FlightHooks.releaseInput();
               this.status = "等待服务器纠正后恢复";
            } else {
               Vec3 vec3 = this.waypoint();
               this.vec4 = vec3;
               if (vec3 == null) {
                  this.flightActionState.pause();
                  this.status = this.future2 != null ? "等待新路径，安全暂停" : "等待可通行路线";
                  this.stallCount++;
               } else {
                  Vec3 vec = mc.player.getDeltaMovement();
                  Vec3 vec2 = mc.player.position();
                  AABB box2 = mc.player.getBoundingBox();
                  double limitedSpeed = baseSpeed;
                  double ncpSpeedLimitValue = this.ncpSpeedLimit != null && this.ncpMaxSpeed != null && this.ncpSpeedLimit.getValue() ? this.ncpMaxSpeed.getValue() : Double.POSITIVE_INFINITY;
                  limitedSpeed = Math.min(limitedSpeed, ncpSpeedLimitValue);
                  this.allowedSpeed = limitedSpeed;
                  double waypointY = vec3.y;
                  FlightPlanner.Box box = new FlightPlanner.Box(box2.minX, box2.minY, box2.minZ, box2.maxX, box2.maxY, box2.maxZ);
                  this.v3 = new FlightPlanner.V(vec.x, vec.y, vec.z);
                  this.limits = new FlightPlanner.Limits(
                     limitedSpeed,
                     climb,
                     descend,
                     drag,
                     this.safety.getValue(),
                     this.horizon.getValueInt(),
                     this.currentYaw,
                     vec.y,
                     vec.horizontalDistance(),
                     this.ncpFall.getValue(),
                     ncpSpeedLimitValue
                  );
                  FlightPlanner.Control control = FlightPlanner.choose(
                     new FlightPlanner.V(vec2.x, vec2.y, vec2.z), box, new FlightPlanner.V(vec3.x, waypointY, vec3.z), this.limits, this.flightTerrainCache::clear, this.v3, this.flightActionState
                  );
                  this.control2 = control;
                  this.currentYaw = control.yaw();
                  FlightPlanner.V v2 = control.motion();
                  if (control.stopped()) {
                     this.status = "缺少安全动作，等待重新寻路";
                     this.stallCount++;
                  } else {
                     this.vec5 = new Vec3(v2.x(), v2.y(), v2.z());
                     this.cruiseSpeed = control.speed();
                     this.jumpRequested = control.jump();
                     this.sneakRequested = control.sneak();
                     this.descentSpeed = control.down();
                     this.awaitingPlan = false;
                     mc.player.setYRot((float)this.currentYaw);
                  }
               }
            }
         }
      }
   }

   public void apply(boolean drag, double upFactor, double downSpeed) {
      if (this.steering()) {
         Vec3 vec = mc.player.getDeltaMovement();
         AABB box = mc.player.getBoundingBox();
         FlightPlanner.Box box2 = new FlightPlanner.Box(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
         int predictionTicks2 = this.flightActionState.predictionTicks();
         FlightPlanner.V v2 = new FlightPlanner.V(vec.x, vec.y, vec.z);
         boolean motionMismatch = !FlightPlanner.matchesMotion(v2, new FlightPlanner.V(this.vec5.x, this.vec5.y, this.vec5.z));
         boolean now = this.awaitingPlan || System.nanoTime() < this.retryAfterNanos || motionMismatch || FlightPlanner.safeNcpSteps(box2, this.v3, this.control2, this.limits, predictionTicks2, this::clear) < predictionTicks2;
         if (now) {
            mc.player.setDeltaMovement(new Vec3(0.0, 0.0, 0.0));
            this.cruiseSpeed = 0.0;
            this.jumpRequested = false;
            this.sneakRequested = false;
            this.flightActionState.pause();
            FlightHooks.releaseInput();
            if (!this.awaitingPlan) {
               this.status = motionMismatch ? "平飞动作已变化，等待重新规划" : "实际平飞轨迹受阻";
               this.stallCount++;
            }
         } else {
            this.status = switch (this.flightActionState.phase()) {
               case PRIME -> "前进建立爬升初速";
               case CLIMB -> "W+Space 爬升";
               case RECOVER -> "局部脱困";
               case RETREAT -> "后退腾出爬升空间";
               default -> vec.horizontalDistance() + 0.01 < this.allowedSpeed ? "避障限速" : "巡航";
            };
            this.stallCount = 0;
            if (!this.cruiseStarted && vec.horizontalDistance() > 0.01) {
               this.cruiseStarted = true;
               CommandManager.sendMessage("路线可通行，自动平飞已开始；最高速度采用 Speed，巡航加速已暂停。");
            }
         }
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "NetherAutoFlight";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.safety == setting) {
         return "safety";
      } else if (this.horizon == setting) {
         return "horizon";
      } else if (this.tight == setting) {
         return "tight";
      } else if (this.manual == setting) {
         return "manual";
      } else if (this.renderPath == setting) {
         return "renderPath";
      } else if (this.renderGoal == setting) {
         return "renderGoal";
      } else if (this.lineWidth == setting) {
         return "lineWidth";
      } else if (this.pathColor == setting) {
         return "pathColor";
      } else if (this.activeColor == setting) {
         return "activeColor";
      } else if (this.ncpSpeedLimit == setting) {
         return "ncpSpeedLimit";
      } else if (this.ncpMaxSpeed == setting) {
         return "ncpMaxSpeed";
      } else if (this.ncpUp == setting) {
         return "ncpUp";
      } else if (this.ncpDown == setting) {
         return "ncpDown";
      } else if (this.ncpFall == setting) {
         return "ncpFall";
      } else {
         return this.ncpNoDrag == setting ? "ncpNoDrag" : super.flowerConfigSettingFieldId(setting);
      }
   }

   private record Upload(Future<?> future, long token) {
   }
}
