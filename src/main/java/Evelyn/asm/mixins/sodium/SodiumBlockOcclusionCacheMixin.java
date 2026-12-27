package Evelyn.asm.mixins.sodium;

import Evelyn.client.mod.modules.impl.render.Xray;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.caffeinemc.mods.sodium.client.render.model.AbstractBlockRenderContext;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(value = AbstractBlockRenderContext.class, remap = false)
public abstract class SodiumBlockOcclusionCacheMixin {
   @Shadow
   protected BlockAndTintGetter level;
   @Shadow
   protected BlockPos pos;
   @Shadow
   protected BlockState state;

   @ModifyReturnValue(method = "shouldDrawSide", at = @At("RETURN"))
   private boolean flower$exposeOre(boolean original, Direction side) {
      Xray xray = Xray.INSTANCE;
      return xray != null && xray.isOn() ? xray.modifyDrawSide(this.state, this.level, this.pos, side, original) : original;
   }
}
