package Evelyn.asm.mixins;

import Evelyn.client.mod.modules.impl.client.Skin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.ClientAsset.ResourceTexture;
import net.minecraft.core.ClientAsset.Texture;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
public abstract class MixinAbstractClientPlayerEntitySkin {
   @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
   private void getSkinTextures(CallbackInfoReturnable<PlayerSkin> cir) {
      Skin skin = Skin.INSTANCE;
      if (skin != null && skin.isOn()) {
         LocalPlayer player = Minecraft.getInstance().player;
         if (player != null && player.equals(this)) {
            PlayerSkin original = (PlayerSkin)cir.getReturnValue();
            Texture body = (Texture)(skin.hasSkin() ? new ResourceTexture(skin.getSkinTexture(), skin.getSkinTexture()) : original.body());
            Texture cape = (Texture)(skin.hasCape() ? new ResourceTexture(skin.getCapeTexture(), skin.getCapeTexture()) : original.cape());
            Texture elytra = skin.hasCape() ? cape : original.elytra();
            PlayerModelType model = skin.hasSkin() ? skin.getModel() : original.model();
            cir.setReturnValue(new PlayerSkin(body, cape, elytra, model, original.secure()));
         }
      }
   }
}
