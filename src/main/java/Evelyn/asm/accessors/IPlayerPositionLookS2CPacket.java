package Evelyn.asm.accessors;

import Evelyn.client.api.utils.compat.IPlayerPositionLookS2CPacketCompatibility;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.world.entity.PositionMoveRotation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ClientboundPlayerPositionPacket.class)
public interface IPlayerPositionLookS2CPacket extends IPlayerPositionLookS2CPacketCompatibility {
   @Accessor("change")
   @Override
   PositionMoveRotation flower$getChange();

   @Mutable
   @Accessor("change")
   @Override
   void flower$setChange(PositionMoveRotation positionMoveRotation);
}
