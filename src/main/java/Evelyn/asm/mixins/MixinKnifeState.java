package Evelyn.asm.mixins;

import Evelyn.client.mod.modules.impl.render.knife.KnifeHooks;
import Evelyn.client.mod.modules.impl.render.knife.KnifeStance;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(AvatarRenderState.class)
public abstract class MixinKnifeState implements KnifeHooks.Holder {
   @Unique
   private KnifeStance evelyn$knifeStance;

   @Override
   public KnifeStance evelyn$stance() {
      return this.evelyn$knifeStance;
   }

   @Override
   public void evelyn$stance(KnifeStance knifeStance) {
      this.evelyn$knifeStance = knifeStance;
   }
}
