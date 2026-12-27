package Evelyn.asm.mixins;

import Evelyn.client.mod.modules.impl.render.knife.KnifeHooks;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class MixinKnifeHumanoid {
   @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("RETURN"))
   private void evelyn$pose(HumanoidRenderState humanoidRenderState, CallbackInfo callbackInfo) {
      KnifeHooks.pose((HumanoidModel<?>)(Object)this, humanoidRenderState);
   }
}
