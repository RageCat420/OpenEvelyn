package Evelyn.asm.mixins;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.resources.SkinManager$TextureCache")
public abstract class MixinPlayerSkinFileCache {
   @Shadow
   @Final
   @Mutable
   private Map<String, CompletableFuture<Identifier>> textures;

   @Inject(method = "<init>", at = @At("TAIL"))
   private void useConcurrentTextureMap(CallbackInfo ci) {
      this.textures = new ConcurrentHashMap<>();
   }
}
