package Evelyn.client.mod.modules.impl.movement;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.api.events.impl.ClickBlockEvent;
import Evelyn.client.api.events.impl.KeyboardInputEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.events.impl.UpdateRotateEvent;
import Evelyn.client.api.utils.path.BaritoneUtil;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InputCompatibility;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.player.InventoryView;
import Evelyn.client.api.utils.render.Render3DUtil;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.player.SpeedMine;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.VoxelShape;

public class FastMoveatAi extends Module {
   public static FastMoveatAi INSTANCE;
   private static final int PASSABLE_HEIGHT = 2;
   private static final int OBSTACLE_SCAN_HEIGHT = 3;
   private static final double MAX_HORIZONTAL_STEP = 24.0;
   private static final double NEAR_TARGET_DISTANCE_SQ = 16.0;
   private static final double REACH_MARGIN = 0.15;
   private static final double FLY_VERTICAL_THRESHOLD = 1.25;
   private static final double VERTICAL_AIM_TOLERANCE = 0.65;
   private static final double DEFAULT_STEP_DISTANCE = 1.0;
   private static final double FORWARD_PROBE_DISTANCE = 2.0;
   private static final double MAX_CLEAR_DISTANCE = 6.0;
   private static final double MIN_CLEAR_DISTANCE = 2.5;
   private static final double MIN_STEP_DISTANCE = 1.0;
   private static final double MIN_FORWARD_PROGRESS = -0.25;
   private static final double TARGET_REACH_DISTANCE_SQ = 16.0;
   private static final double CRUISE_HEIGHT_OFFSET = 80.0;
   private static final double FAR_DISTANCE_THRESHOLD = 160.0;
   private static final double NEAR_DISTANCE_THRESHOLD = 32.0;
   private static final double ELYTRA_CLEARANCE_STEP = 0.25;
   private static final double COLLISION_SHRINK = 0.02;
   private static final int PATH_RETRY_TICKS = 20;
   private static final int MAX_MINE_RANGE = 6;
   private static final int CHEST_ARMOR_INDEX = 2;
   private static final int PATH_REGION_CACHE_LIMIT = 512;
   private static final int MAX_DURABILITY_THRESHOLD = 50;
   private static final double WAYPOINT_REACH_DISTANCE_SQ = 9.0;
   private static final int WAYPOINT_LOOKAHEAD = 12;
   private static final double MIN_ARRIVE_DISTANCE = 4.0;
   private static final int PACKED_X_SHIFT = 38;
   private static final int PACKED_X_BITS = 26;
   private static final int PACKED_Z_BITS = 26;
   private static final int PACKED_Y_BITS = 12;
   private static final int STUCK_TICK_THRESHOLD = 6;
   private static final int INVENTORY_SIZE = 36;
   private static final int ACTION_COOLDOWN_TICKS = 10;
   private static final int LAST_HOTBAR_SLOT = 8;
   private static final int CHEST_SLOT = 6;
   private static final double FOOTING_INSET = 0.05;
   private final SliderSetting targetX = this.add(
      new SliderSetting(
         "TargetX",
         0.0,
         -3e+07,
         3e+07,
         1.0
      )
   );
   private final SliderSetting sliderSetting = this.add(
      new SliderSetting(
         "TargetY",
         64.0,
         -64.0,
         320.0,
         1.0
      )
   );
   private final SliderSetting targetZ = this.add(
      new SliderSetting(
         "TargetZ",
         0.0,
         -3e+07,
         3e+07,
         1.0
      )
   );
   private final SliderSetting arriveRange = this.add(
      new SliderSetting(
         "ArriveRange",
         2.0,
         0.5,
         8.0,
         0.5
      )
   );
   private final SliderSetting lowHealth = this.add(
      new SliderSetting(
         "LowHealth",
         12.0,
         1.0,
         36.0,
         0.5
      )
   );
   private final SliderSetting mineRange = this.add(
      new SliderSetting(
         "MineRange",
         4.5,
         2.0,
         6.0,
         0.5
      )
   );
   private final SliderSetting minDurability = this.add(
      new SliderSetting(
         "MinDurability",
         10.0,
         1.0,
         50.0,
         1.0
      )
   );
   private final EnumSetting<FastMoveatAi.Mode> mode = this.add(new EnumSetting<>("Mode", FastMoveatAi.Mode.Client));
   private final EnumSetting<FastMoveatAi.AxisPriority> axisPriority = this.add(new EnumSetting<>("AxisPriority", FastMoveatAi.AxisPriority.Z));
   private final BooleanSetting autoDisable = this.add(new BooleanSetting("AutoDisable", true));
   private final BooleanSetting renderPath = this.add(new BooleanSetting("RenderPath", true));
   private final ColorSetting pathColor = this.add(new ColorSetting("PathColor", new Color(255, 0, 0, 220), this.renderPath::getValue));
   private final SliderSetting lineWidth = this.add(
      new SliderSetting(
         "LineWidth",
         2.0,
         0.5,
         5.0,
         0.1,
         this.renderPath::getValue
      )
   );
   private boolean navigating;
   private int stuckTicks;
   private BlockPos pos2;
   private FastMoveatAi.StartResult startResult = FastMoveatAi.StartResult.FAILED;
   private boolean eating;
   private boolean emergencyHealing;
   private int healCooldownTicks;
   private boolean savedKeyUse;
   private int savedHotbarSlot = -1;
   private int eatingTicks;
   private BlockPos miningPos;
   private Direction miningSide;
   private boolean miningActive;
   private boolean speedMineDisabled;
   private boolean cruiseYComputed;
   private double cachedCruiseY;
   private Vec3 detourWaypoint;
   private float targetYaw;
   private float targetPitch;
   private boolean movementKeysOverridden;
   private boolean savedKeyUp;
   private boolean savedKeyDown;
   private boolean at;
   private boolean savedKeyRight;
   private boolean savedKeyJump;
   private boolean savedKeyShift;
   private boolean forwardKey;
   private boolean backKey;
   private boolean leftKey;
   private boolean aA;
   private boolean aB;
   private boolean aC;
   private int aD;
   private Vec3 aE;
   private int aF;
   private boolean aG;
   private long aH;
   private int aI = -1;
   private int aJ = 256;
   private boolean aK;
   private BlockPos aL;
   private FastMoveatAi.AxisStage aM = FastMoveatAi.AxisStage.Z;
   private int aN;
   private int aO;
   private int aP;
   private int aQ;
   private final List<Vec3> aR = new ArrayList<>();
   private final Set<Long> aS = new HashSet<>();

   public FastMoveatAi() {
      super("FastMoveatAi", "Path to a configured Overworld, Nether or End coordinate.", Module.Category.Movement);
      this.setChinese("地狱寻路AI");
      INSTANCE = this;
   }

   public FastMoveatAi.StartResult startTo(int x, int y, int z) {
      this.targetX.setValue(x);
      this.sliderSetting.setValue(y);
      this.targetZ.setValue(z);
      if (this.isOff()) {
         this.enable();
         return this.startResult;
      } else {
         return this.startNavigation();
      }
   }

   public void stopNavigation() {
      if (this.isOn()) {
         this.disable();
      } else {
         BaritoneUtil.cancelEverything();
         this.restoreOriginalKeys();
         this.stopMining();
         this.reenableElytra();
         this.restoreSpeedMine();
         this.resetNavigationState();
      }
   }

   public BlockPos getTarget() {
      return this.getConfiguredTarget();
   }

