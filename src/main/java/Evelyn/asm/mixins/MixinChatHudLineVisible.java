package Evelyn.asm.mixins;

import Evelyn.api.interfaces.IChatHudLineHook;
import Evelyn.client.api.utils.math.FadeUtils;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessage.Line;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(Line.class)
public abstract class MixinChatHudLineVisible implements IChatHudLineHook {
   @Shadow
   public abstract GuiMessage parent();

   private IChatHudLineHook flower$parent() {
      return (IChatHudLineHook)(Object)this.parent();
   }

   @Override
   public int alienClient$getMessageId() {
      return this.flower$parent().alienClient$getMessageId();
   }

   @Override
   public void alienClient$setMessageId(int messageId) {
      this.flower$parent().alienClient$setMessageId(messageId);
   }

   @Override
   public boolean alienClient$getSync() {
      return this.flower$parent().alienClient$getSync();
   }

   @Override
   public void alienClient$setSync(boolean sync) {
      this.flower$parent().alienClient$setSync(sync);
   }

   @Override
   public FadeUtils alienClient$getFade() {
      return this.flower$parent().alienClient$getFade();
   }

   @Override
   public void alienClient$setFade(FadeUtils fade) {
      this.flower$parent().alienClient$setFade(fade);
   }
}
