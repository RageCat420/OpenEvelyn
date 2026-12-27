package Evelyn.client.mod.modules.impl.combat;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.RotationEvent;
import Evelyn.client.api.utils.combat.TargetPriority;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.render.Render3DUtil;
import Evelyn.client.core.impl.RotationManager;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.movement.ElytraFlight;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.enums.SwingSide;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.client.mod.spearfix.SpearFix;
import Evelyn.visual.module.FlowerPortRuntime;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.KineticWeapon;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

public final class SpearAura extends Module {
   private static final int FALLBACK_DELAY_TICKS = 13;
   private static final int FALLBACK_MAX_TICKS = 250;
   private static final float FALLBACK_MIN_REL = 4.6F;
   private static final float FALLBACK_MIN_REACH = 2.0F;
   private static final float FALLBACK_MAX_REACH = 4.5F;
   public static SpearAura INSTANCE;
   public static Entity target;
   public final EnumSetting<SpearAura.Page> page = this.add(new EnumSetting<>("Page", SpearAura.Page.General));
   public final SliderSetting range = this.add(
      new SliderSetting(
         "Range",
         4.0,
         0.1,
         7.0,
         0.1,
         () -> this.page.getValue() == SpearAura.Page.General
      )
   );
   public final SliderSetting targetRange = this.add(
      new SliderSetting(
         "TargetRange",
         6.0,
         0.1,
         14.0,
         0.1,
         () -> this.page.getValue() == SpearAura.Page.General
      )
   );
   public final EnumSetting<SpearAura.AttackMode> attackMode = this.add(
      new EnumSetting<>("AttackMode", SpearAura.AttackMode.Charged, () -> this.page.getValue() == SpearAura.Page.General)
   );
   public final BooleanSetting holdCharge = this.add(
      new BooleanSetting("HoldCharge", true, () -> this.page.getValue() == SpearAura.Page.General && this.attackMode.getValue() == SpearAura.AttackMode.Charged)
   );
   public final BooleanSetting autoCharge = this.add(new BooleanSetting("AutoCharge", false, () -> this.page.getValue() == SpearAura.Page.General));
   public final SliderSetting extraCharge = this.add(
      new SliderSetting(
         "ExtraCharge",
         2.0,
         0.0,
         20.0,
         1.0,
         () -> this.page.getValue() == SpearAura.Page.General && this.attackMode.getValue() == SpearAura.AttackMode.Charged
      )
   );
   public final BooleanSetting maceSwap = this.add(
      new BooleanSetting("MaceSwap", false, () -> this.page.getValue() == SpearAura.Page.General && this.attackMode.getValue() == SpearAura.AttackMode.Normal)
   );
   public final BooleanSetting maceInventory = this.add(
      new BooleanSetting(
         "MaceInventory",
         false,
         () -> this.page.getValue() == SpearAura.Page.General && this.attackMode.getValue() == SpearAura.AttackMode.Normal && this.maceSwap.getValue()
      )
   );
   public final SliderSetting hurtTime = this.add(
      new SliderSetting(
         "HurtTime",
         10.0,
         0.0,
         10.0,
         1.0,
         () -> this.page.getValue() == SpearAura.Page.General
      )
   );
   public final BooleanSetting whileEating = this.add(new BooleanSetting("WhileUsing", false, () -> this.page.getValue() == SpearAura.Page.General));
   public final BooleanSetting playersOnly = this.add(new BooleanSetting("PlayersOnly", true, () -> this.page.getValue() == SpearAura.Page.General));
   public final EnumSetting<SpearAura.TargetMode> targetFilter = this.add(
      new EnumSetting<>("TargetFilter", SpearAura.TargetMode.DISTANCE, () -> this.page.getValue() == SpearAura.Page.General)
   );
   public final SliderSetting chargeDistance = this.add(
      new SliderSetting(
         "ChargeDistance",
         6.0,
         1.0,
         15.0,
         0.5,
         () -> this.page.getValue() == SpearAura.Page.Movement
      )
   );
   public final BooleanSetting straightLine = this.add(new BooleanSetting("StraightLine", true, () -> this.page.getValue() == SpearAura.Page.Movement));
   public final SliderSetting lineDot = this.add(
      new SliderSetting(
         "LineDot",
         0.65,
         0.0,
         1.0,
         0.05,
         () -> this.page.getValue() == SpearAura.Page.Movement && this.straightLine.getValue()
      )
   );
   public final BooleanSetting autoAlign = this.add(
      new BooleanSetting("AutoAlign", true, () -> this.page.getValue() == SpearAura.Page.Movement && this.straightLine.getValue())
   );
   public final BooleanSetting returnAfter = this.add(new BooleanSetting("ReturnAfter", true, () -> this.page.getValue() == SpearAura.Page.Movement));
   public final SliderSetting moveSpeed = this.add(
      new SliderSetting(
         "MoveSpeed",
         0.28,
         0.05,
         1.5,
         0.01,
         () -> this.page.getValue() == SpearAura.Page.Movement
      )
   );
   public final SliderSetting chargeSpeed = this.add(
      new SliderSetting(
         "ChargeSpeed",
         0.55,
         0.1,
         2.0,
         0.01,
         () -> this.page.getValue() == SpearAura.Page.Movement
      )
   );
   public final SliderSetting reachMargin = this.add(
      new SliderSetting(
         "ReachMargin",
         0.35,
         0.0,
         2.0,
         0.05,
         () -> this.page.getValue() == SpearAura.Page.Movement
      )
   );
   public final BooleanSetting elytra = this.add(new BooleanSetting("ElytraFly", true, () -> this.page.getValue() == SpearAura.Page.Movement));
   public final SliderSetting climbSpeed = this.add(
      new SliderSetting(
         "ClimbSpeed",
         0.35,
         0.05,
         1.5,
         0.05,
         () -> this.page.getValue() == SpearAura.Page.Movement && this.elytra.getValue()
      )
   );
   public final SliderSetting diveHeight = this.add(
      new SliderSetting(
         "DiveHeight",
         1.5,
         0.0,
         8.0,
         0.5,
         () -> this.page.getValue() == SpearAura.Page.Movement && this.elytra.getValue()
      )
   );
   public final SliderSetting maxYGap = this.add(
      new SliderSetting(
         "MaxYGap",
         12.0,
         1.0,
         32.0,
         1.0,
         () -> this.page.getValue() == SpearAura.Page.Movement
      )
   );
   public final EnumSetting<SpearAura.FlyMode> flyMode = this.add(
      new EnumSetting<>("FlyMode", SpearAura.FlyMode.Pass, () -> this.page.getValue() == SpearAura.Page.Movement && this.elytra.getValue())
   );
   public final SliderSetting launchDistance = this.add(
      new SliderSetting(
         "LaunchDistance",
         8.0,
         3.0,
         40.0,
         0.5,
         () -> this.page.getValue() == SpearAura.Page.Movement && this.elytra.getValue() && this.flyMode.getValue() == SpearAura.FlyMode.Shuttle
      )
   );
   public final SliderSetting launchRadius = this.add(
      new SliderSetting(
         "LaunchRadius",
         1.5,
         0.5,
         6.0,
         0.5,
         () -> this.page.getValue() == SpearAura.Page.Movement && this.elytra.getValue() && this.flyMode.getValue() == SpearAura.FlyMode.Shuttle
      )
   );
   public final BooleanSetting followTarget = this.add(
      new BooleanSetting(
         "FollowTarget",
         true,
         () -> this.page.getValue() == SpearAura.Page.Movement && this.elytra.getValue() && this.flyMode.getValue() == SpearAura.FlyMode.Shuttle
      )
   );
   public final BooleanSetting alignSpeed = this.add(new BooleanSetting("AlignSpeed", true, () -> this.page.getValue() == SpearAura.Page.Movement));
   public final SliderSetting speedMargin = this.add(
      new SliderSetting(
         "SpeedMargin",
         1.35,
         1.0,
         3.0,
         0.05,
         () -> this.page.getValue() == SpearAura.Page.Movement && this.alignSpeed.getValue()
      )
   );
   public final BooleanSetting avoidBlocks = this.add(new BooleanSetting("AvoidBlocks", true, () -> this.page.getValue() == SpearAura.Page.Movement));
   public final SliderSetting avoidDistance = this.add(
      new SliderSetting(
         "AvoidDistance",
         4.0,
         1.0,
         12.0,
         0.5,
         () -> this.page.getValue() == SpearAura.Page.Movement && this.avoidBlocks.getValue()
      )
   );
   public final SliderSetting avoidAngle = this.add(
      new SliderSetting(
         "AvoidAngle",
         60.0,
         15.0,
         90.0,
         5.0,
         () -> this.page.getValue() == SpearAura.Page.Movement && this.avoidBlocks.getValue()
      )
   );
   public final BooleanSetting rotate = this.add(new BooleanSetting("Rotate", true, () -> this.page.getValue() == SpearAura.Page.Rotate));
   public final EnumSetting<SpearAura.RotateMode> rotateMode = this.add(
      new EnumSetting<>("RotateMode", SpearAura.RotateMode.Silent, () -> this.page.getValue() == SpearAura.Page.Rotate && this.rotate.getValue())
   );
   public final BooleanSetting rotateMoveTarget = this.add(
      new BooleanSetting("RotateMovement", true, () -> this.page.getValue() == SpearAura.Page.Rotate && this.rotate.getValue())
   );
   public final BooleanSetting aimTarget = this.add(
      new BooleanSetting("AimTarget", true, () -> this.page.getValue() == SpearAura.Page.Rotate && this.rotate.getValue())
   );
   public final SliderSetting priority = this.add(
      new SliderSetting(
         "Priority",
         50.0,
         0.0,
         100.0,
         1.0,
         () -> this.page.getValue() == SpearAura.Page.Rotate && this.rotate.getValue()
      )
   );
   public final BooleanSetting targetEsp = this.add(new BooleanSetting("TargetESP", true, () -> this.page.getValue() == SpearAura.Page.Render));
   public final ColorSetting espFill = this.add(
      new ColorSetting("ESPFill", new Color(80, 160, 255, 50), () -> this.page.getValue() == SpearAura.Page.Render && this.targetEsp.getValue())
   );
   public final ColorSetting espOutline = this.add(
      new ColorSetting("ESPOutline", new Color(80, 160, 255, 200), () -> this.page.getValue() == SpearAura.Page.Render && this.targetEsp.getValue())
   );
   private static final float AIM_TOLERANCE = 2.0F;
   private static final int MIN_LEG_TICKS = 4;
   private static final float[] AVOID_STEPS = new float[]{
      12.0F,
      24.0F,
      36.0F,
      48.0F,
      60.0F,
      75.0F,
      90.0F
   };
   private static final double AVOID_SPEED_LOOKAHEAD = 6.0;
   private static final double AVOID_HALF_WIDTH = 0.45;
   private SpearAura.State state = SpearAura.State.IDLE;
   private Vec3 moveAwayGoal = null;
   private Vec3 returnGoal = null;
   private Vec3 chargeAxis = null;
   private Vec3 passDirection = null;
   private int chargeTick = -1;
   private int chargeSlot = -1;
   private int chargeHeldSlot = -1;
   private boolean elytraControl = false;
   private Vec3 shuttleAxis = null;
   private Vec3 shuttleGoal = null;
   private SpearAura.Side shuttleSide = SpearAura.Side.In;
   private int legStartTick = -1;
   private boolean crossed = false;
   private boolean forwardHeld = false;
   private float aimYaw = 0.0F;
   private boolean aimYawSet = false;
   private boolean selfCharging = false;
   private boolean heldAutoCharge = false;
   private Vec3 requestedAim;
   private int requestedAimTick = Integer.MIN_VALUE;

