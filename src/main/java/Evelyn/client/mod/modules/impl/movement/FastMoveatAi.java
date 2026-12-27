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
   private static final int a = 2;
   private static final int b = 3;
   private static final double c = 24.0;
   private static final double d = 16.0;
   private static final double e = 0.15;
   private static final double f = 1.25;
   private static final double g = 0.65;
   private static final double h = 1.0;
   private static final double i = 2.0;
   private static final double j = 6.0;
   private static final double k = 2.5;
   private static final double l = 1.0;
   private static final double m = -0.25;
   private static final double n = 16.0;
   private static final double o = 80.0;
   private static final double p = 160.0;
   private static final double q = 32.0;
   private static final double r = 0.25;
   private static final double s = 0.02;
   private static final int t = 20;
   private static final int u = 6;
   private static final int v = 2;
   private static final int w = 512;
   private static final int x = 50;
   private static final double y = 9.0;
   private static final int z = 12;
   private static final double A = 4.0;
   private static final int B = 38;
   private static final int C = 26;
   private static final int D = 26;
   private static final int E = 12;
   private static final int F = 6;
   private static final int G = 36;
   private static final int H = 10;
   private static final int I = 8;
   private static final int J = 6;
   private static final double K = 0.05;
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
   private boolean X;
   private int Y;
   private BlockPos pos2;
   private FastMoveatAi.StartResult aa = FastMoveatAi.StartResult.FAILED;
   private boolean ab;
   private boolean ac;
   private int ad;
   private boolean ae;
   private int af = -1;
   private int ag;
   private BlockPos ah;
   private Direction ai;
   private boolean aj;
   private boolean ak;
   private boolean al;
   private double am;
   private Vec3 an;
   private float ao;
   private float ap;
   private boolean aq;
   private boolean ar;
   private boolean as;
   private boolean at;
   private boolean au;
   private boolean av;
   private boolean aw;
   private boolean ax;
   private boolean ay;
   private boolean az;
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
         return this.aa;
      } else {
         return this.a();
      }
   }

   public void stopNavigation() {
      if (this.isOn()) {
         this.disable();
      } else {
         BaritoneUtil.cancelEverything();
         this.g();
         this.u();
         this.x();
         this.t();
         this.L();
      }
   }

   public BlockPos getTarget() {
      return this.K();
   }

   @Override
   public void onEnable() {
      this.a();
   }

   @Override
   public void onDisable() {
      BaritoneUtil.cancelEverything();
      this.J();
      this.b(false);
      this.g();
      this.u();
      this.x();
      this.t();
      this.L();
   }

   @Override
   public void onLogout() {
      this.disable();
   }

   @Override
   public String getInfo() {
      BlockPos target = this.pos2 != null ? this.pos2 : this.K();
      return target.getX() + "," + target.getY() + "," + target.getZ();
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (this.a(true)) {
         BlockPos finalTarget = this.pos2 != null ? this.pos2 : this.K();
         BlockPos target = this.g(finalTarget);
         if (!this.l()) {
            if (!target.equals(finalTarget) && this.f(target)) {
               this.k();
               this.I();
               target = this.g(finalTarget);
            }

            if (this.f(finalTarget)) {
               this.sendMessage("[FastMoveatAi] Arrived at " + format(finalTarget));
               if (this.autoDisable.getValue()) {
                  this.disable();
               } else {
                  BaritoneUtil.cancelEverything();
                  this.g();
                  this.u();
                  this.x();
                  this.t();
                  this.L();
               }
            } else {
               this.z();
               this.A();
               this.d(finalTarget);
               this.D();
               if (!this.i(target)) {
                  this.e(target);
                  if (!this.c()) {
                     this.Y++;
                     if (this.Y >= 20) {
                        this.a(target);
                     }
                  } else {
                     this.Y = 0;
                  }
               }
            }
         }
      }
   }

   private FastMoveatAi.StartResult a() {
      this.L();
      if (!this.a(false)) {
         this.aa = FastMoveatAi.StartResult.FAILED;
         this.disable();
         return FastMoveatAi.StartResult.FAILED;
      }

      BlockPos target = this.K();
      if (this.f(target)) {
         this.sendMessage("[FastMoveatAi] Already at " + format(target));
         this.aa = FastMoveatAi.StartResult.ARRIVED;
         this.disable();
         return FastMoveatAi.StartResult.ARRIVED;
      }

      this.s();
      if (this.mode.is(FastMoveatAi.Mode.path)) {
         this.G();
      }

      this.a(target);
      this.sendMessage("[FastMoveatAi] Pathing to " + this.i() + " " + format(target));
      this.aa = FastMoveatAi.StartResult.STARTED;
      return FastMoveatAi.StartResult.STARTED;
   }

   private void a(BlockPos target) {
      BaritoneUtil.cancelEverything();
      if (ElytraFlight.INSTANCE != null) {
         ElytraFlight.INSTANCE.enable();
      }

      this.b(target);
      this.pos2 = target;
      this.j();
      this.X = true;
      this.Y = 0;
      this.I();
   }

   private double b(BlockPos target) {
      if (!this.al) {
         this.am = this.c(target);
         this.al = true;
      }

      return this.am;
   }

   private double c(BlockPos target) {
      double currentY = mc.player != null
         ? mc.player.getY() + 1.0
         : target.getY() + 1.0;
      if (!this.b()) {
         return currentY;
      }

      double topY = mc.level != null
         ? mc.level.getMaxY() + 1 - 16.0
         : currentY + 80.0;
      double raisedY = currentY + 80.0;
      double targetSafeY = target.getY() + 80.0;
      return Mth.clamp(Math.max(raisedY, targetSafeY), target.getY() + 8.0, topY);
   }

   private boolean b() {
      return mc.level != null && (mc.level.dimension() == Level.OVERWORLD || mc.level.dimension() == Level.END);
   }

   private void d(BlockPos target) {
      this.c(false);
      if (!this.aG) {
         if (ElytraFlight.INSTANCE != null && ElytraFlight.INSTANCE.isOff()) {
            ElytraFlight.INSTANCE.enable();
         }
      }
   }

   private boolean c() {
      return this.X && this.pos2 != null;
   }

   private void e(BlockPos target) {
      if (mc.player != null) {
         Vec3 aim = this.n(target);
         Vec3 eyes = mc.player.getEyePosition();
         Vec3 diff = aim.subtract(eyes);
         double diffXZ = Math.sqrt(diff.x * diff.x + diff.z * diff.z);
         if (diff.lengthSqr() > 0.0001) {
            this.ao = (float)Mth.wrapDegrees(Math.toDegrees(Math.atan2(diff.z, diff.x)) - 90.0);
            double verticalDelta = aim.y - (mc.player.getY() + 1.0);
            if (Math.abs(verticalDelta) <= 0.65) {
               this.ap = 0.0F;
            } else {
               this.ap = (float)Mth.clamp(
                  -Math.toDegrees(Math.atan2(diff.y, diffXZ)), -18.0, 18.0
               );
            }
         } else {
            this.ao = mc.player.getYRot();
            this.ap = 0.0F;
         }

         this.a(aim);
      }
   }

   private void a(Vec3 aim) {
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

      this.a(forward, back, left, right, this.b(aim), this.c(aim));
   }

   private void a(boolean forward, boolean back, boolean left, boolean right, boolean jump, boolean sneak) {
      if (!this.aq) {
         this.ar = mc.options.keyUp.isDown();
         this.as = mc.options.keyDown.isDown();
         this.at = mc.options.keyLeft.isDown();
         this.au = mc.options.keyRight.isDown();
         this.av = mc.options.keyJump.isDown();
         this.aw = mc.options.keyShift.isDown();
         this.aq = true;
      }

      this.ax = forward;
      this.ay = back;
      this.az = left;
      this.aA = right;
      this.aB = jump;
      this.aC = sneak;
      this.d();
   }

   private void d() {
      if (mc.player != null) {
         mc.options.keyUp.setDown(this.ax);
         mc.options.keyDown.setDown(this.ay);
         mc.options.keyLeft.setDown(this.az);
         mc.options.keyRight.setDown(this.aA);
         mc.options.keyJump.setDown(this.aB);
         mc.options.keyShift.setDown(this.aC);
         InputCompatibility.setForwardKey(mc.player.input, this.ax);
         InputCompatibility.setBackwardKey(mc.player.input, this.ay);
         InputCompatibility.setLeftKey(mc.player.input, this.az);
         InputCompatibility.setRightKey(mc.player.input, this.aA);
         InputCompatibility.setForward(mc.player.input, this.a(this.ax, this.ay));
         InputCompatibility.setStrafe(mc.player.input, this.a(this.az, this.aA));
         InputCompatibility.setJumping(mc.player.input, this.aB);
         InputCompatibility.setSneaking(mc.player.input, this.aC);
      }
   }

   private boolean b(Vec3 aim) {
      if (mc.player == null) {
         return false;
      }

      double verticalDelta = aim.y - (mc.player.getY() + 1.0);
      return !mc.player.isFallFlying() ? this.e() : verticalDelta > 1.25;
   }

   private boolean c(Vec3 aim) {
      if (mc.player != null && mc.player.isFallFlying()) {
         double verticalDelta = aim.y - (mc.player.getY() + 1.0);
         return verticalDelta < -1.25;
      } else {
         return false;
      }
   }

   private boolean e() {
      return mc.player != null && mc.level != null ? this.h(mc.player.position()) == null : false;
   }

   private float a(boolean positive, boolean negative) {
      if (positive == negative) {
         return 0.0F;
      } else {
         return positive ? 1.0F : -1.0F;
      }
   }

   private void f() {
      if (mc.player != null) {
         this.a(false, false, false, false, false, false);
      }
   }

   private void g() {
      if (this.aq) {
         mc.options.keyUp.setDown(this.ar);
         mc.options.keyDown.setDown(this.as);
         mc.options.keyLeft.setDown(this.at);
         mc.options.keyRight.setDown(this.au);
         mc.options.keyJump.setDown(this.av);
         mc.options.keyShift.setDown(this.aw);
         if (mc.player != null) {
            InputCompatibility.setForwardKey(mc.player.input, this.ar);
            InputCompatibility.setBackwardKey(mc.player.input, this.as);
            InputCompatibility.setLeftKey(mc.player.input, this.at);
            InputCompatibility.setRightKey(mc.player.input, this.au);
            InputCompatibility.setForward(mc.player.input, this.a(this.ar, this.as));
            InputCompatibility.setStrafe(mc.player.input, this.a(this.at, this.au));
            InputCompatibility.setJumping(mc.player.input, this.av);
            InputCompatibility.setSneaking(mc.player.input, this.aw);
         }

         this.aq = false;
         this.ar = false;
         this.as = false;
         this.at = false;
         this.au = false;
         this.av = false;
         this.aw = false;
         this.ax = false;
         this.ay = false;
         this.az = false;
         this.aA = false;
         this.aB = false;
         this.aC = false;
      }
   }

   @EventListener(priority = -20000)
   public void onKeyboardInput(KeyboardInputEvent event) {
      if (this.aq && !nullCheck()) {
         this.d();
      }
   }

   @EventListener(priority = -20000)
   public void onRotate(UpdateRotateEvent event) {
      if (this.aq && !nullCheck()) {
         event.setYaw(this.ao);
         event.setPitch(this.ap);
      }
   }

   @EventListener(priority = 999999)
   public void onClickBlock(ClickBlockEvent event) {
      if (this.p()) {
         event.cancel();
         this.q();
      }
   }

   @EventListener(priority = 999999)
   public void onPacketSend(PacketEvent.Send event) {
      if (this.p()) {
         if (event.getPacket() instanceof ServerboundPlayerActionPacket packet) {
            Action action = packet.getAction();
            if (action == Action.START_DESTROY_BLOCK || action == Action.STOP_DESTROY_BLOCK) {
               this.q();
               event.cancel();
            }
         }
      }
   }

   @Override
   public void onRender3D(PoseStack matrixStack) {
      if (this.renderPath.getValue() && !nullCheck()) {
         BlockPos target = this.pos2 != null ? this.pos2 : this.K();
         Color color = this.pathColor.getValue();
         float width = this.lineWidth.getValueFloat();
         Vec3 start = mc.player.position().add(0.0, 0.2, 0.0);
         Vec3 waypoint = this.n(target);
         if (this.mode.is(FastMoveatAi.Mode.path) && this.aR.size() > 1) {
            Vec3 last = start;

            for (int i = Math.max(0, this.aQ); i < this.aR.size(); i++) {
               Vec3 point = this.aR.get(i);
               this.a(last, point, color, width);
               last = point;
            }
         } else {
            this.a(start, waypoint, color, width);
            this.a(waypoint, target.getCenter(), color, width);
         }
      }
   }

   private void a(Vec3 start, Vec3 end, Color color, float width) {
      Render3DUtil.drawLine(start.x, start.y, start.z, end.x, end.y, end.z, color, width);
   }

   private boolean a(boolean disableOnFailure) {
      if (nullCheck()) {
         return false;
      }

      if (!this.h()) {
         this.sendMessage("[FastMoveatAi] This module only runs in the Overworld, Nether or End.");
         if (disableOnFailure) {
            this.disable();
         }

         return false;
      } else {
         return true;
      }
   }

   private boolean h() {
      return mc.level.dimension() == Level.OVERWORLD || mc.level.dimension() == Level.NETHER || mc.level.dimension() == Level.END;
   }

   private String i() {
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

   private boolean f(BlockPos target) {
      if (mc.player == null) {
         return false;
      }

      Vec3 center = Vec3.atCenterOf(target);
      return mc.player.position().distanceToSqr(center) <= this.arriveRange.getValue() * this.arriveRange.getValue();
   }

   private BlockPos g(BlockPos finalTarget) {
      if (mc.player == null) {
         return finalTarget;
      } else {
         this.h(finalTarget);
         if (this.aM == FastMoveatAi.AxisStage.Z) {
            return new BlockPos(this.aN, finalTarget.getY(), finalTarget.getZ());
         } else {
            return this.aM == FastMoveatAi.AxisStage.X ? new BlockPos(finalTarget.getX(), finalTarget.getY(), this.aO) : finalTarget;
         }
      }
   }

   private void j() {
      this.aM = this.axisPriority.is(FastMoveatAi.AxisPriority.X) ? FastMoveatAi.AxisStage.X : FastMoveatAi.AxisStage.Z;
      if (mc.player != null) {
         this.aN = mc.player.getBlockX();
         this.aO = mc.player.getBlockZ();
      }
   }

   private void h(BlockPos finalTarget) {
      if (mc.player != null) {
         if (this.aM == FastMoveatAi.AxisStage.Z && this.a(mc.player.getZ(), finalTarget.getZ())) {
            this.aM = FastMoveatAi.AxisStage.Final;
            this.I();
         } else if (this.aM == FastMoveatAi.AxisStage.X && this.a(mc.player.getX(), finalTarget.getX())) {
            this.aM = FastMoveatAi.AxisStage.Final;
            this.I();
         }
      }
   }

   private void k() {
      if (this.aM != FastMoveatAi.AxisStage.Final) {
         this.aM = FastMoveatAi.AxisStage.Final;
      }
   }

   private boolean a(double current, int target) {
      double targetCenter = target + 0.5;
      return Math.abs(current - targetCenter) <= Math.max(4.0, this.arriveRange.getValue());
   }

   private boolean l() {
      if (mc.player != null && mc.gameMode != null) {
         boolean low = mc.player.getHealth() + mc.player.getAbsorptionAmount() <= this.lowHealth.getValue();
         boolean lava = (mc.player.isInLava() || mc.player.isOnFire()) && !mc.player.hasEffect(MobEffects.FIRE_RESISTANCE);
         boolean shouldEat = low || lava;
         if (shouldEat) {
            this.ac = true;
            this.ad = 8;
            this.f();
            this.q();
            if (!this.r()) {
               return true;
            }

            if (!this.ab) {
               this.m();
            }

            this.n();
            this.o();
            return true;
         } else {
            if (this.ab || this.ac) {
               this.b(true);
            }

            if (this.ad > 0) {
               this.ad--;
            }

            return false;
         }
      } else {
         return false;
      }
   }

   private void m() {
      this.ae = mc.options.keyUse.isDown();
      this.af = mc.player.getInventory().getSelectedSlot();
      this.ag = 0;
      this.ab = true;
   }

   private boolean n() {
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

   private void o() {
      this.ag++;
      this.q();
      if (!this.n()) {
         mc.options.keyUse.setDown(false);
      } else {
         mc.options.keyUse.setDown(true);
         InteractionHand hand = mc.player.getOffhandItem().is(Items.ENCHANTED_GOLDEN_APPLE) ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
         if (!mc.player.isUsingItem()) {
            mc.gameMode.useItem(mc.player, hand);
         }

         boolean fireResReady = mc.player.hasEffect(MobEffects.FIRE_RESISTANCE);
         boolean absorptionReady = mc.player.hasEffect(MobEffects.ABSORPTION);
         if (this.ag > 80 || this.ag > 24 && (fireResReady || absorptionReady)) {
            this.b(true);
         }
      }
   }

   private void b(boolean restoreSlot) {
      if (this.ab || this.ac) {
         if (this.ab && !this.ae) {
            mc.options.keyUse.setDown(false);
         }

         if (this.ab && restoreSlot && this.af >= 0 && mc.player != null && mc.player.getInventory().getSelectedSlot() != this.af) {
            InventoryUtil.switchToSlot(this.af);
         }

         this.ab = false;
         this.ac = false;
         this.ad = 0;
         this.ae = false;
         this.af = -1;
         this.ag = 0;
      }
   }

   private boolean p() {
      return this.ac || this.ab || this.ad > 0;
   }

   private void q() {
      if (mc.player != null) {
         mc.options.keyAttack.setDown(false);
         this.f();
         BlockPos abortPos = this.ah;
         Direction abortSide = this.ai;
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

         this.v();
      }
   }

   private boolean r() {
      return mc.player.getOffhandItem().is(Items.ENCHANTED_GOLDEN_APPLE)
         || mc.player.getMainHandItem().is(Items.ENCHANTED_GOLDEN_APPLE)
         || InventoryUtil.findItem(Items.ENCHANTED_GOLDEN_APPLE) != -1
         || InventoryUtil.findItemInventorySlot(Items.ENCHANTED_GOLDEN_APPLE) != -1;
   }

   private void s() {
      if (SpeedMine.INSTANCE != null && SpeedMine.INSTANCE.isOn()) {
         this.ak = true;
         SpeedMine.INSTANCE.disable();
      }
   }

   private void t() {
      if (this.ak && SpeedMine.INSTANCE != null && SpeedMine.INSTANCE.isOff()) {
         SpeedMine.INSTANCE.enable();
      }

      this.ak = false;
   }

   private boolean i(BlockPos target) {
      if (this.an != null) {
         return false;
      }

      BlockPos pos = this.k(target);
      if (pos == null) {
         if (this.ah != null) {
            this.an = this.l(target);
         }

         this.u();
         this.x();
         return false;
      } else {
         if (mc.player.isFallFlying() && !this.B()) {
            this.u();
            return false;
         }

         if (this.C()) {
            return true;
         }

         this.c(true);
         this.f();
         mc.options.keyAttack.setDown(false);
         Direction side = this.j(pos);
         if (side == null) {
            this.u();
            this.x();
            return false;
         }

         if (pos.equals(this.ah) && this.aj) {
            if (!this.u(pos)) {
               this.s(pos);
               this.v();
               return true;
            } else if (this.ai != side) {
               this.a(pos, side);
               return true;
            } else {
               mc.gameMode.continueDestroyBlock(pos, side);
               mc.player.swing(InteractionHand.MAIN_HAND);
               return true;
            }
         } else {
            if (this.ah != null) {
               this.w();
            }

            this.ah = pos;
            this.ai = side;
            this.aj = true;
            mc.gameMode.startDestroyBlock(pos, side);
            mc.gameMode.continueDestroyBlock(pos, side);
            mc.player.swing(InteractionHand.MAIN_HAND);
            return true;
         }
      }
   }

   private void u() {
      mc.options.keyAttack.setDown(false);
      if (this.ah != null) {
         this.w();
      }

      this.v();
   }

   private void v() {
      mc.options.keyAttack.setDown(false);
      this.ah = null;
      this.ai = null;
      this.aj = false;
   }

   private void a(BlockPos pos, Direction side) {
      this.w();
      this.ah = pos;
      this.ai = side;
      this.aj = true;
      mc.gameMode.startDestroyBlock(pos, side);
      mc.gameMode.continueDestroyBlock(pos, side);
      mc.player.swing(InteractionHand.MAIN_HAND);
   }

   private void w() {
      if (this.ah != null && this.ai != null) {
         if (mc.gameMode != null) {
            mc.gameMode.stopDestroyBlock();
         }

         if (mc.getConnection() != null) {
            mc.getConnection().send(new ServerboundPlayerActionPacket(Action.ABORT_DESTROY_BLOCK, this.ah, this.ai));
         }
      }
   }

   private void c(boolean mining) {
      if (mc.player != null && mc.level != null) {
         boolean hasFooting = this.y();
         if (this.aG) {
            if (!hasFooting) {
               this.x();
            }
         } else {
            if (mining && hasFooting && ElytraFlight.INSTANCE != null && ElytraFlight.INSTANCE.isOn()) {
               this.b(this.pos2 != null ? this.pos2 : this.K());
               ElytraFlight.INSTANCE.disable();
               this.aG = true;
            }
         }
      }
   }

   private void x() {
      if (this.aG) {
         if (ElytraFlight.INSTANCE != null && ElytraFlight.INSTANCE.isOff()) {
            ElytraFlight.INSTANCE.enable();
         }

         this.aG = false;
      }
   }

   private boolean y() {
      if (mc.player != null && mc.level != null) {
         double y = mc.player.getBoundingBox().minY - 0.08;
         double minX = mc.player.getBoundingBox().minX + 0.05;
         double maxX = mc.player.getBoundingBox().maxX - 0.05;
         double minZ = mc.player.getBoundingBox().minZ + 0.05;
         double maxZ = mc.player.getBoundingBox().maxZ - 0.05;
         return this.a(minX, y, minZ)
            || this.a(minX, y, maxZ)
            || this.a(maxX, y, minZ)
            || this.a(maxX, y, maxZ)
            || this.a(mc.player.getX(), y, mc.player.getZ());
      } else {
         return false;
      }
   }

   private boolean a(double x, double y, double z) {
      BlockPos pos = new BlockPos(Mth.floor(x), Mth.floor(y), Mth.floor(z));
      BlockState state = mc.level.getBlockState(pos);
      return !state.isAir() && state.getFluidState().isEmpty() && !state.getCollisionShape(mc.level, pos).isEmpty();
   }

   private void z() {
      if (this.aD > 0) {
         this.aD--;
      }
   }

   private void A() {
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

   private boolean B() {
      return this.aF >= 6;
   }

   private boolean C() {
      if (mc.player != null && mc.gameMode != null && this.aD <= 0) {
         ItemStack current = mc.player.getMainHandItem();
         if (current.getItem().builtInRegistryHolder().is(ItemTags.PICKAXES) && !this.b(current)) {
            return false;
         }

         int bestSlot = this.E();
         if (bestSlot != -1 && bestSlot != mc.player.getInventory().getSelectedSlot()) {
            this.u();
            if (bestSlot < 9) {
               InventoryUtil.switchToSlot(bestSlot);
            } else {
               if (!EntityUtil.inInventory()) {
                  return false;
               }

               InventoryUtil.inventorySwap(this.a(bestSlot), mc.player.getInventory().getSelectedSlot());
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

   private boolean D() {
      if (mc.player != null && mc.gameMode != null && this.aD <= 0 && EntityUtil.inInventory()) {
         ItemStack chestStack = InventoryView.armor(mc.player.getInventory()).get(2);
         if (this.a(chestStack)) {
            return false;
         }

         int bestSlot = this.F();
         if (bestSlot == -1) {
            return false;
         }

         int syncId = mc.player.containerMenu.containerId;
         if (bestSlot < 9) {
            mc.gameMode.handleContainerInput(syncId, 6, bestSlot, ContainerInput.SWAP, mc.player);
         } else {
            int screenSlot = this.a(bestSlot);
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

   private int E() {
      int bestSlot = -1;
      int bestDurability = -1;

      for (int slot = 0; slot < 36; slot++) {
         ItemStack stack = mc.player.getInventory().getItem(slot);
         if (stack.getItem().builtInRegistryHolder().is(ItemTags.PICKAXES) && !this.b(stack)) {
            int durability = this.d(stack);
            if (durability > bestDurability) {
               bestDurability = durability;
               bestSlot = slot;
            }
         }
      }

      return bestSlot;
   }

   private int F() {
      int bestSlot = -1;
      int bestDurability = -1;

      for (int slot = 0; slot < 36; slot++) {
         ItemStack stack = mc.player.getInventory().getItem(slot);
         if (this.a(stack)) {
            int durability = this.d(stack);
            if (durability > bestDurability) {
               bestDurability = durability;
               bestSlot = slot;
            }
         }
      }

      return bestSlot;
   }

   private boolean a(ItemStack stack) {
      return !stack.isEmpty() && stack.getItem() == Items.ELYTRA && InventoryView.isFlyEnabled(stack) && !this.b(stack);
   }

   private boolean b(ItemStack stack) {
      return stack.isDamageableItem() && this.c(stack) <= this.minDurability.getValueInt();
   }

   private int c(ItemStack stack) {
      if (!stack.isDamageableItem()) {
         return 100;
      }

      int maxDamage = stack.getMaxDamage();
      return maxDamage <= 0 ? 100 : Math.max(0, maxDamage - stack.getDamageValue()) * 100 / maxDamage;
   }

   private int d(ItemStack stack) {
      return !stack.isDamageableItem() ? Integer.MAX_VALUE : Math.max(0, stack.getMaxDamage() - stack.getDamageValue());
   }

   private int a(int inventorySlot) {
      return inventorySlot < 9 ? inventorySlot + 36 : inventorySlot;
   }

   private Direction j(BlockPos pos) {
      Direction side = BlockUtil.getClickSideStrict(pos);
      if (side == null) {
         return null;
      } else {
         return this.b(pos, side) ? side : null;
      }
   }

   private boolean b(BlockPos pos, Direction side) {
      Vec3 hitVec = pos.getCenter()
         .add(
            side.getStepX() * 0.5,
            side.getStepY() * 0.5,
            side.getStepZ() * 0.5
         );
      double reach = mc.player.blockInteractionRange() + 0.15;
      return mc.player.getEyePosition().distanceToSqr(hitVec) <= reach * reach;
   }

   private BlockPos k(BlockPos target) {
      if (mc.player != null && mc.level != null) {
         Vec3 feet = mc.player.position();
         if (!mc.player.isFallFlying()) {
            BlockPos takeoffObstacle = this.h(feet);
            if (takeoffObstacle != null) {
               return takeoffObstacle;
            }
         }

         Vec3 dir = this.m(target);
         if (dir.lengthSqr() < 0.0001) {
            return null;
         }

         dir = dir.normalize();
         double max = this.mineRange.getValue();
         BlockPos currentSpaceBlock = this.a(feet, max);
         if (currentSpaceBlock != null) {
            return currentSpaceBlock;
         }

         Vec3 localRoute = this.a(feet, dir);
         if (localRoute != null) {
            this.an = localRoute;
            return null;
         }

         Vec3 clearAirWaypoint = this.a(feet, dir, max);
         if (clearAirWaypoint != null) {
            this.an = clearAirWaypoint;
            return null;
         }

         for (double d = 0.5; d <= max; d += 0.5) {
            if (!mc.player.isFallFlying() || !this.d(feet, dir, d)) {
               BlockPos pos = this.a(feet.add(dir.scale(d)), max);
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

   private Vec3 a(Vec3 feet, Vec3 dir, double distance) {
      Vec3 forward = feet.add(dir.scale(distance));
      if (this.c(feet, dir, distance)) {
         return this.d(forward);
      }

      Vec3 side = new Vec3(-dir.z, 0.0, dir.x).normalize();
      Vec3 left = forward.add(side.scale(1.0));
      if (this.c(feet.add(side.scale(1.0)), dir, distance)) {
         return this.d(left);
      }

      Vec3 right = forward.add(side.scale(-1.0));
      return this.c(feet.add(side.scale(-1.0)), dir, distance) ? this.d(right) : null;
   }

   private Vec3 a(Vec3 feet, Vec3 targetDir) {
      Vec3 forward = this.e(targetDir);
      if (forward == null) {
         return null;
      }

      Vec3 side = new Vec3(-forward.z, 0.0, forward.x).normalize();
      Vec3[] candidates = new Vec3[]{
         forward,
         this.e(forward.add(side)),
         this.e(forward.subtract(side)),
         side,
         side.scale(-1.0),
         this.e(forward.scale(-1.0).add(side)),
         this.e(forward.scale(-1.0).subtract(side))
      };
      Vec3 best = null;
      double bestScore = Double.NEGATIVE_INFINITY;

      for (Vec3 candidate : candidates) {
         if (candidate != null && this.b(feet, candidate)) {
            double clearDistance = this.b(feet, candidate, 6.0);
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
            this.b(feet, best, 6.0) - 0.5
         )
      );
      Vec3 routeFeet = feet.add(best.scale(step));
      return this.d(routeFeet);
   }

   private Vec3 d(Vec3 feetPos) {
      return mc.player != null && mc.player.isFallFlying()
         ? feetPos.add(0.0, mc.player.getEyeY() - mc.player.getY(), 0.0)
         : new Vec3(feetPos.x, Mth.floor(feetPos.y) + 1.0, feetPos.z);
   }

   private boolean b(Vec3 feet, Vec3 dir) {
      if (!this.f(feet.add(dir.scale(1.0)))) {
         return false;
      }

      Vec3 side = new Vec3(-dir.z, 0.0, dir.x).normalize();
      Vec3 leftEntry = feet.add(dir.scale(1.0)).add(side.scale(0.31));
      Vec3 rightEntry = feet.add(dir.scale(1.0)).add(side.scale(-0.31));
      return this.f(leftEntry) && this.f(rightEntry);
   }

   private double b(Vec3 feet, Vec3 dir, double maxDistance) {
      double clear = 0.0;

      for (double d = 0.5;
         d <= maxDistance && this.f(feet.add(dir.scale(d)));
         d += 0.5
      ) {
         clear = d;
      }

      return clear;
   }

   private Vec3 e(Vec3 vec) {
      Vec3 horizontal = new Vec3(vec.x, 0.0, vec.z);
      return horizontal.lengthSqr() < 0.0001 ? null : horizontal.normalize();
   }

   private boolean c(Vec3 startFeet, Vec3 dir, double distance) {
      if (mc.player != null && mc.player.isFallFlying()) {
         return this.d(startFeet, dir, distance);
      }

      for (double d = 0.5; d <= distance; d += 0.5) {
         if (!this.g(startFeet.add(dir.scale(d)))) {
            return false;
         }
      }

      return true;
   }

   private boolean f(Vec3 feetPos) {
      return mc.player != null && mc.player.isFallFlying() ? this.i(feetPos) : this.g(feetPos);
   }

   private boolean g(Vec3 feetPos) {
      int x = Mth.floor(feetPos.x);
      int minY = Mth.floor(feetPos.y);
      int z = Mth.floor(feetPos.z);

      for (int y = minY; y < minY + 2; y++) {
         if (this.u(new BlockPos(x, y, z))) {
            return false;
         }
      }

      return true;
   }

   private Vec3 l(BlockPos target) {
      Vec3 dir = this.m(target);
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

   private BlockPos h(Vec3 feetPos) {
      int x = Mth.floor(feetPos.x);
      int minY = (int)Math.floor(feetPos.y);
      int maxY = minY + 3 - 1;
      int z = Mth.floor(feetPos.z);
      BlockPos bestPos = null;
      double bestDistanceSq = 1.7976931348623157e+308;

      for (int y = minY; y <= maxY; y++) {
         BlockPos pos = new BlockPos(x, y, z);
         if (this.v(pos)) {
            double distanceSq = mc.player.getEyePosition().distanceToSqr(pos.getCenter());
            if (distanceSq < bestDistanceSq) {
               bestPos = pos;
               bestDistanceSq = distanceSq;
            }
         }
      }

      return bestPos;
   }

   private Vec3 m(BlockPos target) {
      Vec3 aim = this.n(target);
      Vec3 from = mc.player.position().add(0.0, 1.0, 0.0);
      Vec3 dir = aim.subtract(from);
      return dir.lengthSqr() > 0.0001 ? dir : mc.player.getViewVector(1.0F);
   }

   private Vec3 n(BlockPos target) {
      if (this.an != null) {
         if (!(mc.player.position().distanceToSqr(this.an) <= 4.0)) {
            return this.an;
         }

         this.an = null;
      }

      if (this.mode.is(FastMoveatAi.Mode.path)) {
         Vec3 pathWaypoint = this.p(target);
         if (pathWaypoint != null) {
            return pathWaypoint;
         }
      }

      return this.o(target);
   }

   private Vec3 o(BlockPos target) {
      Vec3 playerPos = mc.player.position();
      double cruiseY = this.b(target);
      double waypointY = this.a(target, playerPos, cruiseY);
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

   private double a(BlockPos target, Vec3 playerPos, double cruiseY) {
      if (!this.b()) {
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

   private Vec3 p(BlockPos target) {
      if (mc.player != null && mc.level != null) {
         if (!this.G()) {
            return null;
         }

         this.aP--;
         if (this.aL == null || !this.aL.equals(target) || this.aP <= 0 || this.aR.isEmpty()) {
            this.q(target);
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

   private void q(BlockPos target) {
   }

   private boolean G() {
      if (!this.aK) {
         this.sendMessage("[FastMoveatAi] Path mode is disabled (nether-pathfinder removed), falling back to Client mode.");
         this.aK = true;
      }

      return false;
   }

   private int H() {
      return 1;
   }

   private int b(int dimension) {
      return 256;
   }

   private int c(int worldY) {
      return Mth.clamp(worldY, 0, this.aJ - 1);
   }

   private int d(int pathY) {
      return pathY;
   }

   private BlockPos a(long packed) {
      int x = a(packed >> 38, 26);
      int y = a(packed >> 26, 12);
      int z = a(packed, 26);
      return new BlockPos(x, this.d(y), z);
   }

   private static int a(long value, int bits) {
      int shift = 64 - bits;
      return (int)(value << shift >> shift);
   }

   private Vec3 r(BlockPos pos) {
      double y = pos.getY() + 0.5;
      if (mc.player != null && mc.player.isFallFlying()) {
         y = pos.getY() + (mc.player.getEyeY() - mc.player.getY());
      }

      return new Vec3(pos.getX() + 0.5, y, pos.getZ() + 0.5);
   }

   private void a(BlockPos center, int radius) {
   }

   private void s(BlockPos pos) {
      if (this.aH != 0L) {
         this.aS.remove(a(pos.getX() >> 4, pos.getZ() >> 4));
         this.aP = 0;
      }
   }

   private boolean t(BlockPos pos) {
      if (mc.level == null) {
         return true;
      }

      BlockState state = mc.level.getBlockState(pos);
      return !state.isAir() && state.getFluidState().isEmpty() && !state.getCollisionShape(mc.level, pos).isEmpty();
   }

   private static long a(int chunkX, int chunkZ) {
      return (long)chunkX << 32 ^ chunkZ & 4294967295L;
   }

   private void I() {
      this.aL = null;
      this.aP = 0;
      this.aQ = 0;
      this.aR.clear();
   }

   private void J() {
      this.aH = 0L;
      this.aI = -1;
      this.aJ = 256;
      this.aS.clear();
      this.I();
   }

   private BlockPos a(Vec3 feetPos, double maxReach) {
      if (mc.player != null && mc.player.isFallFlying()) {
         return this.b(feetPos, maxReach);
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
         if (this.v(pos)) {
            double distanceSq = mc.player.getEyePosition().distanceToSqr(pos.getCenter());
            if (distanceSq <= maxDistanceSq && distanceSq < bestDistanceSq) {
               bestPos = pos;
               bestDistanceSq = distanceSq;
            }
         }
      }

      return bestPos;
   }

   private BlockPos b(Vec3 feetPos, double maxReach) {
      if (this.i(feetPos)) {
         return null;
      }

      AABB box = this.j(feetPos);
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
               if (this.v(pos) && this.a(pos, box)) {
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

   private boolean d(Vec3 startFeet, Vec3 dir, double distance) {
      Vec3 horizontal = this.e(dir);
      if (horizontal == null) {
         return this.i(startFeet);
      }

      for (double d = 0.25; d <= distance; d += 0.25) {
         if (!this.i(startFeet.add(horizontal.scale(d)))) {
            return false;
         }
      }

      return this.i(startFeet.add(horizontal.scale(distance)));
   }

   private boolean i(Vec3 feetPos) {
      if (mc.player != null && mc.level != null) {
         AABB box = this.j(feetPos).inflate(-0.02);
         return !mc.level.getBlockCollisions(mc.player, box).iterator().hasNext();
      } else {
         return false;
      }
   }

   private AABB j(Vec3 feetPos) {
      AABB current = mc.player.getBoundingBox();
      return current.move(feetPos.x - mc.player.getX(), feetPos.y - current.minY, feetPos.z - mc.player.getZ());
   }

   private boolean a(BlockPos pos, AABB box) {
      BlockState state = mc.level.getBlockState(pos);
      VoxelShape shape = state.getCollisionShape(mc.level, pos);
      return !shape.isEmpty() && shape.bounds().move(pos).intersects(box);
   }

   private boolean u(BlockPos pos) {
      BlockState state = mc.level.getBlockState(pos);
      if (!state.isAir() && state.getFluidState().isEmpty()) {
         return state.getDestroySpeed(mc.level, pos) < 0.0F
            ? false
            : !state.getCollisionShape(mc.level, pos).isEmpty() || state.isRedstoneConductor(mc.level, pos);
      } else {
         return false;
      }
   }

   private boolean v(BlockPos pos) {
      return this.u(pos) && this.j(pos) != null;
   }

   private BlockPos K() {
      return new BlockPos(this.targetX.getValueInt(), this.sliderSetting.getValueInt(), this.targetZ.getValueInt());
   }

   private void L() {
      this.X = false;
      this.Y = 0;
      this.pos2 = null;
      this.aM = FastMoveatAi.AxisStage.Z;
      this.aN = 0;
      this.aO = 0;
      this.al = false;
      this.am = 0.0;
      this.an = null;
      this.I();
      this.aD = 0;
      this.aE = null;
      this.aF = 0;
      this.aG = false;
      this.ac = false;
      this.ad = 0;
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
