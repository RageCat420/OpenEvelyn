package Evelyn.asm.mixins;

import Evelyn.client.api.utils.render.EnvironmentRendering;
import Evelyn.client.mod.modules.impl.render.Ambience;
import Evelyn.client.mod.modules.impl.render.NoRender;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightmapRenderStateExtractor.class)
public class MixinLightmapTextureManager {
   @Shadow
   @Final
   private Minecraft minecraft;

   @Inject(method = "extract", at = @At("RETURN"))
   private void extractLightmap(LightmapRenderState state, float partialTicks, CallbackInfo ci) {
      if (this.minecraft.level != null && this.minecraft.player != null && state.needsUpdate) {
         boolean fullBright = Ambience.INSTANCE != null && Ambience.INSTANCE.isOn() && Ambience.INSTANCE.fullBright.getValue();
         boolean noDarkness = NoRender.INSTANCE != null && NoRender.INSTANCE.isOn() && NoRender.INSTANCE.darkness.getValue();
         EnvironmentRendering.applyLightmap(state, fullBright, noDarkness, ((Double)this.minecraft.options.gamma().get()).floatValue());
      }
   }
}