   public SpearAura() {
      super("SpearAura", "Charges enemies with a spear, holding the charge through the pass", Module.Category.Spear);
      this.setChinese("长矛光环");
      INSTANCE = this;
   }

   @Override
   public void onEnable() {
      this.resetState();
   }

   @Override
   public void onDisable() {
      this.resetState();
   }

   @EventListener
   public void onTick(ClientTickEvent event) {
      if (!event.isPost()) {
         this.requestedAim = null;
         if (this.heldAutoCharge
            && (!this.autoCharge.getValue() || mc.screen != null || mc.player == null || !this.chargeHoldIntact() || this.isUsingForeignItem())) {
            this.releaseCharge();
         }

         if (mc.player == null || mc.level == null || mc.getConnection() == null) {
            this.resetState();
         } else if (!this.whileEating.getValue() && this.isUsingForeignItem()) {
            if (this.state != SpearAura.State.IDLE) {
               this.resetState();
            }
         } else if (!this.hasSpear()) {
            this.resetState();
         } else {
            this.updateElytraControl();
            switch (this.state) {
               case IDLE:
                  this.tickIdle();
                  break;
               case MOVING_AWAY:
                  this.tickMovingAway();
                  break;
               case CHARGING:
                  this.tickCharging();
                  break;
               case ATTACKING:
                  this.tickAttacking();
                  break;
               case RETURNING:
                  this.tickReturning();
                  break;
               case SHUTTLE:
                  this.tickShuttle();
            }

            this.maintainHeldCharge();
         }
      }
   }

