package Evelyn.asm.accessors;

import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Vec3.class)
public interface IVec3d {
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