   @Override
   public void onEnable() {
      this.startNavigation();
   }

   @Override
   public void onDisable() {
      BaritoneUtil.cancelEverything();
      this.resetPathfinder();
      this.stopEating(false);
      this.restoreOriginalKeys();
      this.stopMining();
      this.reenableElytra();
      this.restoreSpeedMine();
      this.resetNavigationState();
   }

   @Override
   public void onLogout() {
      this.disable();
   }

   @Override
   public String getInfo() {
      BlockPos target = this.pos2 != null ? this.pos2 : this.getConfiguredTarget();
      return target.getX() + "," + target.getY() + "," + target.getZ();
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (this.validateDimension(true)) {
         BlockPos finalTarget = this.pos2 != null ? this.pos2 : this.getConfiguredTarget();
         BlockPos target = this.getStageTarget(finalTarget);
         if (!this.handleEmergencyHeal()) {
            if (!target.equals(finalTarget) && this.isArrived(target)) {
               this.forceFinalStage();
               this.resetPath();
               target = this.getStageTarget(finalTarget);
            }

            if (this.isArrived(finalTarget)) {
               this.sendMessage("[FastMoveatAi] Arrived at " + format(finalTarget));
               if (this.autoDisable.getValue()) {
                  this.disable();
               } else {
                  BaritoneUtil.cancelEverything();
                  this.restoreOriginalKeys();
                  this.stopMining();
                  this.reenableElytra();
                  this.restoreSpeedMine();
                  this.resetNavigationState();
               }
            } else {
               this.decrementCooldown();
               this.updateStuckDetection();
               this.ensureElytraEnabled(finalTarget);
               this.ensureElytraEquipped();
               if (!this.updateMining(target)) {
                  this.updateSteering(target);
                  if (!this.isNavigating()) {
                     this.stuckTicks++;
                     if (this.stuckTicks >= 20) {
                        this.beginPathTo(target);
                     }
                  } else {
                     this.stuckTicks = 0;
                  }
               }
            }
         }
      }
   }

   private FastMoveatAi.StartResult startNavigation() {
      this.resetNavigationState();
      if (!this.validateDimension(false)) {
         this.startResult = FastMoveatAi.StartResult.FAILED;
         this.disable();
         return FastMoveatAi.StartResult.FAILED;
      }

      BlockPos target = this.getConfiguredTarget();
      if (this.isArrived(target)) {
         this.sendMessage("[FastMoveatAi] Already at " + format(target));
         this.startResult = FastMoveatAi.StartResult.ARRIVED;
         this.disable();
         return FastMoveatAi.StartResult.ARRIVED;
      }

      this.disableSpeedMine();
      if (this.mode.is(FastMoveatAi.Mode.path)) {
         this.isPathModeAvailable();
      }

      this.beginPathTo(target);
      this.sendMessage("[FastMoveatAi] Pathing to " + this.getDimensionName() + " " + format(target));
      this.startResult = FastMoveatAi.StartResult.STARTED;
      return FastMoveatAi.StartResult.STARTED;
   }

   private void beginPathTo(BlockPos target) {
      BaritoneUtil.cancelEverything();
      if (ElytraFlight.INSTANCE != null) {
         ElytraFlight.INSTANCE.enable();
      }

      this.getCruiseY(target);
      this.pos2 = target;
      this.initAxisStage();
      this.navigating = true;
      this.stuckTicks = 0;
      this.resetPath();
   }

   private double getCruiseY(BlockPos target) {
      if (!this.cruiseYComputed) {
         this.cachedCruiseY = this.computeCruiseY(target);
         this.cruiseYComputed = true;
      }

      return this.cachedCruiseY;
   }

   private double computeCruiseY(BlockPos target) {
      double currentY = mc.player != null
         ? mc.player.getY() + 1.0
         : target.getY() + 1.0;
      if (!this.needsCruiseAltitude()) {
         return currentY;
      }

      double topY = mc.level != null
         ? mc.level.getMaxY() + 1 - 16.0
         : currentY + 80.0;
      double raisedY = currentY + 80.0;
      double targetSafeY = target.getY() + 80.0;
      return Mth.clamp(Math.max(raisedY, targetSafeY), target.getY() + 8.0, topY);
   }

   private boolean needsCruiseAltitude() {
      return mc.level != null && (mc.level.dimension() == Level.OVERWORLD || mc.level.dimension() == Level.END);
   }

   private void ensureElytraEnabled(BlockPos target) {
      this.updateElytraForMining(false);
      if (!this.aG) {
         if (ElytraFlight.INSTANCE != null && ElytraFlight.INSTANCE.isOff()) {
            ElytraFlight.INSTANCE.enable();
         }
      }
   }

   private boolean isNavigating() {
      return this.navigating && this.pos2 != null;
   }

   private void updateSteering(BlockPos target) {
      if (mc.player != null) {
         Vec3 aim = this.getWaypoint(target);
         Vec3 eyes = mc.player.getEyePosition();
         Vec3 diff = aim.subtract(eyes);
         double diffXZ = Math.sqrt(diff.x * diff.x + diff.z * diff.z);
         if (diff.lengthSqr() > 0.0001) {
            this.targetYaw = (float)Mth.wrapDegrees(Math.toDegrees(Math.atan2(diff.z, diff.x)) - 90.0);
            double verticalDelta = aim.y - (mc.player.getY() + 1.0);
            if (Math.abs(verticalDelta) <= 0.65) {
               this.targetPitch = 0.0F;
            } else {
               this.targetPitch = (float)Mth.clamp(
                  -Math.toDegrees(Math.atan2(diff.y, diffXZ)), -18.0, 18.0
               );
            }
         } else {
            this.targetYaw = mc.player.getYRot();
            this.targetPitch = 0.0F;
         }

         this.steerToward(aim);
      }
   }

   private void steerToward(Vec3 aim) {
      Vec3 playerPos = mc.player.position();
      Vec3 diff = aim.subtract(playerPos);
      double horizontalSq = diff.x * diff.x + diff.z * diff.z;
      boolean forward = false;
      boolean back = false;
      boolean left = false;
      boolean right = false;
      if (horizontalSq > 0.04) {
         float moveYaw = (float)Mth.wrapDegrees(Math.toDegrees(Math.atan2(diff.z, diff.x)) - 90.0);
         float yawDelta = Mth.wrapDegrees(moveYaw - mc.player.getYRot());
         float absDelta = Math.abs(yawDelta);
         if (absDelta <= 135.0F) {
            forward = true;
            if (absDelta > 35.0F) {
               if (yawDelta > 0.0F) {
                  right = true;
               } else {
                  left = true;
               }
            }
         } else {
            back = true;
         }
      }

      this.setMovementKeys(forward, back, left, right, this.shouldJump(aim), this.shouldSneak(aim));
   }

   private void setMovementKeys(boolean forward, boolean back, boolean left, boolean right, boolean jump, boolean sneak) {
      if (!this.movementKeysOverridden) {
         this.savedKeyUp = mc.options.keyUp.isDown();
         this.savedKeyDown = mc.options.keyDown.isDown();
         this.at = mc.options.keyLeft.isDown();
         this.savedKeyRight = mc.options.keyRight.isDown();
         this.savedKeyJump = mc.options.keyJump.isDown();
         this.savedKeyShift = mc.options.keyShift.isDown();
         this.movementKeysOverridden = true;
      }

      this.forwardKey = forward;
      this.backKey = back;
      this.leftKey = left;
      this.aA = right;
      this.aB = jump;
      this.aC = sneak;
      this.applyMovementKeys();
   }