   private void maintainHeldCharge() {
      if (this.autoCharge.getValue() && mc.screen == null && mc.player != null && mc.gameMode != null && SpearFix.isSpear(mc.player.getMainHandItem())) {
         if ((!mc.player.isUsingItem() || this.selfCharging) && (!this.selfCharging || this.heldAutoCharge)) {
            this.beginCharge(mc.player.getInventory().getSelectedSlot());
            this.heldAutoCharge = this.selfCharging;
         }
      }
   }

   private void updateElytraControl() {
      ElytraFlight elytraFlight = ElytraFlight.INSTANCE;
      boolean elytra2 = this.elytra.getValue()
         && this.flyMode.getValue() == SpearAura.FlyMode.Pass
         && elytraFlight != null
         && elytraFlight.isEnabled()
         && elytraFlight.isFallFlying()
         && (this.state != SpearAura.State.IDLE || target != null && this.isTargetValid(target));
      if (elytra2 != this.elytraControl) {
         if (elytra2) {
            this.elytraControl = true;
         } else {
            this.releaseElytraControl();
         }
      }
   }

   private void releaseElytraControl() {
      ElytraFlight elytraFlight = ElytraFlight.INSTANCE;
      this.elytraControl = false;
   }

   private void tickIdle() {
      target = this.findTarget(this.targetRange.getValue());
      if (target != null) {
         if (this.attackMode.getValue() == SpearAura.AttackMode.Normal) {
            if (this.rotate.getValue() && this.aimTarget.getValue() && this.isInAimRange(target)) {
               this.aimAt(this.getAttackVec(target));
            }

            if (this.canAttack(target) && this.cooldownReady()) {
               this.state = SpearAura.State.ATTACKING;
            }
         } else {
            this.returnGoal = mc.player.position();
            if (this.shuttleMode()) {
               this.beginShuttle();
            } else {
               Vec3 vec = this.horizontalDir(mc.player.position(), target.position());
               if (vec.lengthSqr() < 1e-06) {
                  vec = this.playerFacingHorizontal();
               }

               this.chargeAxis = vec;
               this.moveAwayGoal = this.retreatGoal(vec);
               this.state = SpearAura.State.MOVING_AWAY;
            }
         }
      }
   }

   private void tickMovingAway() {
      if (!this.isTargetValid(target)) {
         this.finishOrReturn();
      } else if (this.moveAwayGoal == null) {
         this.resetState();
      } else {
         this.beginCharge();
         if (this.straightLine.getValue() && this.autoAlign.getValue() && this.chargeAxis != null) {
            this.moveAwayGoal = this.retreatGoal(this.chargeAxis);
         }

         boolean var1 = !this.flying() || Math.abs(mc.player.position().y - this.moveAwayGoal.y) < 1.0;
         if (this.hDist(mc.player.position(), this.moveAwayGoal) < 0.5 && var1 && this.chargeArmed()) {
            this.passDirection = this.horizontalDir(mc.player.position(), target.position());
            if (this.passDirection.lengthSqr() < 1e-06) {
               this.passDirection = this.playerFacingHorizontal();
            }

            this.state = SpearAura.State.CHARGING;
         } else {
            this.applyHorizontalVelocity(this.moveAwayGoal, this.moveSpeed.getValue());
            if (this.rotate.getValue()) {
               this.aimAt(this.getAttackVec(target));
            }
         }
      }
   }

   private void tickCharging() {
      if (!this.isTargetValid(target)) {
         this.finishOrReturn();
      } else if (!this.selfCharging) {
         this.state = SpearAura.State.MOVING_AWAY;
      } else if (this.chargeExpired()) {
         this.startNextPass();
      } else {
         this.beginCharge();
         Vec3 vec = this.getAttackVec(target);
         if (this.rotate.getValue()) {
            this.aimAt(vec);
         }

         double var4;
         double var2;
         if ((var2 = this.eyeDist(target)) <= (var4 = this.minReach() + this.reachMargin.getValue())) {
            Vec3 vec5 = this.passDirection != null ? this.passDirection : this.playerFacingHorizontal();
            if (this.alignSpeed.getValue() && this.flying()) {
               Vec3 vec2 = mc.player.getDeltaMovement();
               if (Math.abs(vec2.y) > 0.1) {
                  vec5 = new Vec3(vec5.x, vec2.y / this.chargeSpeed.getValue(), vec5.z);
               }
            }

            Vec3 vec3 = mc.player.position().add(vec5);
            this.applyHorizontalVelocity(vec3, this.chargeSpeed.getValue());
            mc.player.setSprinting(true);
            if (var2 > var4 * 0.5 && !this.isInFront()) {
               this.startNextPass();
            }
         } else if (var2 > this.maxReach()) {
            if (!this.chargeApproach()) {
               this.applyHorizontalVelocity(this.chargeGoal(), this.chargeSpeed.getValue());
            }

            mc.player.setSprinting(true);
         } else {
            if (this.straightLine.getValue()) {
               Vec3 vec4 = this.horizontalDir(mc.player.position(), target.position());
               if (vec4.x * this.playerFacingHorizontal().x + vec4.z * this.playerFacingHorizontal().z < this.lineDot.getValue()) {
                  return;
               }
            }

            if (!this.chargeApproach()) {
               this.applyHorizontalVelocity(this.chargeGoal(), this.chargeSpeed.getValue());
            }

            mc.player.setSprinting(true);
         }
      }
   }

