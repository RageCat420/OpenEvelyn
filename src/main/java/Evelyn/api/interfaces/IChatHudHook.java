package Evelyn.api.interfaces;

import net.minecraft.network.chat.Component;

public interface IChatHudHook {
   void alienClient$addMessage(Component component, int id);

   void alienClient$addMessage(Component component);

   void alienClient$addMessageOutSync(Component component, int id);
}
