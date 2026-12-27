package Evelyn.client.mod.modules.impl.movement;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.RotationEvent;
import Evelyn.client.api.events.impl.UpdateEvent;
import Evelyn.client.api.utils.math.AnimateUtil;
import Evelyn.client.api.utils.math.MathUtil;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.player.InventoryUtil;
import Evelyn.client.api.utils.player.MovementUtil;
import Evelyn.client.api.utils.render.ColorUtil;
import Evelyn.client.api.utils.render.Render3DUtil;
import Evelyn.client.api.utils.render.WorldDrawing;
import Evelyn.client.api.utils.world.BlockUtil;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.awt.Color;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

public class Scaffold extends Module {
   private static Vec3 vec;
   public final SliderSetting rotateTime = this.add(
      new SliderSetting(
         "KeepRotate",
         1000.0,
         0.0,
         3000.0,
         10.0
      )
   );
   private final BooleanSetting tower = this.add(new BooleanSetting("Tower", true));
   private final BooleanSetting packetPlace = this.add(new BooleanSetting("PacketPlace", false));
   private final BooleanSetting safeWalk = this.add(new BooleanSetting("SafeWalk", false));
   private final SliderSetting blocksPerSecond = this.add(
      new SliderSetting(
            "BlocksPerSecond",
            20.0,
            1.0,
            100.0,
            1.0
         )
         .setSuffix("b/s")
   );
   private final SliderSetting roadWidth = this.add(
      new SliderSetting(
         "RoadWidth",
         1.0,
         1.0,
         7.0,
         2.0
      )
   );
   private final BooleanSetting rotate = this.add(new BooleanSetting("Rotate", true).setParent());
   private final EnumSetting<Scaffold.RotateMode> rotateMode = this.add(new EnumSetting<>("RotateMode", Scaffold.RotateMode.Normal, this.rotate::isOpen));
   private final BooleanSetting yawStep = this.add(new BooleanSetting("YawStep", false, () -> this.rotate.isOpen() && this.rotate.isOpen()).setParent());
   private final BooleanSetting whenElytra = this.add(new BooleanSetting("FallFlying", true, () -> this.rotate.isOpen() && this.yawStep.isOpen() && this.rotate.isOpen()));
   private final SliderSetting steps = this.add(
      new SliderSetting(
         "Steps",
         0.05,
         0.0,
         1.0,
         0.01,
         () -> this.rotate.isOpen() && this.yawStep.isOpen()
      )
   );
   private final BooleanSetting checkFov = this.add(new BooleanSetting("OnlyLooking", true, () -> this.rotate.isOpen() && this.yawStep.isOpen()).setParent());
   private final SliderSetting fov = this.add(
      new SliderSetting(
         "Fov",
         20.0,
         0.0,
         360.0,
         0.1,
         () -> this.checkFov.isOpen() && this.rotate.isOpen() && this.yawStep.isOpen()
      )
   );
   private final SliderSetting priority = this.add(new SliderSetting("Priority", 10, 0, 100, () -> this.rotate.isOpen() && this.yawStep.isOpen()));
   private final BooleanSetting render = this.add(new BooleanSetting("Render", true).setParent());
   public final ColorSetting color = this.add(new ColorSetting("Color", new Color(255, 255, 255, 100), this.render::isOpen));
   public final ColorSetting outlineColor = this.add(new ColorSetting("OutlineColor", new Color(255, 255, 255, 100), this.render::isOpen));
   public final SliderSetting sliderSpeed = this.add(
      new SliderSetting(
         "SliderSpeed",
         0.2,
         0.01,
         1.0,
         0.01,
         this.render::isOpen
      )
   );
   private final BooleanSetting esp = this.add(new BooleanSetting("ESP", true, this.render::isOpen));
   private final BooleanSetting fill = this.add(new BooleanSetting("Fill", true, this.render::isOpen));
   private final BooleanSetting outline = this.add(new BooleanSetting("Box", true, this.render::isOpen));
   private final Timer timer = new Timer();
   private final Timer timer2 = new Timer();
   private Vec3 vec2;
   private BlockPos pos2;
   private double placementBudget;
   private long lastBudgetUpdateTime;

