package Evelyn.client.api.utils.render;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class ProjectionUtils {
   private static final Minecraft mc = Minecraft.getInstance();

   public static Vector3f project(Vec3 worldPos) {
      Camera camera = mc.gameRenderer.getMainCamera();
      Vec3 camPos = camera.position();
      Vector3f target = new Vector3f((float)(worldPos.x - camPos.x), (float)(worldPos.y - camPos.y), (float)(worldPos.z - camPos.z));
      Quaternionf rotation = new Quaternionf(camera.rotation());
      rotation.conjugate();
      target.rotate(rotation);
      double fov = ((Integer)mc.options.fov().get()).intValue();
      float fovRad = (float)Math.toRadians(fov);
      float aspectRatio = (float)mc.getWindow().getWidth() / mc.getWindow().getHeight();
      float near = 0.05F;
      float far = 1000.0F;
      float tanHalfFov = (float)Math.tan(fovRad / 2.0F);
      float x = target.x / (tanHalfFov * aspectRatio);
      float y = target.y / tanHalfFov;
      float z = target.z;
      if (z >= 0.0F) {
         return null;
      }

      float halfWidth = mc.getWindow().getGuiScaledWidth() / 2.0F;
      float halfHeight = mc.getWindow().getGuiScaledHeight() / 2.0F;
      float screenX = halfWidth + x / -z * halfWidth;
      float screenY = halfHeight - y / -z * halfHeight;
      return new Vector3f(screenX, screenY, -z);
   }
}
