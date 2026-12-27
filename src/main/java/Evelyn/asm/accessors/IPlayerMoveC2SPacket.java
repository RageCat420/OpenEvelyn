package Evelyn.asm.accessors;

import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ServerboundMovePlayerPacket.class)
public interface IPlayerMoveC2SPacket {
   @Mutable
   @Accessor("onGround")
   void setOnGround(boolean grounded);

   @Mutable
   @Accessor("xRot")
   void setPitch(float pitch);

   @Mutable
   @Accessor("yRot")
   void setYaw(float yaw);

   @Mutable
   @Accessor("x")
   void setX(double x2);

   @Mutable
   @Accessor("y")
   void setY(double y2);

   @Mutable
   @Accessor("z")
   void setZ(double z2);
}