   private boolean chargeApproach() {
      return this.alignSpeed.getValue() && this.flying() ? this.applyAimedVelocity(target, this.chargeSpeed.getValue()) : false;
   }

   private Vec3 chargeGoal() {
      if (target == null) {
         return mc.player.position();
      }

      if (!this.flying()) {
         return target.position();
      }

      Vec3 vec = this.getAttackVec(target);
      return new Vec3(vec.x, vec.y - mc.player.getEyeHeight(mc.player.getPose()), vec.z);
   }

   private boolean shuttleMode() {
      return this.elytra.getValue() && this.flyMode.getValue() == SpearAura.FlyMode.Shuttle && this.flying();
   }

   private void beginShuttle() {
      Vec3 vec = this.horizontalDir(target.position(), mc.player.position());
      this.shuttleAxis = vec.lengthSqr() < 1e-06 ? this.playerFacingHorizontal() : vec;
      this.shuttleSide = SpearAura.Side.In;
      this.shuttleGoal = this.launchPoint(this.shuttleSide);
      this.crossed = false;
      this.legStartTick = mc.player.tickCount;
      this.state = SpearAura.State.SHUTTLE;
   }

   private Vec3 launchPoint(SpearAura.Side side) {
      Vec3 vec2 = target.position();
      Vec3 vec = this.shuttleAxis.scale(this.legDistance(side));
      return new Vec3(vec2.x + vec.x, vec2.y + this.passHeight(), vec2.z + vec.z);
   }

   private double legDistance(SpearAura.Side side) {
      double reachMarginValue = Math.max(
         this.minReach() + this.reachMargin.getValue(),
         (this.minReach() + Math.min(this.range.getValue(), this.maxReach())) * 0.5
      );
      return side == SpearAura.Side.Out ? Math.max(this.launchDistance.getValue(), reachMarginValue + 2.0) : reachMarginValue;
   }

   private void tickShuttle() {
      if (!this.isTargetValid(target)) {
         this.holdForward(false);
         this.releaseElytraSteering();
         this.finishOrReturn();
      } else if (!this.shuttleMode()) {
         this.resetState();
      } else if (this.shuttleGoal != null && this.shuttleAxis != null) {
         this.beginCharge();
         if (this.followTarget.getValue()) {
            this.shuttleGoal = this.launchPoint(this.shuttleSide);
         }

         if (this.rotate.getValue()) {
            this.aimAt(this.getAttackVec(target));
         }

         this.steerElytra(this.shuttleGoal);
         double var1 = this.eyeDist(target);
         if (this.shuttleSide == SpearAura.Side.In && this.alignSpeed.getValue() && var1 <= this.maxReach() + 2.0) {
            this.applyAimedVelocity(target, this.chargeSpeed.getValue());
         }

         if (var1 <= this.maxReach() && var1 >= this.minReach()) {
            this.crossed = true;
         }

         double var3 = this.legDistance(SpearAura.Side.In);
         double var5 = this.legDistance(SpearAura.Side.Out);
         double launchRadiusValue = Math.min(this.launchRadius.getValue(), (var5 - var3) / 3.0);
         double var9 = this.hDist(mc.player.position(), target.position());
         boolean var11 = this.shuttleSide == SpearAura.Side.Out ? var9 >= var5 - launchRadiusValue : var9 <= var3;
         if (this.shuttleSide == SpearAura.Side.In) {
            if (this.crossed || var11 || this.chargeExpired() || var1 < this.minReach()) {
               this.shuttleSide = SpearAura.Side.Out;
               this.shuttleGoal = this.launchPoint(this.shuttleSide);
               this.legStartTick = mc.player.tickCount;
            }
         } else if (var11 && mc.player.tickCount - this.legStartTick >= 4) {
            if (!this.chargeArmed()) {
               this.holdForward(false);
               return;
            }

            this.shuttleSide = SpearAura.Side.In;
            this.shuttleGoal = this.launchPoint(this.shuttleSide);
            this.crossed = false;
            this.legStartTick = mc.player.tickCount;
         }

         this.holdForward(true);
      } else {
         this.resetState();
      }
   }

   private void holdForward(boolean var1) {
      if (mc.options != null) {
         if (var1) {
            if (!mc.options.keyUse.isDown()) {
               mc.options.keyUse.setDown(true);
               this.forwardHeld = true;
            }
         } else if (this.forwardHeld) {
            mc.options.keyUse.setDown(false);
            this.forwardHeld = false;
         }
      }
   }

   private void steerElytra(Vec3 vec) {
      ElytraFlight elytraFlight = ElytraFlight.INSTANCE;
      Vec3 vec2;
      if (elytraFlight != null
         && !((vec2 = this.horizontalDir(mc.player.position(), vec)).lengthSqr() < 1e-06)
         && this.aimAxisMove()) {
         this.aimYaw = yawOf(vec2);
      }
   }

   private float avoidYaw(float var1) {
      return var1;
   }

   private boolean pathClear(float var1) {
      double var2 = Math.toRadians(var1);
      Vec3 vec = new Vec3(-Math.sin(var2), 0.0, Math.cos(var2));
      Vec3 vec7 = new Vec3(-vec.z, 0.0, vec.x).scale(0.45);
      Vec3 vec3 = mc.player.getDeltaMovement();
      double var7 = Math.sqrt(vec3.x * vec3.x + vec3.z * vec3.z);
      double avoidDistanceValue = this.avoidDistance.getValue() + var7 * 6.0;
      Vec3 vec4 = vec.scale(avoidDistanceValue);
      Vec3 vec8 = mc.player.getEyePosition();
      Vec3 vec6 = new Vec3(vec8.x, mc.player.position().y + 0.3, vec8.z);

      for (Vec3 vec2 : new Vec3[]{vec8, vec6}) {
         for (Vec3 vec5 : new Vec3[]{
            new Vec3(0.0, 0.0, 0.0), vec7, new Vec3(-vec7.x, -vec7.y, -vec7.z)
         }) {
            Vec3 vec9 = vec2.add(vec5);
            if (!this.rayClear(vec9, vec9.add(vec4))) {
               return false;
            }
         }
      }

      return true;
   }

