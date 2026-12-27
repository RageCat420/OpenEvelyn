package Evelyn.client.mod.modules.settings.impl;

import Evelyn.client.mod.modules.settings.Setting;
import java.lang.reflect.Field;
import java.util.function.BooleanSupplier;
import org.lwjgl.glfw.GLFW;

public class BindSetting extends Setting {
   private final int defaultValue;
   public boolean holding = false;
   private int value;
   private boolean pressed = false;
   private boolean holdEnable = false;

   public BindSetting(String name, int defaultKey) {
      super(name);
      this.defaultValue = defaultKey;
      this.value = defaultKey;
   }

   public BindSetting(String name, int defaultKey, BooleanSupplier visibilityIn) {
      super(name, visibilityIn);
      this.defaultValue = defaultKey;
      this.value = defaultKey;
   }

   public int getValue() {
      return this.value;
   }

   public void setValue(int keyCode) {
      this.value = keyCode;
   }

   public String getKeyString() {
      if (this.value == -1) {
         return "None";
      }

      if (this.value < -1) {
         return "Mouse" + (Math.abs(this.value) - 1);
      }

      String kn = this.value > 0 ? GLFW.glfwGetKeyName(this.value, GLFW.glfwGetKeyScancode(this.value)) : "None";
      if (kn == null) {
         try {
            for (Field declaredField : GLFW.class.getDeclaredFields()) {
               if (declaredField.getName().startsWith("GLFW_KEY_")) {
                  int a = (Integer)declaredField.get(null);
                  if (a == this.value) {
                     String nb = declaredField.getName().substring("GLFW_KEY_".length());
                     kn = nb.substring(0, 1).toUpperCase() + nb.substring(1).toLowerCase();
                  }
               }
            }
         } catch (Exception error) {
            kn = "None";
         }
      }

      return kn == null ? "Unknown " + this.value : kn.toUpperCase();
   }

   public boolean isPressed() {
      return this.pressed;
   }

   public void setPressed(boolean pressed) {
      this.pressed = pressed;
   }

   public boolean isHoldEnable() {
      return this.holdEnable;
   }

   public void setHoldEnable(boolean holdEnable) {
      this.holdEnable = holdEnable;
   }

   public int getDefaultValue() {
      return this.defaultValue;
   }
}
