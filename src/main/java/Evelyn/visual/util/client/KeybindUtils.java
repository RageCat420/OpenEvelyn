package Evelyn.visual.util.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.platform.InputConstants.Type;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public final class KeybindUtils {
   public static final int NONE = -1;
   public static final int MOUSE_OFFSET = -2;
   private static final Minecraft mc = Minecraft.getInstance();

   private KeybindUtils() {
   }

   public static boolean isMouseButton(int var0) {
      return var0 <= -2;
   }

   public static int encodeMouseButton(int var0) {
      return -2 - var0;
   }

   public static int decodeMouseButton(int var0) {
      return -2 - var0;
   }

   public static boolean isPressed(int var0) {
      if (var0 == -1) {
         return false;
      }

      Window window = mc.getWindow();
      return isMouseButton(var0) ? GLFW.glfwGetMouseButton(window.handle(), decodeMouseButton(var0)) == 1 : InputConstants.isKeyDown(window, var0);
   }

   public static String format(int var0) {
      if (var0 == -1) {
         return "None";
      } else {
         return isMouseButton(var0) ? "Mouse " + (decodeMouseButton(var0) + 1) : Type.KEYSYM.getOrCreate(var0).getDisplayName().getString();
      }
   }
}
