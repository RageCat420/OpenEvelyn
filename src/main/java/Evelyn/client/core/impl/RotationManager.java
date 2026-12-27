package Evelyn.client.core.impl;

import Evelyn.api.events.eventbus.EventListener;
import Evelyn.asm.accessors.IClientPlayerEntity;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.DoAttackEvent;
import Evelyn.client.api.events.impl.FireworkShooterRotationEvent;
import Evelyn.client.api.events.impl.InteractBlockEvent;
import Evelyn.client.api.events.impl.InteractItemEvent;
import Evelyn.client.api.events.impl.JumpEvent;
import Evelyn.client.api.events.impl.KeyboardInputEvent;
import Evelyn.client.api.events.impl.PacketEvent;
import Evelyn.client.api.events.impl.RotationEvent;
import Evelyn.client.api.events.impl.SendMovementPacketsEvent;
import Evelyn.client.api.events.impl.TickEvent;
import Evelyn.client.api.events.impl.TickMovementEvent;
import Evelyn.client.api.events.impl.TravelEvent;
import Evelyn.client.api.events.impl.UpdateRotateEvent;
import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.api.utils.math.MathUtil;
import Evelyn.client.api.utils.math.Timer;
import Evelyn.client.api.utils.path.BaritoneUtil;
import Evelyn.client.api.utils.player.InputCompatibility;
import Evelyn.client.api.utils.player.MovementPackets;
import Evelyn.client.mod.modules.impl.client.AntiCheat;
import Evelyn.client.mod.modules.impl.client.ClientSetting;
import Evelyn.client.mod.modules.impl.movement.HoleSnap;
import Evelyn.client.mod.modules.impl.player.Freecam;
import Evelyn.client.mod.modules.settings.enums.SnapBack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class RotationManager implements Wrapper {
   public static final Timer ROTATE_TIMER = new Timer();
   public static Vec3 directionVec = null;
   public static boolean snapBack = false;
   private static float renderPitch;
   private static float renderYawOffset;
   private static float prevRenderPitch;
   private static float prevRenderYawOffset;
   private static float prevRotationYawHead;
   private static float rotationYawHead;
   public float nextYaw;
   public float nextPitch;
   public float rotationYaw;
   public float rotationPitch;
   public float lastYaw;
   public float lastPitch;
   public Vec3 crossHairUpdatePos;
   private int ticksExisted;
   public static float fixYaw;
   public static float fixPitch;
   private float prevYaw;
   private float prevPitch;
   private int suppressedRenderRotationPackets;

   public RotationManager() {
      FlowerClient.EVENT_BUS.subscribe(this);
   }

   @EventListener
   public void onInteract(InteractItemEvent event) {
      if (AntiCheat.INSTANCE.interactRotation.getValue() && mc.player != null) {
         if (event.isPre()) {
            this.snapAt(mc.player.getYRot(), mc.player.getXRot());
         } else {
            this.snapBack();
         }
      }
   }

   @EventListener
   public void onInteract(InteractBlockEvent event) {
      if (AntiCheat.INSTANCE.interactRotation.getValue() && mc.player != null) {
         if (event.isPre()) {
            this.snapAt(mc.player.getYRot(), mc.player.getXRot());
         } else {
            this.snapBack();
         }
      }
   }

   @EventListener
   public void doAttack(DoAttackEvent event) {
      if (AntiCheat.INSTANCE.interactRotation.getValue() && mc.player != null) {
         if (event.isPre()) {
            this.snapAt(mc.player.getYRot(), mc.player.getXRot());
         } else {
            this.snapBack();
         }
      }
   }

   public void snapBack() {
      if (AntiCheat.INSTANCE.snapBackEnum.is(SnapBack.Force)) {
         float yaw = sanitizeYaw(this.rotationYaw, mc.player.getYRot());
         float pitch = sanitizePitch(this.rotationPitch, mc.player.getXRot());
         mc.getConnection()
            .send(new PosRot(mc.player.getX(), mc.player.getY(), mc.player.getZ(), yaw, pitch, mc.player.onGround(), MovementPackets.horizontalCollision()));
      } else if (AntiCheat.INSTANCE.snapBackEnum.is(SnapBack.Tick)) {
         snapBack = true;
      }
   }

   public void lookAt(Vec3 directionVec) {
      this.rotationTo(directionVec);
      this.snapAt(directionVec);
   }

   public void lookAt(BlockPos pos, Direction side) {
      Vec3 hitVec = pos.getCenter()
         .add(
            new Vec3(
               side.getStepX() * 0.5,
               side.getStepY() * 0.5,
               side.getStepZ() * 0.5
            )
         );
      this.lookAt(hitVec);
   }

   public void snapAt(float yaw, float pitch) {
      yaw = sanitizeYaw(yaw, mc.player.getYRot());
      pitch = sanitizePitch(pitch, mc.player.getXRot());
      this.setRenderRotation(yaw, pitch, true);
      if (AntiCheat.INSTANCE.grimRotation.getValue()) {
         mc.getConnection()
            .send(new PosRot(mc.player.getX(), mc.player.getY(), mc.player.getZ(), yaw, pitch, mc.player.onGround(), MovementPackets.horizontalCollision()));
      } else {
         mc.getConnection().send(new Rot(yaw, pitch, mc.player.onGround(), MovementPackets.horizontalCollision()));
      }
   }

   public void snapAt(Vec3 directionVec) {
      float[] angle = getRotation(directionVec);
      this.snapAt(angle[0], angle[1]);
   }

   public void rotationTo(Vec3 vec3d) {
      ROTATE_TIMER.reset();
      directionVec = vec3d;
   }

   public boolean inFov(Vec3 directionVec, float fov) {
      float[] angle = getRotation(
         this.crossHairUpdatePos != null
            ? this.crossHairUpdatePos
            : new Vec3(mc.player.getX(), mc.player.getY() + mc.player.getEyeHeight(mc.player.getPose()), mc.player.getZ()),
         directionVec
      );
      return this.inFov(angle[0], angle[1], fov);
   }

   public boolean inFov(float yaw, float pitch, float fov) {
      float yawDifferent = Mth.degreesDifferenceAbs(yaw, this.rotationYaw);
      float pitchDifferent = Math.abs(pitch - this.rotationPitch);
      return yawDifferent * yawDifferent + pitchDifferent * pitchDifferent <= fov * fov;
   }

   @EventListener
   public void onTickMovement(TickMovementEvent event) {
      if (mc.player != null) {
         this.crossHairUpdatePos = new Vec3(mc.player.getX(), mc.player.getY() + mc.player.getEyeHeight(mc.player.getPose()), mc.player.getZ());
      }
   }

   @EventListener
   public void update(SendMovementPacketsEvent event) {
      if (AntiCheat.INSTANCE.movementSync() && !BaritoneUtil.isActive()) {
         event.setYaw(this.nextYaw);
         event.setPitch(this.nextPitch);
      } else {
         UpdateRotateEvent updateRotateEvent = UpdateRotateEvent.get(event.getYaw(), event.getPitch());
         FlowerClient.EVENT_BUS.post(updateRotateEvent);
         event.setYaw(sanitizeYaw(updateRotateEvent.getYaw(), event.getYaw()));
         event.setPitch(sanitizePitch(updateRotateEvent.getPitch(), event.getPitch()));
      }
   }

   @EventListener(priority = 999)
   public void update(TickMovementEvent event) {
      if (mc.player != null && AntiCheat.INSTANCE.movementSync() && !BaritoneUtil.isActive()) {
         UpdateRotateEvent updateRotateEvent = UpdateRotateEvent.get(mc.player.getYRot(), mc.player.getXRot());
         FlowerClient.EVENT_BUS.post(updateRotateEvent);
         this.nextYaw = sanitizeYaw(updateRotateEvent.getYaw(), mc.player.getYRot());
         this.nextPitch = sanitizePitch(updateRotateEvent.getPitch(), mc.player.getXRot());
         fixYaw = this.nextYaw;
         fixPitch = this.nextPitch;
      }
   }

   @EventListener(priority = 100)
   public void onDirectionVec(UpdateRotateEvent event) {
      if (directionVec != null
         && AntiCheat.INSTANCE.look.getValue()
         && !ROTATE_TIMER.passed((long)(AntiCheat.INSTANCE.rotateTime.getValue() * 1000.0))) {
         float[] newAngle = this.injectStep(directionVec, AntiCheat.INSTANCE.steps.getValueFloat());
         event.setYaw(newAngle[0]);
         event.setPitch(newAngle[1]);
      }
   }

   @EventListener(priority = -200)
   public void onLastRotation(UpdateRotateEvent event) {
      RotationEvent rotationEvent = RotationEvent.get();
      FlowerClient.EVENT_BUS.post(rotationEvent);
      if (rotationEvent.getRotation()) {
         float[] newAngle = this.injectStep(
            new float[]{rotationEvent.getYaw(), rotationEvent.getPitch()}, rotationEvent.getSpeed(), rotationEvent.shouldRandomize()
         );
         event.setYaw(newAngle[0]);
         event.setPitch(newAngle[1]);
      } else if (rotationEvent.getTarget() != null) {
         float[] newAngle = this.injectStep(rotationEvent.getTarget(), rotationEvent.getSpeed());
         event.setYaw(newAngle[0]);
         event.setPitch(newAngle[1]);
      }
   }

   @EventListener
   public void travel(TravelEvent e) {
      if (AntiCheat.INSTANCE.movementSync() && !BaritoneUtil.isActive() && !mc.player.isHandsBusy()) {
         if (e.isPre()) {
            this.prevYaw = mc.player.getYRot();
            this.prevPitch = mc.player.getXRot();
            mc.player.setYRot(fixYaw);
            mc.player.setXRot(fixPitch);
         } else {
            mc.player.setYRot(this.prevYaw);
            mc.player.setXRot(this.prevPitch);
         }
      }
   }

   @EventListener
   public void onJump(JumpEvent e) {
      if (AntiCheat.INSTANCE.movementSync() && !BaritoneUtil.isActive() && !mc.player.isHandsBusy()) {
         if (e.isPre()) {
            this.prevYaw = mc.player.getYRot();
            this.prevPitch = mc.player.getXRot();
            mc.player.setYRot(fixYaw);
            mc.player.setXRot(fixPitch);
         } else {
            mc.player.setYRot(this.prevYaw);
            mc.player.setXRot(this.prevPitch);
         }
      }
   }

   @EventListener
   public void onFirework(FireworkShooterRotationEvent event) {
      if (AntiCheat.INSTANCE.movementSync() && !BaritoneUtil.isActive() && event.shooter == mc.player) {
         event.yaw = fixYaw;
         event.pitch = fixPitch;
         event.cancel();
      }
   }

   @EventListener(priority = -999)
   public void onKeyInput(KeyboardInputEvent e) {
      if (AntiCheat.INSTANCE.movementSync() && !BaritoneUtil.isActive() && !HoleSnap.INSTANCE.isOn() && !mc.player.isHandsBusy() && !Freecam.INSTANCE.isOn()) {
         float mF = InputCompatibility.forward(mc.player.input);
         float mS = InputCompatibility.strafe(mc.player.input);
         float delta = (mc.player.getYRot() - fixYaw) * 0.017453292F;
         float cos = Mth.cos(delta);
         float sin = Mth.sin(delta);
         InputCompatibility.setStrafe(mc.player.input, Math.round(mS * cos - mF * sin));
         InputCompatibility.setForward(mc.player.input, Math.round(mF * cos + mS * sin));
      }
   }

   public float[] injectStep(Vec3 vec, float steps) {
      float currentYaw = sanitizeYaw(AntiCheat.INSTANCE.serverSide.getValue() ? this.getLastYaw() : this.rotationYaw, mc.player.getYRot());
      float currentPitch = sanitizePitch(AntiCheat.INSTANCE.serverSide.getValue() ? this.getLastPitch() : this.rotationPitch, mc.player.getXRot());
      float yawDelta = Mth.wrapDegrees(
         (float)Mth.wrapDegrees(Math.toDegrees(Math.atan2(vec.z - mc.player.getZ(), vec.x - mc.player.getX())) - 90.0)
            - currentYaw
      );
      float pitchDelta = (float)(
            -Math.toDegrees(
               Math.atan2(
                  vec.y - (mc.player.position().y + mc.player.getEyeHeight(mc.player.getPose())),
                  Math.sqrt(
                     Math.pow(vec.x - mc.player.getX(), 2.0)
                        + Math.pow(vec.z - mc.player.getZ(), 2.0)
                  )
               )
            )
         )
         - currentPitch;
      if (AntiCheat.INSTANCE.random.getValue()) {
         float angleToRad = (float)Math.toRadians(27 * (mc.player.tickCount % 30));
         yawDelta = (float)(yawDelta + Math.sin(angleToRad) * 3.0)
            + MathUtil.random(-1.0F, 1.0F);
         pitchDelta += MathUtil.random(-0.6F, 0.6F);
      }

      if (yawDelta > 180.0F) {
         yawDelta -= 180.0F;
      }

      float yawStepVal = 180.0F * steps;
      float clampedYawDelta = Mth.clamp(Mth.abs(yawDelta), -yawStepVal, yawStepVal);
      float clampedPitchDelta = Mth.clamp(pitchDelta, -45.0F, 45.0F);
      float newYaw = currentYaw + (yawDelta > 0.0F ? clampedYawDelta : -clampedYawDelta);
      float newPitch = Mth.clamp(currentPitch + clampedPitchDelta, -90.0F, 90.0F);
      return new float[]{sanitizeYaw(newYaw, currentYaw), sanitizePitch(newPitch, currentPitch)};
   }

   public float[] injectStep(float[] angle, float steps) {
      return this.injectStep(angle, steps, true);
   }

   public float[] injectStep(float[] angle, float steps, boolean applyRandom) {
      float currentYaw = sanitizeYaw(AntiCheat.INSTANCE.serverSide.getValue() ? this.getLastYaw() : this.rotationYaw, mc.player.getYRot());
      float currentPitch = sanitizePitch(AntiCheat.INSTANCE.serverSide.getValue() ? this.getLastPitch() : this.rotationPitch, mc.player.getXRot());
      float targetYaw = sanitizeYaw(angle[0], currentYaw);
      float targetPitch = sanitizePitch(angle[1], currentPitch);
      float yawDelta = Mth.wrapDegrees(targetYaw - currentYaw);
      float pitchDelta = targetPitch - currentPitch;
      if (applyRandom && AntiCheat.INSTANCE.random.getValue()) {
         float angleToRad = (float)Math.toRadians(27 * (mc.player.tickCount % 30));
         yawDelta = (float)(yawDelta + Math.sin(angleToRad) * 3.0)
            + MathUtil.random(-1.0F, 1.0F);
         pitchDelta += MathUtil.random(-0.6F, 0.6F);
      }

      if (yawDelta > 180.0F) {
         yawDelta -= 180.0F;
      }

      float yawStepVal = 180.0F * steps;
      float pitchStepVal = 90.0F * steps;
      float clampedYawDelta = Mth.clamp(Mth.abs(yawDelta), -yawStepVal, yawStepVal);
      float clampedPitchDelta = Mth.clamp(pitchDelta, -pitchStepVal, pitchStepVal);
      float newYaw = currentYaw + (yawDelta > 0.0F ? clampedYawDelta : -clampedYawDelta);
      float newPitch = Mth.clamp(currentPitch + clampedPitchDelta, -90.0F, 90.0F);
      return new float[]{sanitizeYaw(newYaw, currentYaw), sanitizePitch(newPitch, currentPitch)};
   }

   @EventListener(priority = -999)
   public void onPacketSend(PacketEvent.Sent event) {
      if (mc.player != null && event.getPacket() instanceof ServerboundMovePlayerPacket packet && packet.hasRotation()) {
         boolean suppressRenderUpdate = this.suppressedRenderRotationPackets > 0;
         if (suppressRenderUpdate) {
            this.suppressedRenderRotationPackets--;
         }

         this.setLastYaw(packet.getYRot(this.getLastYaw()));
         this.setLastPitch(packet.getXRot(this.getLastPitch()));
         if (!suppressRenderUpdate) {
            this.setRenderRotation(this.getLastYaw(), this.getLastPitch(), ClientSetting.INSTANCE.sync.getValue());
         }
      }
   }

   public void suppressNextRenderRotationPacket() {
      this.suppressedRenderRotationPackets = Math.min(this.suppressedRenderRotationPackets + 1, 16);
   }

   @EventListener
   public void onUpdateWalkingPost(TickEvent event) {
      if (event.isPost()) {
         this.setRenderRotation(this.getLastYaw(), this.getLastPitch(), false);
      }
   }

   public void setRenderRotation(float yaw, float pitch, boolean force) {
      if (mc.player != null) {
         yaw = sanitizeYaw(yaw, mc.player.getYRot());
         pitch = sanitizePitch(pitch, mc.player.getXRot());
         if (mc.player.tickCount != this.ticksExisted || force) {
            this.ticksExisted = mc.player.tickCount;
            prevRenderPitch = renderPitch;
            prevRenderYawOffset = renderYawOffset;
            renderYawOffset = this.getRenderYawOffset(yaw, prevRenderYawOffset);
            prevRotationYawHead = rotationYawHead;
            rotationYawHead = yaw;
            renderPitch = pitch;
         }
      }
   }

   private float getRenderYawOffset(float yaw, float offsetIn) {
      float result = offsetIn;
      double xDif = mc.player.getX() - mc.player.xo;
      double zDif = mc.player.getZ() - mc.player.zo;
      if (xDif * xDif + zDif * zDif > 0.002500000176951289) {
         float offset = (float)Mth.atan2(zDif, xDif) * 57.295776F - 90.0F;
         float wrap = Mth.abs(Mth.wrapDegrees(yaw) - offset);
         if (95.0F < wrap && wrap < 265.0F) {
            result = offset - 180.0F;
         } else {
            result = offset;
         }
      }

      if (mc.player.attackAnim > 0.0F) {
         result = yaw;
      }

      result = offsetIn + Mth.wrapDegrees(result - offsetIn) * 0.3F;
      float offset = Mth.wrapDegrees(yaw - result);
      if (offset < -75.0F) {
         offset = -75.0F;
      } else if (offset >= 75.0F) {
         offset = 75.0F;
      }

      result = yaw - offset;
      if (offset * offset > 2500.0F) {
         result += offset * 0.2F;
      }

      return result;
   }

   public static float[] getRotation(Vec3 eyesPos, Vec3 vec) {
      double diffX = vec.x - eyesPos.x;
      double diffY = vec.y - eyesPos.y;
      double diffZ = vec.z - eyesPos.z;
      double diffXZ = Math.sqrt(diffX * diffX + diffZ * diffZ);
      float yaw = (float)Math.toDegrees(Math.atan2(diffZ, diffX)) - 90.0F;
      float pitch = (float)(-Math.toDegrees(Math.atan2(diffY, diffXZ)));
      return new float[]{sanitizeYaw(yaw, 0.0F), sanitizePitch(pitch, 0.0F)};
   }

   public static float[] getRotation(Vec3 vec) {
      Vec3 eyesPos = mc.player.getEyePosition();
      return getRotation(eyesPos, vec);
   }

   public static float getRenderPitch() {
      return renderPitch;
   }

   public static float getRotationYawHead() {
      return rotationYawHead;
   }

   public static float getRenderYawOffset() {
      return renderYawOffset;
   }

   public static float getPrevRenderPitch() {
      return prevRenderPitch;
   }

   public static float getPrevRotationYawHead() {
      return prevRotationYawHead;
   }

   public static float getPrevRenderYawOffset() {
      return prevRenderYawOffset;
   }

   public float getLastYaw() {
      return this.lastYaw;
   }

   public void setLastYaw(float lastYaw) {
      this.lastYaw = sanitizeYaw(lastYaw, this.lastYaw);
      if (AntiCheat.INSTANCE.forceSync.getValue() && FlowerClient.SERVER.playerNull.passedS(0.15)) {
         ((IClientPlayerEntity)mc.player).setLastYaw(this.lastYaw);
      }
   }

   public float getLastPitch() {
      return this.lastPitch;
   }

   public void setLastPitch(float lastPitch) {
      this.lastPitch = sanitizePitch(lastPitch, this.lastPitch);
      if (AntiCheat.INSTANCE.forceSync.getValue() && FlowerClient.SERVER.playerNull.passedS(0.15)) {
         ((IClientPlayerEntity)mc.player).setLastPitch(this.lastPitch);
      }
   }

   public static float sanitizeYaw(float yaw, float fallback) {
      return Float.isFinite(yaw) ? Mth.wrapDegrees(yaw) : fallback;
   }

   public static float sanitizePitch(float pitch, float fallback) {
      return Float.isFinite(pitch) ? Mth.clamp(pitch, -90.0F, 90.0F) : fallback;
   }
}
