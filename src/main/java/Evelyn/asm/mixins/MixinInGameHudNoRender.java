package Evelyn.asm.mixins;

import Evelyn.client.mod.modules.impl.render.NoRender;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "net.minecraft.client.gui.Gui$HeartType")
public class MixinInGameHudNoRender {
   @Redirect(method = "forPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;hasEffect(Lnet/minecraft/core/Holder;)Z"))
   private static boolean redirectHasStatusEffect(Player player, Holder<MobEffect> effect) {
      return effect == MobEffects.WITHER && NoRender.INSTANCE != null && NoRender.INSTANCE.isEnabled() && NoRender.INSTANCE.witherHearts.getValue()
         ? false
         : player.hasEffect(effect);
   }
}
