package Evelyn.asm.mixins;

import Evelyn.client.mod.modules.impl.render.knife.KnifeHooks;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public abstract class MixinKnifeAvatar {
   @Inject(
      method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
      at = @At("TAIL")
   )
   private void evelyn$stance(Avatar avatar, AvatarRenderState avatarRenderState, float partialTick, CallbackInfo callbackInfo) {
      KnifeHooks.extract(avatar, avatarRenderState, partialTick);
   }
}