   private boolean rayClear(Vec3 vec2, Vec3 vec) {
      return true;
   }

   private static float yawOf(Vec3 vec) {
      return (float)Math.toDegrees(Math.atan2(-vec.x, vec.z));
   }

   private void releaseElytraSteering() {
   }

   private void startNextPass() {
      if (!this.holdCharge.getValue() || this.chargeExpired()) {
         this.releaseCharge();
         this.beginCharge();
      }

      Vec3 vec;
      this.chargeAxis = (vec = this.horizontalDir(mc.player.position(), target.position())).lengthSqr() < 1e-06
         ? this.playerFacingHorizontal()
         : vec;
      this.moveAwayGoal = this.retreatGoal(this.chargeAxis);
      this.state = SpearAura.State.MOVING_AWAY;
   }

   private void tickAttacking() {
      if (!this.isTargetValid(target)) {
         this.resetState();
      } else {
         if (this.rotate.getValue()) {
            this.aimAt(this.getAttackVec(target));
         }

         if (this.cooldownReady() && (!this.rotate.getValue() || this.isAimedAt(target))) {
            this.doAttack(target);
            this.finishOrReturn();
         }
      }
   }

   private void tickReturning() {
      if (this.returnGoal == null) {
         this.resetState();
      } else {
         Vec3 vec = mc.player.position();
         boolean var2 = this.hDist(vec, this.returnGoal) < 0.4
            && (!this.flying() || Math.abs(vec.y - this.returnGoal.y) < 1.0);
         if (var2) {
            this.resetState();
         } else {
            this.applyHorizontalVelocity(this.returnGoal, this.moveSpeed.getValue());
            if (this.rotate.getValue() && this.rotateMoveTarget.getValue()) {
               this.aimAt(this.returnGoal);
            }
         }
      }
   }

   private void finishOrReturn() {
      this.releaseCharge();
      target = null;
      if (this.returnAfter.getValue() && this.returnGoal != null) {
         this.state = SpearAura.State.RETURNING;
      } else {
         this.resetState();
      }
   }

   private void beginCharge() {
      this.heldAutoCharge = false;
      this.beginCharge(this.findSpearSlot());
   }

   private void beginCharge(int slot) {
      if (mc.gameMode != null && mc.player != null) {
         int var1x = slot;
         if (slot != -1) {
            if (!this.selfCharging) {
               if (mc.player.isUsingItem()) {
                  return;
               }

               this.chargeSlot = mc.player.getInventory().getSelectedSlot();
               InventoryUtil.switchToSlot(var1x);
               mc.options.keyUse.setDown(true);
               mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
               this.selfCharging = mc.player.isUsingItem()
                  && mc.player.getUsedItemHand() == InteractionHand.MAIN_HAND
                  && SpearFix.isSpear(mc.player.getUseItem());
               this.chargeTick = mc.player.tickCount;
               this.chargeHeldSlot = var1x;
            } else if (!this.chargeHoldIntact()) {
               this.releaseCharge();
            } else if (this.chargeExpired()) {
               mc.options.keyUse.setDown(false);
               mc.gameMode.releaseUsingItem(mc.player);
               mc.options.keyUse.setDown(true);
               mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
               this.chargeTick = mc.player.tickCount;
            } else {
               mc.options.keyUse.setDown(true);
               if (!mc.player.isUsingItem()) {
                  mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
                  this.chargeTick = mc.player.tickCount;
               }
            }
         }
      }
   }

   private boolean chargeHoldIntact() {
      return mc.player != null && this.chargeHeldSlot >= 0
         ? mc.player.getInventory().getSelectedSlot() == this.chargeHeldSlot && SpearFix.isSpear(mc.player.getMainHandItem())
         : false;
   }

   private void releaseCharge() {
      this.heldAutoCharge = false;
      if (!this.selfCharging) {
         this.chargeTick = -1;
         this.chargeSlot = -1;
         this.chargeHeldSlot = -1;
      } else {
         mc.options.keyUse.setDown(this.isUseKeyPhysicallyDown());
         if (mc.player != null && mc.gameMode != null) {
            if (mc.player.isUsingItem() && mc.player.getUsedItemHand() == InteractionHand.MAIN_HAND && SpearFix.isSpear(mc.player.getUseItem())) {
               mc.gameMode.releaseUsingItem(mc.player);
            }

            if (this.chargeSlot >= 0 && this.chargeSlot < 9 && this.chargeHoldIntact()) {
               InventoryUtil.switchToSlot(this.chargeSlot);
            }
         }

         this.selfCharging = false;
         this.chargeTick = -1;
         this.chargeSlot = -1;
         this.chargeHeldSlot = -1;
      }
   }

   private boolean isUseKeyPhysicallyDown() {
      if (mc.getWindow() == null) {
         return false;
      } else {
         Key key = InputConstants.getKey(mc.options.keyUse.saveString());
         if (key != InputConstants.UNKNOWN && key.getValue() >= 0) {
            return key.getType() == Type.MOUSE
               ? GLFW.glfwGetMouseButton(mc.getWindow().handle(), key.getValue()) == 1
               : key.getType() == Type.KEYSYM && InputConstants.isKeyDown(mc.getWindow(), key.getValue());
         } else {
            return false;
         }
      }
   }

   private int chargeElapsed() {
      if (this.selfCharging && this.chargeTick >= 0 && mc.player != null) {
         return !mc.player.isUsingItem() ? 0 : mc.player.getTicksUsingItem();
      } else {
         return 0;
      }
   }

   private boolean chargeArmed() {
      int var1 = this.chargeElapsed();
      return var1 >= this.requiredChargeTicks() && var1 <= this.maxChargeTicks();
   }

   private int requiredChargeTicks() {
      KineticWeapon weapon = this.kinetic();
      return (weapon == null ? 13 : weapon.delayTicks()) + this.extraCharge.getValueInt();
   }

   private boolean chargeExpired() {
      return this.selfCharging && this.chargeElapsed() > this.maxChargeTicks();
   }