   public Scaffold() {
      super("Scaffold", Module.Category.Movement);
      this.setChinese("自动搭路");
   }

   @EventListener
   public void onRotation(RotationEvent event) {
      if (this.rotate.getValue() && this.rotateMode.getValue() == Scaffold.RotateMode.Normal && !this.timer.passed(this.rotateTime.getValueInt()) && this.vec2 != null) {
         event.setTarget(this.vec2, this.steps.getValueFloat(), this.priority.getValueFloat());
      }
   }

   @Override
   public void onEnable() {
      vec = null;
      this.pos2 = null;
      this.placementBudget = 1.0;
      this.lastBudgetUpdateTime = System.currentTimeMillis();
   }

   @Override
   public void onRender3D(PoseStack matrixStack) {
      if (this.render.getValue()) {
         if (this.esp.getValue()) {
            GL11.glEnable(3042);
            double temp = 0.01;

            for (double i = 0.0; i < 0.8; i += temp) {
               drawCircle(
                  matrixStack,
                  ColorUtil.injectAlpha(
                     this.color.getValue(),
                     (int)Math.min(
                        this.color.getValue().getAlpha() * 2 / (0.8 / temp),
                        255.0
                     )
                  ),
                  i,
                  new Vec3(
                     MathUtil.interpolate(mc.player.xOld, mc.player.getX(), mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)),
                     MathUtil.interpolate(mc.player.yOld, mc.player.getY(), mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)),
                     MathUtil.interpolate(mc.player.zOld, mc.player.getZ(), mc.getDeltaTracker().getGameTimeDeltaPartialTick(true))
                  ),
                  5
               );
            }

            GL11.glDisable(3042);
         }

