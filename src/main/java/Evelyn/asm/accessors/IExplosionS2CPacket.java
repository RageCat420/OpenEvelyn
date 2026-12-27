package Evelyn.asm.accessors;

import Evelyn.client.api.utils.compat.IExplosionS2CPacketCompatibility;
import java.util.Optional;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ClientboundExplodePacket.class)
public interface IExplosionS2CPacket extends IExplosionS2CPacketCompatibility {
   @Accessor("playerKnockback")
   @Override
   Optional<Vec3> flower$getKnockback();

   @Mutable
   @Accessor("playerKnockback")
   @Override
   void flower$setKnockback(Optional<Vec3> optional);
}
