package Evelyn.asm.mixins.spearfix;

import Evelyn.api.interfaces.SpearStabPacketMarker;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ServerboundPlayerActionPacket.class)
public class PlayerActionC2SPacketMixin implements SpearStabPacketMarker {
   @Unique
   private boolean spearfix$stab;

   @Override
   public void spearfix$markAsStab() {
      this.spearfix$stab = true;
   }

   @Override
   public boolean spearfix$isStab() {
      return this.spearfix$stab;
   }

   @Redirect(
      method = "write",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/network/FriendlyByteBuf;writeEnum(Ljava/lang/Enum;)Lnet/minecraft/network/FriendlyByteBuf;")
   )
   private FriendlyByteBuf spearfix$writeStabActionId(FriendlyByteBuf buffer, Enum<?> action) {
      return this.spearfix$stab ? buffer.writeVarInt(7) : buffer.writeEnum(action);
   }
}
