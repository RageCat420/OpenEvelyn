package Evelyn.asm.mixins;

import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.chat.ChatClient;
import Evelyn.client.chat.EnemyLabels;
import Evelyn.client.chat.PlayerNameLabels;
import Evelyn.client.mod.modules.impl.misc.ExtraTab;
import java.util.Comparator;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = PlayerTabOverlay.class, priority = 1100)
public abstract class MixinPlayerListHud {
   @Final
   @Shadow
   private static Comparator<PlayerInfo> PLAYER_COMPARATOR;

   @Shadow
   protected abstract List<PlayerInfo> getPlayerInfos();

   @Inject(method = "getPlayerInfos", at = @At("HEAD"), cancellable = true)
   private void collectPlayerEntriesHook(CallbackInfoReturnable<List<PlayerInfo>> callbackInfoReturnable) {
      if (!EnemyLabels.sortTab(callbackInfoReturnable, PLAYER_COMPARATOR)) {
         if (ExtraTab.INSTANCE.isOn()) {
            callbackInfoReturnable.setReturnValue(
               Wrapper.mc.player.connection.getListedOnlinePlayers().stream().sorted(PLAYER_COMPARATOR).limit(ExtraTab.INSTANCE.size.getValueInt()).toList()
            );
         }
      }
   }

   @Inject(method = "getNameForDisplay", at = @At("RETURN"), cancellable = true)
   public void onGetPlayerName(PlayerInfo info, CallbackInfoReturnable<Component> callbackInfoReturnable) {
      if (!EnemyLabels.decorateTab(info, callbackInfoReturnable)) {
         if (info != null && info.getProfile() != null) {
            String text2 = info.getProfile().name();
            boolean isIrc = ChatClient.isIrcUser(text2);
            String text = PlayerNameLabels.prefix(text2, isIrc);
            if (!text.isEmpty()) {
               Component component = (Component)callbackInfoReturnable.getReturnValue();
               MutableComponent mutableComponent = Component.empty().append(Component.literal(text)).append((Component)(component != null ? component : Component.literal(text2)));
               if (!isIrc) {
                  mutableComponent.withStyle(ChatFormatting.GREEN);
               }

               callbackInfoReturnable.setReturnValue(mutableComponent);
            }
         }
      }
   }

   @ModifyConstant(method = "extractRenderState", constant = @Constant(intValue = 20))
   private int flower$tabRows(int defaultRows) {
      ExtraTab extraTab = ExtraTab.INSTANCE;
      return extraTab != null && extraTab.isOn() ? extraTab.columns.getValueInt() : defaultRows;
   }
}
