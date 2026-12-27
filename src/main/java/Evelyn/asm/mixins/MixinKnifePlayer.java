package Evelyn.asm.mixins;

import Evelyn.client.mod.modules.impl.render.knife.KnifeHooks;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
public abstract class MixinKnifePlayer {
   @Inject(
      method = "translateToHand(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;)V",
      at = @At("RETURN")
   )
   private void evelyn$hand(AvatarRenderState avatarRenderState, HumanoidArm humanoidArm, PoseStack poseStack, CallbackInfo callbackInfo) {
      KnifeHooks.toHand((PlayerModel)(Object)this, avatarRenderState, humanoidArm, poseStack);
   }
}
