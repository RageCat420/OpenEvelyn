package Evelyn.client.navigation;

import Evelyn.client.api.events.impl.TravelEvent;
import Evelyn.client.api.events.impl.UpdateRotateEvent;
import Evelyn.client.api.utils.player.MovementUtil;
import Evelyn.client.mod.modules.impl.movement.ElytraFlight;
import Evelyn.client.mod.modules.impl.movement.NetherAutoFlight;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public final class FlightHooks {
   private static boolean active() {
      return NetherAutoFlight.INSTANCE != null && NetherAutoFlight.INSTANCE.steering();
   }

   public static void inputTick(ClientInput clientInput) {
      NetherAutoFlight netherAutoFlight = NetherAutoFlight.INSTANCE;
      if (netherAutoFlight != null) {
         netherAutoFlight.prepareInputStep();
      }

      synchronizeInput(clientInput);
   }

   private static void synchronizeInput(ClientInput clientInput) {
      if (!active()) {
         releaseInput();
      } else {
         NetherAutoFlight netherAutoFlight = NetherAutoFlight.INSTANCE;
         boolean hasPlannedSpeed = netherAutoFlight.plannedSpeed() > 1e-06;
         FlightInputBridge.apply(
            clientInput, hasPlannedSpeed ? 1.0F : 0.0F, 0.0F, hasPlannedSpeed && netherAutoFlight.jumping(), netherAutoFlight.sneaking()
         );
      }
   }

   public static void releaseInput() {
      FlightInputBridge.release();
   }

   public static boolean moving() {
      return active() || MovementUtil.isMoving();
   }

   public static double[] direction(double speed) {
      if (!active()) {
         return MovementUtil.directionSpeed(speed);
      }

      speed = Math.min(speed, NetherAutoFlight.INSTANCE.plannedSpeed());
      double yawRadians = Math.toRadians(NetherAutoFlight.INSTANCE.yaw());
      return new double[]{-Math.sin(yawRadians) * speed, Math.cos(yawRadians) * speed};
   }

   public static void beforeMove(boolean drag, double climb, double descend) {
      if (active()) {
         NetherAutoFlight.INSTANCE.apply(drag, climb, descend);
      }
   }

   public static void rotation(UpdateRotateEvent event) {
      if (active()) {
         event.setYaw((float)NetherAutoFlight.INSTANCE.yaw());
         event.setPitch(0.0F);
      }
   }

   public static boolean suppressAcceleration() {
      return active();
   }

   public static double fixedSpeed(double speed) {
      return active() ? NetherAutoFlight.INSTANCE.limitSpeed(speed) : speed;
   }

   public static void beginTravel(TravelEvent event, boolean drag, double climb, double descend, double speed) {
      if (!event.isPost()) {
         Minecraft client = Minecraft.getInstance();
         ElytraFlight elytraFlight = ElytraFlight.INSTANCE;
         if (client.player != null && elytraFlight != null && elytraFlight.mode.is(ElytraFlight.Mode.NCP)) {
            Vec3 vec = client.player.getDeltaMovement();
            client.player.setDeltaMovement(new Vec3(vec.x, vec.y, vec.z));
         }

         if (active() && !NetherAutoFlight.INSTANCE.inputPreparedThisTick()) {
            NetherAutoFlight.INSTANCE.prepare(drag, climb, descend, speed);
            synchronizeInput(client.player.input);
         }
      }
   }

   public static boolean jumping(boolean inputJumping) {
      return active() ? NetherAutoFlight.INSTANCE.jumping() : inputJumping;
   }

   public static boolean sneaking(boolean inputSneaking) {
      return active() ? NetherAutoFlight.INSTANCE.sneaking() : inputSneaking;
   }

   public static double down(double downSpeed) {
      return active() ? Math.min(downSpeed, NetherAutoFlight.INSTANCE.plannedDown()) : downSpeed;
   }

   public static Vec3 look(Vec3 vec) {
      if (!active()) {
         return vec;
      }

      double yawRadians = Math.toRadians(NetherAutoFlight.INSTANCE.yaw());
      return new Vec3(-Math.sin(yawRadians), 0.0, Math.cos(yawRadians));
   }

   public static void stopGoto() {
      if (active()) {
         NetherAutoFlight.INSTANCE.disable();
      }
   }

   public static boolean startGoto(BlockPos pos) {
      if (ElytraFlight.INSTANCE != null && ElytraFlight.INSTANCE.flower$autoPathEnabled()) {
         if (NetherAutoFlight.INSTANCE != null) {
            NetherAutoFlight.INSTANCE.start(pos);
         }

         return true;
      } else {
         return false;
      }
   }
}
