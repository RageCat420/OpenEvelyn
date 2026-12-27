package Evelyn.asm.accessors;

import Evelyn.client.api.utils.compat.IEntityVelocityUpdateS2CPacketCompatibility;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ClientboundSetEntityMotionPacket.class)
public interface IEntityVelocityUpdateS2CPacket extends IEntityVelocityUpdateS2CPacketCompatibility {
   @Accessor("movement")
   @Override
   Vec3 flower$getMovement();

   @Mutable
   @Accessor("movement")
   @Override
   void flower$setMovement(Vec3 vec);
}
