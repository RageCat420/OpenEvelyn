package Evelyn.asm.mixins;

import Evelyn.client.api.utils.render.NativePostEffect;
import Evelyn.client.api.utils.render.NativeSurfaceProgram;
import Evelyn.client.api.utils.render.WorldBillboard;
import net.minecraft.client.renderer.ShaderManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ShaderManager.class)
public abstract class MixinPostResourceReload {
   @Inject(
      method = "apply(Lnet/minecraft/client/renderer/ShaderManager$Configs;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
      at = @At("HEAD")
   )
   private void flower$invalidatePostResources(CallbackInfo info) {
      NativePostEffect.invalidateAll();
      NativeSurfaceProgram.invalidateAll();
      WorldBillboard.close();
   }
}