   private int maxChargeTicks() {
      KineticWeapon weapon = this.kinetic();
      return weapon != null && !weapon.damageConditions().isEmpty() ? Math.max(1, weapon.computeDamageUseDuration()) : 250;
   }

   public double requiredSpeed() {
      KineticWeapon kineticWeapon = this.kinetic();
      return kineticWeapon == null ? 4.599999904632568 : 4.599999904632568;
   }

   private double minReach() {
      Object value = this.attackRange();
      return 2.0;
   }

   private double maxReach() {
      Object value = this.attackRange();
      return 4.5;
   }

   private KineticWeapon kinetic() {
      return (KineticWeapon)this.spearStack().get(DataComponents.KINETIC_WEAPON);
   }

   private Object attackRange() {
      return null;
   }

   private ItemStack spearStack() {
      if (mc.player == null) {
         return ItemStack.EMPTY;
      }

      ItemStack stack = mc.player.getMainHandItem();
      if (SpearFix.isSpear(stack)) {
         return stack;
      }

      int var2 = this.findSpearSlot();
      return var2 == -1 ? ItemStack.EMPTY : mc.player.getInventory().getItem(var2);
   }

   private Vec3 retreatGoal(Vec3 vec) {
      double chargeDistanceValue = Math.max(this.chargeDistance.getValue(), this.maxReach() + 1.0);
      boolean straightLine2 = this.straightLine.getValue() && this.autoAlign.getValue();
      Vec3 vec2 = straightLine2 ? target.position() : mc.player.position();
      Vec3 vec3 = vec2.add(vec.scale(-chargeDistanceValue));
      if (!this.flying()) {
         return vec3;
      }

      double var7 = straightLine2 ? target.position().y : mc.player.position().y;
      return new Vec3(vec3.x, var7 + this.passHeight(), vec3.z);
   }

   private boolean isInFront() {
      Vec3 vec = this.horizontalDir(mc.player.position(), target.position());
      return vec.lengthSqr() > 1e-06
         && vec.x * this.playerFacingHorizontal().x + vec.z * this.playerFacingHorizontal().z > 0.0;
   }

   private boolean sendStab() {
      if (mc.player != null && mc.getConnection() != null) {
         ServerboundPlayerActionPacket serverboundPlayerActionPacket = new ServerboundPlayerActionPacket(Action.STAB, BlockPos.ZERO, Direction.DOWN);
         mc.getConnection().send(serverboundPlayerActionPacket);
         return true;
      } else {
         return false;
      }
   }

   private void doAttack(Entity entity) {
      int var2;
      if (mc.gameMode != null && (var2 = this.findSpearSlot()) != -1) {
         if (!SpearFix.isSpear(mc.player.getMainHandItem())) {
            InventoryUtil.switchToSlot(var2);
         }

         if (!this.maceSwap.getValue()) {
            if (this.sendStab()) {
               EntityUtil.swingHand(InteractionHand.MAIN_HAND, SwingSide.All);
            }
         } else {
            int var3 = mc.player.getInventory().getSelectedSlot();
            int var4 = InventoryUtil.findItem(Items.MACE);
            if (var4 != -1) {
               mc.gameMode.attack(mc.player, entity);
               EntityUtil.swingHand(InteractionHand.MAIN_HAND, SwingSide.All);
               mc.player.getInventory().setSelectedSlot(var3);
            } else {
               mc.gameMode.attack(mc.player, entity);
               EntityUtil.swingHand(InteractionHand.MAIN_HAND, SwingSide.All);
            }

            mc.player.getInventory().setSelectedSlot(var3);
         }
      }
   }

   private void applyHorizontalVelocity(Vec3 vec3, double var2) {
      Vec3 vec = mc.player.position();
      Vec3 vec2 = vec3.subtract(vec);
      double var6 = Math.sqrt(vec2.x * vec2.x + vec2.z * vec2.z);
      double var8 = mc.player.getDeltaMovement().y;
      if (this.aimAxisMove() && var6 >= 0.01) {
         double var22 = Math.toRadians(this.aimYaw);
         double var24 = -Math.sin(var22);
         double var25;
         double var16 = vec2.x * var24 + vec2.z * (var25 = Math.cos(var22)) >= 0.0
            ? 1.0
            : -1.0;
         if (this.flying()) {
            double var18 = vec3.y - vec.y;
            var8 = Math.abs(var18) > 0.25
               ? Math.clamp(var18, -this.climbSpeed.getValue(), this.climbSpeed.getValue())
               : 0.0;
         }

         mc.player.setDeltaMovement(var24 * var2 * var16, var8, var25 * var2 * var16);
      } else {
         if (this.flying()) {
            double var10 = vec3.y - vec.y;
            var8 = Math.abs(var10) > 0.25
               ? Math.clamp(var10, -this.climbSpeed.getValue(), this.climbSpeed.getValue())
               : 0.0;
         }

         if (var6 < 0.01) {
            if (this.flying()) {
               mc.player.setDeltaMovement(0.0, var8, 0.0);
            }
         } else {
            double var20 = vec2.x / var6;
            double var12 = vec2.z / var6;
            float var14 = this.avoidYaw(yawOf(new Vec3(var20, 0.0, var12)));
            double var15 = Math.toRadians(var14);
            var20 = -Math.sin(var15);
            var12 = Math.cos(var15);
            mc.player.setDeltaMovement(var20 * var2, var8, var12 * var2);
         }
      }
   }

   private boolean applyAimedVelocity(Entity entity, double var2) {
      if (entity != null && mc.player != null) {
         Vec3 vec2 = this.getAttackVec(entity).subtract(mc.player.getEyePosition());
         if (vec2.lengthSqr() < 1e-06) {
            return false;
         }

         Vec3 vec = vec2.normalize();
         double speedMarginValue = this.requiredSpeed() / 20.0 * this.speedMargin.getValue();
         double var8 = Math.max(var2, speedMarginValue);
         Vec3 vec4 = new Vec3(vec.x, 0.0, vec.z);
         float var11;
         float var12;
         if (vec4.lengthSqr() > 1e-06 && (var12 = this.avoidYaw(var11 = yawOf(vec4))) != var11) {
            double var13 = Math.toRadians(var12);
            double count = Math.sqrt(vec4.lengthSqr());
            vec = new Vec3(-Math.sin(var13) * count, vec.y, Math.cos(var13) * count).normalize();
         }

         Vec3 vec3 = vec.scale(var8);
         mc.player.setDeltaMovement(vec3.x, vec3.y, vec3.z);
         return true;
      } else {
         return false;
      }
   }