   private void applyMovementKeys() {
      if (mc.player != null) {
         mc.options.keyUp.setDown(this.forwardKey);
         mc.options.keyDown.setDown(this.backKey);
         mc.options.keyLeft.setDown(this.leftKey);
         mc.options.keyRight.setDown(this.aA);
         mc.options.keyJump.setDown(this.aB);
         mc.options.keyShift.setDown(this.aC);
         InputCompatibility.setForwardKey(mc.player.input, this.forwardKey);
         InputCompatibility.setBackwardKey(mc.player.input, this.backKey);
         InputCompatibility.setLeftKey(mc.player.input, this.leftKey);
         InputCompatibility.setRightKey(mc.player.input, this.aA);
         InputCompatibility.setForward(mc.player.input, this.toAxisValue(this.forwardKey, this.backKey));
         InputCompatibility.setStrafe(mc.player.input, this.toAxisValue(this.leftKey, this.aA));
         InputCompatibility.setJumping(mc.player.input, this.aB);
         InputCompatibility.setSneaking(mc.player.input, this.aC);
      }
   }

   private boolean shouldJump(Vec3 aim) {
      if (mc.player == null) {
         return false;
      }

      double verticalDelta = aim.y - (mc.player.getY() + 1.0);
      return !mc.player.isFallFlying() ? this.isFootingClear() : verticalDelta > 1.25;
   }

   private boolean shouldSneak(Vec3 aim) {
      if (mc.player != null && mc.player.isFallFlying()) {
         double verticalDelta = aim.y - (mc.player.getY() + 1.0);
         return verticalDelta < -1.25;
      } else {
         return false;
      }
   }

   private boolean isFootingClear() {
      return mc.player != null && mc.level != null ? this.findObstacleAtFeet(mc.player.position()) == null : false;
   }

   private float toAxisValue(boolean positive, boolean negative) {
      if (positive == negative) {
         return 0.0F;
      } else {
         return positive ? 1.0F : -1.0F;
      }
   }

   private void releaseMovementKeys() {
      if (mc.player != null) {
         this.setMovementKeys(false, false, false, false, false, false);
      }
   }

   private void restoreOriginalKeys() {
      if (this.movementKeysOverridden) {
         mc.options.keyUp.setDown(this.savedKeyUp);
         mc.options.keyDown.setDown(this.savedKeyDown);
         mc.options.keyLeft.setDown(this.at);
         mc.options.keyRight.setDown(this.savedKeyRight);
         mc.options.keyJump.setDown(this.savedKeyJump);
         mc.options.keyShift.setDown(this.savedKeyShift);
         if (mc.player != null) {
            InputCompatibility.setForwardKey(mc.player.input, this.savedKeyUp);
            InputCompatibility.setBackwardKey(mc.player.input, this.savedKeyDown);
            InputCompatibility.setLeftKey(mc.player.input, this.at);
            InputCompatibility.setRightKey(mc.player.input, this.savedKeyRight);
            InputCompatibility.setForward(mc.player.input, this.toAxisValue(this.savedKeyUp, this.savedKeyDown));
            InputCompatibility.setStrafe(mc.player.input, this.toAxisValue(this.at, this.savedKeyRight));
            InputCompatibility.setJumping(mc.player.input, this.savedKeyJump);
            InputCompatibility.setSneaking(mc.player.input, this.savedKeyShift);
         }

         this.movementKeysOverridden = false;
         this.savedKeyUp = false;
         this.savedKeyDown = false;
         this.at = false;
         this.savedKeyRight = false;
         this.savedKeyJump = false;
         this.savedKeyShift = false;
         this.forwardKey = false;
         this.backKey = false;
         this.leftKey = false;
         this.aA = false;
         this.aB = false;
         this.aC = false;
      }
   }

   @EventListener(priority = -20000)
   public void onKeyboardInput(KeyboardInputEvent event) {
      if (this.movementKeysOverridden && !nullCheck()) {
         this.applyMovementKeys();
      }
   }

   @EventListener(priority = -20000)
   public void onRotate(UpdateRotateEvent event) {
      if (this.movementKeysOverridden && !nullCheck()) {
         event.setYaw(this.targetYaw);
         event.setPitch(this.targetPitch);
      }
   }

   @EventListener(priority = 999999)
   public void onClickBlock(ClickBlockEvent event) {
      if (this.isEmergencyHealing()) {
         event.cancel();
         this.abortMining();
      }
   }

   @EventListener(priority = 999999)
   public void onPacketSend(PacketEvent.Send event) {
      if (this.isEmergencyHealing()) {
         if (event.getPacket() instanceof ServerboundPlayerActionPacket packet) {
            Action action = packet.getAction();
            if (action == Action.START_DESTROY_BLOCK || action == Action.STOP_DESTROY_BLOCK) {
               this.abortMining();
               event.cancel();
            }
         }
      }
   }

   @Override
   public void onRender3D(PoseStack matrixStack) {
      if (this.renderPath.getValue() && !nullCheck()) {
         BlockPos target = this.pos2 != null ? this.pos2 : this.getConfiguredTarget();
         Color color = this.pathColor.getValue();
         float width = this.lineWidth.getValueFloat();
         Vec3 start = mc.player.position().add(0.0, 0.2, 0.0);
         Vec3 waypoint = this.getWaypoint(target);
         if (this.mode.is(FastMoveatAi.Mode.path) && this.aR.size() > 1) {
            Vec3 last = start;

            for (int i = Math.max(0, this.aQ); i < this.aR.size(); i++) {
               Vec3 point = this.aR.get(i);
               this.drawPathLine(last, point, color, width);
               last = point;
            }
         } else {
            this.drawPathLine(start, waypoint, color, width);
            this.drawPathLine(waypoint, target.getCenter(), color, width);
         }
      }
   }

   private void drawPathLine(Vec3 start, Vec3 end, Color color, float width) {
      Render3DUtil.drawLine(start.x, start.y, start.z, end.x, end.y, end.z, color, width);
   }

   private boolean validateDimension(boolean disableOnFailure) {
      if (nullCheck()) {
         return false;
      }

      if (!this.isValidDimension()) {
         this.sendMessage("[FastMoveatAi] This module only runs in the Overworld, Nether or End.");
         if (disableOnFailure) {
            this.disable();
         }

         return false;
      } else {
         return true;
      }
   }

   private boolean isValidDimension() {
      return mc.level.dimension() == Level.OVERWORLD || mc.level.dimension() == Level.NETHER || mc.level.dimension() == Level.END;
   }

   private String getDimensionName() {
      if (mc.level == null) {
         return "current dimension";
      } else if (mc.level.dimension() == Level.OVERWORLD) {
         return "Overworld";
      } else if (mc.level.dimension() == Level.NETHER) {
         return "Nether";
      } else {
         return mc.level.dimension() == Level.END ? "End" : "current dimension";
      }
   }

   private boolean isArrived(BlockPos target) {
      if (mc.player == null) {
         return false;
      }

      Vec3 center = Vec3.atCenterOf(target);
      return mc.player.position().distanceToSqr(center) <= this.arriveRange.getValue() * this.arriveRange.getValue();
   }

