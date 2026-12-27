package Evelyn.asm.mixins;

import Evelyn.api.interfaces.IChatHudHook;
import Evelyn.api.interfaces.IChatHudLineHook;
import Evelyn.client.api.utils.math.FadeUtils;
import Evelyn.client.api.utils.render.ChatRenderHooks;
import Evelyn.client.mod.modules.impl.client.ClientSetting;
import Evelyn.client.mod.modules.impl.hud.ChatPosition;
import Evelyn.client.mod.modules.impl.misc.ChatInfo;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.ChatComponent.ChatGraphicsAccess;
import net.minecraft.client.gui.components.ChatComponent.DisplayMode;
import net.minecraft.client.gui.components.ChatComponent.LineConsumer;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.client.multiplayer.chat.GuiMessage.Line;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatComponent.class)
public abstract class MixinChatHud implements IChatHudHook {
   @Shadow
   @Final
   private List<GuiMessage> allMessages;
   @Shadow
   @Final
   private List<Line> trimmedMessages;
   @Shadow
   @Final
   private Minecraft minecraft;
   @Unique
   private int flower$nextId;
   @Unique
   private boolean flower$nextSync;

   @ModifyExpressionValue(
      method = "forEachLine",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/components/ChatComponent$AlphaCalculator;calculate(Lnet/minecraft/client/multiplayer/chat/GuiMessage$Line;)F"
      )
   )
   private float flower$keepChatVisible(float original) {
      return ChatInfo.retainsDisplay() ? 1.0F : original;
   }

   @ModifyVariable(method = "addMessage", at = @At("HEAD"), argsOnly = true)
   private Component flower$chatTime(Component text) {
      return ChatInfo.decorate(text);
   }

   @Inject(method = "clearMessages", at = @At("HEAD"), cancellable = true)
   private void flower$keepChat(boolean clearHistory, CallbackInfo ci) {
      if (!clearHistory && ChatInfo.retainsHistory()) {
         ci.cancel();
      }
   }

   @Shadow
   public abstract void addClientSystemMessage(Component component);

   @Override
   public void alienClient$addMessage(Component message, int id) {
      this.flower$add(message, id, true);
   }

   @Override
   public void alienClient$addMessage(Component message) {
      this.flower$add(message, 0, true);
   }

   @Override
   public void alienClient$addMessageOutSync(Component message, int id) {
      this.flower$add(message, id, false);
   }

   @Unique
   private void flower$add(Component message, int id, boolean sync) {
      if (!this.minecraft.isSameThread()) {
         this.minecraft.execute(() -> this.flower$add(message, id, sync));
      } else {
         int previousId = this.flower$nextId;
         boolean previousSync = this.flower$nextSync;
         this.flower$nextId = id;
         this.flower$nextSync = sync;

         try {
            this.addClientSystemMessage(message);
         } finally {
            this.flower$nextId = previousId;
            this.flower$nextSync = previousSync;
         }
      }
   }

   @Inject(method = "addMessage", at = @At("HEAD"))
   private void flower$replaceMessage(Component text, MessageSignature signature, GuiMessageSource source, GuiMessageTag tag, CallbackInfo info) {
      if (this.flower$nextId != 0) {
         this.trimmedMessages.removeIf(line -> ((IChatHudLineHook)(Object)line.parent()).alienClient$getMessageId() == this.flower$nextId);
         this.allMessages.removeIf(line -> ((IChatHudLineHook)(Object)line).alienClient$getMessageId() == this.flower$nextId);
      }
   }

   @Inject(method = "addMessageToDisplayQueue", at = @At("HEAD"))
   private void flower$initializeMessage(GuiMessage message, CallbackInfo info) {
      IChatHudLineHook metadata = (IChatHudLineHook)(Object)message;
      if (metadata.alienClient$getFade() == null) {
         metadata.alienClient$setMessageId(this.flower$nextId);
         metadata.alienClient$setSync(this.flower$nextSync);
         metadata.alienClient$setFade(new FadeUtils(ClientSetting.INSTANCE == null ? 300L : ClientSetting.INSTANCE.animationTime.getValueInt()));
      }
   }

   @ModifyConstant(method = {"addMessageToDisplayQueue", "addMessageToQueue"}, constant = @Constant(intValue = 100))
   private int flower$chatCapacity(int original) {
      ClientSetting settings = ClientSetting.INSTANCE;
      return !ChatInfo.retainsHistory() && (settings == null || !settings.isOn() || !settings.infiniteChat.getValue()) ? original : Integer.MAX_VALUE;
   }

   @ModifyReturnValue(method = "getWidth()I", at = @At("RETURN"))
   private int flower$chatWidth(int original) {
      return ChatPosition.shouldEdit() ? ChatPosition.getWidthValue() : original;
   }

   @ModifyReturnValue(method = "getHeight()I", at = @At("RETURN"))
   private int flower$chatHeight(int original) {
      return ChatPosition.shouldEdit() ? ChatPosition.getHeightValue() : original;
   }

   @ModifyVariable(
      method = "extractRenderState(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;)V",
      at = @At("HEAD"),
      argsOnly = true
   )
   private ChatGraphicsAccess flower$decorateChat(ChatGraphicsAccess graphics, ChatGraphicsAccess original, int height, int ticks, DisplayMode mode) {
      return ChatRenderHooks.decorate(graphics, height);
   }

   @ModifyVariable(method = "forEachLine", at = @At("HEAD"), argsOnly = true)
   private LineConsumer flower$trackLine(LineConsumer consumer) {
      return (line, index, alpha) -> {
         Line previous = ChatRenderHooks.LINE.get();
         ChatRenderHooks.LINE.set(line);

         try {
            consumer.accept(line, index, alpha);
         } finally {
            if (previous == null) {
               ChatRenderHooks.LINE.remove();
            } else {
               ChatRenderHooks.LINE.set(previous);
            }
         }
      };
   }

   @WrapMethod(
      method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IIILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V"
   )
   private void flower$chatGraphicsScope(
      GuiGraphicsExtractor graphics, Font font, int ticks, int x, int y, DisplayMode mode, boolean cursor, Operation<Void> original
   ) {
      GuiGraphicsExtractor previous = ChatRenderHooks.GRAPHICS.get();
      ChatRenderHooks.GRAPHICS.set(graphics);

      try {
         original.call(new Object[]{graphics, font, ticks, x, y, mode, cursor});
      } finally {
         if (previous == null) {
            ChatRenderHooks.GRAPHICS.remove();
         } else {
            ChatRenderHooks.GRAPHICS.set(previous);
         }
      }
   }
}
