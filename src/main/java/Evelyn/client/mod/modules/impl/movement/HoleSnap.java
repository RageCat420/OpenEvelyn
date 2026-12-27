package Evelyn.client.mod.modules.impl.movement;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.MoveEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.TickEvent;
import Evelyn.client.api.events.impl.TimerEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.path.BaritoneUtil;
import Evelyn.client.api.utils.player.EntityUtil;
import Evelyn.client.api.utils.player.MovementPackets;
import Evelyn.client.api.utils.player.MovementUtil;
import Evelyn.client.api.utils.render.WorldDrawing;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.combat.SelfTrap;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class HoleSnap extends Module {
   public static HoleSnap INSTANCE;
   public final EnumSetting<HoleSnap.SpeedMode> speedMode = this.add(new EnumSetting<>("SpeedMode", HoleSnap.SpeedMode.Timer));
   public final SliderSetting timerSpeed = this.add(
      new SliderSetting(
         "TimerSpeed",
         1.0,
         0.1,
         8.0,
         0.1,
         () -> this.speedMode.getValue() == HoleSnap.SpeedMode.Timer
      )
   );
   public final SliderSetting physicSpeed = this.add(
      new SliderSetting(
         "PhysicSpeed",
         0.2,
         0.01,
         1.0,
         0.01,
         () -> this.speedMode.getValue() == HoleSnap.SpeedMode.Physic
      )
   );
   public final BooleanSetting up = this.add(new BooleanSetting("Up", true));
   private final SliderSetting range = this.add(new SliderSetting("Range", 5, 1, 50));
   private final SliderSetting timeoutTicks = this.add(new SliderSetting("TimeOut", 40, 0, 100));
   public final BooleanSetting stepEnable = this.add(new BooleanSetting("Step", false));
   private final EnumSetting<HoleSnap.StepMode> stepMode = this.add(new EnumSetting<>("StepMode", HoleSnap.StepMode.Vanilla, this.stepEnable::getValue));
   private final SliderSetting stepHeight = this.add(
      new SliderSetting(
         "StepHeight",
         1.0,
         0.0,
         5.0,
         0.5,
         this.stepEnable::getValue
      )
   );
   private final BooleanSetting render = this.add(new BooleanSetting("Render", true));
   private final SliderSetting renderHeight = this.add(
      new SliderSetting(
         "RenderHeight",
         0.05,
         0.01,
         0.3,
         0.01,
         this.render::getValue
      )
   );
   boolean resetMove = false;
   boolean applyTimer = false;
   Vec3 targetPos;
   private BlockPos pos2;
   private int holeScore;
   private int collisionTicks;
   private int elapsedTicks;
   boolean stepTimer;
   int stepPackets = 0;
   private int physicTicks = 0;
   private float spinAngle = 0.0F;
   private float pulsePhase = 0.0F;
   private final boolean predictHoleEntry = true;
   private final boolean allowDoubleHoles = true;
   private final boolean searchUpward = true;
   private final boolean breakOnCollision = true;
   private final boolean resetMotion = true;
   private final boolean resetTimer = true;

   public HoleSnap() {
      super("HoleSnap", "HoleSnap", Module.Category.Movement);
      this.setChinese("拉坑");
      INSTANCE = this;
   }

   private boolean isBedrockHole(BlockPos pos) {
      if (mc.level == null) {
         return false;
      }

      if (mc.level.getBlockState(pos.below()).getBlock() != Blocks.BEDROCK) {
         return false;
      }

      for (Direction dir : Plane.HORIZONTAL) {
         Block block = mc.level.getBlockState(pos.relative(dir)).getBlock();
         if (block != Blocks.BEDROCK && block != Blocks.AIR) {
            return false;
         }
      }

      return true;
   }

   private int getHoleScore(BlockPos pos, boolean isDouble) {
      boolean isBedrock = this.isBedrockHole(pos);
      if (isBedrock) {
         return isDouble ? 80 : 100;
      } else {
         return isDouble ? 40 : 60;
      }
   }

   private BlockPos findBestHole() {
      if (mc.player != null && mc.level != null) {
         Vec3 playerPos = mc.player.position();
         float searchRange = (float)this.range.getValue();
         boolean allowUp = this.up.getValue();
         List<BlockPos> candidates = new ArrayList<>();

         for (BlockPos check : BlockUtil.getSphere(searchRange, playerPos)) {
            if ((allowUp || !(check.getY() > mc.player.getY())) && !(Math.abs(check.getY() - mc.player.getY()) > 3.0)
               )
             {
               boolean isSingle = FlowerClient.HOLE.isHole(check, true, true, false);
               boolean isDouble = !isSingle && FlowerClient.HOLE.isDoubleHole(check);
               if (isSingle || isDouble) {
                  candidates.add(check);
               }
            }
         }

         if (candidates.isEmpty()) {
            return null;
         }

         candidates.sort(
            Comparator.<BlockPos>comparingInt(p -> -this.getHoleScore(p, FlowerClient.HOLE.isDoubleHole(p)))
               .thenComparingDouble(
                  p -> playerPos.distanceToSqr(
                     p.getX() + 0.5, p.getY(), p.getZ() + 0.5
                  )
               )
         );
         BlockPos best = candidates.get(0);
         this.holeScore = this.getHoleScore(best, FlowerClient.HOLE.isDoubleHole(best));
         return best;
      } else {
         return null;
      }
   }

   private Vec3 computeTargetPos() {
      if (this.pos2 == null) {
         return null;
      }

      Vec3 target = new Vec3(
         this.pos2.getX() + 0.5, mc.player.getY(), this.pos2.getZ() + 0.5
      );
      if (FlowerClient.HOLE.isDoubleHole(this.pos2)) {
         Direction facing = FlowerClient.HOLE.is3Block(this.pos2);
         if (facing != null) {
            target = target.add(
               facing.getStepX() * 0.5,
               facing.getStepY() * 0.5,
               facing.getStepZ() * 0.5
            );
         }
      }

      return target;
   }

   public static Vec2 getRotationTo(Vec3 posFrom, Vec3 posTo) {
      Vec3 vec3d = posTo.subtract(posFrom);
      return computeRotation(vec3d);
   }

   private static Vec2 computeRotation(Vec3 vec) {
      double xz = Math.hypot(vec.x, vec.z);
      double yaw = wrapAngle(Math.toDegrees(Math.atan2(vec.z, vec.x)) - 90.0);
      double pitch = wrapAngle(Math.toDegrees(-Math.atan2(vec.y, xz)));
      return new Vec2((float)yaw, (float)pitch);
   }

   private static double wrapAngle(double angleIn) {
      double angle = angleIn % 360.0;
      if (angle >= 180.0) {
         angle -= 360.0;
      }

      if (angle < -180.0) {
         angle += 360.0;
      }

      return angle;
   }

   @Override
   public void onEnable() {
      this.applyTimer = false;
      this.physicTicks = 0;
      this.spinAngle = 0.0F;
      this.pulsePhase = 0.0F;
      if (nullCheck()) {
         this.disable();
      } else {
         this.resetMove = false;
         this.pos2 = this.findBestHole();
      }
   }

   @Override
   public void onDisable() {
      this.pos2 = null;
      this.collisionTicks = 0;
      this.elapsedTicks = 0;
      this.physicTicks = 0;
      if (!nullCheck() && this.resetMove) {
         MovementUtil.setMotionX(0.0);
         MovementUtil.setMotionZ(0.0);
      }

      if (this.stepEnable.getValue() && !nullCheck()) {
         setStepHeight(0.6F);
         FlowerClient.TIMER.reset();
      }
   }

   @EventListener(priority = -99)
   public void onTimer(TimerEvent event) {
      if (this.applyTimer && this.speedMode.getValue() == HoleSnap.SpeedMode.Timer) {
         event.set(this.timerSpeed.getValueFloat());
      }
   }

   @EventListener
   public void onReceivePacket(PacketEvent.Receive event) {
      if (event.getPacket() instanceof ClientboundPlayerPositionPacket) {
         if (this.speedMode.getValue() == HoleSnap.SpeedMode.Physic
            && this.physicTicks % 2 == 1
            && mc.player != null
            && mc.player.onGround()
            && (!MovementUtil.isJumping() || mc.player.verticalCollision)) {
            this.physicTicks++;
         }

         this.disable();
      }
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      this.updateStepHeight();
      this.pos2 = this.findBestHole();
      if (this.pos2 == null) {
         this.disable();
      } else {
         this.elapsedTicks++;
         if (this.elapsedTicks > this.timeoutTicks.getValue() - 1.0) {
            this.disable();
         } else {
            this.applyTimer = true;
            this.targetPos = this.computeTargetPos();
            if (this.speedMode.getValue() == HoleSnap.SpeedMode.Physic) {
               this.sendFallFlyingPacket();
            }
         }
      }
   }

   private void updateStepHeight() {
      if (this.stepEnable.getValue() && !nullCheck()) {
         boolean pause = false;
         if (BaritoneUtil.isActive()) {
            pause = true;
         }

         if (mc.player.isShiftKeyDown()) {
            pause = true;
         }

         if (EntityUtil.isInsideBlock()) {
            pause = true;
         }

         if (mc.player.isInLava() || mc.player.isInWater()) {
            pause = true;
         }

         if (FlowerClient.PLAYER.isInWeb(mc.player)) {
            pause = true;
         }

         if (!mc.player.onGround()) {
            pause = true;
         }

         if (!MovementUtil.isMoving()) {
            pause = true;
         }

         Module surround = FlowerClient.MODULE != null ? FlowerClient.MODULE.getModuleByName("Surround") : Evelyn.visual.module.LocalVisualModules.find("Surround");
         if (surround != null && surround.isOn() || SelfTrap.INSTANCE.isOn()) {
            pause = true;
         }

         if (!pause) {
            setStepHeight(this.stepHeight.getValueFloat());
         } else {
            setStepHeight(0.6F);
         }
      }
   }

   private void sendFallFlyingPacket() {
      if (mc.player != null && mc.level != null && this.targetPos != null) {
         if (this.physicTicks % 2 == 0 || mc.player.onGround()) {
            mc.getConnection().send(new ServerboundPlayerCommandPacket(mc.player, Action.START_FALL_FLYING));
         }

         this.physicTicks++;
         if (!mc.player.onGround()) {
            this.physicTicks = 1;
         }
      }
   }

   @EventListener
   public void onStep(TickEvent event) {
      if (this.stepEnable.getValue()) {
         if (event.isPost()) {
            this.stepPackets--;
         } else {
            if (this.stepTimer && this.stepPackets <= 0) {
               FlowerClient.TIMER.reset();
               this.stepTimer = false;
            }

            boolean strict = this.stepMode.getValue() == HoleSnap.StepMode.NCP;
            if (this.stepMode.getValue() == HoleSnap.StepMode.OldNCP || strict) {
               double sh = mc.player.getY() - mc.player.yo;
               if (sh <= 0.75 || sh > this.stepHeight.getValue()) {
                  return;
               }

               double[] offsets = this.getStepOffset(sh);
               if (offsets != null && offsets.length > 1) {
                  FlowerClient.TIMER.set((float)this.getStepTimer(sh));
                  this.stepTimer = true;
                  this.stepPackets = 2;

                  for (double offset : offsets) {
                     mc.getConnection().send(new Pos(mc.player.xo, mc.player.yo + offset, mc.player.zo, false, MovementPackets.horizontalCollision()));
                  }
               }
            }
         }
      }
   }

   public double getStepTimer(double height) {
      if (height > 0.6 && height <= 1.0) {
         return this.stepMode.getValue() == HoleSnap.StepMode.NCP ? 0.5 : 0.3333333333333333;
      }

      double[] offsets = this.getStepOffset(height);
      return offsets == null ? 1.0 : 1.0 / offsets.length;
   }

   public double[] getStepOffset(double height) {
      boolean strict = this.stepMode.getValue() == HoleSnap.StepMode.NCP;
      if (height == 0.75) {
         return strict
            ? new double[]{
               0.42, 0.753, 0.75
            }
            : new double[]{0.42, 0.753};
      } else if (height == 0.8125) {
         return strict
            ? new double[]{
               0.39, 0.7, 0.8125
            }
            : new double[]{0.39, 0.7};
      } else if (height == 0.875) {
         return strict
            ? new double[]{
               0.39, 0.7, 0.875
            }
            : new double[]{0.39, 0.7};
      } else if (height == 1.0) {
         return strict
            ? new double[]{
               0.42, 0.753, 1.0
            }
            : new double[]{0.42, 0.753};
      } else if (height == 1.5) {
         return new double[]{
            0.42,
            0.75,
            1.0,
            1.16,
            1.23,
            1.2
         };
      } else if (height == 2.0) {
         return new double[]{
            0.42,
            0.78,
            0.63,
            0.51,
            0.9,
            1.21,
            1.45,
            1.43
         };
      } else {
         return height == 2.5
            ? new double[]{
               0.425,
               0.821,
               0.699,
               0.599,
               1.022,
               1.372,
               1.652,
               1.869,
               2.019,
               1.907
            }
            : null;
      }
   }

   @EventListener
   public void onMove(MoveEvent event) {
      if (!mc.player.isAlive() || mc.player.isFallFlying()) {
         this.disable();
      } else if (this.collisionTicks > 8) {
         this.disable();
      } else if (this.pos2 == null) {
         this.disable();
      } else {
         Vec3 playerPos = mc.player.position();
         this.targetPos = this.computeTargetPos();
         if (this.targetPos == null) {
            this.disable();
         } else {
            this.applyTimer = true;
            this.resetMove = true;
            float rotation = getRotationTo(playerPos, this.targetPos).x;
            float yawRad = rotation / 180.0F * 3.1415927F;
            double dist = Math.hypot(this.targetPos.x - playerPos.x, this.targetPos.z - playerPos.z);
            if (this.speedMode.getValue() == HoleSnap.SpeedMode.Physic) {
               double speed = Math.min(this.physicSpeed.getValue(), dist);
               double x = -((float)Math.sin(yawRad)) * speed;
               double z = (float)Math.cos(yawRad) * speed;
               mc.player.setDeltaMovement(x, mc.player.getDeltaMovement().y, z);
               event.setX(x);
               event.setZ(z);
               if (dist < 0.1 && playerPos.y <= this.pos2.getY() + 0.5) {
                  this.disable();
                  return;
               }
            } else {
               double cappedSpeed = Math.min(0.2873, dist);
               double x = -((float)Math.sin(yawRad)) * cappedSpeed;
               double z = (float)Math.cos(yawRad) * cappedSpeed;
               event.setX(x);
               event.setZ(z);
               if (Math.abs(x) < 0.1
                  && Math.abs(z) < 0.1
                  && playerPos.y <= this.pos2.getY() + 0.5) {
                  this.disable();
                  return;
               }
            }

            if (mc.player.horizontalCollision) {
               this.collisionTicks++;
            } else {
               this.collisionTicks = 0;
            }
         }
      }
   }

   @Override
   public void onRender3D(PoseStack matrixStack) {
      if (this.render.getValue()) {
         if (this.targetPos != null && this.pos2 != null) {
            this.spinAngle = (this.spinAngle + 2.0F) % 360.0F;
            this.pulsePhase = (this.pulsePhase + 0.05F) % 6.2831855F;
            float[] rgb = this.getScoreColor(this.holeScore);
            float baseAlpha = 0.55F + 0.25F * (float)Math.sin(this.pulsePhase);
            Vec3 camPos = mc.gameRenderer.getMainCamera().position();
            double renderY = this.pos2.getY() + this.renderHeight.getValue();
            double cx = this.targetPos.x - camPos.x;
            double cy = renderY - camPos.y;
            double cz = this.targetPos.z - camPos.z;
            matrixStack.pushPose();
            this.renderRing(
               matrixStack,
               cx,
               cy,
               cz,
               0.48,
               0.5,
               72,
               this.spinAngle,
               rgb[0],
               rgb[1],
               rgb[2],
               baseAlpha * 0.9F
            );
            this.renderRing(
               matrixStack,
               cx,
               cy,
               cz,
               0.33,
               0.35,
               60,
               -this.spinAngle * 1.4F,
               rgb[0],
               rgb[1],
               rgb[2],
               baseAlpha * 0.7F
            );
            this.renderDisc(
               matrixStack, cx, cy, cz, 0.3, 48, rgb[0], rgb[1], rgb[2], baseAlpha * 0.18F
            );
            this.renderSpokes(
               matrixStack,
               cx,
               cy,
               cz,
               0.5,
               0.58,
               8,
               this.spinAngle,
               rgb[0],
               rgb[1],
               rgb[2],
               baseAlpha
            );
            matrixStack.popPose();
         }
      }
   }

   private void renderRing(
      PoseStack matrixStack, double cx, double cy, double cz, double innerR, double outerR, int segments, float startAngle, float r, float g, float b, float a
   ) {
      Matrix4f matrix = matrixStack.last().pose();
      BufferBuilder buf = Tesselator.getInstance().begin(Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);

      for (int i = 0; i <= segments; i++) {
         double angle = Math.toRadians(startAngle + 360.0 * i / segments);
         double sinA = Math.sin(angle);
         double cosA = Math.cos(angle);
         buf.addVertex(matrix, (float)(cx + cosA * outerR), (float)cy, (float)(cz + sinA * outerR)).setColor(r, g, b, a);
         buf.addVertex(matrix, (float)(cx + cosA * innerR), (float)cy, (float)(cz + sinA * innerR)).setColor(r, g, b, a * 0.5F);
      }

      WorldDrawing.draw(buf.build(), false);
   }

   private void renderDisc(PoseStack matrixStack, double cx, double cy, double cz, double radius, int segments, float r, float g, float b, float a) {
      Matrix4f matrix = matrixStack.last().pose();
      BufferBuilder buf = Tesselator.getInstance().begin(Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
      buf.addVertex(matrix, (float)cx, (float)cy, (float)cz).setColor(r, g, b, a);

      for (int i = 0; i <= segments; i++) {
         double angle = Math.toRadians(360.0 * i / segments);
         buf.addVertex(matrix, (float)(cx + Math.cos(angle) * radius), (float)cy, (float)(cz + Math.sin(angle) * radius))
            .setColor(r, g, b, 0.0F);
      }

      WorldDrawing.draw(buf.build(), false);
   }

   private void renderSpokes(
      PoseStack matrixStack, double cx, double cy, double cz, double fromR, double toR, int count, float startAngle, float r, float g, float b, float a
   ) {
      Matrix4f matrix = matrixStack.last().pose();
      BufferBuilder buf = Tesselator.getInstance().begin(Mode.DEBUG_LINES, DefaultVertexFormat.POSITION_COLOR);

      for (int i = 0; i < count; i++) {
         double angle = Math.toRadians(startAngle + 360.0 * i / count);
         double sinA = Math.sin(angle);
         double cosA = Math.cos(angle);
         buf.addVertex(matrix, (float)(cx + cosA * fromR), (float)cy, (float)(cz + sinA * fromR)).setColor(r, g, b, a);
         buf.addVertex(matrix, (float)(cx + cosA * toR), (float)cy, (float)(cz + sinA * toR)).setColor(r, g, b, 0.0F);
      }

      WorldDrawing.draw(buf.build(), false);
   }

   private float[] getScoreColor(int score) {
      return switch (score) {
         case 60 -> new float[]{0.0F, 0.86F, 0.31F};
         case 80 -> new float[]{0.0F, 0.78F, 1.0F};
         case 100 -> new float[]{0.0F, 1.0F, 0.78F};
         default -> new float[]{1.0F, 0.47F, 0.0F};
      };
   }

   private static void setStepHeight(float v) {
      if (mc.player != null) {
         mc.player.getAttribute(Attributes.STEP_HEIGHT).setBaseValue(v);
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "HoleSnap";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.speedMode == setting) {
         return "speedMode";
      } else if (this.timerSpeed == setting) {
         return "timerSpeed";
      } else if (this.physicSpeed == setting) {
         return "physicSpeed";
      } else if (this.up == setting) {
         return "up";
      } else if (this.range == setting) {
         return "range";
      } else if (this.timeoutTicks == setting) {
         return "timeoutTicks";
      } else if (this.stepEnable == setting) {
         return "stepEnable";
      } else if (this.stepMode == setting) {
         return "stepMode";
      } else if (this.stepHeight == setting) {
         return "stepHeight";
      } else if (this.render == setting) {
         return "render";
      } else {
         return this.renderHeight == setting ? "renderHeight" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum SpeedMode {
      Timer,
      Physic;
   }

   public enum StepMode {
      Vanilla,
      OldNCP,
      NCP;
   }
}
