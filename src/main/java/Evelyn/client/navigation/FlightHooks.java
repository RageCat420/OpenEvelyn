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
         boolean var2 = netherAutoFlight.plannedSpeed() > 1e-06;
         FlightInputBridge.apply(
            clientInput, var2 ? 1.0F : 0.0F, 0.0F, var2 && netherAutoFlight.jumping(), netherAutoFlight.sneaking()
         );
      }
   }

   public static void releaseInput() {
      FlightInputBridge.release();
   }

   public static boolean moving() {
      return active() || MovementUtil.isMoving();
   }

   public static double[] direction(double var0) {
      if (!active()) {
         return MovementUtil.directionSpeed(var0);
      }

      var0 = Math.min(var0, NetherAutoFlight.INSTANCE.plannedSpeed());
      double var2 = Math.toRadians(NetherAutoFlight.INSTANCE.yaw());
      return new double[]{-Math.sin(var2) * var0, Math.cos(var2) * var0};
   }

   public static void beforeMove(boolean var0, double var1, double var3) {
      if (active()) {
         NetherAutoFlight.INSTANCE.apply(var0, var1, var3);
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

   public static double fixedSpeed(double var0) {
      return active() ? NetherAutoFlight.INSTANCE.limitSpeed(var0) : var0;
   }

   public static void beginTravel(TravelEvent event, boolean var1, double var2, double var4, double var6) {
      if (!event.isPost()) {
         Minecraft client = Minecraft.getInstance();
         ElytraFlight elytraFlight = ElytraFlight.INSTANCE;
         if (client.player != null && elytraFlight != null && elytraFlight.mode.is(ElytraFlight.Mode.NCP)) {
            Vec3 vec = client.player.getDeltaMovement();
            client.player.setDeltaMovement(new Vec3(vec.x, vec.y, vec.z));
         }

         if (active() && !NetherAutoFlight.INSTANCE.inputPreparedThisTick()) {
            NetherAutoFlight.INSTANCE.prepare(var1, var2, var4, var6);
            synchronizeInput(client.player.input);
         }
      }
   }

   public static boolean jumping(boolean var0) {
      return active() ? NetherAutoFlight.INSTANCE.jumping() : var0;
   }

   public static boolean sneaking(boolean var0) {
      return active() ? NetherAutoFlight.INSTANCE.sneaking() : var0;
   }

   public static double down(double var0) {
      return active() ? Math.min(var0, NetherAutoFlight.INSTANCE.plannedDown()) : var0;
   }

   public static Vec3 look(Vec3 vec) {
      if (!active()) {
         return vec;
      }

      double var1 = Math.toRadians(NetherAutoFlight.INSTANCE.yaw());
      return new Vec3(-Math.sin(var1), 0.0, Math.cos(var1));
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