         if (this.pos2 != null) {
            Vec3 cur = this.pos2.getCenter();
            if (vec == null) {
               vec = cur;
            } else {
               vec = new Vec3(
                  AnimateUtil.animate(vec.x(), cur.x, this.sliderSpeed.getValue()),
                  AnimateUtil.animate(vec.y(), cur.y, this.sliderSpeed.getValue()),
                  AnimateUtil.animate(vec.z(), cur.z, this.sliderSpeed.getValue())
               );
            }

            Render3DUtil.draw3DBox(
               matrixStack,
               new AABB(
                  vec.add(
                     0.5,
                     0.5,
                     0.5
                  ),
                  vec.add(
                     -0.5,
                     -0.5,
                     -0.5
                  )
               ),
               ColorUtil.injectAlpha(this.color.getValue(), this.color.getValue().getAlpha()),
               ColorUtil.injectAlpha(this.outlineColor.getValue(), this.outlineColor.getValue().getAlpha()),
               this.outline.getValue(),
               this.fill.getValue()
            );
         }
      }
   }

   public static void drawCircle(PoseStack matrixStack, Color color, double circleSize, Vec3 pos, int segments) {
      Vec3 camPos = mc.gameRenderer.getMainCamera().position();
      Matrix4f matrix = matrixStack.last().pose();
      float a = color.getAlpha() / 255.0F;
      float r = color.getRed() / 255.0F;
      float g = color.getGreen() / 255.0F;
      float b = color.getBlue() / 255.0F;
      BufferBuilder bufferBuilder = Tesselator.getInstance().begin(Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
      double i = 0.0;

      while (i < 360.0) {
         double x = Math.sin(Math.toRadians(i)) * circleSize;
         double z = Math.cos(Math.toRadians(i)) * circleSize;
         Vec3 tempPos = new Vec3(pos.x + x, pos.y, pos.z + z).add(-camPos.x, -camPos.y, -camPos.z);
         bufferBuilder.addVertex(matrix, (float)tempPos.x, (float)tempPos.y, (float)tempPos.z).setColor(r, g, b, a);
         i += 360.0 / segments;
      }

      WorldDrawing.draw(bufferBuilder.buildOrThrow(), false);
   }

   @EventListener
   public void onUpdate(UpdateEvent event) {
      if (!nullCheck()) {
         this.refillPlacementBudget();
         int permits = (int)Math.floor(this.placementBudget);
         if (permits > 0) {
            int block = InventoryUtil.findBlock();
            if (block != -1) {
               int old = mc.player.getInventory().getSelectedSlot();
               boolean switched = false;
               boolean placedAny = false;
               Set<BlockPos> attemptedPositions = new HashSet<>();

               for (BlockPos requestedPos : this.findPlacementPositions()) {
                  if (permits <= 0) {
                     break;
                  }

                  BlockPos placePos = this.resolvePlacePosition(requestedPos);
                  if (placePos != null && attemptedPositions.add(placePos)) {
                     if (!switched) {
                        InventoryUtil.switchToSlot(block);
                        switched = true;
                     }

                     if (this.placeBlockAt(placePos)) {
                        this.placementBudget = this.placementBudget - 1.0;
                        permits--;
                        placedAny = true;
                        this.pos2 = placePos;
                     }
                  }
               }

               if (switched) {
                  InventoryUtil.switchToSlot(old);
               }

               if (this.rotate.getValue() && this.rotateMode.getValue() == Scaffold.RotateMode.Normal) {
                  FlowerClient.ROTATION.snapBack();
               }

               if (placedAny && this.tower.getValue() && mc.options.keyJump.isDown() && !MovementUtil.isMoving()) {
                  MovementUtil.setMotionY(0.42);
                  MovementUtil.setMotionX(0.0);
                  MovementUtil.setMotionZ(0.0);
                  if (this.timer2.passed(1500L)) {
                     MovementUtil.setMotionY(-0.28);
                     this.timer2.reset();
                  }
               } else {
                  this.timer2.reset();
               }
            }
         }
      }
   }

   private void refillPlacementBudget() {
      long now = System.currentTimeMillis();
      long elapsed = Math.max(0L, now - this.lastBudgetUpdateTime);
      this.lastBudgetUpdateTime = now;
      this.placementBudget = this.placementBudget + elapsed * this.blocksPerSecond.getValue() / 1000.0;
      this.placementBudget = Math.min(this.placementBudget, Math.max(1.0, this.roadWidth.getValueInt() * 2.0));
   }

   private List<BlockPos> findPlacementPositions() {
      BlockPos center = mc.player.blockPosition().below();
      int width = this.roadWidth.getValueInt();
      if ((width & 1) == 0) {
         width++;
      }

      int half = width / 2;
      double moveX = mc.player.getX() - mc.player.xo;
      double moveZ = mc.player.getZ() - mc.player.zo;
      boolean widthAlongX;
      if (Math.abs(moveX) + Math.abs(moveZ) > 0.0001) {
         widthAlongX = Math.abs(moveZ) >= Math.abs(moveX);
      } else {
         double yaw = Math.toRadians(mc.player.getYRot());
         widthAlongX = Math.abs(Math.cos(yaw)) >= Math.abs(Math.sin(yaw));
      }

      List<BlockPos> positions = new ArrayList<>(width);
      positions.add(center);

      for (int offset = 1; offset <= half; offset++) {
         positions.add(widthAlongX ? center.offset(-offset, 0, 0) : center.offset(0, 0, -offset));
         positions.add(widthAlongX ? center.offset(offset, 0, 0) : center.offset(0, 0, offset));
      }

      return positions;
   }

   private BlockPos resolvePlacePosition(BlockPos requestedPos) {
      if (!BlockUtil.clientCanPlace(requestedPos, false)) {
         return null;
      }

      if (BlockUtil.getPlaceSide(requestedPos) != null) {
         return requestedPos;
      }

      double distance = 1.7976931348623157e+308;
      BlockPos bestPos = null;

      for (Direction direction : Direction.values()) {
         if (direction != Direction.UP) {
            BlockPos candidate = requestedPos.relative(direction);
            if (BlockUtil.canPlace(candidate)) {
               double candidateDistance = mc.player.distanceToSqr(candidate.getCenter());
               if (bestPos == null || candidateDistance < distance) {
                  bestPos = candidate;
                  distance = candidateDistance;
               }
            }
         }
      }

      return bestPos;
   }

   private boolean placeBlockAt(BlockPos placePos) {
      Direction side = BlockUtil.getPlaceSide(placePos);
      if (side == null) {
         return false;
      }

      if (this.rotate.getValue()) {
         this.vec2 = placePos.relative(side)
            .getCenter()
            .add(
               side.getOpposite().getStepX() * 0.5,
               side.getOpposite().getStepY() * 0.5,
               side.getOpposite().getStepZ() * 0.5
            );
         this.timer.reset();
         if (this.rotateMode.getValue() == Scaffold.RotateMode.Normal && !this.tryAimAt(this.vec2)) {
            return false;
         }
      }

      if (this.rotate.getValue() && this.rotateMode.getValue() == Scaffold.RotateMode.C06 && this.vec2 != null) {
         float[] rp = computeRotation(mc.player.getEyePosition(), this.vec2);
         mc.getConnection()
            .send(new PosRot(mc.player.getX(), mc.player.getY(), mc.player.getZ(), rp[0], rp[1], mc.player.onGround(), mc.player.horizontalCollision));
         BlockUtil.placeBlock(placePos, false, this.packetPlace.getValue());
         mc.getConnection()
            .send(
               new PosRot(
                  mc.player.getX(),
                  mc.player.getY(),
                  mc.player.getZ(),
                  mc.player.getYRot(),
                  mc.player.getXRot(),
                  mc.player.onGround(),
                  mc.player.horizontalCollision
               )
            );
      } else {
         BlockUtil.placeBlock(placePos, false, this.packetPlace.getValue());
      }

      return true;
   }

   private boolean shouldUseYawStep() {
      return this.whenElytra.getValue() || !mc.player.isFallFlying() && (!ElytraFlight.INSTANCE.isOn() || !ElytraFlight.INSTANCE.isFallFlying())
         ? this.yawStep.getValue() && !Velocity.INSTANCE.noRotation()
         : false;
   }

   private static float[] computeRotation(Vec3 fromEye, Vec3 to) {
      double dx = to.x - fromEye.x;
      double dy = to.y - fromEye.y;
      double dz = to.z - fromEye.z;
      float yaw = (float)(Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
      float pitch = (float)(-Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
      return new float[]{yaw, Math.max(-90.0F, Math.min(90.0F, pitch))};
   }

   private boolean tryAimAt(Vec3 directionVec) {
      if (!this.shouldUseYawStep()) {
         FlowerClient.ROTATION.lookAt(directionVec);
         return true;
      } else {
         return FlowerClient.ROTATION.inFov(directionVec, this.fov.getValueFloat()) ? true : !this.checkFov.getValue();
      }
   }

   @Override
   public String flowerConfigClassId() {
      return "Scaffold";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.rotateTime == setting) {
         return "rotateTime";
      } else if (this.tower == setting) {
         return "tower";
      } else if (this.packetPlace == setting) {
         return "packetPlace";
      } else if (this.safeWalk == setting) {
         return "safeWalk";
      } else if (this.blocksPerSecond == setting) {
         return "blocksPerSecond";
      } else if (this.roadWidth == setting) {
         return "roadWidth";
      } else if (this.rotate == setting) {
         return "rotate";
      } else if (this.rotateMode == setting) {
         return "rotateMode";
      } else if (this.yawStep == setting) {
         return "yawStep";
      } else if (this.whenElytra == setting) {
         return "whenElytra";
      } else if (this.steps == setting) {
         return "steps";
      } else if (this.checkFov == setting) {
         return "checkFov";
      } else if (this.fov == setting) {
         return "fov";
      } else if (this.priority == setting) {
         return "priority";
      } else if (this.render == setting) {
         return "render";
      } else if (this.color == setting) {
         return "color";
      } else if (this.outlineColor == setting) {
         return "outlineColor";
      } else if (this.sliderSpeed == setting) {
         return "sliderSpeed";
      } else if (this.esp == setting) {
         return "esp";
      } else if (this.fill == setting) {
         return "fill";
      } else {
         return this.outline == setting ? "outline" : super.flowerConfigSettingFieldId(setting);
      }
   }

   private enum RotateMode {
      Normal,
      C06;
   }
}