   private boolean flying() {
      if (mc.player == null || mc.player.onGround()) {
         return false;
      }

      if (this.elytraControl) {
         return true;
      }

      ElytraFlight elytraFlight = ElytraFlight.INSTANCE;
      return this.elytra.getValue() && elytraFlight != null && elytraFlight.isEnabled() && elytraFlight.isFallFlying();
   }

   private double passHeight() {
      return this.flying() ? this.diveHeight.getValue() : 0.0;
   }

   private double yGap(Entity entity) {
      return entity != null && mc.player != null ? this.getAttackVec(entity).y - mc.player.getEyePosition().y : 0.0;
   }

   private Vec3 horizontalDir(Vec3 vec2, Vec3 vec3) {
      Vec3 vec = vec3.subtract(vec2);
      double var4 = Math.sqrt(vec.x * vec.x + vec.z * vec.z);
      return var4 < 0.01
         ? new Vec3(0.0, 0.0, 0.0)
         : new Vec3(vec.x / var4, 0.0, vec.z / var4);
   }

   private boolean isInAimRange(Entity entity) {
      return entity != null && mc.player != null ? this.eyeDist(entity) <= Math.max(this.range.getValue(), this.maxReach()) : false;
   }

   private double eyeDist(Entity entity) {
      Vec3 vec = mc.player.getEyePosition();
      AABB box = entity.getBoundingBox();
      double var4 = Math.max(0.0, Math.max(box.minX - vec.x, vec.x - box.maxX));
      double var6 = Math.max(0.0, Math.max(box.minY - vec.y, vec.y - box.maxY));
      double var8 = Math.max(0.0, Math.max(box.minZ - vec.z, vec.z - box.maxZ));
      return Math.sqrt(var4 * var4 + var6 * var6 + var8 * var8);
   }

   private double hDist(Vec3 vec2, Vec3 vec) {
      double var3 = vec2.x - vec.x;
      double var5 = vec2.z - vec.z;
      return Math.sqrt(var3 * var3 + var5 * var5);
   }

   @EventListener
   public void onRotation(RotationEvent event) {
      if (!nullCheck()
         && this.rotate.getValue()
         && this.rotateMode.getValue() == SpearAura.RotateMode.Silent
         && this.requestedAim != null
         && this.requestedAimTick == mc.player.tickCount
         && this.hasSpear()) {
         float[] angle = RotationManager.getRotation(this.requestedAim);
         event.setStableRotation(angle[0], angle[1], 1.0F, this.priority.getValueFloat());
      }
   }

   private void aimAt(Vec3 vec) {
      if (vec != null && mc.player != null) {
         float[] array = RotationManager.getRotation(vec);
         this.aimYaw = array[0];
         this.aimYawSet = true;
         if (this.rotateMode.getValue() == SpearAura.RotateMode.Silent) {
            this.requestedAim = vec;
            this.requestedAimTick = mc.player.tickCount;
         } else {
            mc.player.setYRot(array[0]);
            mc.player.setXRot(array[1]);
         }
      }
   }

   private boolean aimAxisMove() {
      return this.rotate.getValue() && this.aimTarget.getValue() && this.aimYawSet;
   }

   private boolean isAimedAt(Entity entity) {
      if (entity != null && mc.player != null) {
         if (this.rotateMode.getValue() != SpearAura.RotateMode.Silent) {
            return true;
         }

         float[] array = RotationManager.getRotation(this.getAttackVec(entity));
         return Math.abs(Mth.wrapDegrees(array[0] - FlowerClient.ROTATION.rotationYaw)) <= 2.0F
            && Math.abs(array[1] - FlowerClient.ROTATION.rotationPitch) <= 2.0F;
      } else {
         return false;
      }
   }

   private Vec3 playerFacingHorizontal() {
      double rotateModeValue = Math.toRadians(
         this.rotateMode.getValue() != SpearAura.RotateMode.Silent && mc.player != null ? mc.player.getYRot() : FlowerClient.ROTATION.rotationYaw
      );
      return new Vec3(-Math.sin(rotateModeValue), 0.0, Math.cos(rotateModeValue)).normalize();
   }

   private Entity findTarget(double var1) {
      Comparator<Entity> comparator2 = this.targetFilter.getValue() == SpearAura.TargetMode.HEALTH ? Comparator.comparingDouble(entity4 -> {
         double d;
         if (entity4 instanceof LivingEntity var1x) {
            d = var1x.getHealth() + var1x.getAbsorptionAmount();
         } else {
            d = 1.7976931348623157e+308;
         }

         return d;
      }) : Comparator.comparingDouble(entity -> mc.player.distanceToSqr(entity.position()));
      comparator2 = TargetPriority.<Entity>comparator().thenComparing(comparator2);
      Entity entity3 = null;

      for (Entity entity2 : mc.level.entitiesForRendering()) {
         if (this.isEnemy(entity2)
            && !(mc.player.distanceToSqr(entity2.position()) > var1 * var1)
            && (this.flying() && this.alignSpeed.getValue() || !(Math.abs(this.yGap(entity2)) > this.maxYGap.getValue()))
            && (entity3 == null || comparator2.compare(entity2, entity3) < 0)) {
            entity3 = entity2;
         }
      }

      return entity3;
   }

