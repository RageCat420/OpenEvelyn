package Evelyn.client.api.utils.math;

import Evelyn.client.FlowerClient;
import Evelyn.client.api.utils.Wrapper;

public class AnimateUtil implements Wrapper {
   public static float deltaTime() {
      var fpsManager = FlowerClient.FPS;
      int fps = fpsManager != null ? fpsManager.getFps() : mc == null ? 0 : mc.getFps();
      return fps > 5 ? 1.0F / fps : 1.0F / 60.0F;
   }

   public static float fast(float end, float start, float multiple) {
      float clampedDelta = MathUtil.clamp(deltaTime() * multiple, 0.0F, 1.0F);
      return (1.0F - clampedDelta) * end + clampedDelta * start;
   }

   public static double animate(double current, double endPoint, double speed) {
      if (speed >= 1.0) {
         return endPoint;
      }

      if (speed == 0.0) {
         return current;
      }

      boolean shouldContinueAnimation = endPoint > current;
      double dif = Math.max(endPoint, current) - Math.min(endPoint, current);
      if (Math.abs(dif) <= 0.001) {
         return endPoint;
      }

      double factor = dif * speed;
      return current + (shouldContinueAnimation ? factor : -factor);
   }
}
