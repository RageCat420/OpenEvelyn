package Evelyn.visual.mixin;

import Evelyn.visual.event.EventBus;
import Evelyn.visual.event.events.AttackEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
public abstract class FlowerVisualAttackMixin {
   @Inject(method = "attack", at = @At("HEAD"))
   private void flowerPort$attack(Player targetPlayer, Entity entity, CallbackInfo callbackInfo) {
      if (targetPlayer == Minecraft.getInstance().player) {
         EventBus.INSTANCE.post(new AttackEvent(targetPlayer, entity));
      }
   }
}