   private boolean isEnemy(Entity entity) {
      if (entity != mc.player) {
         if (entity instanceof LivingEntity && !(entity instanceof LivingEntity)) {
            return !(entity instanceof Player) ? !this.playersOnly.getValue() : true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private boolean isTargetValid(Entity entity) {
      return entity != null && this.isEnemy(entity);
   }

   private boolean canAttack(Entity entity) {
      if (entity == null) {
         return false;
      } else if (this.eyeDist(entity) > Math.min(this.range.getValue(), this.maxReach())) {
         return false;
      } else if (entity instanceof LivingEntity target2 && ((LivingEntity)entity).getArmorValue() > this.hurtTime.getValueInt()) {
         return false;
      } else {
         return this.whileEating.getValue() ? true : !this.isUsingForeignItem();
      }
   }

   private boolean isUsingForeignItem() {
      return mc.player != null
         && mc.player.isUsingItem()
         && (!this.selfCharging || mc.player.getUsedItemHand() != InteractionHand.MAIN_HAND || !SpearFix.isSpear(mc.player.getUseItem()));
   }

   private boolean cooldownReady() {
      return true;
   }

   private Vec3 getAttackVec(Entity entity) {
      AABB box = entity.getBoundingBox();
      Vec3 vec = mc.player.getEyePosition();
      return new Vec3(Math.clamp(vec.x, box.minX, box.maxX), Math.clamp(vec.y, box.minY, box.maxY), Math.clamp(vec.z, box.minZ, box.maxZ));
   }

   private boolean hasSpear() {
      return this.findSpearSlot() != -1;
   }

   private int findSpearSlot() {
      if (mc.player == null) {
         return -1;
      }

      if (SpearFix.isSpear(mc.player.getMainHandItem())) {
         return mc.player.getInventory().getSelectedSlot();
      }

      for (int index = 0; index < 9; index++) {
         if (SpearFix.isSpear(mc.player.getInventory().getItem(index))) {
            return index;
         }
      }

      return -1;
   }

   @Override
   public void onRender3D(PoseStack poseStack) {
      if (target != null && this.targetEsp.getValue()) {
         AABB box = target.getBoundingBox();
         Render3DUtil.drawFill(poseStack, box, this.espFill.getValue());
         Render3DUtil.drawBox(poseStack, box, this.espOutline.getValue(), 1.5F);
      }
   }

   private void resetState() {
      this.requestedAim = null;
      this.requestedAimTick = Integer.MIN_VALUE;
      this.releaseCharge();
      this.releaseElytraControl();
      this.state = SpearAura.State.IDLE;
      target = null;
      this.moveAwayGoal = null;
      this.returnGoal = null;
      this.chargeAxis = null;
      this.passDirection = null;
      this.shuttleAxis = null;
      this.shuttleGoal = null;
      this.shuttleSide = SpearAura.Side.In;
      this.legStartTick = -1;
      this.crossed = false;
      this.holdForward(false);
      this.releaseElytraSteering();
   }

   @Override
   public String flowerConfigClassId() {
      return "SpearAura";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.page == setting) {
         return "page";
      } else if (this.range == setting) {
         return "range";
      } else if (this.targetRange == setting) {
         return "targetRange";
      } else if (this.attackMode == setting) {
         return "attackMode";
      } else if (this.holdCharge == setting) {
         return "holdCharge";
      } else if (this.autoCharge == setting) {
         return "autoCharge";
      } else if (this.extraCharge == setting) {
         return "extraCharge";
      } else if (this.maceSwap == setting) {
         return "maceSwap";
      } else if (this.maceInventory == setting) {
         return "maceInventory";
      } else if (this.hurtTime == setting) {
         return "hurtTime";
      } else if (this.whileEating == setting) {
         return "whileEating";
      } else if (this.playersOnly == setting) {
         return "playersOnly";
      } else if (this.targetFilter == setting) {
         return "targetFilter";
      } else if (this.chargeDistance == setting) {
         return "chargeDistance";
      } else if (this.straightLine == setting) {
         return "straightLine";
      } else if (this.lineDot == setting) {
         return "lineDot";
      } else if (this.autoAlign == setting) {
         return "autoAlign";
      } else if (this.returnAfter == setting) {
         return "returnAfter";
      } else if (this.moveSpeed == setting) {
         return "moveSpeed";
      } else if (this.chargeSpeed == setting) {
         return "chargeSpeed";
      } else if (this.reachMargin == setting) {
         return "reachMargin";
      } else if (this.elytra == setting) {
         return "elytra";
      } else if (this.climbSpeed == setting) {
         return "climbSpeed";
      } else if (this.diveHeight == setting) {
         return "diveHeight";
      } else if (this.maxYGap == setting) {
         return "maxYGap";
      } else if (this.flyMode == setting) {
         return "flyMode";
      } else if (this.launchDistance == setting) {
         return "launchDistance";
      } else if (this.launchRadius == setting) {
         return "launchRadius";
      } else if (this.followTarget == setting) {
         return "followTarget";
      } else if (this.alignSpeed == setting) {
         return "alignSpeed";
      } else if (this.speedMargin == setting) {
         return "speedMargin";
      } else if (this.avoidBlocks == setting) {
         return "avoidBlocks";
      } else if (this.avoidDistance == setting) {
         return "avoidDistance";
      } else if (this.avoidAngle == setting) {
         return "avoidAngle";
      } else if (this.rotate == setting) {
         return "rotate";
      } else if (this.rotateMode == setting) {
         return "rotateMode";
      } else if (this.rotateMoveTarget == setting) {
         return "rotateMoveTarget";
      } else if (this.aimTarget == setting) {
         return "aimTarget";
      } else if (this.priority == setting) {
         return "priority";
      } else if (this.targetEsp == setting) {
         return "targetEsp";
      } else if (this.espFill == setting) {
         return "espFill";
      } else if (this.espOutline == setting) {
         return "espOutline";
      } else if (this.drawn == setting) {
         return "drawn";
      } else {
         return this.getBindSetting() == setting ? "bindSetting" : null;
      }
   }

   @Override
   public LivingEntity evelyn$runtimeTarget() {
      LivingEntity living = FlowerPortRuntime.validTarget(target);
      return living != null ? living : null;
   }

   public enum AttackMode {
      Charged,
      Normal;
   }

   public enum FlyMode {
      Pass,
      Shuttle;
   }

   public enum Page {
      General,
      Movement,
      Rotate,
      Render;
   }

   public enum RotateMode {
      Silent,
      Client;
   }

   private enum Side {
      In,
      Out;
   }

   private enum State {
      IDLE,
      MOVING_AWAY,
      CHARGING,
      ATTACKING,
      RETURNING,
      SHUTTLE;
   }

   public enum TargetMode {
      DISTANCE,
      HEALTH;
   }
}
