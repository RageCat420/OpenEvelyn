package Evelyn.api.interfaces;

import Evelyn.client.api.utils.math.FadeUtils;

public interface IChatHudLineHook {
   int alienClient$getMessageId();

   void alienClient$setMessageId(int messageId);

   boolean alienClient$getSync();

   void alienClient$setSync(boolean synced);

   FadeUtils alienClient$getFade();

   void alienClient$setFade(FadeUtils fadeUtils);
}