   private BlockPos getStageTarget(BlockPos finalTarget) {
      if (mc.player == null) {
         return finalTarget;
      } else {
         this.updateAxisStage(finalTarget);
         if (this.aM == FastMoveatAi.AxisStage.Z) {
            return new BlockPos(this.aN, finalTarget.getY(), finalTarget.getZ());
         } else {
            return this.aM == FastMoveatAi.AxisStage.X ? new BlockPos(finalTarget.getX(), finalTarget.getY(), this.aO) : finalTarget;
         }
      }
   }

   private void initAxisStage() {
      this.aM = this.axisPriority.is(FastMoveatAi.AxisPriority.X) ? FastMoveatAi.AxisStage.X : FastMoveatAi.AxisStage.Z;
      if (mc.player != null) {
         this.aN = mc.player.getBlockX();
         this.aO = mc.player.getBlockZ();
      }
   }

   private void updateAxisStage(BlockPos finalTarget) {
      if (mc.player != null) {
         if (this.aM == FastMoveatAi.AxisStage.Z && this.isAxisReached(mc.player.getZ(), finalTarget.getZ())) {
            this.aM = FastMoveatAi.AxisStage.Final;
            this.resetPath();
         } else if (this.aM == FastMoveatAi.AxisStage.X && this.isAxisReached(mc.player.getX(), finalTarget.getX())) {
            this.aM = FastMoveatAi.AxisStage.Final;
            this.resetPath();
         }
      }
   }

   private void forceFinalStage() {
      if (this.aM != FastMoveatAi.AxisStage.Final) {
         this.aM = FastMoveatAi.AxisStage.Final;
      }
   }

   private boolean isAxisReached(double current, int target) {
      double targetCenter = target + 0.5;
      return Math.abs(current - targetCenter) <= Math.max(4.0, this.arriveRange.getValue());
   }

   private boolean handleEmergencyHeal() {
      if (mc.player != null && mc.gameMode != null) {
         boolean low = mc.player.getHealth() + mc.player.getAbsorptionAmount() <= this.lowHealth.getValue();
         boolean lava = (mc.player.isInLava() || mc.player.isOnFire()) && !mc.player.hasEffect(MobEffects.FIRE_RESISTANCE);
         boolean shouldEat = low || lava;
         if (shouldEat) {
            this.emergencyHealing = true;
            this.healCooldownTicks = 8;
            this.releaseMovementKeys();
            this.abortMining();
            if (!this.hasGoldenApple()) {
               return true;
            }

            if (!this.eating) {
               this.beginEating();
            }

            this.equipGoldenApple();
            this.continueEating();
            return true;
         } else {
            if (this.eating || this.emergencyHealing) {
               this.stopEating(true);
            }

            if (this.healCooldownTicks > 0) {
               this.healCooldownTicks--;
            }

            return false;
         }
      } else {
         return false;
      }
   }

   private void beginEating() {
      this.savedKeyUse = mc.options.keyUse.isDown();
      this.savedHotbarSlot = mc.player.getInventory().getSelectedSlot();
      this.eatingTicks = 0;
      this.eating = true;
   }

   private boolean equipGoldenApple() {
      if (mc.player.getOffhandItem().is(Items.ENCHANTED_GOLDEN_APPLE)) {
         return true;
      }

      if (!mc.player.getMainHandItem().is(Items.ENCHANTED_GOLDEN_APPLE)) {
         int slot = InventoryUtil.findItem(Items.ENCHANTED_GOLDEN_APPLE);
         if (slot == -1) {
            int inventorySlot = InventoryUtil.findItemInventorySlot(Items.ENCHANTED_GOLDEN_APPLE);
            if (inventorySlot != -1) {
               InventoryUtil.inventorySwap(inventorySlot, mc.player.getInventory().getSelectedSlot());
               slot = mc.player.getInventory().getSelectedSlot();
            }
         }

         if (slot == -1) {
            return false;
         }

         InventoryUtil.switchToSlot(slot);
      }

      return true;
   }

   private void continueEating() {
      this.eatingTicks++;
      this.abortMining();
      if (!this.equipGoldenApple()) {
         mc.options.keyUse.setDown(false);
      } else {
         mc.options.keyUse.setDown(true);
         InteractionHand hand = mc.player.getOffhandItem().is(Items.ENCHANTED_GOLDEN_APPLE) ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
         if (!mc.player.isUsingItem()) {
            mc.gameMode.useItem(mc.player, hand);
         }

         boolean fireResReady = mc.player.hasEffect(MobEffects.FIRE_RESISTANCE);
         boolean absorptionReady = mc.player.hasEffect(MobEffects.ABSORPTION);
         if (this.eatingTicks > 80 || this.eatingTicks > 24 && (fireResReady || absorptionReady)) {
            this.stopEating(true);
         }
      }
   }

   private void stopEating(boolean restoreSlot) {
      if (this.eating || this.emergencyHealing) {
         if (this.eating && !this.savedKeyUse) {
            mc.options.keyUse.setDown(false);
         }

         if (this.eating && restoreSlot && this.savedHotbarSlot >= 0 && mc.player != null && mc.player.getInventory().getSelectedSlot() != this.savedHotbarSlot) {
            InventoryUtil.switchToSlot(this.savedHotbarSlot);
         }

         this.eating = false;
         this.emergencyHealing = false;
         this.healCooldownTicks = 0;
         this.savedKeyUse = false;
         this.savedHotbarSlot = -1;
         this.eatingTicks = 0;
      }
   }

   private boolean isEmergencyHealing() {
      return this.emergencyHealing || this.eating || this.healCooldownTicks > 0;
   }

   private void abortMining() {
      if (mc.player != null) {
         mc.options.keyAttack.setDown(false);
         this.releaseMovementKeys();
         BlockPos abortPos = this.miningPos;
         Direction abortSide = this.miningSide;
         if ((abortPos == null || abortSide == null) && mc.hitResult instanceof BlockHitResult hitResult && hitResult.getType() == Type.BLOCK) {
            abortPos = hitResult.getBlockPos();
            abortSide = hitResult.getDirection();
         }

         if (mc.gameMode != null) {
            mc.gameMode.stopDestroyBlock();
         }

         if (abortPos != null && abortSide != null && mc.getConnection() != null) {
            mc.getConnection().send(new ServerboundPlayerActionPacket(Action.ABORT_DESTROY_BLOCK, abortPos, abortSide));
         }

         this.resetMiningState();
      }
   }

   private boolean hasGoldenApple() {
      return mc.player.getOffhandItem().is(Items.ENCHANTED_GOLDEN_APPLE)
         || mc.player.getMainHandItem().is(Items.ENCHANTED_GOLDEN_APPLE)
         || InventoryUtil.findItem(Items.ENCHANTED_GOLDEN_APPLE) != -1
         || InventoryUtil.findItemInventorySlot(Items.ENCHANTED_GOLDEN_APPLE) != -1;
   }

   private void disableSpeedMine() {
      if (SpeedMine.INSTANCE != null && SpeedMine.INSTANCE.isOn()) {
         this.speedMineDisabled = true;
         SpeedMine.INSTANCE.disable();
      }
   }

   private void restoreSpeedMine() {
      if (this.speedMineDisabled && SpeedMine.INSTANCE != null && SpeedMine.INSTANCE.isOff()) {
         SpeedMine.INSTANCE.enable();
      }

      this.speedMineDisabled = false;
   }

