package Evelyn.client.mod.gui.accounts;

import net.minecraft.client.gui.screens.Screen;

public final class IasAccountBridge {
   private IasAccountBridge() {
   }

   public static Screen open(Screen parent) throws ReflectiveOperationException {
      Class<?> screen = Class.forName("ru.vidtu.ias.screen.AccountScreen");
      if (!Screen.class.isAssignableFrom(screen)) {
         throw new IllegalStateException("IAS does not support this Minecraft version");
      } else {
         return (Screen)screen.getConstructor(Screen.class).newInstance(parent);
      }
   }
}
