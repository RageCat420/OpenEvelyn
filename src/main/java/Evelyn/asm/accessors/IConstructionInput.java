package Evelyn.asm.accessors;

import net.minecraft.client.player.ClientInput;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ClientInput.class)
public interface IConstructionInput {
   @Accessor("moveVector")
   void evelyn$setConstructionMove(Vec2 vec2);
}