   private boolean updateMining(BlockPos target) {
      if (this.detourWaypoint != null) {
         return false;
      }

      BlockPos pos = this.findBlockToMine(target);
      if (pos == null) {
         if (this.miningPos != null) {
            this.detourWaypoint = this.computeFallbackWaypoint(target);
         }

         this.stopMining();
         this.reenableElytra();
         return false;
      } else {
         if (mc.player.isFallFlying() && !this.isStuck()) {
            this.stopMining();
            return false;
         }

         if (this.switchToBestPickaxe()) {
            return true;
         }

         this.updateElytraForMining(true);
         this.releaseMovementKeys();
         mc.options.keyAttack.setDown(false);
         Direction side = this.getReachableSide(pos);
         if (side == null) {
            this.stopMining();
            this.reenableElytra();
            return false;
         }

         if (pos.equals(this.miningPos) && this.miningActive) {
            if (!this.isSolidObstacle(pos)) {
               this.invalidateChunk(pos);
               this.resetMiningState();
               return true;
            } else if (this.miningSide != side) {
               this.restartMiningAt(pos, side);
               return true;
            } else {
               mc.gameMode.continueDestroyBlock(pos, side);
               mc.player.swing(InteractionHand.MAIN_HAND);
               return true;
            }
         } else {
            if (this.miningPos != null) {
               this.sendAbortDestroy();
            }

            this.miningPos = pos;
            this.miningSide = side;
            this.miningActive = true;
            mc.gameMode.startDestroyBlock(pos, side);
            mc.gameMode.continueDestroyBlock(pos, side);
            mc.player.swing(InteractionHand.MAIN_HAND);
            return true;
         }
      }
   }

   private void stopMining() {
      mc.options.keyAttack.setDown(false);
      if (this.miningPos != null) {
         this.sendAbortDestroy();
      }

      this.resetMiningState();
   }

   private void resetMiningState() {
      mc.options.keyAttack.setDown(false);
      this.miningPos = null;
      this.miningSide = null;
      this.miningActive = false;
   }

   private void restartMiningAt(BlockPos pos, Direction side) {
      this.sendAbortDestroy();
      this.miningPos = pos;
      this.miningSide = side;
      this.miningActive = true;
      mc.gameMode.startDestroyBlock(pos, side);
      mc.gameMode.continueDestroyBlock(pos, side);
      mc.player.swing(InteractionHand.MAIN_HAND);
   }

   private void sendAbortDestroy() {
      if (this.miningPos != null && this.miningSide != null) {
         if (mc.gameMode != null) {
            mc.gameMode.stopDestroyBlock();
         }

         if (mc.getConnection() != null) {
            mc.getConnection().send(new ServerboundPlayerActionPacket(Action.ABORT_DESTROY_BLOCK, this.miningPos, this.miningSide));
         }
      }
   }

   private void updateElytraForMining(boolean mining) {
      if (mc.player != null && mc.level != null) {
         boolean hasFooting = this.hasSolidFooting();
         if (this.aG) {
            if (!hasFooting) {
               this.reenableElytra();
            }
         } else {
            if (mining && hasFooting && ElytraFlight.INSTANCE != null && ElytraFlight.INSTANCE.isOn()) {
               this.getCruiseY(this.pos2 != null ? this.pos2 : this.getConfiguredTarget());
               ElytraFlight.INSTANCE.disable();
               this.aG = true;
            }
         }
      }
   }

   private void reenableElytra() {
      if (this.aG) {
         if (ElytraFlight.INSTANCE != null && ElytraFlight.INSTANCE.isOff()) {
            ElytraFlight.INSTANCE.enable();
         }

         this.aG = false;
      }
   }

   private boolean hasSolidFooting() {
      if (mc.player != null && mc.level != null) {
         double y = mc.player.getBoundingBox().minY - 0.08;
         double minX = mc.player.getBoundingBox().minX + 0.05;
         double maxX = mc.player.getBoundingBox().maxX - 0.05;
         double minZ = mc.player.getBoundingBox().minZ + 0.05;
         double maxZ = mc.player.getBoundingBox().maxZ - 0.05;
         return this.isSupportBlockAt(minX, y, minZ)
            || this.isSupportBlockAt(minX, y, maxZ)
            || this.isSupportBlockAt(maxX, y, minZ)
            || this.isSupportBlockAt(maxX, y, maxZ)
            || this.isSupportBlockAt(mc.player.getX(), y, mc.player.getZ());
      } else {
         return false;
      }
   }

   private boolean isSupportBlockAt(double x, double y, double z) {
      BlockPos pos = new BlockPos(Mth.floor(x), Mth.floor(y), Mth.floor(z));
      BlockState state = mc.level.getBlockState(pos);
      return !state.isAir() && state.getFluidState().isEmpty() && !state.getCollisionShape(mc.level, pos).isEmpty();
   }

   private void decrementCooldown() {
      if (this.aD > 0) {
         this.aD--;
      }
   }

   private void updateStuckDetection() {
      if (mc.player != null) {
         Vec3 pos = mc.player.position();
         if (this.aE == null) {
            this.aE = pos;
            this.aF = 0;
         } else {
            if (pos.distanceToSqr(this.aE) > 0.0025000000000000005) {
               this.aE = pos;
               this.aF = 0;
            } else {
               this.aF++;
            }
         }
      }
   }

   private boolean isStuck() {
      return this.aF >= 6;
   }

