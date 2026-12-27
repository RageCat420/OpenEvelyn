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

   public static boolean isMouseButton(int keyCode) {
      return keyCode <= -2;
   }

   public static int encodeMouseButton(int buttonIndex) {
      return -2 - buttonIndex;
   }

   public static int decodeMouseButton(int encodedCode) {
      return -2 - encodedCode;
   }

   public static boolean isPressed(int keyCode) {
      if (keyCode == -1) {
         return false;
      }

      Window window = mc.getWindow();
      return isMouseButton(keyCode) ? GLFW.glfwGetMouseButton(window.handle(), decodeMouseButton(keyCode)) == 1 : InputConstants.isKeyDown(window, keyCode);
   }

   public static String format(int keyCode) {
      if (keyCode == -1) {
         return "None";
      } else {
         return isMouseButton(keyCode) ? "Mouse " + (decodeMouseButton(keyCode) + 1) : Type.KEYSYM.getOrCreate(keyCode).getDisplayName().getString();
      }
   }
}