   private boolean switchToBestPickaxe() {
      if (mc.player != null && mc.gameMode != null && this.aD <= 0) {
         ItemStack current = mc.player.getMainHandItem();
         if (current.getItem().builtInRegistryHolder().is(ItemTags.PICKAXES) && !this.isLowDurability(current)) {
            return false;
         }

         int bestSlot = this.findBestPickaxeSlot();
         if (bestSlot != -1 && bestSlot != mc.player.getInventory().getSelectedSlot()) {
            this.stopMining();
            if (bestSlot < 9) {
               InventoryUtil.switchToSlot(bestSlot);
            } else {
               if (!EntityUtil.inInventory()) {
                  return false;
               }

               InventoryUtil.inventorySwap(this.toScreenSlot(bestSlot), mc.player.getInventory().getSelectedSlot());
            }

            this.aD = 10;
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private boolean ensureElytraEquipped() {
      if (mc.player != null && mc.gameMode != null && this.aD <= 0 && EntityUtil.inInventory()) {
         ItemStack chestStack = InventoryView.armor(mc.player.getInventory()).get(2);
         if (this.isUsableElytra(chestStack)) {
            return false;
         }

         int bestSlot = this.findBestElytraSlot();
         if (bestSlot == -1) {
            return false;
         }

         int syncId = mc.player.containerMenu.containerId;
         if (bestSlot < 9) {
            mc.gameMode.handleContainerInput(syncId, 6, bestSlot, ContainerInput.SWAP, mc.player);
         } else {
            int screenSlot = this.toScreenSlot(bestSlot);
            mc.gameMode.handleContainerInput(syncId, screenSlot, 0, ContainerInput.PICKUP, mc.player);
            mc.gameMode.handleContainerInput(syncId, 6, 0, ContainerInput.PICKUP, mc.player);
            if (!chestStack.isEmpty()) {
               mc.gameMode.handleContainerInput(syncId, screenSlot, 0, ContainerInput.PICKUP, mc.player);
            }
         }

         mc.player.getInventory().tick();
         this.aD = 10;
         return true;
      } else {
         return false;
      }
   }

   private int findBestPickaxeSlot() {
      int bestSlot = -1;
      int bestDurability = -1;

      for (int slot = 0; slot < 36; slot++) {
         ItemStack stack = mc.player.getInventory().getItem(slot);
         if (stack.getItem().builtInRegistryHolder().is(ItemTags.PICKAXES) && !this.isLowDurability(stack)) {
            int durability = this.getRemainingDurability(stack);
            if (durability > bestDurability) {
               bestDurability = durability;
               bestSlot = slot;
            }
         }
      }

      return bestSlot;
   }

   private int findBestElytraSlot() {
      int bestSlot = -1;
      int bestDurability = -1;

      for (int slot = 0; slot < 36; slot++) {
         ItemStack stack = mc.player.getInventory().getItem(slot);
         if (this.isUsableElytra(stack)) {
            int durability = this.getRemainingDurability(stack);
            if (durability > bestDurability) {
               bestDurability = durability;
               bestSlot = slot;
            }
         }
      }

      return bestSlot;
   }

   private boolean isUsableElytra(ItemStack stack) {
      return !stack.isEmpty() && stack.getItem() == Items.ELYTRA && InventoryView.isFlyEnabled(stack) && !this.isLowDurability(stack);
   }

   private boolean isLowDurability(ItemStack stack) {
      return stack.isDamageableItem() && this.getDurabilityPercent(stack) <= this.minDurability.getValueInt();
   }

   private int getDurabilityPercent(ItemStack stack) {
      if (!stack.isDamageableItem()) {
         return 100;
      }

      int maxDamage = stack.getMaxDamage();
      return maxDamage <= 0 ? 100 : Math.max(0, maxDamage - stack.getDamageValue()) * 100 / maxDamage;
   }

   private int getRemainingDurability(ItemStack stack) {
      return !stack.isDamageableItem() ? Integer.MAX_VALUE : Math.max(0, stack.getMaxDamage() - stack.getDamageValue());
   }

   private int toScreenSlot(int inventorySlot) {
      return inventorySlot < 9 ? inventorySlot + 36 : inventorySlot;
   }

   private Direction getReachableSide(BlockPos pos) {
      Direction side = BlockUtil.getClickSideStrict(pos);
      if (side == null) {
         return null;
      } else {
         return this.isSideInReach(pos, side) ? side : null;
      }
   }

   private boolean isSideInReach(BlockPos pos, Direction side) {
      Vec3 hitVec = pos.getCenter()
         .add(
            side.getStepX() * 0.5,
            side.getStepY() * 0.5,
            side.getStepZ() * 0.5
         );
      double reach = mc.player.blockInteractionRange() + 0.15;
      return mc.player.getEyePosition().distanceToSqr(hitVec) <= reach * reach;
   }

   private BlockPos findBlockToMine(BlockPos target) {
      if (mc.player != null && mc.level != null) {
         Vec3 feet = mc.player.position();
         if (!mc.player.isFallFlying()) {
            BlockPos takeoffObstacle = this.findObstacleAtFeet(feet);
            if (takeoffObstacle != null) {
               return takeoffObstacle;
            }
         }

         Vec3 dir = this.getDirectionToTarget(target);
         if (dir.lengthSqr() < 0.0001) {
            return null;
         }

         dir = dir.normalize();
         double max = this.mineRange.getValue();
         BlockPos currentSpaceBlock = this.findBlockInReach(feet, max);
         if (currentSpaceBlock != null) {
            return currentSpaceBlock;
         }

         Vec3 localRoute = this.findBestDetourWaypoint(feet, dir);
         if (localRoute != null) {
            this.detourWaypoint = localRoute;
            return null;
         }

         Vec3 clearAirWaypoint = this.findClearDetour(feet, dir, max);
         if (clearAirWaypoint != null) {
            this.detourWaypoint = clearAirWaypoint;
            return null;
         }

         for (double d = 0.5; d <= max; d += 0.5) {
            if (!mc.player.isFallFlying() || !this.isElytraPathClear(feet, dir, d)) {
               BlockPos pos = this.findBlockInReach(feet.add(dir.scale(d)), max);
               if (pos != null) {
                  return pos;
               }
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private Vec3 findClearDetour(Vec3 feet, Vec3 dir, double distance) {
      Vec3 forward = feet.add(dir.scale(distance));
      if (this.isRouteClear(feet, dir, distance)) {
         return this.toAimPoint(forward);
      }

      Vec3 side = new Vec3(-dir.z, 0.0, dir.x).normalize();
      Vec3 left = forward.add(side.scale(1.0));
      if (this.isRouteClear(feet.add(side.scale(1.0)), dir, distance)) {
         return this.toAimPoint(left);
      }

      Vec3 right = forward.add(side.scale(-1.0));
      return this.isRouteClear(feet.add(side.scale(-1.0)), dir, distance) ? this.toAimPoint(right) : null;
   }

   private Vec3 findBestDetourWaypoint(Vec3 feet, Vec3 targetDir) {
      Vec3 forward = this.toHorizontalDirection(targetDir);
      if (forward == null) {
         return null;
      }

      Vec3 side = new Vec3(-forward.z, 0.0, forward.x).normalize();
      Vec3[] candidates = new Vec3[]{
         forward,
         this.toHorizontalDirection(forward.add(side)),
         this.toHorizontalDirection(forward.subtract(side)),
         side,
         side.scale(-1.0),
         this.toHorizontalDirection(forward.scale(-1.0).add(side)),
         this.toHorizontalDirection(forward.scale(-1.0).subtract(side))
      };
      Vec3 best = null;
      double bestScore = Double.NEGATIVE_INFINITY;

      for (Vec3 candidate : candidates) {
         if (candidate != null && this.canStepThrough(feet, candidate)) {
            double clearDistance = this.measureClearDistance(feet, candidate, 6.0);
            if (!(clearDistance < 2.5)) {
               double progress = candidate.dot(forward);
               if (!(progress < -0.25)) {
                  double score = clearDistance + progress * 3.0;
                  if (score > bestScore) {
                     bestScore = score;
                     best = candidate;
                  }
               }
            }
         }
      }

      if (best == null) {
         return null;
      }

      double step = Math.min(
         6.0,
         Math.max(
            2.5,
            this.measureClearDistance(feet, best, 6.0) - 0.5
         )
      );
      Vec3 routeFeet = feet.add(best.scale(step));
      return this.toAimPoint(routeFeet);
   }

   private Vec3 toAimPoint(Vec3 feetPos) {
      return mc.player != null && mc.player.isFallFlying()
         ? feetPos.add(0.0, mc.player.getEyeY() - mc.player.getY(), 0.0)
         : new Vec3(feetPos.x, Mth.floor(feetPos.y) + 1.0, feetPos.z);
   }

   private boolean canStepThrough(Vec3 feet, Vec3 dir) {
      if (!this.isPassable(feet.add(dir.scale(1.0)))) {
         return false;
      }

      Vec3 side = new Vec3(-dir.z, 0.0, dir.x).normalize();
      Vec3 leftEntry = feet.add(dir.scale(1.0)).add(side.scale(0.31));
      Vec3 rightEntry = feet.add(dir.scale(1.0)).add(side.scale(-0.31));
      return this.isPassable(leftEntry) && this.isPassable(rightEntry);
   }

   private double measureClearDistance(Vec3 feet, Vec3 dir, double maxDistance) {
      double clear = 0.0;

      for (double d = 0.5;
         d <= maxDistance && this.isPassable(feet.add(dir.scale(d)));
         d += 0.5
      ) {
         clear = d;
      }

      return clear;
   }

   private Vec3 toHorizontalDirection(Vec3 vec) {
      Vec3 horizontal = new Vec3(vec.x, 0.0, vec.z);
      return horizontal.lengthSqr() < 0.0001 ? null : horizontal.normalize();
   }

   private boolean isRouteClear(Vec3 startFeet, Vec3 dir, double distance) {
      if (mc.player != null && mc.player.isFallFlying()) {
         return this.isElytraPathClear(startFeet, dir, distance);
      }

      for (double d = 0.5; d <= distance; d += 0.5) {
         if (!this.isWalkPassable(startFeet.add(dir.scale(d)))) {
            return false;
         }
      }

      return true;
   }

   private boolean isPassable(Vec3 feetPos) {
      return mc.player != null && mc.player.isFallFlying() ? this.isBoxFree(feetPos) : this.isWalkPassable(feetPos);
   }

   private boolean isWalkPassable(Vec3 feetPos) {
      int x = Mth.floor(feetPos.x);
      int minY = Mth.floor(feetPos.y);
      int z = Mth.floor(feetPos.z);

      for (int y = minY; y < minY + 2; y++) {
         if (this.isSolidObstacle(new BlockPos(x, y, z))) {
            return false;
         }
      }

      return true;
   }

   private Vec3 computeFallbackWaypoint(BlockPos target) {
      Vec3 dir = this.getDirectionToTarget(target);
      if (dir.lengthSqr() < 0.0001) {
         dir = mc.player.getViewVector(1.0F);
      }

      dir = new Vec3(dir.x, 0.0, dir.z);
      if (dir.lengthSqr() < 0.0001) {
         return null;
      }

      dir = dir.normalize();
      Vec3 feet = mc.player.position().add(dir.scale(2.0));
      return new Vec3(
         Mth.floor(feet.x) + 0.5,
         Mth.floor(feet.y) + 1.0,
         Mth.floor(feet.z) + 0.5
      );
   }

   private BlockPos findObstacleAtFeet(Vec3 feetPos) {
      int x = Mth.floor(feetPos.x);
      int minY = (int)Math.floor(feetPos.y);
      int maxY = minY + 3 - 1;
      int z = Mth.floor(feetPos.z);
      BlockPos bestPos = null;
      double bestDistanceSq = 1.7976931348623157e+308;

      for (int y = minY; y <= maxY; y++) {
         BlockPos pos = new BlockPos(x, y, z);
         if (this.isReachableObstacle(pos)) {
            double distanceSq = mc.player.getEyePosition().distanceToSqr(pos.getCenter());
            if (distanceSq < bestDistanceSq) {
               bestPos = pos;
               bestDistanceSq = distanceSq;
            }
         }
      }

      return bestPos;
   }

   private Vec3 getDirectionToTarget(BlockPos target) {
      Vec3 aim = this.getWaypoint(target);
      Vec3 from = mc.player.position().add(0.0, 1.0, 0.0);
      Vec3 dir = aim.subtract(from);
      return dir.lengthSqr() > 0.0001 ? dir : mc.player.getViewVector(1.0F);
   }

   private Vec3 getWaypoint(BlockPos target) {
      if (this.detourWaypoint != null) {
         if (!(mc.player.position().distanceToSqr(this.detourWaypoint) <= 4.0)) {
            return this.detourWaypoint;
         }

         this.detourWaypoint = null;
      }

      if (this.mode.is(FastMoveatAi.Mode.path)) {
         Vec3 pathWaypoint = this.getPathWaypoint(target);
         if (pathWaypoint != null) {
            return pathWaypoint;
         }
      }

      return this.computeDirectWaypoint(target);
   }

   private Vec3 computeDirectWaypoint(BlockPos target) {
      Vec3 playerPos = mc.player.position();
      double cruiseY = this.getCruiseY(target);
      double waypointY = this.computeWaypointY(target, playerPos, cruiseY);
      Vec3 targetAir = new Vec3(
         target.getX() + 0.5, waypointY, target.getZ() + 0.5
      );
      double dx = targetAir.x - playerPos.x;
      double dz = targetAir.z - playerPos.z;
      double horizontalSq = dx * dx + dz * dz;
      if (horizontalSq <= 16.0) {
         return target.getCenter().add(0.0, 0.5, 0.0);
      }

      double horizontal = Math.sqrt(horizontalSq);
      double step = Math.min(24.0, horizontal);
      return new Vec3(playerPos.x + dx / horizontal * step, waypointY, playerPos.z + dz / horizontal * step);
   }

   private double computeWaypointY(BlockPos target, Vec3 playerPos, double cruiseY) {
      if (!this.needsCruiseAltitude()) {
         return cruiseY;
      }

      double targetY = target.getY() + 1.5;
      double dx = target.getX() + 0.5 - playerPos.x;
      double dz = target.getZ() + 0.5 - playerPos.z;
      double horizontal = Math.sqrt(dx * dx + dz * dz);
      if (horizontal <= 32.0) {
         return targetY;
      }

      if (horizontal >= 160.0) {
         return cruiseY;
      }

      double t = (horizontal - 32.0) / 128.0;
      return Mth.lerp(t, targetY, cruiseY);
   }

   private Vec3 getPathWaypoint(BlockPos target) {
      if (mc.player != null && mc.level != null) {
         if (!this.isPathModeAvailable()) {
            return null;
         }

         this.aP--;
         if (this.aL == null || !this.aL.equals(target) || this.aP <= 0 || this.aR.isEmpty()) {
            this.recomputePath(target);
         }

         if (this.aR.isEmpty()) {
            return null;
         }

         Vec3 playerPos = mc.player.position();

         while (this.aQ < this.aR.size() - 1 && playerPos.distanceToSqr(this.aR.get(this.aQ)) <= 9.0) {
            this.aQ++;
         }

         int lookahead = Math.min(this.aR.size() - 1, this.aQ + 12);

         for (int i = this.aQ; i <= lookahead; i++) {
            Vec3 waypoint = this.aR.get(i);
            if (playerPos.distanceToSqr(waypoint) > 9.0) {
               return waypoint;
            }
         }

         return this.aR.get(Math.min(this.aR.size() - 1, lookahead));
      } else {
         return null;
      }
   }

   private void recomputePath(BlockPos target) {
   }

   private boolean isPathModeAvailable() {
      if (!this.aK) {
         this.sendMessage("[FastMoveatAi] Path mode is disabled (nether-pathfinder removed), falling back to Client mode.");
         this.aK = true;
      }

      return false;
   }

   private int getPathVersion() {
      return 1;
   }

   private int getDimensionHeight(int dimension) {
      return 256;
   }

   private int clampWorldY(int worldY) {
      return Mth.clamp(worldY, 0, this.aJ - 1);
   }

   private int toWorldY(int pathY) {
      return pathY;
   }

   private BlockPos unpackBlockPos(long packed) {
      int x = unpackSigned(packed >> 38, 26);
      int y = unpackSigned(packed >> 26, 12);
      int z = unpackSigned(packed, 26);
      return new BlockPos(x, this.toWorldY(y), z);
   }

   private static int unpackSigned(long packed, int bits) {
      int shift = 64 - bits;
      return (int)(packed << shift >> shift);
   }

   private Vec3 getWaypointVec(BlockPos pos) {
      double y = pos.getY() + 0.5;
      if (mc.player != null && mc.player.isFallFlying()) {
         y = pos.getY() + (mc.player.getEyeY() - mc.player.getY());
      }

      return new Vec3(pos.getX() + 0.5, y, pos.getZ() + 0.5);
   }

   private void loadPathRegion(BlockPos center, int radius) {
   }

   private void invalidateChunk(BlockPos pos) {
      if (this.aH != 0L) {
         this.aS.remove(packChunkPos(pos.getX() >> 4, pos.getZ() >> 4));
         this.aP = 0;
      }
   }

   private boolean isSolidBlock(BlockPos pos) {
      if (mc.level == null) {
         return true;
      }

      BlockState state = mc.level.getBlockState(pos);
      return !state.isAir() && state.getFluidState().isEmpty() && !state.getCollisionShape(mc.level, pos).isEmpty();
   }

   private static long packChunkPos(int chunkX, int chunkZ) {
      return (long)chunkX << 32 ^ chunkZ & 4294967295L;
   }

   private void resetPath() {
      this.aL = null;
      this.aP = 0;
      this.aQ = 0;
      this.aR.clear();
   }

   private void resetPathfinder() {
      this.aH = 0L;
      this.aI = -1;
      this.aJ = 256;
      this.aS.clear();
      this.resetPath();
   }

   private BlockPos findBlockInReach(Vec3 feetPos, double maxReach) {
      if (mc.player != null && mc.player.isFallFlying()) {
         return this.findElytraBlockInReach(feetPos, maxReach);
      }

      int x = Mth.floor(feetPos.x);
      int minY = (int)Math.floor(feetPos.y);
      int maxY = (int)Math.floor(feetPos.y + 2.0 - 0.01);
      int z = Mth.floor(feetPos.z);
      double maxDistanceSq = (maxReach + 0.75) * (maxReach + 0.75);
      BlockPos bestPos = null;
      double bestDistanceSq = 1.7976931348623157e+308;

      for (int y = minY; y <= maxY; y++) {
         BlockPos pos = new BlockPos(x, y, z);
         if (this.isReachableObstacle(pos)) {
            double distanceSq = mc.player.getEyePosition().distanceToSqr(pos.getCenter());
            if (distanceSq <= maxDistanceSq && distanceSq < bestDistanceSq) {
               bestPos = pos;
               bestDistanceSq = distanceSq;
            }
         }
      }

      return bestPos;
   }

   private BlockPos findElytraBlockInReach(Vec3 feetPos, double maxReach) {
      if (this.isBoxFree(feetPos)) {
         return null;
      }

      AABB box = this.getPlayerBoxAt(feetPos);
      int minX = Mth.floor(box.minX);
      int maxX = Mth.floor(box.maxX - 1e-07);
      int minY = Mth.floor(box.minY);
      int maxY = Mth.floor(box.maxY - 1e-07);
      int minZ = Mth.floor(box.minZ);
      int maxZ = Mth.floor(box.maxZ - 1e-07);
      double maxDistanceSq = (maxReach + 0.75) * (maxReach + 0.75);
      BlockPos bestPos = null;
      double bestDistanceSq = 1.7976931348623157e+308;

      for (int x = minX; x <= maxX; x++) {
         for (int y = minY; y <= maxY; y++) {
            for (int z = minZ; z <= maxZ; z++) {
               BlockPos pos = new BlockPos(x, y, z);
               if (this.isReachableObstacle(pos) && this.collidesWithBox(pos, box)) {
                  double distanceSq = mc.player.getEyePosition().distanceToSqr(pos.getCenter());
                  if (distanceSq <= maxDistanceSq && distanceSq < bestDistanceSq) {
                     bestPos = pos;
                     bestDistanceSq = distanceSq;
                  }
               }
            }
         }
      }

      return bestPos;
   }

   private boolean isElytraPathClear(Vec3 startFeet, Vec3 dir, double distance) {
      Vec3 horizontal = this.toHorizontalDirection(dir);
      if (horizontal == null) {
         return this.isBoxFree(startFeet);
      }

      for (double d = 0.25; d <= distance; d += 0.25) {
         if (!this.isBoxFree(startFeet.add(horizontal.scale(d)))) {
            return false;
         }
      }

      return this.isBoxFree(startFeet.add(horizontal.scale(distance)));
   }

   private boolean isBoxFree(Vec3 feetPos) {
      if (mc.player != null && mc.level != null) {
         AABB box = this.getPlayerBoxAt(feetPos).inflate(-0.02);
         return !mc.level.getBlockCollisions(mc.player, box).iterator().hasNext();
      } else {
         return false;
      }
   }

   private AABB getPlayerBoxAt(Vec3 feetPos) {
      AABB current = mc.player.getBoundingBox();
      return current.move(feetPos.x - mc.player.getX(), feetPos.y - current.minY, feetPos.z - mc.player.getZ());
   }

   private boolean collidesWithBox(BlockPos pos, AABB box) {
      BlockState state = mc.level.getBlockState(pos);
      VoxelShape shape = state.getCollisionShape(mc.level, pos);
      return !shape.isEmpty() && shape.bounds().move(pos).intersects(box);
   }

   private boolean isSolidObstacle(BlockPos pos) {
      BlockState state = mc.level.getBlockState(pos);
      if (!state.isAir() && state.getFluidState().isEmpty()) {
         return state.getDestroySpeed(mc.level, pos) < 0.0F
            ? false
            : !state.getCollisionShape(mc.level, pos).isEmpty() || state.isRedstoneConductor(mc.level, pos);
      } else {
         return false;
      }
   }

   private boolean isReachableObstacle(BlockPos pos) {
      return this.isSolidObstacle(pos) && this.getReachableSide(pos) != null;
   }

   private BlockPos getConfiguredTarget() {
      return new BlockPos(this.targetX.getValueInt(), this.sliderSetting.getValueInt(), this.targetZ.getValueInt());
   }

   private void resetNavigationState() {
      this.navigating = false;
      this.stuckTicks = 0;
      this.pos2 = null;
      this.aM = FastMoveatAi.AxisStage.Z;
      this.aN = 0;
      this.aO = 0;
      this.cruiseYComputed = false;
      this.cachedCruiseY = 0.0;
      this.detourWaypoint = null;
      this.resetPath();
      this.aD = 0;
      this.aE = null;
      this.aF = 0;
      this.aG = false;
      this.emergencyHealing = false;
      this.healCooldownTicks = 0;
   }

   private static String format(BlockPos pos) {
      return "[" + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + "]";
   }

   @Override
   public String flowerConfigClassId() {
      return "FastMoveatAi";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.targetX == setting) {
         return "targetX";
      } else if (this.sliderSetting == setting) {
         return "targetY";
      } else if (this.targetZ == setting) {
         return "targetZ";
      } else if (this.arriveRange == setting) {
         return "arriveRange";
      } else if (this.lowHealth == setting) {
         return "lowHealth";
      } else if (this.mineRange == setting) {
         return "mineRange";
      } else if (this.minDurability == setting) {
         return "minDurability";
      } else if (this.mode == setting) {
         return "mode";
      } else if (this.axisPriority == setting) {
         return "axisPriority";
      } else if (this.autoDisable == setting) {
         return "autoDisable";
      } else if (this.renderPath == setting) {
         return "renderPath";
      } else if (this.pathColor == setting) {
         return "pathColor";
      } else {
         return this.lineWidth == setting ? "lineWidth" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum AxisPriority {
      Z,
      X;
   }

   private enum AxisStage {
      Z,
      X,
      Final;
   }

   public enum Mode {
      Client,
      path;
   }

   public enum StartResult {
      STARTED,
      ARRIVED,
      FAILED;
   }
}
